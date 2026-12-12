import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import FarmerHistory from '../pages/farmer/FarmerHistory';
import { imageAnalysisService } from '../services/imageAnalysisService';

vi.mock('../services/imageAnalysisService', () => ({
  imageAnalysisService: {
    getHistory: vi.fn(),
    getHistorySummary: vi.fn(),
    downloadReport: vi.fn(),
  },
}));

describe('FarmerHistory page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    imageAnalysisService.getHistory.mockResolvedValue({
      content: [
        {
          id: 7,
          imageName: 'leaf-1.png',
          disease: 'Tomato___Early_blight',
          confidence: 88.5,
          lowConfidence: false,
          recommendation: 'Remove affected lower leaves.',
          topPredictions: [{ disease: 'Tomato___Early_blight', confidence: 88.5 }],
          createdAt: '2026-12-10T10:00:00',
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    imageAnalysisService.getHistorySummary.mockResolvedValue({
      totalAnalyses: 1,
      diseaseFrequency: [{ disease: 'Tomato Early blight', count: 1 }],
      confidenceTrend: [{ id: 7, date: '2026-12-10', confidence: 88.5, disease: 'Tomato Early blight' }],
    });
    imageAnalysisService.downloadReport.mockResolvedValue();
  });

  it('renders scan history items and exports PDF report on button click', async () => {
    const user = userEvent.setup();
    render(<FarmerHistory />);

    expect(await screen.findByRole('heading', { name: /Tomato\s+Early blight/i })).toBeInTheDocument();
    expect(screen.getByText('Remove affected lower leaves.')).toBeInTheDocument();

    const pdfBtn = screen.getByRole('button', { name: /pdf report/i });
    await user.click(pdfBtn);

    await waitFor(() => expect(imageAnalysisService.downloadReport).toHaveBeenCalledWith(7));
  });

  it('applies disease filter and refreshes history query', async () => {
    const user = userEvent.setup();
    render(<FarmerHistory />);

    await screen.findByRole('heading', { name: /Tomato\s+Early blight/i });
    await user.type(screen.getByPlaceholderText(/disease/i), 'Early');
    await user.click(screen.getByRole('button', { name: /^filter$/i }));

    await waitFor(() =>
      expect(imageAnalysisService.getHistory).toHaveBeenCalledWith(
        expect.objectContaining({ disease: 'Early', page: 0 })
      )
    );
  });
});
