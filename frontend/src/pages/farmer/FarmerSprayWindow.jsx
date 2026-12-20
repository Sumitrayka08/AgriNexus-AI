import React, { useEffect, useState, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { adviceService } from '../../services/adviceService';
import { farmService } from '../../services/farmService';
import { CropIconPicker, SeverityBadge } from '../../components/VisualPickers';
import { SpeakButton } from '../../components/VoiceButtons';
import { useAccessibility } from '../../context/AccessibilityContext';
import { Wind, CloudRain, Thermometer, Droplets, Clock, Info } from 'lucide-react';
import { resolveIntlLocale } from '../../utils/formatters';

const FarmerSprayWindow = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const { lowLiteracyMode } = useAccessibility();

  const [farms, setFarms] = useState([]);
  const [selectedFarmId, setSelectedFarmId] = useState('');
  const [selectedCrop, setSelectedCrop] = useState('');
  const [dayFilter, setDayFilter] = useState('ALL'); // ALL | TODAY | TOMORROW | DAY3
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    farmService
      .getFarms({ page: 0, size: 100 })
      .then((res) => {
        const list = res?.content || [];
        setFarms(list);
        if (list.length > 0) {
          setSelectedFarmId(String(list[0].id));
        }
      })
      .catch(() => {});
  }, []);

  const loadSprayWindow = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adviceService.getSprayWindow({
        farmId: selectedFarmId || undefined,
        crop: selectedCrop || undefined,
        lang,
      });
      setData(res);
    } catch {
      setError(t('spray.loadError'));
    } finally {
      setLoading(false);
    }
  }, [selectedFarmId, selectedCrop, lang, t]);

  useEffect(() => {
    loadSprayWindow();
  }, [loadSprayWindow]);

  const distinctDates = Array.from(
    new Set((data?.hourlySlots || []).map((s) => (s.timeIso || '').slice(0, 10)).filter(Boolean))
  );

  const visibleSlots = (data?.hourlySlots || []).filter((slot) => {
    if (dayFilter === 'ALL') return true;
    const d = (slot.timeIso || '').slice(0, 10);
    if (dayFilter === 'TODAY') return d === distinctDates[0];
    if (dayFilter === 'TOMORROW') return d === distinctDates[1];
    if (dayFilter === 'DAY3') return d === distinctDates[2];
    return true;
  });

  const formatHourLabel = (iso) => {
    try {
      const dt = new Date(iso);
      return dt.toLocaleString(resolveIntlLocale(lang), {
        weekday: 'short',
        hour: '2-digit',
        minute: '2-digit',
      });
    } catch {
      return iso;
    }
  };

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <h2 className={`font-bold text-white flex items-center gap-2 ${lowLiteracyMode ? 'text-2xl' : 'text-xl'}`}>
              <Wind className="w-6 h-6 text-cyan-400" aria-hidden="true" />
              <span>{t('spray.title')}</span>
            </h2>
            <p className="text-sm text-slate-300 mt-1">{t('spray.subtitle')}</p>
          </div>

          {farms.length > 0 && (
            <select
              aria-label={t('farmerPages.crops.targetFarmLabel')}
              value={selectedFarmId}
              onChange={(e) => setSelectedFarmId(e.target.value)}
              className="min-h-11 bg-slate-950 border border-slate-700 rounded-xl px-3.5 text-sm text-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
            >
              {farms.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.farmName} ({f.location || t('farmerPages.farms.locationUnspecified')})
                </option>
              ))}
            </select>
          )}
        </div>

        <div className="space-y-2">
          <p className="text-xs font-semibold text-slate-300">{t('spray.cropOptionalLabel')}</p>
          <CropIconPicker value={selectedCrop} onChange={setSelectedCrop} allowAll />
        </div>
      </div>

      {loading ? (
        <div className="rounded-2xl bg-slate-900/80 border border-slate-800 p-6 text-sm text-slate-300">
          {t('common.loading')}
        </div>
      ) : error ? (
        <div className="rounded-2xl bg-rose-950/50 border border-rose-700 p-5 text-sm text-rose-200">{error}</div>
      ) : data ? (
        <>
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
            <div className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <SeverityBadge status={data.currentStatus} label={data.currentStatusLabel} />
                <div className="flex items-center gap-2">
                  {data.fallbackUsed && (
                    <span className="text-xs text-amber-200 bg-amber-950/70 border border-amber-700/60 px-2.5 py-1 rounded-full">
                      {t('dashboard.fallbackBadge')}
                    </span>
                  )}
                  <SpeakButton text={`${data.currentStatusLabel}. ${data.summary}`} />
                </div>
              </div>
              <p className={`text-white font-semibold leading-relaxed ${lowLiteracyMode ? 'text-lg' : 'text-base'}`}>
                {data.summary}
              </p>
              {data.recommendedWindows?.length > 0 && (
                <div className="space-y-2 pt-2 border-t border-slate-800">
                  <p className="text-xs font-semibold text-emerald-300">{t('spray.bestWindowsHeading')}</p>
                  <div className="flex flex-wrap gap-2">
                    {data.recommendedWindows.map((win, idx) => (
                      <div
                        key={idx}
                        className="rounded-xl bg-slate-950 border border-slate-800 px-3 py-2 text-xs text-slate-200 flex items-center gap-2"
                      >
                        <SeverityBadge status={win.status} label={win.note} />
                        <span className="font-mono text-slate-300">
                          {formatHourLabel(win.startTimeIso)} → {formatHourLabel(win.endTimeIso)}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div className="rounded-3xl bg-gradient-to-br from-cyan-950/50 to-slate-900 border border-cyan-800/40 p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <h3 className="text-sm font-bold text-cyan-200 flex items-center gap-2">
                  <CloudRain className="w-4 h-4 shrink-0" aria-hidden="true" />
                  <span>{t('spray.rainTomorrowQuestion')}</span>
                </h3>
                <SpeakButton text={data.rainTomorrowAnswer} />
              </div>
              <p className={`text-slate-100 leading-relaxed ${lowLiteracyMode ? 'text-lg' : 'text-sm'}`}>
                {data.rainTomorrowAnswer}
              </p>
              <div className="rounded-2xl bg-slate-950/80 border border-slate-800 p-3 flex items-start gap-2 text-xs text-slate-300">
                <Info className="w-4 h-4 text-amber-300 shrink-0 mt-0.5" aria-hidden="true" />
                <span>{data.disclaimer}</span>
              </div>
            </div>
          </div>

          <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <h3 className="text-base font-bold text-white flex items-center gap-2">
                <Clock className="w-4 h-4 text-emerald-400" aria-hidden="true" />
                <span>{t('spray.hourlyHeading')}</span>
              </h3>
              <div className="flex flex-wrap gap-2">
                {[
                  { id: 'ALL', label: t('spray.filterAll') },
                  { id: 'TODAY', label: t('spray.filterToday') },
                  { id: 'TOMORROW', label: t('spray.filterTomorrow') },
                  { id: 'DAY3', label: t('spray.filterDay3') },
                ].map((tab) => (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => setDayFilter(tab.id)}
                    className={`min-h-11 px-3.5 rounded-xl border text-xs font-semibold transition-colors ${
                      dayFilter === tab.id
                        ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                        : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-800'
                    }`}
                  >
                    {tab.label}
                  </button>
                ))}
              </div>
            </div>

            {visibleSlots.length === 0 ? (
              <p className="text-sm text-slate-400 py-4">{t('spray.noHourly')}</p>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3 max-h-[34rem] overflow-y-auto pr-1">
                {visibleSlots.map((slot) => (
                  <div
                    key={slot.timeIso}
                    className="rounded-2xl bg-slate-950/90 border border-slate-800 p-3.5 space-y-2"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-white">{formatHourLabel(slot.timeIso)}</span>
                      <SeverityBadge status={slot.status} label={slot.statusLabel} />
                    </div>
                    <div className="flex flex-wrap items-center gap-3 text-xs text-slate-300">
                      <span className="inline-flex items-center gap-1">
                        <Thermometer className="w-3.5 h-3.5 text-amber-300" aria-hidden="true" />
                        {slot.temperatureC != null ? `${Math.round(slot.temperatureC)}°C` : '--'}
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <Wind className="w-3.5 h-3.5 text-cyan-300" aria-hidden="true" />
                        {slot.windSpeedKmh != null ? `${Math.round(slot.windSpeedKmh)} km/h` : '--'}
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <CloudRain className="w-3.5 h-3.5 text-sky-300" aria-hidden="true" />
                        {slot.rainProbabilityPercent ?? 0}%
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <Droplets className="w-3.5 h-3.5 text-indigo-300" aria-hidden="true" />
                        {slot.humidityPercent != null ? `${Math.round(slot.humidityPercent)}%` : '--'}
                      </span>
                    </div>
                    <p className="text-xs text-slate-300 leading-snug">
                      {(slot.reasons || []).join(' · ')}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      ) : null}
    </div>
  );
};

export default FarmerSprayWindow;
