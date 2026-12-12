import React from 'react';
import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import ProtectedRoute from '../components/ProtectedRoute';

const mockUseAuth = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

const renderWithRoutes = (initialEntry = '/farmer/dashboard', allowedRoles = ['FARMER']) =>
  render(
    <MemoryRouter initialEntries={[initialEntry]}>
      <Routes>
        <Route path="/login" element={<div>Login Page</div>} />
        <Route path="/expert/dashboard" element={<div>Expert Home</div>} />
        <Route path="/admin/dashboard" element={<div>Admin Home</div>} />
        <Route
          path="/farmer/dashboard"
          element={
            <ProtectedRoute allowedRoles={allowedRoles}>
              <div>Protected Farmer View</div>
            </ProtectedRoute>
          }
        />
      </Routes>
    </MemoryRouter>
  );

describe('ProtectedRoute', () => {
  it('redirects unauthenticated users to /login', () => {
    mockUseAuth.mockReturnValue({ isAuthenticated: false, loading: false, user: null });
    renderWithRoutes();
    expect(screen.getByText('Login Page')).toBeInTheDocument();
  });

  it('redirects mismatched roles to their role dashboard', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: true,
      loading: false,
      user: { role: 'EXPERT', email: 'e@test.com' },
    });
    renderWithRoutes('/farmer/dashboard', ['FARMER']);
    expect(screen.getByText('Expert Home')).toBeInTheDocument();
  });

  it('renders protected children for authorized role', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: true,
      loading: false,
      user: { role: 'FARMER', email: 'f@test.com' },
    });
    renderWithRoutes('/farmer/dashboard', ['FARMER']);
    expect(screen.getByText('Protected Farmer View')).toBeInTheDocument();
  });
});
