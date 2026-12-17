import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, act } from '@testing-library/react';
import QrModal from '../components/QrModal';
import OfflineQueueBanner from '../components/OfflineQueueBanner';
import FarmerImageAnalysis from '../pages/farmer/FarmerImageAnalysis';
import { imageAnalysisService } from '../services/imageAnalysisService';
import i18n from '../i18n';
import {
  clearOfflineQueueForTests,
  enqueueOfflineScan,
  listOfflineScans,
  syncOfflineScans,
} from '../utils/offlineQueue';

vi.mock('qrcode', () => ({
  default: {
    toDataURL: vi.fn(async () => 'data:image/png;base64,MOCKQRDATA'),
  },
}));

vi.mock('../services/imageAnalysisService', () => ({
  imageAnalysisService: {
    warmup: vi.fn(),
    getCrops: vi.fn(),
    analyzeImage: vi.fn(),
    submitFeedback: vi.fn(),
    downloadReport: vi.fn(),
  },
}));

describe('Phase E: PWA offline queue, auto-sync banner, and local QR modal', () => {
  const originalOnline = navigator.onLine;

  beforeEach(async () => {
    vi.resetAllMocks();
    localStorage.clear();
    await clearOfflineQueueForTests();
    await i18n.changeLanguage('en');
    imageAnalysisService.warmup.mockResolvedValue({ state: 'ready' });
    imageAnalysisService.getCrops.mockResolvedValue({ crops: ['Tomato'], count: 1 });
    vi.stubGlobal('URL', {
      createObjectURL: vi.fn(() => 'blob:mock-offline-leaf'),
      revokeObjectURL: vi.fn(),
    });
    Object.defineProperty(window.navigator, 'onLine', {
      value: true,
      configurable: true,
    });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    Object.defineProperty(window.navigator, 'onLine', {
      value: originalOnline,
      configurable: true,
    });
  });

  it('stores scans in offline queue and removes only successfully synced items', async () => {
    const file1 = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'leaf1.png', { type: 'image/png' });
    const file2 = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'leaf2.png', { type: 'image/png' });

    await enqueueOfflineScan({ file: file1, crop: 'Tomato', gradcam: true });
    await enqueueOfflineScan({ file: file2, crop: '', gradcam: false });
    expect((await listOfflineScans()).length).toBe(2);

    const mockAnalyze = vi
      .fn()
      .mockResolvedValueOnce({ id: 1, disease: 'Tomato___healthy' })
      .mockRejectedValueOnce(new Error('Still unreachable'));

    const res = await syncOfflineScans(mockAnalyze);
    expect(res.syncedResults).toHaveLength(1);
    expect(res.failedCount).toBe(1);
    expect(res.remainingCount).toBe(1);
    expect((await listOfflineScans())[0].fileName).toBe('leaf2.png');
  });

  it('shows offline banner when disconnected and auto-syncs queued scans on online event', async () => {
    localStorage.setItem('agrinexus_token', 'mock-farmer-jwt');
    Object.defineProperty(window.navigator, 'onLine', { value: false, configurable: true });

    const leaf = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'queued.png', { type: 'image/png' });
    await enqueueOfflineScan({ file: leaf, crop: 'Tomato', gradcam: true });

    imageAnalysisService.analyzeImage.mockResolvedValueOnce({
      id: 77,
      disease: 'Tomato___Early_blight',
      confidence: 91.0,
    });

    render(<OfflineQueueBanner />);
    expect(screen.getByText(/you are offline/i)).toBeInTheDocument();

    Object.defineProperty(window.navigator, 'onLine', { value: true, configurable: true });
    await act(async () => {
      window.dispatchEvent(new Event('online'));
    });

    await waitFor(() => expect(imageAnalysisService.analyzeImage).toHaveBeenCalledTimes(1));
    expect(await screen.findByText(/uploaded 1 queued offline scan/i)).toBeInTheDocument();
  });

  it('renders QR code locally in modal with localhost Wi-Fi note', async () => {
    render(<QrModal open={true} onClose={vi.fn()} />);

    const img = await screen.findByRole('img');
    expect(img).toHaveAttribute('src', 'data:image/png;base64,MOCKQRDATA');
    expect(screen.getByText(/you are viewing localhost/i)).toBeInTheDocument();
  });

  it('queues leaf scan from FarmerImageAnalysis when browser is offline', async () => {
    Object.defineProperty(window.navigator, 'onLine', { value: false, configurable: true });

    const { container } = render(<FarmerImageAnalysis />);
    const fileInput = container.querySelector('input[type="file"]');
    const sampleFile = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'field-leaf.png', {
      type: 'image/png',
    });
    fireEvent.change(fileInput, { target: { files: [sampleFile] } });

    const queueBtn = screen.getByRole('button', { name: /queue scan for upload when back online/i });
    await act(async () => {
      fireEvent.click(queueBtn);
    });

    expect(await screen.findByText(/saved "field-leaf.png" to your offline queue/i)).toBeInTheDocument();
    expect(screen.getByText(/offline scan queue \(1\)/i)).toBeInTheDocument();
  });
});
