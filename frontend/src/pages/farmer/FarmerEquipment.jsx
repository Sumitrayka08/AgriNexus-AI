import React, { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { equipmentService } from '../../services/equipmentService';
import { useAuth } from '../../context/AuthContext';
import { MicButton, SpeakButton } from '../../components/VoiceButtons';
import { SeverityBadge } from '../../components/VisualPickers';
import Alert from '../../components/Alert';
import { Tractor, Truck, Calendar, Flag, Star, Plus, Phone, MapPin, Check, X } from 'lucide-react';

const EQUIPMENT_TYPES = [
  { id: 'ALL', key: 'all', emoji: '🛠️' },
  { id: 'TRACTOR', key: 'tractor', emoji: '🚜' },
  { id: 'HARVESTER', key: 'harvester', emoji: '🌾' },
  { id: 'SPRAYER_DRONE', key: 'drone', emoji: '🛸' },
  { id: 'ROTAVATOR', key: 'rotavator', emoji: '⚙️' },
  { id: 'THRESHER', key: 'thresher', emoji: '🔧' },
  { id: 'OTHER', key: 'other', emoji: '🧰' },
];

const FarmerEquipment = () => {
  const { t } = useTranslation();
  const { user } = useAuth();

  const [activeTab, setActiveTab] = useState('BROWSE'); // BROWSE | BOOKINGS | ADD | POOLS
  const [districtFilter, setDistrictFilter] = useState('');
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [dateFilter, setDateFilter] = useState('');
  const [coords, setCoords] = useState({ lat: null, lng: null });

  const [listings, setListings] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [pools, setPools] = useState([]);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  // Booking request state
  const [bookingTarget, setBookingTarget] = useState(null);
  const [bookingForm, setBookingForm] = useState({
    startTime: '2027-02-20T08:00',
    endTime: '2027-02-20T12:00',
    pricingMode: 'HOURLY',
    acresRequested: 2,
  });

  // New listing form state
  const [listingForm, setListingForm] = useState({
    title: '',
    equipmentType: 'TRACTOR',
    hourlyRateInr: 700,
    cropAcreRateInr: '',
    operatorIncluded: true,
    district: 'Warangal',
    village: '',
    notes: '',
  });

  // New pool form state
  const [poolForm, setPoolForm] = useState({
    crop: 'Paddy',
    marketName: 'Warangal Enumamula Mandi',
    district: 'Warangal',
    village: '',
    dispatchDate: '2027-03-10',
    vehicleType: 'DCM Truck (4 Ton)',
    truckCapacityKg: 4000,
    totalTransportCostInr: 6000,
    initialWeightKg: 1000,
  });
  const [joinWeights, setJoinWeights] = useState({});
  const [ratingInputs, setRatingInputs] = useState({});

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [eqRes, bkRes, plRes] = await Promise.all([
        equipmentService.search({
          district: districtFilter || undefined,
          type: typeFilter !== 'ALL' ? typeFilter : undefined,
          date: dateFilter || undefined,
          lat: coords.lat,
          lng: coords.lng,
        }),
        equipmentService.getMyBookings(),
        equipmentService.searchPools({ district: districtFilter || undefined }),
      ]);
      setListings(Array.isArray(eqRes) ? eqRes : []);
      setBookings(Array.isArray(bkRes) ? bkRes : []);
      setPools(Array.isArray(plRes) ? plRes : []);
    } catch {
      setError(t('equipmentPage.loadErr'));
    } finally {
      setLoading(false);
    }
  }, [districtFilter, typeFilter, dateFilter, coords.lat, coords.lng, t]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleUseLocation = () => {
    if (!navigator?.geolocation) return;
    navigator.geolocation.getCurrentPosition(
      (pos) => setCoords({ lat: pos.coords.latitude, lng: pos.coords.longitude }),
      () => setError(t('lossPage.gpsDenied'))
    );
  };

  const handleRequestBooking = async (e) => {
    e.preventDefault();
    if (!bookingTarget) return;
    setError('');
    setMessage('');
    try {
      await equipmentService.book(bookingTarget.id, {
        startTime: `${bookingForm.startTime}:00`.slice(0, 19),
        endTime: `${bookingForm.endTime}:00`.slice(0, 19),
        pricingMode: bookingForm.pricingMode,
        acresRequested: bookingForm.pricingMode === 'PER_ACRE' ? Number(bookingForm.acresRequested) : null,
      });
      setBookingTarget(null);
      setMessage(t('equipmentPage.bookingSentMsg'));
      setActiveTab('BOOKINGS');
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || t('equipmentPage.actionErr'));
    }
  };

  const handleRespond = async (bookingId, action) => {
    setError('');
    setMessage('');
    try {
      await equipmentService.respondBooking(bookingId, action);
      setMessage(t('equipmentPage.bookingUpdatedMsg'));
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || t('equipmentPage.actionErr'));
    }
  };

  const handleCreateListing = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await equipmentService.createListing({
        ...listingForm,
        hourlyRateInr: Number(listingForm.hourlyRateInr),
        cropAcreRateInr: listingForm.cropAcreRateInr ? Number(listingForm.cropAcreRateInr) : null,
      });
      setListingForm({
        title: '',
        equipmentType: 'TRACTOR',
        hourlyRateInr: 700,
        cropAcreRateInr: '',
        operatorIncluded: true,
        district: 'Warangal',
        village: '',
        notes: '',
      });
      setMessage(t('equipmentPage.listingCreatedMsg'));
      setActiveTab('BROWSE');
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || t('equipmentPage.actionErr'));
    }
  };

  const handleCreatePool = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await equipmentService.createPool({
        ...poolForm,
        truckCapacityKg: Number(poolForm.truckCapacityKg),
        totalTransportCostInr: Number(poolForm.totalTransportCostInr),
        initialWeightKg: Number(poolForm.initialWeightKg),
      });
      setMessage(t('equipmentPage.poolCreatedMsg'));
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || t('equipmentPage.actionErr'));
    }
  };

  const handleJoinPool = async (poolId) => {
    const w = Number(joinWeights[poolId] || 500);
    setError('');
    setMessage('');
    try {
      await equipmentService.joinPool(poolId, w);
      setMessage(t('equipmentPage.poolJoinedMsg'));
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || t('equipmentPage.actionErr'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="text-xl sm:text-2xl font-bold text-white flex items-center gap-2">
              <Tractor className="w-6 h-6 text-emerald-400" aria-hidden="true" />
              <span>{t('equipmentPage.title')}</span>
            </h2>
            <p className="text-sm text-slate-300 mt-1">{t('equipmentPage.subtitle')}</p>
          </div>
          <SpeakButton text={`${t('equipmentPage.title')}. ${t('equipmentPage.liabilityNotice')}`} />
        </div>

        <p className="text-xs text-amber-200 bg-amber-950/40 border border-amber-700/50 rounded-2xl p-3">
          {t('equipmentPage.liabilityNotice')}
        </p>

        <div className="flex flex-wrap gap-2">
          {[
            { id: 'BROWSE', label: t('equipmentPage.tabBrowse') },
            { id: 'BOOKINGS', label: t('equipmentPage.tabBookings', { count: bookings.length }) },
            { id: 'ADD', label: t('equipmentPage.tabAddListing') },
            { id: 'POOLS', label: t('equipmentPage.tabPools', { count: pools.length }) },
          ].map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`min-h-11 px-4 rounded-xl border text-xs font-bold transition-colors ${
                activeTab === tab.id
                  ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                  : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-800'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {activeTab === 'BROWSE' && (
        <div className="space-y-4">
          <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-4">
            <div className="flex flex-wrap gap-2">
              {EQUIPMENT_TYPES.map((et) => (
                <button
                  key={et.id}
                  type="button"
                  onClick={() => setTypeFilter(et.id)}
                  className={`min-h-11 px-3.5 rounded-xl border text-xs font-semibold flex items-center gap-1.5 ${
                    typeFilter === et.id
                      ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                      : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-800'
                  }`}
                >
                  <span aria-hidden="true">{et.emoji}</span>
                  <span>{t(`equipmentPage.types.${et.key}`)}</span>
                </button>
              ))}
            </div>

            <div className="flex flex-wrap items-center gap-2.5">
              <input
                type="text"
                value={districtFilter}
                onChange={(e) => setDistrictFilter(e.target.value)}
                placeholder={t('equipmentPage.filterDistrictPh')}
                aria-label={t('equipmentPage.filterDistrictPh')}
                className="flex-1 min-w-44 min-h-11 px-3.5 rounded-xl bg-slate-950 border border-slate-700 text-sm text-white"
              />
              <MicButton onTranscript={(spoken) => setDistrictFilter(spoken)} />
              <input
                type="date"
                value={dateFilter}
                onChange={(e) => setDateFilter(e.target.value)}
                aria-label={t('equipmentPage.filterDateLabel')}
                className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-700 text-sm text-white"
              />
              <button
                type="button"
                onClick={handleUseLocation}
                className="min-h-11 px-3.5 rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs font-semibold text-cyan-200 inline-flex items-center gap-1.5"
              >
                <MapPin className="w-4 h-4" aria-hidden="true" />
                <span>{t('equipmentPage.nearMeBtn')}</span>
              </button>
            </div>
          </div>

          {loading ? (
            <p className="text-sm text-slate-400">{t('common.loading')}</p>
          ) : listings.length === 0 ? (
            <div className="rounded-2xl bg-slate-900/80 border border-dashed border-slate-700 p-8 text-center text-sm text-slate-400">
              {t('equipmentPage.emptyListings')}
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {listings.map((item) => (
                <div key={item.id} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 flex flex-col justify-between gap-4">
                  <div className="space-y-2">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <h3 className="text-base font-bold text-white">{item.title}</h3>
                        <p className="text-xs text-emerald-300 font-semibold">
                          {item.district} · {item.village} {item.distanceKm != null ? `(${item.distanceKm} km)` : ''}
                        </p>
                      </div>
                      <SpeakButton text={`${item.title}. ${item.district}, ${item.village}. ₹${item.hourlyRateInr} per hour.`} />
                    </div>
                    <p className="text-sm font-bold text-amber-300">
                      ₹{item.hourlyRateInr}/{t('equipmentPage.hourUnit')}
                      {item.cropAcreRateInr ? ` · ₹${item.cropAcreRateInr}/${t('equipmentPage.acreUnit')}` : ''}
                    </p>
                    <p className="text-xs text-slate-300">
                      {item.operatorIncluded ? t('equipmentPage.operatorYes') : t('equipmentPage.operatorNo')}
                      {item.ratingCount > 0 ? ` · ⭐ ${item.averageRating} (${item.ratingCount})` : ''}
                    </p>
                    {item.notes && <p className="text-xs text-slate-400">{item.notes}</p>}
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2 pt-3 border-t border-slate-800">
                    {item.ownerId !== user?.id ? (
                      <button
                        type="button"
                        onClick={() => setBookingTarget(item)}
                        className="min-h-11 px-4 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs inline-flex items-center gap-1.5"
                      >
                        <Calendar className="w-4 h-4" aria-hidden="true" />
                        <span>{t('equipmentPage.requestBookBtn')}</span>
                      </button>
                    ) : (
                      <span className="text-xs text-slate-400 font-semibold">{t('equipmentPage.yourListingBadge')}</span>
                    )}

                    <button
                      type="button"
                      onClick={async () => {
                        await equipmentService.reportListing(item.id, 'User flagged via UI');
                        setMessage(t('equipmentPage.reportedMsg'));
                      }}
                      className="min-h-11 px-3 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs text-rose-300 inline-flex items-center gap-1.5"
                    >
                      <Flag className="w-3.5 h-3.5" aria-hidden="true" />
                      <span>{t('equipmentPage.reportBtn')}</span>
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {bookingTarget && (
        <div className="fixed inset-0 bg-black/80 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <form onSubmit={handleRequestBooking} className="w-full max-w-md rounded-3xl bg-slate-900 border border-slate-700 p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-white">{bookingTarget.title}</h3>
              <button type="button" onClick={() => setBookingTarget(null)} aria-label={t('common.cancel')} className="min-h-11 min-w-11 inline-flex items-center justify-center text-slate-400">
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="space-y-3 text-xs">
              <label className="block text-slate-300">
                {t('equipmentPage.startTimeLabel')}
                <input
                  type="datetime-local"
                  required
                  value={bookingForm.startTime}
                  onChange={(e) => setBookingForm({ ...bookingForm, startTime: e.target.value })}
                  className="mt-1 w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-700 text-white"
                />
              </label>
              <label className="block text-slate-300">
                {t('equipmentPage.endTimeLabel')}
                <input
                  type="datetime-local"
                  required
                  value={bookingForm.endTime}
                  onChange={(e) => setBookingForm({ ...bookingForm, endTime: e.target.value })}
                  className="mt-1 w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-700 text-white"
                />
              </label>
              {bookingTarget.cropAcreRateInr && (
                <label className="block text-slate-300">
                  {t('equipmentPage.pricingModeLabel')}
                  <select
                    value={bookingForm.pricingMode}
                    onChange={(e) => setBookingForm({ ...bookingForm, pricingMode: e.target.value })}
                    className="mt-1 w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-700 text-white"
                  >
                    <option value="HOURLY">{t('equipmentPage.modeHourly')}</option>
                    <option value="PER_ACRE">{t('equipmentPage.modePerAcre')}</option>
                  </select>
                </label>
              )}
            </div>
            <button type="submit" className="w-full min-h-11 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs">
              {t('equipmentPage.confirmRequestBtn')}
            </button>
          </form>
        </div>
      )}

      {activeTab === 'BOOKINGS' && (
        <div className="space-y-3">
          {bookings.length === 0 ? (
            <div className="rounded-2xl bg-slate-900/80 border border-dashed border-slate-700 p-8 text-center text-sm text-slate-400">
              {t('equipmentPage.emptyBookings')}
            </div>
          ) : (
            bookings.map((b) => {
              const isOwner = b.ownerId === user?.id;
              const isRenter = b.renterId === user?.id;
              const sev = b.status === 'ACCEPTED' || b.status === 'COMPLETED' ? 'GREEN' : (b.status === 'DECLINED' || b.status === 'CANCELLED' ? 'RED' : 'YELLOW');
              return (
                <div key={b.id} className="rounded-2xl bg-slate-900/85 border border-slate-800 p-4 space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h4 className="font-bold text-white text-sm">{b.equipmentTitle}</h4>
                      <p className="text-xs text-slate-400">
                        {b.startTime} → {b.endTime} · ₹{b.estimatedCostInr}
                      </p>
                    </div>
                    <SeverityBadge status={sev} label={b.status} />
                  </div>

                  {(b.ownerPhone || b.renterPhone) && (
                    <div className="rounded-xl bg-emerald-950/30 border border-emerald-700/50 p-3 text-xs text-emerald-200 flex flex-wrap gap-4">
                      {b.ownerPhone && (
                        <span className="inline-flex items-center gap-1.5">
                          <Phone className="w-3.5 h-3.5" aria-hidden="true" />
                          {b.ownerName}: {b.ownerPhone}
                        </span>
                      )}
                      {b.renterPhone && (
                        <span className="inline-flex items-center gap-1.5">
                          <Phone className="w-3.5 h-3.5" aria-hidden="true" />
                          {b.renterName}: {b.renterPhone}
                        </span>
                      )}
                    </div>
                  )}

                  <div className="flex flex-wrap gap-2">
                    {isOwner && b.status === 'REQUESTED' && (
                      <>
                        <button type="button" onClick={() => handleRespond(b.id, 'ACCEPT')} className="min-h-11 px-3.5 rounded-xl bg-emerald-500 text-slate-950 font-bold text-xs inline-flex items-center gap-1">
                          <Check className="w-3.5 h-3.5" /> {t('equipmentPage.acceptBtn')}
                        </button>
                        <button type="button" onClick={() => handleRespond(b.id, 'DECLINE')} className="min-h-11 px-3.5 rounded-xl bg-rose-950 text-rose-200 border border-rose-700 font-bold text-xs">
                          {t('equipmentPage.declineBtn')}
                        </button>
                      </>
                    )}
                    {b.status === 'ACCEPTED' && (
                      <button type="button" onClick={() => handleRespond(b.id, 'COMPLETE')} className="min-h-11 px-3.5 rounded-xl bg-cyan-500 text-slate-950 font-bold text-xs">
                        {t('equipmentPage.completeBtn')}
                      </button>
                    )}
                    {(b.status === 'REQUESTED' || b.status === 'ACCEPTED') && (
                      <button type="button" onClick={() => handleRespond(b.id, 'CANCEL')} className="min-h-11 px-3.5 rounded-xl bg-slate-800 text-slate-200 border border-slate-700 text-xs font-semibold">
                        {t('common.cancel')}
                      </button>
                    )}
                    {isRenter && b.status === 'COMPLETED' && !b.rating && (
                      <div className="flex items-center gap-2">
                        <select
                          aria-label={t('equipmentPage.rateBtn')}
                          value={ratingInputs[b.id] || 5}
                          onChange={(e) => setRatingInputs({ ...ratingInputs, [b.id]: Number(e.target.value) })}
                          className="min-h-11 px-2.5 rounded-xl bg-slate-950 border border-slate-700 text-xs text-white"
                        >
                          {[5, 4, 3, 2, 1].map((s) => (
                            <option key={s} value={s}>{s} ★</option>
                          ))}
                        </select>
                        <button
                          type="button"
                          onClick={async () => {
                            await equipmentService.rateBooking(b.id, ratingInputs[b.id] || 5);
                            await loadAll();
                          }}
                          className="min-h-11 px-3.5 rounded-xl bg-amber-400 text-slate-950 font-bold text-xs inline-flex items-center gap-1"
                        >
                          <Star className="w-3.5 h-3.5" aria-hidden="true" />
                          <span>{t('equipmentPage.rateBtn')}</span>
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              );
            })
          )}
        </div>
      )}

      {activeTab === 'ADD' && (
        <form onSubmit={handleCreateListing} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-6 space-y-4">
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Plus className="w-4 h-4 text-emerald-400" aria-hidden="true" />
            <span>{t('equipmentPage.addHeading')}</span>
          </h3>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input
              type="text"
              required
              value={listingForm.title}
              onChange={(e) => setListingForm({ ...listingForm, title: e.target.value })}
              placeholder={t('equipmentPage.titlePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <select
              value={listingForm.equipmentType}
              onChange={(e) => setListingForm({ ...listingForm, equipmentType: e.target.value })}
              aria-label={t('equipmentPage.typeSelectLabel')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            >
              {EQUIPMENT_TYPES.filter((e) => e.id !== 'ALL').map((et) => (
                <option key={et.id} value={et.id}>{t(`equipmentPage.types.${et.key}`)}</option>
              ))}
            </select>
            <input
              type="number"
              required
              min="1"
              value={listingForm.hourlyRateInr}
              onChange={(e) => setListingForm({ ...listingForm, hourlyRateInr: e.target.value })}
              placeholder={t('equipmentPage.hourlyRatePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="number"
              min="1"
              value={listingForm.cropAcreRateInr}
              onChange={(e) => setListingForm({ ...listingForm, cropAcreRateInr: e.target.value })}
              placeholder={t('equipmentPage.acreRatePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              required
              value={listingForm.district}
              onChange={(e) => setListingForm({ ...listingForm, district: e.target.value })}
              placeholder={t('equipmentPage.districtPh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              required
              value={listingForm.village}
              onChange={(e) => setListingForm({ ...listingForm, village: e.target.value })}
              placeholder={t('equipmentPage.villagePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
          </div>
          <label className="flex items-center gap-2 text-xs text-slate-200 min-h-11">
            <input
              type="checkbox"
              checked={listingForm.operatorIncluded}
              onChange={(e) => setListingForm({ ...listingForm, operatorIncluded: e.target.checked })}
            />
            <span>{t('equipmentPage.operatorYes')}</span>
          </label>
          <button type="submit" className="min-h-11 px-5 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs">
            {t('equipmentPage.publishBtn')}
          </button>
        </form>
      )}

      {activeTab === 'POOLS' && (
        <div className="space-y-6">
          <form onSubmit={handleCreatePool} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 space-y-3">
            <h3 className="text-base font-bold text-white flex items-center gap-2">
              <Truck className="w-5 h-5 text-cyan-400" aria-hidden="true" />
              <span>{t('equipmentPage.createPoolHeading')}</span>
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
              <input type="text" required value={poolForm.crop} onChange={(e) => setPoolForm({ ...poolForm, crop: e.target.value })} placeholder={t('lossPage.cropLabel')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="text" required value={poolForm.marketName} onChange={(e) => setPoolForm({ ...poolForm, marketName: e.target.value })} placeholder={t('equipmentPage.marketPh')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="date" required value={poolForm.dispatchDate} onChange={(e) => setPoolForm({ ...poolForm, dispatchDate: e.target.value })} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="text" required value={poolForm.district} onChange={(e) => setPoolForm({ ...poolForm, district: e.target.value })} placeholder={t('equipmentPage.districtPh')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="text" required value={poolForm.village} onChange={(e) => setPoolForm({ ...poolForm, village: e.target.value })} placeholder={t('equipmentPage.villagePh')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="number" required min="100" value={poolForm.totalTransportCostInr} onChange={(e) => setPoolForm({ ...poolForm, totalTransportCostInr: e.target.value })} placeholder={t('equipmentPage.poolCostPh')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="number" required min="50" value={poolForm.truckCapacityKg} onChange={(e) => setPoolForm({ ...poolForm, truckCapacityKg: e.target.value })} placeholder={t('equipmentPage.capacityPh')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
              <input type="number" required min="10" value={poolForm.initialWeightKg} onChange={(e) => setPoolForm({ ...poolForm, initialWeightKg: e.target.value })} placeholder={t('equipmentPage.myWeightPh')} className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-white" />
            </div>
            <button type="submit" className="min-h-11 px-5 rounded-xl bg-cyan-400 hover:bg-cyan-300 text-slate-950 font-bold text-xs">
              {t('equipmentPage.createPoolBtn')}
            </button>
          </form>

          <div className="space-y-3">
            {pools.map((p) => {
              const alreadyJoined = p.members?.some((m) => m.userId === user?.id);
              return (
                <div key={p.id} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h4 className="font-bold text-white text-sm">{p.crop} → {p.marketName}</h4>
                      <p className="text-xs text-slate-300">
                        {p.district} · {p.dispatchDate} · {p.committedWeightKg}/{p.truckCapacityKg} kg · ₹{p.totalTransportCostInr}
                      </p>
                    </div>
                    <SeverityBadge status={p.status === 'MATCHED' ? 'GREEN' : 'YELLOW'} label={p.status} />
                  </div>

                  <div className="flex flex-wrap gap-2 text-xs">
                    {(p.members || []).map((m) => (
                      <span key={m.userId} className="px-3 py-1 rounded-xl bg-slate-950 border border-slate-800 text-slate-200">
                        {m.farmerName}: {m.weightKg} kg → ₹{m.estimatedShareInr}
                      </span>
                    ))}
                  </div>

                  {!alreadyJoined && p.remainingCapacityKg >= 10 && (
                    <div className="flex flex-wrap items-center gap-2 pt-2">
                      <input
                        type="number"
                        min="10"
                        max={p.remainingCapacityKg}
                        value={joinWeights[p.id] ?? 500}
                        onChange={(e) => setJoinWeights({ ...joinWeights, [p.id]: e.target.value })}
                        aria-label={t('equipmentPage.myWeightPh')}
                        className="w-32 min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-700 text-xs text-white"
                      />
                      <button
                        type="button"
                        onClick={() => handleJoinPool(p.id)}
                        className="min-h-11 px-4 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs"
                      >
                        {t('equipmentPage.joinPoolBtn')}
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
};

export default FarmerEquipment;
