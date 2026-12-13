import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import AdminModelEvaluation from '../pages/admin/AdminModelEvaluation';
import { adminService } from '../services/adminService';
import i18n from '../i18n';

vi.mock('../services/adminService', () => ({
  adminService: {
    getModelEvaluation: vi.fn(),
  },
}));

describe('AdminModelEvaluation page', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    i18n.changeLanguage('en');
  });

  it('shows honest empty states when no feedback or offline report exists', async () => {
    adminService.getModelEvaluation.mockResolvedValueOnce({
      totalFeedback: 0,
      correctCount: 0,
      incorrectCount: 0,
      agreementRate: null,
      recentFeedback: [],
      offlineEvaluationAvailable: false,
      offlineEvaluation: null,
    });

    render(<AdminModelEvaluation />);

    expect(await screen.findByText(/no offline evaluation report found yet/i)).toBeInTheDocument();
    expect(screen.getByText(/no farmer feedback has been submitted yet/i)).toBeInTheDocument();
    expect(screen.getByText(/no data/i)).toBeInTheDocument();
  });

  it('renders measured farmer feedback agreement and offline metrics when present', async () => {
    adminService.getModelEvaluation.mockResolvedValueOnce({
      totalFeedback: 4,
      correctCount: 3,
      incorrectCount: 1,
      agreementRate: 75.0,
      recentFeedback: [
        {
          id: 9,
          analysisId: 21,
          predictedDisease: 'Tomato___Early_blight',
          selectedCrop: 'Tomato',
          isCorrect: false,
          actualDisease: 'Tomato___Late_blight',
          updatedAt: '2026-12-13T18:00:00',
        },
      ],
      offlineEvaluationAvailable: true,
      offlineEvaluation: {
        generated_at: '2026-12-13T17:30:00Z',
        image_count: 120,
        without_crop_filter: { overall_accuracy: 78.5, per_class: {} },
        with_crop_filter: {
          overall_accuracy: 91.2,
          per_class: {
            Tomato___Early_blight: { support: 40, precision: 90.0, recall: 92.5 },
          },
        },
      },
    });

    render(<AdminModelEvaluation />);

    expect(await screen.findByText('75.0%')).toBeInTheDocument();
    expect(screen.getByText('78.50%')).toBeInTheDocument();
    expect(screen.getByText('91.20%')).toBeInTheDocument();
    expect(screen.getAllByText('Tomato Early blight').length).toBeGreaterThan(0);
    expect(screen.getByText('Tomato Late blight')).toBeInTheDocument();
  });
});
