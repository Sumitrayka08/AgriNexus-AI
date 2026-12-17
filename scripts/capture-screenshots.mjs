import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '..');
const require = createRequire(import.meta.url);
const { chromium } = require(path.join(repoRoot, 'frontend', 'node_modules', 'playwright'));

const outDir = path.join(repoRoot, 'docs', 'screenshots');
fs.mkdirSync(outDir, { recursive: true });

const baseUrl = process.env.CAPTURE_BASE_URL || 'http://127.0.0.1:4181';
const sampleLeafPath = path.join(repoRoot, 'frontend', 'e2e', 'fixtures', 'sample-leaf.png');
const sampleLeafBase64 = fs.readFileSync(sampleLeafPath).toString('base64');

async function attachDemoRoutes(page, role) {
  const userObj = {
    id: 1,
    name: role === 'ADMIN' ? 'Admin Coordinator' : 'Raju Goud',
    email: role === 'ADMIN' ? 'admin@agrinexus.com' : 'farmer@agrinexus.com',
    role,
  };

  await page.route('**/api/**', async (route) => {
    const url = route.request().url();
    const method = route.request().method();

    if (url.endsWith('/api/auth/me')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(userObj) });
    }
    if (url.includes('/api/ai/warmup')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ state: 'ready' }) });
    }
    if (url.includes('/api/crop-image/crops')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ crops: ['Corn (maize)', 'Potato', 'Tomato'], count: 3 }),
      });
    }
    if (url.includes('/api/crop-image/analyze') && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 99,
          imageName: 'siddipet-tomato.png',
          disease: 'Tomato___Early_blight',
          confidence: 89.4,
          lowConfidence: false,
          selectedCrop: 'Tomato',
          cropFilterApplied: true,
          recommendation: 'Remove infected lower leaves, avoid overhead watering, and apply mancozeb spray.',
          topPredictions: [
            { disease: 'Tomato___Early_blight', confidence: 89.4 },
            { disease: 'Tomato___Late_blight', confidence: 6.8 },
            { disease: 'Tomato___healthy', confidence: 3.8 },
          ],
          heatmapBase64: sampleLeafBase64,
          createdAt: '2026-12-13T10:15:00',
        }),
      });
    }
    if (url.includes('/api/farms')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 1, farmName: 'Manair Delta Paddy Plot', location: 'Karimnagar, Telangana', area: 5.2, soilType: 'Alluvial', irrigationMethod: 'Canal / Flood' },
            { id: 2, farmName: 'Siddipet Red Loam Orchard', location: 'Siddipet, Telangana', area: 2.8, soilType: 'Red Soil', irrigationMethod: 'Drip Irrigation' },
          ],
          totalElements: 2,
          totalPages: 1,
          page: 0,
          size: 10,
        }),
      });
    }
    if (url.includes('/api/weather')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          farmId: 1,
          farmName: 'Manair Delta Paddy Plot',
          fallbackUsed: false,
          current: { temperatureC: 30.2, humidityPercent: 58, precipitationMm: 0, windSpeedKmh: 9.5, conditionLabel: 'Clear Sky' },
          dailyForecast: [
            { date: '2026-12-14', tempMaxC: 31, tempMinC: 19, precipitationMm: 0, rainProbabilityPercent: 5, conditionLabel: 'Sunny' },
            { date: '2026-12-15', tempMaxC: 30, tempMinC: 18, precipitationMm: 0, rainProbabilityPercent: 10, conditionLabel: 'Sunny' },
            { date: '2026-12-16', tempMaxC: 29, tempMinC: 19, precipitationMm: 2.4, rainProbabilityPercent: 35, conditionLabel: 'Partly Cloudy' },
            { date: '2026-12-17', tempMaxC: 28, tempMinC: 18, precipitationMm: 8.2, rainProbabilityPercent: 60, conditionLabel: 'Light Rain' },
            { date: '2026-12-18', tempMaxC: 29, tempMinC: 17, precipitationMm: 0.5, rainProbabilityPercent: 20, conditionLabel: 'Fair' },
            { date: '2026-12-19', tempMaxC: 30, tempMinC: 18, precipitationMm: 0, rainProbabilityPercent: 10, conditionLabel: 'Sunny' },
            { date: '2026-12-20', tempMaxC: 31, tempMinC: 19, precipitationMm: 0, rainProbabilityPercent: 5, conditionLabel: 'Clear Sky' },
          ],
          advisorySummary: 'Clear spraying window for 48 hours; light rain expected mid-week.',
        }),
      });
    }
    if (url.includes('/api/crop-image/history/summary')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ totalAnalyses: 2, diseaseFrequency: [], confidenceTrend: [] }) });
    }
    if (url.includes('/api/crop-image/history')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 1, imageName: 'siddipet-tomato-early-blight.jpg', disease: 'Tomato___Early_blight', selectedCrop: 'Tomato', confidence: 89.4, createdAt: '2026-12-12T09:30:00' },
            { id: 2, imageName: 'warangal-maize-rust.jpg', disease: 'Corn_(maize)___Common_rust_', selectedCrop: 'Corn (maize)', confidence: 86.2, createdAt: '2026-12-13T11:15:00' },
          ],
          totalElements: 2,
          totalPages: 1,
          page: 0,
          size: 10,
        }),
      });
    }
    if (url.includes('/api/crops')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ content: [{ id: 1 }, { id: 2 }, { id: 3 }], totalElements: 3, totalPages: 1 }) });
    }
    if (url.includes('/api/expert/queries')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ content: [{ id: 1 }], totalElements: 1, totalPages: 1 }) });
    }
    if (url.includes('/api/admin/model-evaluation')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          totalFeedback: 3,
          correctCount: 2,
          incorrectCount: 1,
          agreementRate: 66.7,
          recentFeedback: [
            { id: 1, analysisId: 11, predictedDisease: 'Tomato___Early_blight', selectedCrop: 'Tomato', isCorrect: true, actualDisease: null, updatedAt: '2026-12-13T11:00:00' },
            { id: 2, analysisId: 12, predictedDisease: 'Corn_(maize)___Common_rust_', selectedCrop: 'Corn (maize)', isCorrect: true, actualDisease: null, updatedAt: '2026-12-13T11:30:00' },
            { id: 3, analysisId: 13, predictedDisease: 'Tomato___Target_Spot', selectedCrop: 'Tomato', isCorrect: false, actualDisease: 'Tomato___Late_blight', updatedAt: '2026-12-13T12:00:00' },
          ],
          offlineEvaluationAvailable: false,
          offlineEvaluation: null,
        }),
      });
    }
    return route.fulfill({ status: 200, contentType: 'application/json', body: '{}' });
  });

  await page.addInitScript((u) => {
    localStorage.setItem('agrinexus_token', 'demo-jwt');
    localStorage.setItem('agrinexus_user', JSON.stringify(u));
    localStorage.setItem('agrinexus_lang_prompt_dismissed', '1');
  }, userObj);
}

async function runCapture() {
  const browser = await chromium.launch({ headless: true, args: ['--no-proxy-server'] });
  try {
    // 1. Farmer Dashboards in en, hi, te (desktop)
    for (const lang of ['en', 'hi', 'te']) {
      const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
      const page = await ctx.newPage();
      await page.addInitScript((l) => localStorage.setItem('agrinexus_lang', l), lang);
      await attachDemoRoutes(page, 'FARMER');
      await page.goto(`${baseUrl}/farmer/dashboard`);
      await page.waitForLoadState('networkidle');
      if (!page.url().endsWith('/farmer/dashboard')) {
        throw new Error(`Expected /farmer/dashboard, got ${page.url()}`);
      }
      await page.waitForTimeout(350);
      const outPath = path.join(outDir, `farmer-dashboard-${lang}.png`);
      await page.screenshot({ path: outPath, fullPage: false });
      console.log(`Captured ${path.relative(repoRoot, outPath)}`);
      await ctx.close();
    }

    // 2. Desktop Scanner with crop filter & Grad-CAM (en)
    {
      const ctx = await browser.newContext({ viewport: { width: 1280, height: 900 } });
      const page = await ctx.newPage();
      page.on('console', (m) => { if (m.type() === 'error') console.error('[console.error]', m.text()); });
      page.on('pageerror', (e) => console.error('[pageerror]', e.message));
      await page.addInitScript(() => localStorage.setItem('agrinexus_lang', 'en'));
      await attachDemoRoutes(page, 'FARMER');
      await page.goto(`${baseUrl}/farmer/image-analysis`);
      await page.waitForLoadState('networkidle');
      if (!page.url().endsWith('/farmer/image-analysis')) {
        throw new Error(`Expected /farmer/image-analysis, got ${page.url()}`);
      }
      await page.waitForSelector('#crop-select', { timeout: 10000 });
      await page.waitForFunction(() => document.querySelector('#crop-select option[value="Tomato"]'));
      await page.selectOption('#crop-select', 'Tomato');
      await page.locator('input[type="file"]').setInputFiles(sampleLeafPath);
      await page.getByRole('button', { name: /run neural analysis/i }).click();
      await page.waitForSelector('img[alt="Grad-CAM Attention Heatmap"]');
      await page.waitForTimeout(250);
      const outPath = path.join(outDir, 'scanner-gradcam-en.png');
      await page.screenshot({ path: outPath, fullPage: false });
      console.log(`Captured ${path.relative(repoRoot, outPath)}`);
      await ctx.close();
    }

    // 3. Mobile Scanner (Telugu, 390x844)
    {
      const ctx = await browser.newContext({ viewport: { width: 390, height: 844 } });
      const page = await ctx.newPage();
      await page.addInitScript(() => localStorage.setItem('agrinexus_lang', 'te'));
      await attachDemoRoutes(page, 'FARMER');
      await page.goto(`${baseUrl}/farmer/image-analysis`);
      await page.waitForLoadState('networkidle');
      await page.waitForTimeout(250);
      const outPath = path.join(outDir, 'mobile-scanner-te.png');
      await page.screenshot({ path: outPath, fullPage: false });
      console.log(`Captured ${path.relative(repoRoot, outPath)}`);
      await ctx.close();
    }

    // 4. Admin Model Evaluation (en)
    {
      const ctx = await browser.newContext({ viewport: { width: 1280, height: 860 } });
      const page = await ctx.newPage();
      await page.addInitScript(() => localStorage.setItem('agrinexus_lang', 'en'));
      await attachDemoRoutes(page, 'ADMIN');
      await page.goto(`${baseUrl}/admin/evaluation`);
      await page.waitForLoadState('networkidle');
      if (!page.url().endsWith('/admin/evaluation')) {
        throw new Error(`Expected /admin/evaluation, got ${page.url()}`);
      }
      await page.waitForTimeout(250);
      const outPath = path.join(outDir, 'admin-evaluation-en.png');
      await page.screenshot({ path: outPath, fullPage: false });
      console.log(`Captured ${path.relative(repoRoot, outPath)}`);
      await ctx.close();
    }
  } finally {
    await browser.close();
  }
}

runCapture().catch((err) => {
  console.error('Screenshot capture failed:', err);
  process.exit(1);
});
