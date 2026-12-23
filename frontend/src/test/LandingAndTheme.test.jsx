import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { ThemeProvider } from '../context/ThemeContext';
import LandingPage from '../pages/LandingPage';
import api from '../services/api';

vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
  },
}));

describe('LandingPage and ThemeProvider', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
    localStorage.setItem('agrinexus_theme', 'dark');
    document.documentElement.removeAttribute('data-theme');
    api.get.mockResolvedValue({ data: { status: 'UP', aiState: 'ready' } });
  });

  it('renders farmer-first hero, service status pill, and toggles light/dark theme', async () => {
    const user = userEvent.setup();

    render(
      <ThemeProvider>
        <MemoryRouter>
          <LandingPage />
        </MemoryRouter>
      </ThemeProvider>
    );

    expect(
      await screen.findByText(/smart leaf diagnostics, spray timing/i)
    ).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText(/ai & api ready/i)).toBeInTheDocument());

    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');

    const toggleBtn = screen.getByRole('button', { name: /toggle light or dark theme/i });
    await user.click(toggleBtn);
    expect(document.documentElement.getAttribute('data-theme')).toBe('light');
    expect(localStorage.getItem('agrinexus_theme')).toBe('light');

    await user.click(toggleBtn);
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
  });
});
