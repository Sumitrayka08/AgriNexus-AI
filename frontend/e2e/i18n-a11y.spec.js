import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const screenshotsDir = path.resolve(__dirname, '..', '..', 'screenshots', 'after');

const VIEWPORTS = [
  { name: 'mobile-360', width: 360, height: 780 },
  { name: 'tablet-768', width: 768, height: 1024 },
  { name: 'desktop-1280', width: 1280, height: 800 },
];

const LANGUAGES = ['en', 'hi', 'te'];

const RAW_KEY_PATTERN =
  /\b(?:nav|sidebar|common|auth|dashboard|forms|recommendation|analysis|history|adminUsers|errors|modelEval|admin|expert|farmerPages|dashboardExt|recommendationExt|today|spray|voicePage|alertsPage|accessibility|schemesPage|lossPage|adminSchemesPage|verifyPage|equipmentPage|adminModPage|landing|theme)\.[a-zA-Z0-9_.]+\b/;

async function setupApiMocks(page, lang, role = 'FARMER') {
  const userObj = {
    id: 1,
    name: role === 'ADMIN' ? 'Admin User' : role === 'EXPERT' ? 'Dr. Expert' : 'Farmer Raju',
    email: `${role.toLowerCase()}@agrinexus.com`,
    role,
  };

  await page.route('**/api/**', async (route) => {
    const url = route.request().url();
    const method = route.request().method();

    if (url.endsWith('/api/public/status')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ status: 'UP', aiState: 'ready' }),
      });
    }
    if (url.endsWith('/api/auth/login') && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ message: 'OK', token: 'mock-jwt', user: userObj }),
      });
    }
    if (url.endsWith('/api/auth/me')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(userObj),
      });
    }
    if (url.includes('/api/admin/users')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 1, name: 'Admin User', email: 'admin@agrinexus.com', role: 'ADMIN', createdAt: '2026-12-01T10:00:00' },
            { id: 2, name: 'Farmer Raju', email: 'farmer@agrinexus.com', role: 'FARMER', createdAt: '2026-12-02T10:00:00' },
          ],
          page: 0,
          size: 10,
          totalElements: 2,
          totalPages: 1,
        }),
      });
    }
    if (url.includes('/api/farms')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [{ id: 1, farmName: 'Karimnagar Plot', location: 'Telangana', area: 4.5, soilType: 'Black Cotton', irrigationMethod: 'Drip Irrigation' }],
          page: 0,
          size: 10,
          totalElements: 1,
          totalPages: 1,
          first: true,
          last: true,
        }),
      });
    }
    if (url.includes('/api/weather')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          farmId: 1,
          farmName: 'Karimnagar Plot',
          fallbackUsed: false,
          current: { temperatureC: 29, humidityPercent: 60, precipitationMm: 0, windSpeedKmh: 8, conditionLabel: 'Clear Sky' },
          dailyForecast: [
            { date: '2026-12-14', tempMaxC: 30, tempMinC: 19, precipitationMm: 0, rainProbabilityPercent: 10, conditionLabel: 'Sunny' },
          ],
          advisorySummary: 'Clear spray window.',
        }),
      });
    }
    if (url.includes('/api/crop-image/crops')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ crops: ['Apple', 'Potato', 'Tomato'], count: 3 }),
      });
    }
    if (url.includes('/api/ai/warmup')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ state: 'ready' }),
      });
    }
    if (url.includes('/api/crop-image/history/summary')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          totalAnalyses: 2,
          diseaseFrequency: [{ disease: 'Healthy', count: 2 }],
          confidenceTrend: [{ id: 1, disease: 'Healthy', confidence: 94.2, createdAt: '2026-12-14T08:00:00' }],
        }),
      });
    }
    if (url.includes('/api/brief/today')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          lang,
          dateIst: '2027-02-10',
          spokenText: 'Clear sky 29C. Safe spray window opens this morning.',
          weatherLine: 'Karimnagar Plot: 29C',
          sprayStatus: 'GREEN',
          sprayLine: 'Safe spray window.',
          alertsLine: '0 urgent alerts.',
          schemesLine: 'No deadlines closing.',
          urgentAlertsCount: 0,
          upcomingSchemeCount: 0,
          topAlerts: [],
        }),
      });
    }
    if (url.includes('/api/advice/spray-window')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          farmId: 1,
          farmName: 'Karimnagar Plot',
          currentStatus: 'GREEN',
          currentIcon: 'check-circle',
          currentStatusLabel: 'Safe',
          summary: 'Calm morning conditions.',
          rainTomorrowAnswer: 'Dry conditions expected tomorrow.',
          disclaimer: 'Weather timing guidance only.',
          fallbackUsed: false,
          recommendedWindows: [],
          hourlySlots: [
            {
              timeIso: '2026-12-21T06:00:00+05:30',
              status: 'GREEN',
              statusLabel: 'Safe',
              temperatureC: 24,
              windSpeedKmh: 6,
              rainProbabilityPercent: 5,
              humidityPercent: 55,
              reasons: ['Calm morning breeze'],
            },
            {
              timeIso: '2026-12-21T12:00:00+05:30',
              status: 'YELLOW',
              statusLabel: 'Caution',
              temperatureC: 31,
              windSpeedKmh: 14,
              rainProbabilityPercent: 20,
              humidityPercent: 48,
              reasons: ['Moderate midday wind'],
            },
          ],
        }),
      });
    }
    if (url.includes('/api/alerts')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ alerts: [], urgentCount: 0, cautionCount: 0, activeCount: 0, dismissedCount: 0 }),
      });
    }
    if (url.includes('/api/voice/capabilities')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ provider: 'browser', bhashiniEnabled: false }),
      });
    }
    if (url.includes('/api/farmer/profile')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id: 1, lowLiteracyMode: false }),
      });
    }
    if (url.includes('/api/schemes/matched')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ schemes: [], disclaimer: 'Verify on portal.' }),
      });
    }
    if (url.includes('/api/msp')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: '[]' });
    }
    if (url.includes('/api/loss-reports')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true }),
      });
    }
    if (url.includes('/api/equipment/bookings') || url.endsWith('/api/equipment') || url.includes('/api/equipment?') || url.includes('/api/pools')) {
      return route.fulfill({ status: 200, contentType: 'application/json', body: '[]' });
    }
    if (url.includes('/api/crops') || url.includes('/api/crop-image/history') || url.includes('/api/expert/queries')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true }),
      });
    }
    return route.fulfill({ status: 200, contentType: 'application/json', body: '{}' });
  });

  if (role === 'ANON') {
    await page.addInitScript(({ l }) => {
      localStorage.removeItem('agrinexus_token');
      localStorage.removeItem('agrinexus_user');
      localStorage.setItem('agrinexus_lang', l);
      localStorage.setItem('agrinexus_lang_prompt_dismissed', '1');
    }, { l: lang });
  } else {
    await page.addInitScript(({ u, l }) => {
      localStorage.setItem('agrinexus_token', 'mock-jwt');
      localStorage.setItem('agrinexus_user', JSON.stringify(u));
      localStorage.setItem('agrinexus_lang', l);
      localStorage.setItem('agrinexus_lang_prompt_dismissed', '1');
    }, { u: userObj, l: lang });
  }
}

async function auditCurrentPage(page, label) {
  const consoleErrors = [];
  const pageErrors = [];
  const onConsole = (msg) => {
    if (msg.type() === 'error') consoleErrors.push(msg.text());
  };
  const onPageError = (err) => pageErrors.push(err.message);

  page.on('console', onConsole);
  page.on('pageerror', onPageError);

  try {
    await page.waitForLoadState('networkidle');
    await page.waitForTimeout(100);

    const layoutCheck = await page.evaluate(() => ({
      scrollWidth: document.documentElement.scrollWidth,
      innerWidth: window.innerWidth,
      bodyText: document.body.innerText || '',
    }));

    expect(
      layoutCheck.scrollWidth,
      `[${label}] Horizontal overflow: scrollWidth=${layoutCheck.scrollWidth} > innerWidth=${layoutCheck.innerWidth}`
    ).toBeLessThanOrEqual(layoutCheck.innerWidth + 1);

    expect(
      layoutCheck.bodyText,
      `[${label}] Raw translation key detected in visible text`
    ).not.toMatch(RAW_KEY_PATTERN);

    const axeResults = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa'])
      .analyze();

    const seriousOrCritical = axeResults.violations.filter(
      (v) => v.impact === 'serious' || v.impact === 'critical'
    );
    expect(
      seriousOrCritical,
      `[${label}] Axe serious/critical violations: ${JSON.stringify(
        seriousOrCritical.map((v) => ({ id: v.id, nodes: v.nodes.slice(0, 2).map((n) => n.target) }))
      )}`
    ).toEqual([]);

    expect(consoleErrors, `[${label}] Console errors`).toEqual([]);
    expect(pageErrors, `[${label}] Uncaught page errors`).toEqual([]);
  } finally {
    page.off('console', onConsole);
    page.off('pageerror', onPageError);
  }
}

for (const vp of VIEWPORTS) {
  test(`public landing & auth WCAG AA + overflow audit on ${vp.name} (dark & light)`, async ({ page }) => {
    test.setTimeout(90000);
    fs.mkdirSync(screenshotsDir, { recursive: true });
    await page.setViewportSize({ width: vp.width, height: vp.height });
    await setupApiMocks(page, 'en', 'ANON');

    for (const theme of ['dark', 'light']) {
      await page.addInitScript((th) => {
        localStorage.setItem('agrinexus_theme', th);
      }, theme);
      for (const route of ['/', '/login', '/register']) {
        await page.goto(route);
        await auditCurrentPage(page, `${vp.name}-${theme}-${route.replace(/\//g, '_') || 'landing'}`);
        if (route === '/' && vp.name !== 'tablet-768') {
          await page.screenshot({
            path: path.join(screenshotsDir, `landing-${theme}-${vp.name}.png`),
            fullPage: false,
          });
        }
      }
    }
  });
}

for (const vp of VIEWPORTS) {
  for (const lang of LANGUAGES) {
    test(`layout + i18n + WCAG AA audit on ${vp.name} (${lang})`, async ({ page }) => {
      test.setTimeout(120000);
      fs.mkdirSync(screenshotsDir, { recursive: true });
      await page.setViewportSize({ width: vp.width, height: vp.height });
      await setupApiMocks(page, lang, 'FARMER');

      for (const route of ['/farmer/today', '/farmer/spray-window', '/farmer/voice', '/farmer/alerts', '/farmer/schemes', '/farmer/loss-report', '/farmer/equipment', '/farmer/dashboard', '/farmer/image-analysis', '/farmer/farms']) {
        await page.goto(route);
        await expect(page).toHaveURL(new RegExp(`${route}$`));
        const label = `${vp.name}-${lang}-${route.replace(/\//g, '_')}`;
        await auditCurrentPage(page, label);

        if ((route === '/farmer/dashboard' || route === '/farmer/today' || route === '/farmer/image-analysis') && lang === 'en') {
          await page.screenshot({
            path: path.join(screenshotsDir, `${label}.png`),
            fullPage: false,
          });
        }
      }
    });
  }
}

test('admin users & expert queries WCAG AA + responsive audit', async ({ page }) => {
  test.setTimeout(90000);
  await page.setViewportSize({ width: 360, height: 780 });
  await setupApiMocks(page, 'en', 'ADMIN');
  await page.goto('/admin/users');
  await auditCurrentPage(page, 'mobile-360-admin-users');

  await setupApiMocks(page, 'en', 'EXPERT');
  await page.goto('/expert/queries');
  await auditCurrentPage(page, 'mobile-360-expert-queries');
});
