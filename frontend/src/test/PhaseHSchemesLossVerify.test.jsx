import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import FarmerSchemes from '../pages/farmer/FarmerSchemes';
import FarmerLossReport from '../pages/farmer/FarmerLossReport';
import PublicVerifyReport from '../pages/public/PublicVerifyReport';
import { schemeService } from '../services/schemeService';
import { lossReportService } from '../services/lossReportService';
import { farmService } from '../services/farmService';
import i18n from '../i18n';

vi.mock('../services/schemeService', () => ({
  schemeService: {
    getMatchedSchemes: vi.fn(),
    getMspPrices: vi.fn(),
  },
}));

vi.mock('../services/lossReportService', async (importOriginal) => {
  const mod = await importOriginal();
  return {
    ...mod,
    computeFileSha256: vi.fn().mockResolvedValue('abc123def456'),
    lossReportService: {
      createDraft: vi.fn(),
      uploadPhoto: vi.fn(),
      finalizeReport: vi.fn(),
      listReports: vi.fn(),
      downloadPdf: vi.fn(),
      verifyPublicReport: vi.fn(),
    },
  };
});

vi.mock('../services/farmService', () => ({
  farmService: {
    getFarms: vi.fn(),
  },
}));

describe('Phase H: Schemes, MSP, Loss Evidence & Public Verification', () => {
  beforeEach(async () => {
    vi.clearAllMocks();
    await i18n.changeLanguage('en');

    schemeService.getMatchedSchemes.mockResolvedValue({
      schemes: [
        {
          id: 1,
          code: 'SAMPLE-PMFBY',
          name: 'SAMPLE - PMFBY Crop Insurance',
          state: 'ALL',
          matchState: 'ELIGIBLE',
          eligible: true,
          urgency: 'YELLOW',
          urgencyLabel: '10d left',
          isSample: true,
          benefitSummary: 'Crop insurance intimation record.',
          reasons: ['Meets criteria.'],
          sourceNote: 'SAMPLE - verify at portal',
          officialUrl: 'https://pmfby.gov.in/',
        },
      ],
    });
    schemeService.getMspPrices.mockResolvedValue([]);

    farmService.getFarms.mockResolvedValue({
      content: [{ id: 1, farmName: 'Green Plot', location: 'Warangal' }],
    });
    lossReportService.listReports.mockResolvedValue({ content: [] });
    lossReportService.createDraft.mockResolvedValue({ id: 7, publicReportId: 'LOSS-TEST123456', status: 'DRAFT' });
    lossReportService.uploadPhoto.mockResolvedValue({ id: 7, photoCount: 1 });
    lossReportService.finalizeReport.mockResolvedValue({
      id: 7,
      publicReportId: 'LOSS-TEST123456',
      status: 'FINAL',
      reportSha256: 'deadbeef1234567890',
    });
    lossReportService.verifyPublicReport.mockResolvedValue({
      verified: true,
      status: 'VERIFIED',
      reportId: 'LOSS-TEST123456',
      finalizedAtIst: '2027-02-10 10:15:00 IST (Asia/Kolkata)',
      reportSha256: 'deadbeef1234567890',
      photoCount: 1,
      notice: 'Tamper-evident, not tamper-proof.',
    });
  });

  it('shows clearly marked SAMPLE schemes and honest empty MSP state', async () => {
    render(
      <MemoryRouter>
        <FarmerSchemes />
      </MemoryRouter>
    );

    expect(await screen.findByText('SAMPLE - PMFBY Crop Insurance')).toBeInTheDocument();
    expect(screen.getAllByText(/SAMPLE - verify at portal/i).length).toBeGreaterThan(0);
    expect(screen.getByText(/No verified MSP records entered yet/i)).toBeInTheDocument();
  });

  it('submits loss draft, uploads photo with hash, and finalizes report', async () => {
    render(
      <MemoryRouter>
        <FarmerLossReport />
      </MemoryRouter>
    );

    const descInput = await screen.findByLabelText(/Damage Description/i);
    fireEvent.change(descInput, { target: { value: 'Heavy hailstorm damaged cotton bolls.' } });

    const fileInput = document.querySelector('#loss-photos-input');
    const file = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'hail.png', { type: 'image/png' });
    fireEvent.change(fileInput, { target: { files: [file] } });

    expect(await screen.findByText(/SHA-256: abc123def456/i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Upload, Verify SHA-256 & Finalize/i }));

    await waitFor(() => {
      expect(lossReportService.finalizeReport).toHaveBeenCalledWith(7);
    });
    expect(await screen.findByText(/LOSS-TEST123456/i)).toBeInTheDocument();
  });

  it('renders public verification page cleanly without requiring login', async () => {
    render(
      <MemoryRouter initialEntries={['/verify/LOSS-TEST123456']}>
        <Routes>
          <Route path="/verify/:reportId" element={<PublicVerifyReport />} />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByText(/Verified Integrity Record: LOSS-TEST123456/i)).toBeInTheDocument();
    expect(screen.getByText(/deadbeef1234567890/)).toBeInTheDocument();
    expect(screen.getByText(/Tamper-evident, not tamper-proof/i)).toBeInTheDocument();
  });
});
