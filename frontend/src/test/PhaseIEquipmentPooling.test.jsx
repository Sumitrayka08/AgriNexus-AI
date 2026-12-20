import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import FarmerEquipment from '../pages/farmer/FarmerEquipment';
import { equipmentService } from '../services/equipmentService';
import i18n from '../i18n';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({ user: { id: 10, name: 'Renter Farmer', role: 'FARMER' } }),
}));

vi.mock('../services/equipmentService', () => ({
  equipmentService: {
    search: vi.fn(),
    getMyBookings: vi.fn(),
    searchPools: vi.fn(),
    book: vi.fn(),
    respondBooking: vi.fn(),
    rateBooking: vi.fn(),
    reportListing: vi.fn(),
    createListing: vi.fn(),
    createPool: vi.fn(),
    joinPool: vi.fn(),
  },
}));

describe('Phase I: Equipment Marketplace & Shared Harvest Pooling', () => {
  beforeEach(async () => {
    vi.clearAllMocks();
    await i18n.changeLanguage('en');

    equipmentService.search.mockResolvedValue([
      {
        id: 1,
        ownerId: 99,
        ownerName: 'Suresh',
        title: 'Mahindra 575 Tractor',
        equipmentType: 'TRACTOR',
        hourlyRateInr: 700,
        operatorIncluded: true,
        district: 'Warangal',
        village: 'Parkal',
        ratingCount: 2,
        averageRating: 4.5,
      },
    ]);
    equipmentService.getMyBookings.mockResolvedValue([
      {
        id: 5,
        equipmentTitle: 'Mahindra 575 Tractor',
        ownerId: 99,
        ownerName: 'Suresh',
        ownerPhone: '+919800000001',
        renterId: 10,
        renterName: 'Renter Farmer',
        startTime: '2027-02-20T08:00:00',
        endTime: '2027-02-20T12:00:00',
        estimatedCostInr: 2800,
        status: 'ACCEPTED',
      },
    ]);
    equipmentService.searchPools.mockResolvedValue([
      {
        id: 3,
        crop: 'Paddy',
        marketName: 'Enumamula Mandi',
        district: 'Warangal',
        dispatchDate: '2027-03-10',
        truckCapacityKg: 4000,
        committedWeightKg: 1000,
        remainingCapacityKg: 3000,
        totalTransportCostInr: 6000,
        status: 'OPEN',
        members: [{ userId: 99, farmerName: 'Suresh', weightKg: 1000, estimatedShareInr: 6000 }],
      },
    ]);
    equipmentService.book.mockResolvedValue({ id: 8, status: 'REQUESTED' });
    equipmentService.joinPool.mockResolvedValue({ id: 3 });
  });

  it('browses equipment, sends booking request, and views phone only when accepted', async () => {
    render(
      <MemoryRouter>
        <FarmerEquipment />
      </MemoryRouter>
    );

    expect(await screen.findByText('Mahindra 575 Tractor')).toBeInTheDocument();
    expect(screen.getByText(/AgriNexus AI assumes no transaction liability/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Request Booking/i }));
    fireEvent.click(screen.getByRole('button', { name: /Send Booking Request/i }));

    await waitFor(() => {
      expect(equipmentService.book).toHaveBeenCalledWith(
        1,
        expect.objectContaining({ pricingMode: 'HOURLY' })
      );
    });

    // Bookings tab shows revealed phone for ACCEPTED booking
    expect(await screen.findByText(/\+919800000001/)).toBeInTheDocument();
  });

  it('displays shared harvest pool and calls joinPool with farmer weight', async () => {
    render(
      <MemoryRouter>
        <FarmerEquipment />
      </MemoryRouter>
    );

    await screen.findByText('Mahindra 575 Tractor');
    fireEvent.click(screen.getByRole('button', { name: /Harvest Pool/i }));

    expect(await screen.findByText(/Paddy → Enumamula Mandi/i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Join Pool/i }));

    await waitFor(() => {
      expect(equipmentService.joinPool).toHaveBeenCalledWith(3, 500);
    });
  });
});
