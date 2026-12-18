import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, act, waitFor } from '@testing-library/react';
import FarmerImageAnalysis from '../pages/farmer/FarmerImageAnalysis';
import { imageAnalysisService } from '../services/imageAnalysisService';
import i18n from '../i18n';

vi.mock('../services/imageAnalysisService', () => ({
  imageAnalysisService: {
    warmup: vi.fn(),
    getCrops: vi.fn(),
    analyzeImage: vi.fn(),
    submitFeedback: vi.fn(),
    downloadReport: vi.fn(),
  },
}));

describe('FarmerImageAnalysis waking-up & retry handling', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    imageAnalysisService.warmup.mockResolvedValue({ state: 'ready' });
    imageAnalysisService.getCrops.mockResolvedValue({ crops: ['Apple', 'Potato', 'Tomato'], count: 3 });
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

  it('allows selecting a crop and submitting scan feedback with actual disease', async () => {
    imageAnalysisService.analyzeImage.mockResolvedValueOnce({
      id: 42,
      disease: 'Tomato___Early_blight',
      confidence: 87.4,
      lowConfidence: false,
      recommendation: 'Apply copper fungicide.',
      selectedCrop: 'Tomato',
      cropFilterApplied: true,
      topPredictions: [{ disease: 'Tomato___Early_blight', confidence: 87.4 }],
    });
    imageAnalysisService.submitFeedback.mockResolvedValueOnce({
      id: 5,
      isCorrect: false,
      actualDisease: 'Tomato___Late_blight',
      updatedAt: '2026-12-13T18:00:00',
    });

    const { container } = render(<FarmerImageAnalysis />);
    const select = await screen.findByLabelText(/which crop is this\?/i);
    await screen.findByRole('option', { name: 'Tomato' });
    fireEvent.change(select, { target: { value: 'Tomato' } });

    selectLeafAndSubmit(container);

    await waitFor(() =>
      expect(imageAnalysisService.analyzeImage).toHaveBeenCalledWith(expect.any(File), {
        gradcam: true,
        crop: 'Tomato',
      })
    );

    expect(await screen.findByText('Crop filter active')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /no, incorrect/i }));
    const actualInput = screen.getByLabelText(/actual disease or condition/i);
    fireEvent.change(actualInput, { target: { value: 'Tomato___Late_blight' } });
    fireEvent.click(screen.getByRole('button', { name: /save feedback/i }));

    await waitFor(() =>
      expect(imageAnalysisService.submitFeedback).toHaveBeenCalledWith(42, {
        isCorrect: false,
        actualDisease: 'Tomato___Late_blight',
      })
    );
    expect(await screen.findByText(/feedback recorded/i)).toBeInTheDocument();
  });

  it('hides Crop filter active badge, Top-3 panel, and Grad-CAM panel when AI response omits them', async () => {
    imageAnalysisService.analyzeImage.mockResolvedValueOnce({
      id: 77,
      disease: 'Tomato___healthy',
      confidence: 73.36,
      lowConfidence: false,
      recommendation: 'Continue care.',
      selectedCrop: 'Apple',
      cropFilterApplied: null,
      topPredictions: [],
      heatmapBase64: null,
    });

    const { container } = render(<FarmerImageAnalysis />);
    await screen.findByRole('option', { name: 'Apple' });
    selectLeafAndSubmit(container);

    expect(await screen.findByText('Tomato healthy')).toBeInTheDocument();
    expect(screen.getByText(/crop: apple/i)).toBeInTheDocument();
    expect(screen.queryByText('Crop filter active')).not.toBeInTheDocument();
    expect(screen.queryByText(/top-3 differential predictions/i)).not.toBeInTheDocument();
    expect(screen.queryByAltText('Grad-CAM Attention Heatmap')).not.toBeInTheDocument();
  });
});
