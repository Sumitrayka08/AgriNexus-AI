const INTL_LOCALE_BY_LANG = {
  en: 'en-IN',
  hi: 'hi-IN',
  te: 'te-IN',
};

export function resolveIntlLocale(lang) {
  const short = (lang || 'en').slice(0, 2).toLowerCase();
  return INTL_LOCALE_BY_LANG[short] || 'en-IN';
}

export function formatNumber(value, lang = 'en', options = {}) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '—';
  return new Intl.NumberFormat(resolveIntlLocale(lang), options).format(num);
}

export function formatPercent(value, lang = 'en', decimals = 1) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '—';
  return `${formatNumber(num, lang, {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  })}%`;
}

export function formatTemperatureC(value, lang = 'en') {
  const num = Number(value);
  if (!Number.isFinite(num)) return '—';
  return `${formatNumber(num, lang, { maximumFractionDigits: 1 })} °C`;
}

export function formatCurrencyINR(value, lang = 'en') {
  const num = Number(value);
  if (!Number.isFinite(num)) return '—';
  return new Intl.NumberFormat(resolveIntlLocale(lang), {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(num);
}

export function formatDateTime(value, lang = 'en', options = { dateStyle: 'medium', timeStyle: 'short' }) {
  if (!value) return '—';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return String(value);
  return new Intl.DateTimeFormat(resolveIntlLocale(lang), options).format(parsed);
}

export function formatDate(value, lang = 'en', options = { dateStyle: 'medium' }) {
  if (!value) return '—';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return String(value);
  return new Intl.DateTimeFormat(resolveIntlLocale(lang), options).format(parsed);
}
