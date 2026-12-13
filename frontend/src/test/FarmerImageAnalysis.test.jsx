import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, act, waitFor } from '@testing-library/react';
import FarmerImageAnalysis from '../pages/farmer/FarmerImageAnalysis';
import { imageAnalysisService } from '../services/imageAnalysisService';
import i18n from '../i18n';

vi.mock('../services/imageAnalysisService', () => ({
  imageAnalysisService: {
    warmup: vi.fn(),
    analyzeImage: vi.fn(),
    downloadReport: vi.fn(),
  },
}));

describe('FarmerImageAnalysis waking-up & retry handling', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    imageAnalysisService.warmup.mockResolvedValue({ state: 'ready' });
    vi.stubGlobal('URL', {
      createObjectURL: vi.fn(() => 'blob:mock-leaf-preview'),
      revokeObjectURL: vi.fn(),
    });
    i18n.changeLanguage('en');
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  const selectLeafAndSubmit = (container) => {
    const fileInput = container.querySelector('input[type="file"]');
    const sampleFile = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'leaf.png', {
      type: 'image/png',
    });
    fireEvent.change(fileInput, { target: { files: [sampleFile] } });
    fireEvent.click(screen.getByRole('button', { name: /run neural analysis/i }));
  };

  it('shows waking-up state on 503 and recovers when clicking Try again', async () => {
    imageAnalysisService.analyzeImage
      .mockRejectedValueOnce({
        response: {
          status: 503,
          data: { message: 'The AI service is waking up, please try again in about a minute' },
        },
      })
      .mockResolvedValueOnce({
        id: 11,
        disease: 'Tomato___healthy',
        confidence: 91.5,
        lowConfidence: false,
        recommendation: 'Continue normal care.',
        topPredictions: [{ disease: 'Tomato___healthy', confidence: 91.5 }],
      });

    const { container } = render(<FarmerImageAnalysis />);
    selectLeafAndSubmit(container);

    expect(await screen.findByRole('heading', { name: /ai service is waking up/i })).toBeInTheDocument();
    expect(screen.getByText(/retrying automatically in 20s \(attempt 1 of 3\)/i)).toBeInTheDocument();

    const tryAgainBtn = screen.getByRole('button', { name: /try again/i });
    await act(async () => {
      fireEvent.click(tryAgainBtn);
    });

    expect(await screen.findByText('Tomato healthy')).toBeInTheDocument();
    expect(imageAnalysisService.analyzeImage).toHaveBeenCalledTimes(2);
  });

  it('automatically retries up to 3 times every 20 seconds and localizes into Hindi and Telugu', async () => {
    vi.useFakeTimers();
    const err503 = {
      response: {
        status: 503,
        data: { message: 'The AI service is waking up, please try again in about a minute' },
      },
    };
    imageAnalysisService.analyzeImage.mockRejectedValue(err503);

    const { container } = render(<FarmerImageAnalysis />);
    await act(async () => {
      selectLeafAndSubmit(container);
      await Promise.resolve();
    });

    expect(imageAnalysisService.analyzeImage).toHaveBeenCalledTimes(1);
    expect(screen.getByText(/attempt 1 of 3/i)).toBeInTheDocument();

    for (let attempt = 2; attempt <= 4; attempt++) {
      await act(async () => {
        await vi.advanceTimersByTimeAsync(20000);
      });
      expect(imageAnalysisService.analyzeImage).toHaveBeenCalledTimes(attempt);
    }

    expect(screen.getByText(/automatic retries finished/i)).toBeInTheDocument();

    await act(async () => {
      await vi.advanceTimersByTimeAsync(25000);
    });
    expect(imageAnalysisService.analyzeImage).toHaveBeenCalledTimes(4);

    await act(async () => {
      await i18n.changeLanguage('hi');
    });
    expect(screen.getByText('AI सेवा सक्रिय हो रही है')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'पुनः प्रयास करें' })).toBeInTheDocument();

    await act(async () => {
      await i18n.changeLanguage('te');
    });
    expect(screen.getByText('AI సేవ ప్రారంభమవుతోంది')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'మళ్లీ ప్రయత్నించండి' })).toBeInTheDocument();
  });

  it('calls warmup on mount and shows AI ready / waking status chip', async () => {
    imageAnalysisService.warmup.mockResolvedValueOnce({ state: 'warming' });
    render(<FarmerImageAnalysis />);

    await waitFor(() =>
      expect(screen.getByTestId('ai-warmup-chip')).toHaveTextContent(
        /waking up the ai, about a minute/i
      )
    );
    expect(imageAnalysisService.warmup).toHaveBeenCalledTimes(1);
  });
});
