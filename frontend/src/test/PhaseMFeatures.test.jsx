import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import FarmerOnboardingWizard from '../components/FarmerOnboardingWizard';
import CropCalendar from '../components/CropCalendar';
import AdminSchemes from '../pages/admin/AdminSchemes';
import { buildPlainScanExplanation } from '../utils/scanExplain';
import { shareOrCopy } from '../utils/share';
import { schemeService } from '../services/schemeService';
import { farmerService } from '../services/farmerService';
import { farmService } from '../services/farmService';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({ user: { id: 9, name: 'Demo Farmer', email: 'm@test.com', role: 'FARMER' } }),
}));

vi.mock('../services/farmerService', () => ({
  farmerService: { updateProfile: vi.fn().mockResolvedValue({}) },
}));

vi.mock('../services/farmService', () => ({
  farmService: { createFarm: vi.fn().mockResolvedValue({ id: 1 }) },
}));

vi.mock('../services/schemeService', () => ({
  schemeService: {
    adminListSchemes: vi.fn(),
    adminListMsp: vi.fn(),
    adminImportDrafts: vi.fn(),
    adminVerifyActivateScheme: vi.fn(),
    adminSaveScheme: vi.fn(),
    adminDeleteScheme: vi.fn(),
    adminAddMsp: vi.fn(),
    adminDeleteMsp: vi.fn(),
    adminImportSchemesCsv: vi.fn(),
  },
}));

describe('Phase M Features', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('builds plain-language scan explanation ending with expert confirmation reminder', () => {
    const mockT = (k, opts) => {
      if (k === 'analysis.explainCropPart') return `for ${opts.crop} `;
      if (k === 'analysis.explainIntro') return `Scan ${opts.cropPart}shows ${opts.disease} (${opts.confidence}).`;
      if (k === 'analysis.explainLowConf') return 'Confidence is low.';
      if (k === 'analysis.explainDisclaimer') return 'Please confirm with a local agriculture expert.';
      return k;
    };
    const text = buildPlainScanExplanation(
      {
        disease: 'Apple___Apple_scab',
        confidence: 62.4,
        lowConfidence: true,
        selectedCrop: 'Apple',
        recommendation: 'Prune infected leaves.',
      },
      mockT,
      'en'
    );
    expect(text).toContain('Apple Apple scab');
    expect(text).toContain('Confidence is low.');
    expect(text.endsWith('Please confirm with a local agriculture expert.')).toBe(true);
  });

  it('renders generic CropCalendar stages and near-harvest pooling link', () => {
    const today = new Date();
    const sow = new Date(today.getTime() - 75 * 86400000).toISOString().split('T')[0];
    const harvest = new Date(today.getTime() + 5 * 86400000).toISOString().split('T')[0];
    render(
      <MemoryRouter>
        <CropCalendar
          crops={[
            {
              id: 11,
              cropName: 'Tomato',
              sowingDate: sow,
              expectedHarvestDate: harvest,
              farm: { farmName: 'North Plot' },
            },
          ]}
        />
      </MemoryRouter>
    );
    expect(screen.getByText(/Tomato · North Plot/i)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /check spray window/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /share harvest transport/i })).toBeInTheDocument();
  });

  it('steps through 4-step FarmerOnboardingWizard and saves profile + plot', async () => {
    const user = userEvent.setup();
    const onCompleted = vi.fn();
    render(
      <FarmerOnboardingWizard open={true} onClose={vi.fn()} onCompleted={onCompleted} />
    );

    await user.click(screen.getByRole('button', { name: /next/i }));
    await user.type(screen.getByLabelText(/district/i), 'Warangal');
    await user.click(screen.getByRole('button', { name: /next/i }));
    await user.click(screen.getByRole('button', { name: /next/i }));
    await user.click(screen.getByRole('button', { name: /save & finish/i }));

    await waitFor(() => expect(farmerService.updateProfile).toHaveBeenCalled());
    await waitFor(() => expect(farmService.createFarm).toHaveBeenCalled());
    expect(onCompleted).toHaveBeenCalled();
  });

  it('enforces confirmation checkbox in AdminSchemes verify-activate modal and imports drafts', async () => {
    const user = userEvent.setup();
    schemeService.adminListSchemes.mockResolvedValue([
      {
        id: 5,
        code: 'CENTRAL-PM-KISAN-DRAFT',
        name: 'PM-KISAN Draft',
        state: 'ALL',
        status: 'DRAFT',
        isSample: false,
        needsReverification: false,
        officialUrl: 'https://pmkisan.gov.in',
        sourceNote: 'Official portal',
      },
    ]);
    schemeService.adminListMsp.mockResolvedValue([]);
    schemeService.adminImportDrafts.mockResolvedValue({ importedCount: 8, skippedExisting: 0 });
    schemeService.adminVerifyActivateScheme.mockResolvedValue({ id: 5, status: 'ACTIVE' });

    render(<AdminSchemes />);
    expect(await screen.findByText('PM-KISAN Draft')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /import official drafts/i }));
    await waitFor(() => expect(schemeService.adminImportDrafts).toHaveBeenCalled());

    await user.click(screen.getByRole('button', { name: /verify & activate/i }));
    const dialog = screen.getByRole('dialog');
    expect(dialog).toBeInTheDocument();

    const submitButtons = screen.getAllByRole('button', { name: /verify & activate/i });
    const confirmBtn = submitButtons[submitButtons.length - 1];
    expect(confirmBtn).toBeDisabled();

    await user.click(screen.getByRole('checkbox'));
    expect(confirmBtn).not.toBeDisabled();

    await user.click(confirmBtn);
    await waitFor(() =>
      expect(schemeService.adminVerifyActivateScheme).toHaveBeenCalledWith(5, expect.objectContaining({ confirmedOfficialSource: true }))
    );
  });

  it('copies URL via clipboard fallback when Web Share is unavailable', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText },
      configurable: true,
    });
    const res = await shareOrCopy({ title: 'Report', url: 'https://example.com/verify/R1' });
    expect(res.status).toBe('copied');
    expect(writeText).toHaveBeenCalledWith('https://example.com/verify/R1');
  });
});
