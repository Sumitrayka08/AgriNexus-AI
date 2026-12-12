import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, act } from '@testing-library/react';
import { AuthProvider, useAuth } from '../context/AuthContext';
import { authService } from '../services/authService';

vi.mock('../services/authService', () => ({
  authService: {
    getCurrentUser: vi.fn(),
  },
}));

const AuthConsumer = () => {
  const { user, isAuthenticated, loading, login, logout } = useAuth();
  if (loading) return <div>loading-state</div>;
  return (
    <div>
      <span data-testid="auth-status">{isAuthenticated ? 'authenticated' : 'anonymous'}</span>
      <span data-testid="user-email">{user?.email || 'none'}</span>
      <button onClick={() => login('tok-123', { email: 'farmer@test.com', role: 'FARMER' })}>do-login</button>
      <button onClick={logout}>do-logout</button>
    </div>
  );
};

describe('AuthContext', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('restores existing session from stored token via /auth/me', async () => {
    localStorage.setItem('agrinexus_token', 'stored-jwt');
    authService.getCurrentUser.mockResolvedValue({ email: 'restored@test.com', role: 'FARMER' });

    render(
      <AuthProvider>
        <AuthConsumer />
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByTestId('auth-status')).toHaveTextContent('authenticated'));
    expect(screen.getByTestId('user-email')).toHaveTextContent('restored@test.com');
  });

  it('clears invalid stored session when /auth/me rejects', async () => {
    localStorage.setItem('agrinexus_token', 'expired-jwt');
    authService.getCurrentUser.mockRejectedValue(new Error('401 Unauthorized'));

    render(
      <AuthProvider>
        <AuthConsumer />
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByTestId('auth-status')).toHaveTextContent('anonymous'));
    expect(localStorage.getItem('agrinexus_token')).toBeNull();
  });

  it('updates state and localStorage on login and logout', async () => {
    render(
      <AuthProvider>
        <AuthConsumer />
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByTestId('auth-status')).toHaveTextContent('anonymous'));

    await act(async () => {
      screen.getByText('do-login').click();
    });
    expect(screen.getByTestId('auth-status')).toHaveTextContent('authenticated');
    expect(localStorage.getItem('agrinexus_token')).toBe('tok-123');

    await act(async () => {
      screen.getByText('do-logout').click();
    });
    expect(screen.getByTestId('auth-status')).toHaveTextContent('anonymous');
    expect(localStorage.getItem('agrinexus_token')).toBeNull();
  });
});
