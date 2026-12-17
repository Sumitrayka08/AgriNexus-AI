import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import Navbar from '../components/Navbar';
import Sidebar from '../components/Sidebar';
import i18n, { LANG_STORAGE_KEY, LANG_SUGGESTION_DISMISSED_KEY } from '../i18n';
import { formatTemperatureC, formatPercent, formatDate } from '../utils/formatters';

const mockUseAuth = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

describe('Phase C: i18n typography, locale suggestion, formatters & responsive nav', () => {
  const originalNavigator = window.navigator;

  beforeEach(async () => {
    localStorage.clear();
    await i18n.changeLanguage('en');
    mockUseAuth.mockReturnValue({
      user: { name: 'Ramesh', email: 'ramesh@agrinexus.com', role: 'FARMER' },
      logout: vi.fn(),
    });
  });

  afterEach(() => {
    Object.defineProperty(window, 'navigator', {
      value: originalNavigator,
      configurable: true,
    });
  });

  it('switches language with native labels, updates <html lang>, and persists to localStorage', async () => {
    render(
      <MemoryRouter>
        <Navbar onToggleSidebar={() => {}} mobileMenuOpen={false} />
      </MemoryRouter>
    );

    const select = screen.getByLabelText(/language/i);
    expect(screen.getByRole('option', { name: 'हिन्दी' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'తెలుగు' })).toBeInTheDocument();

    fireEvent.change(select, { target: { value: 'te' } });
    expect(i18n.language).toBe('te');
    expect(document.documentElement.lang).toBe('te');
    expect(localStorage.getItem(LANG_STORAGE_KEY)).toBe('te');
  });

  it('shows browser-language suggestion pill on first visit and remembers dismissal', () => {
    localStorage.removeItem(LANG_STORAGE_KEY);
    localStorage.removeItem(LANG_SUGGESTION_DISMISSED_KEY);
    Object.defineProperty(window, 'navigator', {
      value: { language: 'hi-IN', languages: ['hi-IN', 'en-IN'] },
      configurable: true,
    });

    render(
      <MemoryRouter>
        <Navbar onToggleSidebar={() => {}} mobileMenuOpen={false} />
      </MemoryRouter>
    );

    expect(screen.getByText(/use agrinexus ai in हिन्दी/i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /dismiss/i }));
    expect(localStorage.getItem(LANG_SUGGESTION_DISMISSED_KEY)).toBe('1');
    expect(screen.queryByText(/use agrinexus ai in हिन्दी/i)).not.toBeInTheDocument();
  });

  it('renders mobile drawer dialog when open and invokes onClose on Escape', () => {
    const onClose = vi.fn();
    render(
      <MemoryRouter>
        <Sidebar mobileOpen={true} onClose={onClose} />
      </MemoryRouter>
    );

    expect(screen.getByRole('dialog')).toBeInTheDocument();
    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('formats temperature, percentages, and dates via Intl', () => {
    expect(formatTemperatureC(28.5, 'en')).toContain('28.5');
    expect(formatTemperatureC(28.5, 'en')).toContain('°C');
    expect(formatPercent(94.7, 'te')).toContain('%');
    expect(formatDate('2026-12-13', 'hi')).not.toBe('—');
  });
});
