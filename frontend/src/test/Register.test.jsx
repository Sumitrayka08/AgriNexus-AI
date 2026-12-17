import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import Register from '../pages/auth/Register';
import { authService } from '../services/authService';

const mockLoginFn = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({ login: mockLoginFn }),
}));

vi.mock('../services/authService', () => ({
  authService: {
    register: vi.fn(),
  },
}));

describe('Register page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders farmer-only sign-up with no role selection control', () => {
    render(
      <MemoryRouter initialEntries={['/register']}>
        <Register />
      </MemoryRouter>
    );

    expect(screen.getByLabelText(/full name/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/email address/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/password/i)).toBeInTheDocument();
    expect(screen.queryByLabelText(/account role/i)).not.toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /expert/i })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /register farmer account/i })).toBeInTheDocument();
  });

  it('registers farmer without sending a role field and redirects to farmer dashboard', async () => {
    const user = userEvent.setup();
    authService.register.mockResolvedValue({
      token: 'jwt-farmer-token',
      user: { id: 10, name: 'Suresh', email: 'suresh@farm.com', role: 'FARMER' },
    });

    render(
      <MemoryRouter initialEntries={['/register']}>
        <Routes>
          <Route path="/register" element={<Register />} />
          <Route path="/farmer/dashboard" element={<div>Farmer Dashboard</div>} />
        </Routes>
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/full name/i), 'Suresh');
    await user.type(screen.getByLabelText(/email address/i), 'suresh@farm.com');
    await user.type(screen.getByLabelText(/password/i), 'FarmerPass1');
    await user.click(screen.getByRole('button', { name: /register farmer account/i }));

    await waitFor(() =>
      expect(authService.register).toHaveBeenCalledWith({
        name: 'Suresh',
        email: 'suresh@farm.com',
        password: 'FarmerPass1',
      })
    );
    expect(mockLoginFn).toHaveBeenCalledWith(
      'jwt-farmer-token',
      expect.objectContaining({ role: 'FARMER' })
    );
    expect(screen.getByText('Farmer Dashboard')).toBeInTheDocument();
  });

  it('shows localized password policy hint and blocks weak passwords', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/register']}>
        <Register />
      </MemoryRouter>
    );

    expect(screen.getByText(/minimum 8 characters, including at least one letter and one number/i)).toBeInTheDocument();

    await user.type(screen.getByLabelText(/full name/i), 'Suresh');
    await user.type(screen.getByLabelText(/email address/i), 'suresh@farm.com');
    await user.type(screen.getByLabelText(/password/i), 'onlyletters');
    await user.click(screen.getByRole('button', { name: /register farmer account/i }));

    expect(await screen.findByText(/at least 8 characters with at least one letter and one number/i)).toBeInTheDocument();
    expect(authService.register).not.toHaveBeenCalled();
  });
});
