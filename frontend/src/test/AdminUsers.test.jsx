import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import AdminUsers from '../pages/admin/AdminUsers';
import { adminService } from '../services/adminService';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 1, name: 'Admin User', email: 'admin@agrinexus.com', role: 'ADMIN' },
  }),
}));

vi.mock('../services/adminService', () => ({
  adminService: {
    getUsers: vi.fn(),
    updateUserRole: vi.fn(),
  },
}));

describe('AdminUsers page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    adminService.getUsers.mockResolvedValue({
      content: [
        {
          id: 1,
          name: 'Admin User',
          email: 'admin@agrinexus.com',
          role: 'ADMIN',
          createdAt: '2026-12-01T10:00:00',
        },
        {
          id: 2,
          name: 'Suresh Kumar',
          email: 'farmer@agrinexus.com',
          role: 'FARMER',
          createdAt: '2026-12-02T10:00:00',
        },
      ],
      totalPages: 1,
      totalElements: 2,
      size: 10,
    });
    adminService.updateUserRole.mockResolvedValue({
      id: 2,
      name: 'Suresh Kumar',
      email: 'farmer@agrinexus.com',
      role: 'EXPERT',
    });
  });

  it('opens confirmation dialog for Promote to Expert and guards self admin edit', async () => {
    const user = userEvent.setup();
    render(<AdminUsers />);

    expect(await screen.findByText('Suresh Kumar')).toBeInTheDocument();

    const editButtons = screen.getAllByRole('button', { name: /edit role/i });
    expect(editButtons[0]).toBeDisabled();
    expect(editButtons[1]).not.toBeDisabled();

    await user.click(screen.getByRole('button', { name: /promote to expert/i }));

    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(screen.getByText(/confirm role change/i)).toBeInTheDocument();
    expect(screen.getByText(/are you sure you want to change suresh kumar's role/i)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /cancel/i }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(adminService.updateUserRole).not.toHaveBeenCalled();

    await user.click(screen.getByRole('button', { name: /promote to expert/i }));
    await user.click(screen.getByRole('button', { name: /confirm change/i }));

    await waitFor(() => expect(adminService.updateUserRole).toHaveBeenCalledWith(2, 'EXPERT'));
  });
});
