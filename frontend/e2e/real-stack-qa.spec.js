import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const sampleLeafPath = path.join(__dirname, 'fixtures', 'sample-leaf.png');
const BACKEND = process.env.E2E_BACKEND_URL || 'http://127.0.0.1:8080/api';

function attachErrorCollector(page, tracker) {
  page.on('console', (msg) => {
    if (msg.type() === 'error') {
      const txt = msg.text();
      if (!tracker.allowNetworkErrors) {
        tracker.consoleErrors.push(txt);
      }
    }
  });
  page.on('pageerror', (err) => {
    tracker.pageErrors.push(String(err));
  });
  page.on('response', (res) => {
    if (res.url().includes('/api/') && res.status() >= 400 && !tracker.allowNetworkErrors) {
      tracker.serverErrors.push(`${res.status()} ${res.url()}`);
    }
  });
  page.on('requestfailed', (req) => {
    const errText = req.failure()?.errorText || 'failed';
    if (!tracker.allowNetworkErrors && errText !== 'net::ERR_ABORTED') {
      tracker.failedRequests.push(`${errText} ${req.url()}`);
    }
  });
}

async function uiLogin(page, email, password) {
  await page.goto('/login', { waitUntil: 'networkidle' });
  await page.locator('input[type="email"]').fill(email);
  await page.locator('input[type="password"]').fill(password);
  await page.locator('button[type="submit"]').click();
  await page.waitForURL((url) => !url.pathname.startsWith('/login'), { timeout: 25000 });
}

test.describe('Phase K4 Real-Stack MySQL End-to-End QA', () => {
  test.skip(process.env.E2E_REAL_STACK !== '1', 'Requires E2E_REAL_STACK=1 against running AI + Backend(MySQL) + Vite');
  test.describe.configure({ timeout: 180000 });

  test('full farmer, expert, admin, 2-farmer equipment/pool, i18n, and offline replay journeys', async ({ browser }) => {
    const expertPass = process.env.E2E_EXPERT_PASSWORD;
    const adminPass = process.env.E2E_ADMIN_PASSWORD;
    if (!expertPass || !adminPass) {
      throw new Error('E2E_EXPERT_PASSWORD and E2E_ADMIN_PASSWORD env vars are required for K4');
    }

    const tracker = { consoleErrors: [], pageErrors: [], serverErrors: [], failedRequests: [], allowNetworkErrors: false };
    const ctx1 = await browser.newContext({ acceptDownloads: true });
    const page = await ctx1.newPage();
    attachErrorCollector(page, tracker);

    const rand = Math.random().toString(36).slice(2, 9);
    const farmerEmail = `k4f1_${rand}@example.com`;
    const farmerPass = `K4Farmer!${rand}`;
    const secondEmail = `k4f2_${rand}@example.com`;
    const secondPass = `K4Renter!${rand}`;

    // 0. Public Landing Page + Theme Toggle + Status
    await page.goto('/', { waitUntil: 'networkidle' });
    await expect(page.getByText(/AgriNexus AI/i).first()).toBeVisible();
    const themeToggle = page.getByRole('button', { name: /Toggle light or dark theme/i });
    await themeToggle.click();
    await themeToggle.click();

    // 1. Register via UI (weak password policy check first, then valid registration)
    await page.goto('/register', { waitUntil: 'networkidle' });
    await page.locator('#register-name').fill('K4 Farmer One');
    await page.locator('input[type="email"]').fill(farmerEmail);
    await page.locator('input[type="password"]').fill('short');
    await page.locator('button[type="submit"]').click();
    await expect(page).toHaveURL(/\/register/);

    await page.locator('input[type="password"]').fill(farmerPass);
    await page.locator('button[type="submit"]').click();
    await page.waitForURL((u) => u.pathname.startsWith('/farmer/'), { timeout: 25000 });

    // M1 Onboarding Wizard auto-opens when a new farmer has 0 farms
    const wizardTitle = page.getByText(/Quick Farm Setup Wizard/i);
    if (await wizardTitle.isVisible().catch(() => false)) {
      await page.getByRole('button', { name: /Skip for now/i }).first().click();
    }

    const auth1 = await page.evaluate(() => ({
      token: localStorage.getItem('agrinexus_token') || localStorage.getItem('token'),
    }));
    const token1 = auth1.token;
    expect(token1).toBeTruthy();

    // 2. Farmer profile & Farm with XSS check rendered as text
    await page.goto('/farmer/profile', { waitUntil: 'networkidle' });
    const resProf = await page.request.put(`${BACKEND}/farmer/profile`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: {
        state: 'Telangana',
        district: 'Karimnagar',
        village: 'Manair',
        phone: '9988001122',
        landArea: 3.5,
        preferredLanguage: 'en',
        soilType: 'Loamy',
      },
    });
    expect(resProf.ok()).toBeTruthy();

    await page.goto('/farmer/farms', { waitUntil: 'networkidle' });
    await page.getByRole('button', { name: /Register Farm|Add Farm/i }).first().click();
    const xssFarmName = `Karimnagar <img src=x onerror=window.__xss=1> Plot`;
    const modal = page.locator('form').last();
    await modal.locator('input').nth(0).fill(xssFarmName);
    await modal.locator('input').nth(1).fill('Karimnagar, Telangana');
    await modal.locator('input[type="number"]').first().fill('3.5');
    await modal.locator('button[type="submit"]').click();
    await expect(page.getByText(xssFarmName)).toBeVisible({ timeout: 10000 });
    const xssTriggered = await page.evaluate(() => Boolean(window.__xss));
    expect(xssTriggered).toBe(false);

    // Ensure farm has coordinates + crop + soil + irrigation + recommendation + query via API + UI route visits
    const farmsJson = await (await page.request.get(`${BACKEND}/farms?page=0&size=20`, { headers: { Authorization: `Bearer ${token1}` } })).json();
    const farmId = farmsJson.content[0].id;
    await page.request.put(`${BACKEND}/farms/${farmId}`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { farmName: xssFarmName, location: 'Karimnagar', area: 3.5, latitude: 18.4386, longitude: 79.1288 },
    });

    await page.goto('/farmer/crops', { waitUntil: 'networkidle' });
    await page.request.post(`${BACKEND}/crops`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { farmId, cropName: 'Paddy', variety: 'RNR-15048', season: 'Kharif', sowingDate: '2026-11-01', expectedHarvestDate: '2027-02-20', status: 'GROWING' },
    });
    await page.reload({ waitUntil: 'networkidle' });
    await expect(page.getByText(/Crop Growth Calendar/i)).toBeVisible({ timeout: 10000 });

    await page.goto('/farmer/soil', { waitUntil: 'networkidle' });
    await page.request.post(`${BACKEND}/soil`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { farmId, soilType: 'Loamy', ph: 6.7, nitrogen: 85, phosphorus: 45, potassium: 55, moisture: 42 },
    });

    await page.goto('/farmer/irrigation', { waitUntil: 'networkidle' });
    await page.request.post(`${BACKEND}/irrigation`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { farmId, irrigationType: 'Drip', frequency: 'Every 3 days', waterSource: 'Borewell' },
    });

    await page.goto('/farmer/recommendation', { waitUntil: 'networkidle' });
    await page.request.post(`${BACKEND}/recommendations`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { nitrogen: 90, phosphorus: 42, potassium: 43, ph: 6.5, temperature: 27, humidity: 65, rainfall: 120 },
    });

    // 3. Leaf disease scan (crop=Apple + Grad-CAM + feedback + PDF in history)
    await page.goto('/farmer/image-analysis', { waitUntil: 'networkidle' });
    await page.locator('input[type="file"]').setInputFiles(sampleLeafPath);
    const cropSelect = page.locator('select#crop-select, select[name="crop"]');
    if (await cropSelect.count()) {
      await cropSelect.first().selectOption('Apple');
    }
    const analyzePromise = page.waitForResponse((r) => r.url().includes('/api/crop-image/analyze') && r.status() === 200, { timeout: 30000 });
    const runBtn = page.getByRole('button', { name: /Run Neural Analysis|Analyze|Scan/i }).first();
    await runBtn.click();
    await analyzePromise;
    await expect(page.locator('h2, h3, h4, p, div').filter({ hasText: /scab|black rot|cedar apple|healthy|Grad-CAM/i }).first()).toBeVisible({ timeout: 15000 });

    const yesBtn = page.getByRole('button', { name: /^Yes/i }).first();
    if (await yesBtn.isVisible().catch(() => false)) {
      await yesBtn.click();
    }

    const explainBtn = page.getByRole('button', { name: /Explain this scan/i }).first();
    await explainBtn.click();
    await expect(page.getByText(/confirm with a local agriculture expert/i)).toBeVisible({ timeout: 5000 });

    // Offline Scan Queue test (setOffline) + replay on reconnect
    tracker.allowNetworkErrors = true;
    await ctx1.setOffline(true);
    await runBtn.click();
    await page.waitForTimeout(800);
    await ctx1.setOffline(false);
    tracker.allowNetworkErrors = false;
    const syncScanBtn = page.getByRole('button', { name: /Sync Now/i });
    if (await syncScanBtn.count()) {
      await syncScanBtn.first().click();
      await page.waitForTimeout(1500);
    }

    await page.goto('/farmer/history', { waitUntil: 'networkidle' });
    const histRes = await (await page.request.get(`${BACKEND}/crop-image/history?page=0&size=5`, { headers: { Authorization: `Bearer ${token1}` } })).json();
    expect(histRes.content.length).toBeGreaterThanOrEqual(1);
    const pdfRes = await page.request.get(`${BACKEND}/crop-image/${histRes.content[0].id}/report`, { headers: { Authorization: `Bearer ${token1}` } });
    expect(pdfRes.ok()).toBeTruthy();

    // 4. Today Hub, Spray Window, Voice fallback, Alerts, Schemes + Language switch (en -> hi -> te -> en)
    await page.goto('/farmer/today', { waitUntil: 'networkidle' });
    await page.goto('/farmer/spray-window', { waitUntil: 'networkidle' });
    await page.goto('/farmer/voice', { waitUntil: 'networkidle' });
    await page.locator('input[type="text"]').first().fill('today spray window');
    const voicePromise = page.waitForResponse((r) => r.url().includes('/api/voice/query') && r.status() === 200, { timeout: 15000 });
    await page.locator('form button[type="submit"]').first().click();
    await voicePromise;
    await expect(page.getByText(/spray|window|Green|Yellow|Red/i).first()).toBeVisible({ timeout: 15000 });

    await page.goto('/farmer/alerts', { waitUntil: 'networkidle' });
    await page.goto('/farmer/schemes', { waitUntil: 'networkidle' });

    const langSelect = page.locator('select').first();
    for (const lng of ['hi', 'te', 'en']) {
      await langSelect.selectOption(lng);
      await page.waitForLoadState('networkidle');
    }

    // 5. Loss Report create + upload PNG + finalize + verify public page
    await page.goto('/farmer/loss-report', { waitUntil: 'networkidle' });
    await page.locator('textarea').first().fill('K4 Playwright MySQL hailstorm verification');
    await page.locator('input[type="file"]').setInputFiles(sampleLeafPath);
    await page.locator('form button[type="submit"]').first().click();
    await expect(page.getByText(/LOSS-[A-Z0-9-]+/).first()).toBeVisible({ timeout: 20000 });

    const lrJson = await (await page.request.get(`${BACKEND}/loss-reports?page=0&size=5`, { headers: { Authorization: `Bearer ${token1}` } })).json();
    const pubId = lrJson.content[0].publicReportId;
    await page.goto(`/verify/${pubId}`, { waitUntil: 'networkidle' });
    await expect(page.getByText(pubId)).toBeVisible({ timeout: 10000 });

    // 6. Equipment + Harvest Pool (2 browser contexts: Owner + Renter)
    const eqRes = await (await page.request.post(`${BACKEND}/equipment`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { title: `K4 Tractor ${rand}`, equipmentType: 'TRACTOR', hourlyRateInr: 600, operatorIncluded: true, district: 'Karimnagar', village: 'Manair' },
    })).json();
    const poolRes = await (await page.request.post(`${BACKEND}/pools`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { crop: 'Paddy', marketName: 'Karimnagar Mandi', district: 'Karimnagar', village: 'Manair', dispatchDate: '2027-02-25', vehicleType: 'Mini Truck', truckCapacityKg: 2000, totalTransportCostInr: 4000, initialWeightKg: 500 },
    })).json();

    const ctx2 = await browser.newContext();
    const page2 = await ctx2.newPage();
    attachErrorCollector(page2, tracker);
    await page2.request.post(`${BACKEND}/auth/register`, {
      data: { name: 'K4 Renter', email: secondEmail, password: secondPass, role: 'FARMER' },
    });
    await uiLogin(page2, secondEmail, secondPass);
    const token2 = await page2.evaluate(() => localStorage.getItem('agrinexus_token') || localStorage.getItem('token'));

    await page2.goto('/farmer/equipment', { waitUntil: 'networkidle' });
    await expect(page2.getByText(`K4 Tractor ${rand}`)).toBeVisible({ timeout: 10000 });

    const bk = await (await page2.request.post(`${BACKEND}/equipment/${eqRes.id}/book`, {
      headers: { Authorization: `Bearer ${token2}` },
      data: { startTime: '2027-02-28T08:00:00', endTime: '2027-02-28T11:00:00', pricingMode: 'HOURLY' },
    })).json();
    expect(bk.ownerPhone).toBeFalsy();

    await page.request.post(`${BACKEND}/equipment/bookings/${bk.id}/respond`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { action: 'ACCEPT' },
    });
    await page.request.post(`${BACKEND}/equipment/bookings/${bk.id}/respond`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { action: 'COMPLETE' },
    });
    const rated = await (await page2.request.post(`${BACKEND}/equipment/bookings/${bk.id}/rate`, {
      headers: { Authorization: `Bearer ${token2}` },
      data: { rating: 5, note: 'On time' },
    })).json();
    expect(rated.rating).toBe(5);
    expect(rated.ownerPhone).toBe('9988001122');

    const joinedPool = await (await page2.request.post(`${BACKEND}/pools/${poolRes.id}/join`, {
      headers: { Authorization: `Bearer ${token2}` },
      data: { weightKg: 500 },
    })).json();
    expect(joinedPool.members.length).toBe(2);
    await ctx2.close();

    // 7. Offline scan & loss queue test (context.setOffline)
    await page.goto('/farmer/loss-report', { waitUntil: 'networkidle' });
    tracker.allowNetworkErrors = true;
    await ctx1.setOffline(true);
    await page.locator('textarea').first().fill(`Offline queued loss report ${rand}`);
    await page.locator('form button[type="submit"]').first().click();
    await page.waitForTimeout(800);
    await ctx1.setOffline(false);
    tracker.allowNetworkErrors = false;
    await page.reload({ waitUntil: 'networkidle' });
    const syncBtn = page.getByRole('button', { name: /Sync|Upload/i });
    if (await syncBtn.count()) {
      await syncBtn.first().click();
      await page.waitForTimeout(1200);
    }

    // 8. Farmer asks Expert -> Expert responds -> Admin promotes/moderates/checks evaluation & analytics
    const qCreated = await (await page.request.post(`${BACKEND}/expert/queries`, {
      headers: { Authorization: `Bearer ${token1}` },
      data: { question: `K4 query check ${rand}: brown leaf spots` },
    })).json();
    await page.goto('/farmer/queries', { waitUntil: 'networkidle' });

    await ctx1.close();

    // Expert context
    const expCtx = await browser.newContext();
    const expPage = await expCtx.newPage();
    attachErrorCollector(expPage, tracker);
    await uiLogin(expPage, 'expert@agrinexus.com', expertPass);
    await expPage.goto('/expert/queries', { waitUntil: 'networkidle' });
    const expToken = await expPage.evaluate(() => localStorage.getItem('agrinexus_token') || localStorage.getItem('token'));
    await expPage.request.put(`${BACKEND}/expert/queries/${qCreated.id}/respond`, {
      headers: { Authorization: `Bearer ${expToken}` },
      data: { response: 'Apply copper oxychloride spray during a GREEN window.' },
    });
    await expCtx.close();

    // Admin context
    const admCtx = await browser.newContext();
    const admPage = await admCtx.newPage();
    attachErrorCollector(admPage, tracker);
    await uiLogin(admPage, 'admin@agrinexus.com', adminPass);
    await admPage.goto('/admin/users', { waitUntil: 'networkidle' });
    await admPage.goto('/admin/schemes', { waitUntil: 'networkidle' });
    await admPage.goto('/admin/moderation', { waitUntil: 'networkidle' });
    await admPage.goto('/admin/evaluation', { waitUntil: 'networkidle' });
    await admPage.goto('/admin/analytics', { waitUntil: 'networkidle' });
    await admCtx.close();

    expect(tracker.consoleErrors, `Console errors: ${tracker.consoleErrors.join(' | ')}`).toEqual([]);
    expect(tracker.pageErrors, `Page errors: ${tracker.pageErrors.join(' | ')}`).toEqual([]);
    expect(tracker.serverErrors, `Server 5xx errors: ${tracker.serverErrors.join(' | ')}`).toEqual([]);
    expect(tracker.failedRequests, `Failed requests: ${tracker.failedRequests.join(' | ')}`).toEqual([]);
  });
});
