import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '..');
const localesDir = path.join(repoRoot, 'frontend', 'src', 'i18n', 'locales');
const srcDir = path.join(repoRoot, 'frontend', 'src');
const csvOutPath = path.join(repoRoot, 'docs', 'i18n-review.csv');

const LOCALES = ['en', 'hi', 'te'];

function flattenObject(obj, prefix = '') {
  const result = {};
  for (const [key, value] of Object.entries(obj)) {
    const nextKey = prefix ? `${prefix}.${key}` : key;
    if (value && typeof value === 'object' && !Array.isArray(value)) {
      Object.assign(result, flattenObject(value, nextKey));
    } else {
      result[nextKey] = String(value ?? '');
    }
  }
  return result;
}

function extractPlaceholders(str) {
  const matches = str.match(/\{\{[^}]+\}\}/g) || [];
  return [...new Set(matches)].sort();
}

function csvCell(value) {
  const str = String(value ?? '');
  return `"${str.replace(/"/g, '""')}"`;
}

function walkFiles(dir, predicate, acc = []) {
  if (!fs.existsSync(dir)) return acc;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkFiles(full, predicate, acc);
    } else if (predicate(full)) {
      acc.push(full);
    }
  }
  return acc;
}

const maps = {};
for (const code of LOCALES) {
  const filePath = path.join(localesDir, `${code}.json`);
  const parsed = JSON.parse(fs.readFileSync(filePath, 'utf8'));
  maps[code] = flattenObject(parsed);
}

const allKeys = [...new Set(LOCALES.flatMap((c) => Object.keys(maps[c])))].sort();
const errors = [];
const warnings = [];

for (const key of allKeys) {
  const enVal = maps.en[key];
  if (enVal === undefined) {
    errors.push(`Extra key missing from en.json: ${key}`);
    continue;
  }
  const enVars = extractPlaceholders(enVal);

  for (const code of ['hi', 'te']) {
    const val = maps[code][key];
    if (val === undefined || val.trim() === '') {
      errors.push(`Missing/empty key in ${code}.json: ${key}`);
      continue;
    }
    const vars = extractPlaceholders(val);
    if (JSON.stringify(enVars) !== JSON.stringify(vars)) {
      errors.push(`Placeholder mismatch for "${key}" in ${code}.json: expected [${enVars.join(', ')}], got [${vars.join(', ')}]`);
    }
    if (val === enVal && enVal.length > 12 && !/AgriNexus|MobileNetV2|PyTorch|Grad-CAM|Open-Meteo|RAG|PDF/.test(enVal)) {
      warnings.push(`Untranslated identical value for "${key}" in ${code}.json: "${enVal}"`);
    }
  }
}

// Write docs/i18n-review.csv (UTF-8 BOM so Excel displays Hindi & Telugu accurately)
const csvRows = ['key,en,hi,te'];
for (const key of allKeys) {
  csvRows.push([csvCell(key), csvCell(maps.en[key]), csvCell(maps.hi[key]), csvCell(maps.te[key])].join(','));
}
fs.writeFileSync(csvOutPath, '\uFEFF' + csvRows.join('\n') + '\n', 'utf8');

// Scan pages & components for obvious hardcoded English UI strings inside JSX tags / user attributes
const jsxFiles = [
  ...walkFiles(path.join(srcDir, 'pages'), (f) => f.endsWith('.jsx')),
  ...walkFiles(path.join(srcDir, 'components'), (f) => f.endsWith('.jsx')),
];

const jsxFindings = [];
for (const file of jsxFiles) {
  const rel = path.relative(repoRoot, file).replace(/\\/g, '/');
  const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);
  lines.forEach((line, idx) => {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('//') || trimmed.startsWith('*') || trimmed.startsWith('import ')) return;
    // Detect >Some English Words< outside { ... }
    const textMatch = trimmed.match(/>([A-Z][a-zA-Z0-9\s,&'/:().-]{2,})</);
    if (textMatch) {
      const candidate = textMatch[1].trim();
      if (!/^(AgriNexus|AI|PDF|Grad-CAM|RGB|UTC|JSON|v\d)/.test(candidate)) {
        jsxFindings.push(`${rel}:${idx + 1}: hardcoded JSX text "${candidate}"`);
      }
    }
  });
}

console.log(`=== AgriNexus AI i18n Audit ===`);
console.log(`Total keys audited: ${allKeys.length} across (${LOCALES.join(', ')})`);
console.log(`CSV exported: ${path.relative(repoRoot, csvOutPath)}`);
console.log(`Errors: ${errors.length}, Translation warnings: ${warnings.length}, Hardcoded JSX text hints: ${jsxFindings.length}`);

if (warnings.length > 0) {
  console.log('\nWarnings:');
  warnings.forEach((w) => console.log(`  - ${w}`));
}
if (jsxFindings.length > 0) {
  console.log(`\nHardcoded JSX hints (${jsxFindings.length} found; review top items):`);
  jsxFindings.slice(0, 25).forEach((f) => console.log(`  - ${f}`));
  if (jsxFindings.length > 25) {
    console.log(`  ... and ${jsxFindings.length - 25} more.`);
  }
}

if (errors.length > 0) {
  console.error('\nErrors:');
  errors.forEach((e) => console.error(`  - ${e}`));
  process.exit(1);
}

if (process.argv.includes('--strict-jsx') && jsxFindings.length > 0) {
  process.exit(1);
}
