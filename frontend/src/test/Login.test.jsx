import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import Login from '../pages/auth/Login';
import { authService } from '../services/authService';

const mockLoginFn = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({ login: mockLoginFn }),
}));

vi.mock('../services/authService', () => ({
  authService: {
    login: vi.fn(),
  },
}));

describe('Login page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('authenticates farmer and redirects to farmer dashboard', async () => {
    const user = userEvent.setup();
    authService.login.mockResolvedValue({
      token: 'jwt-token',
      user: { id: 1, name: 'Ravi', email: 'ravi@farm.com', role: 'FARMER' },
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/farmer/dashboard" element={<div>Farmer Dashboard</div>} />
        </Routes>
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/email address/i), 'ravi@farm.com');
    await user.type(screen.getByLabelText(/password/i), 'REDACTED');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => expect(authService.login).toHaveBeenCalledWith({
      email: 'ravi@farm.com',
      password: 'REDACTED',
    }));
    await waitFor(() => expect(mockLoginFn).toHaveBeenCalledWith('jwt-token', expect.objectContaining({ role: 'FARMER' })));
    expect(await screen.findByText('Farmer Dashboard')).toBeInTheDocument();
  });

  it('displays backend error message when login fails', async () => {
    const user = userEvent.setup();
    authService.login.mockRejectedValue({
      response: { data: { message: 'Invalid email or password' } },
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <Login />
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/email address/i), 'bad@farm.com');
    await user.type(screen.getByLabelText(/password/i), 'wrongpw');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Invalid email or password')).toBeInTheDocument();
  });
});
