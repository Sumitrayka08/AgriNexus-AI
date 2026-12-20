import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import FarmerToday from '../pages/farmer/FarmerToday';
import FarmerSprayWindow from '../pages/farmer/FarmerSprayWindow';
import FarmerVoice from '../pages/farmer/FarmerVoice';
import FarmerAlerts from '../pages/farmer/FarmerAlerts';
import { AccessibilityProvider } from '../context/AccessibilityContext';
import { alertService } from '../services/alertService';
import { adviceService } from '../services/adviceService';
import { farmService } from '../services/farmService';
import { voiceService } from '../services/voiceService';
import i18n from '../i18n';

vi.mock('../services/authService', () => ({
  authService: { getCurrentUser: vi.fn().mockResolvedValue(null) },
}));

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({ user: { id: 1, name: 'Raju', role: 'FARMER' }, isAuthenticated: true }),
}));

vi.mock('../services/farmerService', () => ({
  farmerService: {
    getProfile: vi.fn().mockResolvedValue({ lowLiteracyMode: false }),
    updatePreferences: vi.fn().mockResolvedValue({ lowLiteracyMode: true }),
  },
}));

vi.mock('../services/alertService', () => ({
  alertService: {
    getAlerts: vi.fn(),
    dismissAlert: vi.fn(),
    getDailyBrief: vi.fn(),
  },
}));

vi.mock('../services/adviceService', () => ({
  adviceService: {
    getSprayWindow: vi.fn(),
  },
}));

vi.mock('../services/farmService', () => ({
  farmService: {
    getFarms: vi.fn(),
  },
}));

vi.mock('../services/voiceService', () => ({
  voiceService: {
    getCapabilities: vi.fn(),
    query: vi.fn(),
  },
}));

describe('Phase G: Today Hub, Spray Window, Voice Assistant, and Unified Alerts', () => {
  beforeEach(async () => {
    vi.clearAllMocks();
    localStorage.clear();
    await i18n.changeLanguage('en');

    alertService.getDailyBrief.mockResolvedValue({
      lang: 'en',
      dateIst: '2027-02-10',
      spokenText: "Today's weather is 26°C. Safe window opens tomorrow morning.",
      weatherLine: '26°C clear',
      sprayStatus: 'GREEN',
      sprayLine: 'Safe to spray now.',
      alertsLine: '1 urgent reminder.',
      schemesLine: 'No scheme deadlines closing.',
      urgentAlertsCount: 1,
      topAlerts: [
        {
          alertKey: 'irrigation:due:1',
          severity: 'RED',
          severityLabel: 'Urgent',
          source: 'IRRIGATION',
          title: 'Drip irrigation due',
          message: 'Scheduled irrigation for Green Plot is due today.',
        },
      ],
    });

    farmService.getFarms.mockResolvedValue({
      content: [{ id: 1, farmName: 'Green Plot', location: 'Warangal' }],
    });

    adviceService.getSprayWindow.mockResolvedValue({
      farmId: 1,
      farmName: 'Green Plot',
      currentStatus: 'GREEN',
      currentStatusLabel: 'Safe to spray',
      summary: 'Calm wind and dry foliage.',
      rainTomorrowAnswer: 'Rain is expected tomorrow afternoon; spray safely between 06:00 and 09:00.',
      disclaimer: 'Weather-based timing guidance only. No chemical names or dosages are prescribed.',
      fallbackUsed: false,
      recommendedWindows: [
        { startTimeIso: '2027-02-10T06:00:00', endTimeIso: '2027-02-10T09:00:00', status: 'GREEN', note: '3-hour clear spray window' },
      ],
      hourlySlots: [
        {
          timeIso: '2027-02-10T06:00:00',
          status: 'GREEN',
          statusLabel: 'Safe to spray',
          temperatureC: 24,
          windSpeedKmh: 6,
          rainProbabilityPercent: 10,
          humidityPercent: 62,
          reasons: ['Calm wind, dry foliage, and mild temperature'],
        },
      ],
    });

    voiceService.getCapabilities.mockResolvedValue({
      provider: 'browser',
      bhashiniEnabled: false,
    });
    voiceService.query.mockResolvedValue({
      intent: 'SPRAY_WINDOW',
      route: '/farmer/spray-window',
      routeLabel: 'Open Spray Window',
      spokenReply: 'Rain is expected tomorrow; spray between 06:00 and 09:00.',
    });

    alertService.getAlerts.mockResolvedValue({
      alerts: [
        {
          alertKey: 'spray:2027-02-10:GREEN',
          severity: 'GREEN',
          severityLabel: 'Good',
          source: 'SPRAY',
          title: 'Safe Spray Window',
          message: 'Calm conditions.',
          dueDate: '2027-02-10',
          actionRoute: '/farmer/spray-window',
          dismissed: false,
        },
      ],
      urgentCount: 0,
      activeCount: 1,
      dismissedCount: 0,
    });
    alertService.dismissAlert.mockResolvedValue({ dismissed: true });
  });

  it('renders Today brief and toggles Simple Mode cleanly', async () => {
    render(
      <MemoryRouter>
        <AccessibilityProvider>
          <FarmerToday />
        </AccessibilityProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText(/Safe window opens tomorrow morning/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Play today's brief/i })).toBeInTheDocument();

    const simpleToggle = screen.getByRole('button', { name: /Simple Mode: OFF/i });
    fireEvent.click(simpleToggle);
    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Simple Mode: ON/i })).toBeInTheDocument();
    });
  });

  it('renders Spray Window guidance, crop icon picker, and rain-tomorrow answer', async () => {
    render(
      <MemoryRouter>
        <FarmerSprayWindow />
      </MemoryRouter>
    );

    expect(await screen.findByText(/Rain is expected tomorrow afternoon/i)).toBeInTheDocument();
    expect(screen.getByText(/No chemical names or dosages are prescribed/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Tomato/i }));
    await waitFor(() => {
      expect(adviceService.getSprayWindow).toHaveBeenLastCalledWith(
        expect.objectContaining({ crop: 'Tomato', lang: 'en' })
      );
    });
  });

  it('submits typed voice query cleanly and shows spoken navigation answer', async () => {
    render(
      <MemoryRouter>
        <FarmerVoice />
      </MemoryRouter>
    );

    const input = await screen.findByPlaceholderText(/If it rains tomorrow/i);
    fireEvent.change(input, { target: { value: 'If it rains tomorrow when should I spray?' } });
    fireEvent.click(screen.getByRole('button', { name: /^Ask$/i }));

    expect(await screen.findByText(/spray between 06:00 and 09:00/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Open Spray Window/i })).toBeInTheDocument();
  });

  it('renders unified alerts and persists dismiss click', async () => {
    render(
      <MemoryRouter>
        <FarmerAlerts />
      </MemoryRouter>
    );

    expect(await screen.findByText('Safe Spray Window')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /^Dismiss$/i }));

    await waitFor(() => {
      expect(alertService.dismissAlert).toHaveBeenCalledWith('spray:2027-02-10:GREEN');
    });
  });
});
