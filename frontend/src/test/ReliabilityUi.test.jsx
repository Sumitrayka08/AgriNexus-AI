import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import ErrorBoundary from '../components/ErrorBoundary';
import NotFound from '../pages/NotFound';
import Alert from '../components/Alert';
import { ToastProvider, useToast } from '../context/ToastContext';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    isAuthenticated: true,
    role: 'FARMER',
  }),
}));

const ThrowingChild = () => {
  throw new Error('Synthetic render failure');
};

const ToastTrigger = () => {
  const { showToast } = useToast();
  return (
    <button
      type="button"
      onClick={() => showToast({ type: 'success', message: 'Saved successfully' })}
    >
      Trigger Toast
    </button>
  );
};

describe('Reliability UI components', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('ErrorBoundary catches render failures and shows localized fallback actions', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => {});
    render(
      <ErrorBoundary>
        <ThrowingChild />
      </ErrorBoundary>
    );
    expect(screen.getByRole('alert')).toBeInTheDocument();
    expect(screen.getByText(/something went wrong/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /reload page/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /go to home/i })).toBeInTheDocument();
    spy.mockRestore();
  });

  it('NotFound page renders friendly 404 details and dashboard link', () => {
    render(
      <MemoryRouter>
        <NotFound />
      </MemoryRouter>
    );
    expect(screen.getByText('404')).toBeInTheDocument();
    expect(screen.getByText(/page not found/i)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /back to dashboard/i })).toHaveAttribute(
      'href',
      '/farmer/dashboard'
    );
  });

  it('Alert and ToastProvider render consistent localized dismissible messages', async () => {
    const user = userEvent.setup();
    render(
      <ToastProvider>
        <Alert type="warning" message="Low disk warning" />
        <ToastTrigger />
      </ToastProvider>
    );
    expect(screen.getByText('Low disk warning')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /trigger toast/i }));
    expect(await screen.findByText('Saved successfully')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /dismiss/i }));
    expect(screen.queryByText('Saved successfully')).not.toBeInTheDocument();
  });
});
