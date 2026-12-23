import React, { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { computeFileSha256, lossReportService } from '../../services/lossReportService';
import { farmService } from '../../services/farmService';
import { enqueueOfflineLossReport, listOfflineLossReports, syncOfflineLossReports } from '../../utils/offlineQueue';
import { shareOrCopy } from '../../utils/share';
import { useToast } from '../../context/ToastContext';
import { CropIconPicker, SeverityBadge } from '../../components/VisualPickers';
import { SpeakButton } from '../../components/VoiceButtons';
import Alert from '../../components/Alert';
import { FileDown, MapPin, ShieldCheck, Camera, UploadCloud, Lock, ExternalLink, Share2 } from 'lucide-react';

const LOSS_EVENTS = ['FLOOD', 'HAILSTORM', 'DROUGHT', 'CYCLONE', 'PEST_OUTBREAK'];

const FarmerLossReport = () => {
  const { t } = useTranslation();
  const { showToast } = useToast();

  const [farms, setFarms] = useState([]);
  const [reports, setReports] = useState([]);
  const [offlineQueued, setOfflineQueued] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const [form, setForm] = useState({
    farmId: '',
    crop: 'Cotton',
    eventType: 'HAILSTORM',
    eventDate: new Date().toISOString().split('T')[0],
    description: '',
    latitude: '',
    longitude: '',
    accuracyMeters: '',
  });

  const [pendingPhotos, setPendingPhotos] = useState([]); // [{ file, clientSha256, capturedAtClientIso }]

  const loadAll = useCallback(async () => {
    try {
      const [farmsRes, reportsRes, queued] = await Promise.all([
        farmService.getFarms({ page: 0, size: 100 }),
        lossReportService.listReports({ page: 0, size: 20 }),
        listOfflineLossReports(),
      ]);
      const farmsList = farmsRes?.content || [];
      setFarms(farmsList);
      setReports(reportsRes?.content || []);
      setOfflineQueued(queued || []);
      if (farmsList.length > 0 && !form.farmId) {
        setForm((prev) => ({ ...prev, farmId: String(farmsList[0].id) }));
      }
    } catch {
      // Offline mode keeps queued reports visible
    } finally {
      setLoading(false);
    }
  }, [form.farmId]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleCaptureGps = () => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setError(t('lossPage.gpsUnsupported'));
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setForm((prev) => ({
          ...prev,
          latitude: String(Number(pos.coords.latitude.toFixed(6))),
          longitude: String(Number(pos.coords.longitude.toFixed(6))),
          accuracyMeters: String(Math.round(pos.coords.accuracy || 0)),
        }));
        setMessage(t('lossPage.gpsCaptured'));
      },
      () => {
        setError(t('lossPage.gpsDenied'));
      },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  };

  const handleSelectPhotos = async (e) => {
    const selected = Array.from(e.target.files || []);
    if (!selected.length) return;
    if (pendingPhotos.length + selected.length > 10) {
      setError(t('lossPage.maxPhotosErr'));
      return;
    }
    const items = [];
    for (const file of selected) {
      const hash = await computeFileSha256(file);
      items.push({
        file,
        clientSha256: hash,
        capturedAtClientIso: new Date().toISOString(),
      });
    }
    setPendingPhotos((prev) => [...prev, ...items]);
    e.target.value = '';
  };

  const handleSubmitReport = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    if (pendingPhotos.length === 0) {
      setError(t('lossPage.needPhotoErr'));
      return;
    }

    const payload = {
      farmId: form.farmId ? Number(form.farmId) : null,
      crop: form.crop,
      eventType: form.eventType,
      eventDate: form.eventDate,
      description: form.description,
      latitude: form.latitude ? Number(form.latitude) : null,
      longitude: form.longitude ? Number(form.longitude) : null,
      accuracyMeters: form.accuracyMeters ? Number(form.accuracyMeters) : null,
      capturedAtClientIso: pendingPhotos[0]?.capturedAtClientIso || new Date().toISOString(),
    };

    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      await enqueueOfflineLossReport({ ...payload, photos: pendingPhotos });
      setPendingPhotos([]);
      setForm((prev) => ({ ...prev, description: '' }));
      setMessage(t('lossPage.queuedOfflineMsg'));
      await loadAll();
      return;
    }

    setSubmitting(true);
    try {
      const draft = await lossReportService.createDraft(payload);
      for (const p of pendingPhotos) {
        await lossReportService.uploadPhoto(draft.id, {
          file: p.file,
          clientSha256: p.clientSha256,
          latitude: payload.latitude,
          longitude: payload.longitude,
          capturedAtClientIso: p.capturedAtClientIso,
        });
      }
      const finalized = await lossReportService.finalizeReport(draft.id);
      setPendingPhotos([]);
      setForm((prev) => ({ ...prev, description: '' }));
      setMessage(t('lossPage.finalizedMsg', { reportId: finalized.publicReportId }));
      await loadAll();
    } catch (err) {
      setError(err?.response?.data?.message || t('lossPage.submitErr'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleSyncOfflineQueue = async () => {
    setSubmitting(true);
    try {
      const { syncedReports, failedCount } = await syncOfflineLossReports(lossReportService);
      if (syncedReports.length > 0) {
        setMessage(t('lossPage.syncedQueueMsg', { count: syncedReports.length }));
      } else if (failedCount > 0) {
        setError(t('lossPage.submitErr'));
      }
      await loadAll();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-xl sm:text-2xl font-bold text-white flex items-center gap-2">
              <ShieldCheck className="w-6 h-6 text-emerald-400" aria-hidden="true" />
              <span>{t('lossPage.title')}</span>
            </h2>
            <p className="text-sm text-slate-300 mt-1">{t('lossPage.subtitle')}</p>
          </div>
          <SpeakButton text={`${t('lossPage.title')}. ${t('lossPage.tamperDisclaimer')}`} />
        </div>
        <p className="text-xs text-amber-200 bg-amber-950/40 border border-amber-700/50 rounded-2xl p-3">
          {t('lossPage.tamperDisclaimer')}
        </p>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {offlineQueued.length > 0 && (
        <div className="rounded-2xl bg-amber-950/60 border border-amber-600/60 p-4 flex flex-wrap items-center justify-between gap-3">
          <span className="text-xs font-semibold text-amber-100">
            {t('lossPage.offlineQueueCount', { count: offlineQueued.length })}
          </span>
          <button
            type="button"
            onClick={handleSyncOfflineQueue}
            disabled={submitting}
            className="min-h-11 px-4 rounded-xl bg-amber-400 hover:bg-amber-300 text-slate-950 text-xs font-bold inline-flex items-center gap-1.5"
          >
            <UploadCloud className="w-4 h-4" aria-hidden="true" />
            <span>{t('lossPage.syncQueueBtn')}</span>
          </button>
        </div>
      )}

      <form onSubmit={handleSubmitReport} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 sm:p-6 space-y-5">
        <h3 className="text-base font-bold text-white">{t('lossPage.newReportHeading')}</h3>

        <div className="space-y-2">
          <span className="text-xs font-semibold text-slate-300 uppercase block">{t('lossPage.cropLabel')}</span>
          <CropIconPicker value={form.crop} onChange={(c) => setForm((p) => ({ ...p, crop: c }))} />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div>
            <label htmlFor="loss-farm" className="block text-xs font-semibold text-slate-300 uppercase mb-1">
              {t('farmerPages.crops.targetFarmLabel')}
            </label>
            <select
              id="loss-farm"
              value={form.farmId}
              onChange={(e) => setForm((p) => ({ ...p, farmId: e.target.value }))}
              className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            >
              <option value="">{t('lossPage.noSpecificFarm')}</option>
              {farms.map((f) => (
                <option key={f.id} value={f.id}>{f.farmName}</option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="loss-event" className="block text-xs font-semibold text-slate-300 uppercase mb-1">
              {t('lossPage.eventTypeLabel')}
            </label>
            <select
              id="loss-event"
              value={form.eventType}
              onChange={(e) => setForm((p) => ({ ...p, eventType: e.target.value }))}
              className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            >
              {LOSS_EVENTS.map((ev) => (
                <option key={ev} value={ev}>{t(`lossPage.events.${ev}`)}</option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="loss-date" className="block text-xs font-semibold text-slate-300 uppercase mb-1">
              {t('lossPage.eventDateLabel')}
            </label>
            <input
              id="loss-date"
              type="date"
              required
              value={form.eventDate}
              onChange={(e) => setForm((p) => ({ ...p, eventDate: e.target.value }))}
              className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
          </div>
        </div>

        <div>
          <label htmlFor="loss-desc" className="block text-xs font-semibold text-slate-300 uppercase mb-1">
            {t('lossPage.descriptionLabel')}
          </label>
          <textarea
            id="loss-desc"
            required
            rows={3}
            value={form.description}
            onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
            placeholder={t('lossPage.descriptionPh')}
            className="w-full p-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
          />
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={handleCaptureGps}
            className="min-h-11 px-4 rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs font-semibold text-cyan-200 inline-flex items-center gap-2"
          >
            <MapPin className="w-4 h-4" aria-hidden="true" />
            <span>{t('lossPage.captureGpsBtn')}</span>
          </button>
          {form.latitude && form.longitude && (
            <span className="text-xs text-emerald-300 font-mono">
              {form.latitude}, {form.longitude} (±{form.accuracyMeters || '?'}m)
            </span>
          )}
        </div>

        <div className="space-y-2">
          <label htmlFor="loss-photos-input" className="block text-xs font-semibold text-slate-300 uppercase">
            {t('lossPage.photosLabel')}
          </label>
          <div className="flex flex-wrap items-center gap-3">
            <label
              htmlFor="loss-photos-input"
              className="min-h-11 px-4 py-2.5 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs font-semibold text-slate-200 inline-flex items-center gap-2 cursor-pointer"
            >
              <Camera className="w-4 h-4 text-emerald-400" aria-hidden="true" />
              <span>{t('lossPage.choosePhotosBtn')}</span>
            </label>
            <input
              id="loss-photos-input"
              type="file"
              accept="image/jpeg,image/png"
              multiple
              capture="environment"
              onChange={handleSelectPhotos}
              className="sr-only"
            />
            <span className="text-xs text-slate-400">
              {t('lossPage.selectedCount', { count: pendingPhotos.length })}
            </span>
          </div>

          {pendingPhotos.length > 0 && (
            <ul className="space-y-1.5 text-xs text-slate-300 pt-2">
              {pendingPhotos.map((p, idx) => (
                <li key={idx} className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-950/80 border border-slate-800 px-3 py-2">
                  <span>{p.file.name}</span>
                  <span className="font-mono text-[11px] text-emerald-300">
                    SHA-256: {p.clientSha256 ? `${p.clientSha256.slice(0, 16)}…` : 'pending'}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="min-h-12 px-6 rounded-2xl bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 text-slate-950 font-bold text-sm inline-flex items-center gap-2 disabled:opacity-50"
        >
          <Lock className="w-4 h-4" aria-hidden="true" />
          <span>{submitting ? t('common.loading') : t('lossPage.submitFinalizeBtn')}</span>
        </button>
      </form>

      <section className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4">
        <h3 className="text-base font-bold text-white">{t('lossPage.historyHeading')}</h3>
        {loading ? (
          <p className="text-sm text-slate-400">{t('common.loading')}</p>
        ) : reports.length === 0 ? (
          <p className="text-sm text-slate-400">{t('lossPage.noReports')}</p>
        ) : (
          <div className="space-y-3">
            {reports.map((r) => (
              <div key={r.id} className="rounded-2xl bg-slate-950/80 border border-slate-800 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <SeverityBadge status={r.status === 'FINAL' ? 'GREEN' : 'YELLOW'} label={r.status} />
                    <span className="font-mono text-xs text-emerald-300 font-bold">{r.publicReportId}</span>
                    <span className="text-xs text-slate-400">{r.crop} · {r.eventType} · {r.eventDate}</span>
                  </div>
                  <p className="text-xs text-slate-300">{r.description}</p>
                  {r.reportSha256 && (
                    <p className="text-[11px] font-mono text-slate-400">
                      SHA-256: {r.reportSha256.slice(0, 24)}… · {r.finalizedAtIst}
                    </p>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-2 shrink-0">
                  <button
                    type="button"
                    onClick={() => lossReportService.downloadPdf(r.id, r.publicReportId)}
                    className="min-h-11 px-3.5 rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs font-semibold text-white inline-flex items-center gap-1.5"
                  >
                    <FileDown className="w-4 h-4 text-emerald-400" aria-hidden="true" />
                    <span>{t('lossPage.downloadPdfBtn')}</span>
                  </button>
                  {r.status === 'FINAL' && (
                    <>
                      <a
                        href={`/verify/${r.publicReportId}`}
                        className="min-h-11 px-3.5 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs font-semibold text-cyan-300 inline-flex items-center gap-1.5"
                      >
                        <ExternalLink className="w-3.5 h-3.5" aria-hidden="true" />
                        <span>{t('lossPage.verifyLinkBtn')}</span>
                      </a>
                      <button
                        type="button"
                        onClick={async () => {
                          const url = `${window.location.origin}/verify/${r.publicReportId}`;
                          const outcome = await shareOrCopy({ title: r.publicReportId, url });
                          if (outcome.status === 'shared' || outcome.status === 'copied') {
                            showToast({ type: 'success', message: t('lossPage.copiedToast') });
                          }
                        }}
                        className="min-h-11 px-3.5 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs font-semibold text-emerald-300 inline-flex items-center gap-1.5"
                      >
                        <Share2 className="w-3.5 h-3.5" aria-hidden="true" />
                        <span>{t('lossPage.shareLinkBtn')}</span>
                      </button>
                    </>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
};

export default FarmerLossReport;
