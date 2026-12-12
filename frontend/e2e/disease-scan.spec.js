import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const sampleLeafPath = path.join(__dirname, 'fixtures', 'sample-leaf.png');

test('farmer logs in, uploads a leaf image, and views diagnosis with top-3 & Grad-CAM', async ({ page }) => {
  await page.route('**/api/**', async (route) => {
    const url = route.request().url();
    const method = route.request().method();

    if (url.endsWith('/api/auth/login') && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          message: 'Login successful',
          token: 'e2e-jwt-token',
          user: { id: 1, name: 'E2E Farmer', email: 'e2e@agrinexus.com', role: 'FARMER' },
        }),
      });
    }

    if (url.endsWith('/api/auth/me')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id: 1, name: 'E2E Farmer', email: 'e2e@agrinexus.com', role: 'FARMER' }),
      });
    }

    if (url.includes('/api/farms')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [{ id: 1, farmName: 'Demo Farm', location: 'Pune', area: 3 }],
          page: 0,
          size: 100,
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
          farmName: 'Demo Farm',
          fallbackUsed: false,
          current: { temperatureC: 27, humidityPercent: 65, precipitationMm: 0, windSpeedKmh: 9, conditionLabel: 'Clear Sky' },
          dailyForecast: [],
          advisorySummary: 'Favorable 7-day field window.',
        }),
      });
    }

    if (url.includes('/api/crops') || url.includes('/api/crop-image/history') || url.includes('/api/expert/queries')) {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ content: [], page: 0, size: 100, totalElements: 0, totalPages: 0, first: true, last: true }),
      });
    }

    if (url.includes('/api/crop-image/analyze') && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 99,
          imageName: 'sample-leaf.png',
          disease: 'Tomato___Early_blight',
          confidence: 88.4,
          lowConfidence: false,
          recommendation: 'Remove infected lower leaves and improve spacing.',
          topPredictions: [
            { disease: 'Tomato___Early_blight', confidence: 88.4 },
            { disease: 'Tomato___Late_blight', confidence: 7.2 },
            { disease: 'Tomato___healthy', confidence: 4.4 },
          ],
          heatmapBase64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=',
          createdAt: '2026-12-12T10:00:00',
        }),
      });
    }

    return route.fulfill({ status: 200, contentType: 'application/json', body: '{}' });
  });

  const e2eFarmerPassword = process.env.E2E_FARMER_PASSWORD;
  if (!e2eFarmerPassword) {
    throw new Error('E2E_FARMER_PASSWORD environment variable is required to run disease-scan.spec.js');
  }

  await page.goto('/login');
  await page.getByLabel(/email address/i).fill('e2e@agrinexus.com');
  await page.getByLabel(/password/i).fill(e2eFarmerPassword);
  await page.getByRole('button', { name: /sign in/i }).click();

  await expect(page).toHaveURL(/\/farmer\/dashboard/);
  await page.getByRole('link', { name: /disease scanner/i }).click();
  await expect(page).toHaveURL(/\/farmer\/image-analysis/);

  await page.locator('input[type="file"]').setInputFiles(sampleLeafPath);
  await page.getByRole('button', { name: /run neural analysis/i }).click();

  await expect(page.getByRole('heading', { name: /Tomato\s+Early blight/i })).toBeVisible();
  await expect(page.getByText('Top-3 Differential Predictions')).toBeVisible();
  await expect(page.getByAltText('Grad-CAM Attention Heatmap')).toBeVisible();
  await expect(page.getByText('Remove infected lower leaves and improve spacing.')).toBeVisible();
});
