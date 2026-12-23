import React from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Sprout, Wind, Truck } from 'lucide-react';
import { formatDate } from '../utils/formatters';

const STAGES = ['sowing', 'vegetative', 'flowering', 'harvest'];

function computeProgress(sowingDateStr, harvestDateStr) {
  if (!sowingDateStr || !harvestDateStr) return null;
  const start = new Date(`${sowingDateStr}T00:00:00+05:30`).getTime();
  const end = new Date(`${harvestDateStr}T00:00:00+05:30`).getTime();
  if (!Number.isFinite(start) || !Number.isFinite(end) || end <= start) return null;

  const now = Date.now();
  const ratio = Math.max(0, Math.min(1, (now - start) / (end - start)));
  const percent = Math.round(ratio * 100);
  const daysRemaining = Math.ceil((end - now) / (1000 * 60 * 60 * 24));

  let activeIdx = 0;
  if (ratio >= 0.8) activeIdx = 3;
  else if (ratio >= 0.5) activeIdx = 2;
  else if (ratio >= 0.2) activeIdx = 1;

  return { percent, daysRemaining, activeIdx };
}

const CropCalendar = ({ crops = [] }) => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';

  const scheduled = crops.filter((c) => c.sowingDate && c.expectedHarvestDate);
  if (scheduled.length === 0) return null;

  return (
    <section
      aria-label={t('cropCalendar.title')}
      className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4"
    >
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Sprout className="w-5 h-5 text-emerald-400" aria-hidden="true" />
            <span>{t('cropCalendar.title')}</span>
          </h3>
          <p className="text-xs text-slate-400 mt-0.5">{t('cropCalendar.subtitle')}</p>
        </div>
        <span className="text-[11px] font-medium px-2.5 py-1 rounded-full bg-slate-950 border border-slate-800 text-slate-300 self-start">
          {t('cropCalendar.genericTag')}
        </span>
      </div>

      <div className="space-y-4">
        {scheduled.slice(0, 6).map((crop) => {
          const progress = computeProgress(crop.sowingDate, crop.expectedHarvestDate);
          if (!progress) return null;
          const nearHarvest = progress.daysRemaining >= 0 && progress.daysRemaining <= 10;

          return (
            <div
              key={crop.id}
              className="rounded-2xl bg-slate-950/75 border border-slate-800 p-4 space-y-3"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <p className="text-sm font-bold text-white">
                    {crop.cropName}
                    {crop.farm?.farmName ? ` · ${crop.farm.farmName}` : ''}
                  </p>
                  <p className="text-xs text-slate-400">
                    {formatDate(crop.sowingDate, lang)} → {formatDate(crop.expectedHarvestDate, lang)}
                  </p>
                </div>
                <span
                  className={`text-xs font-semibold px-2.5 py-1 rounded-full border ${
                    progress.daysRemaining < 0
                      ? 'bg-slate-800 text-slate-300 border-slate-700'
                      : nearHarvest
                        ? 'bg-amber-950 text-amber-200 border-amber-700/60'
                        : 'bg-emerald-950 text-emerald-300 border-emerald-800/60'
                  }`}
                >
                  {progress.daysRemaining < 0
                    ? t('cropCalendar.pastHarvest')
                    : t('cropCalendar.daysLeft', { count: progress.daysRemaining })}
                </span>
              </div>

              <div className="grid grid-cols-4 gap-1.5">
                {STAGES.map((stageKey, idx) => {
                  const active = idx === progress.activeIdx;
                  const passed = idx < progress.activeIdx;
                  return (
                    <div
                      key={stageKey}
                      className={`rounded-xl px-2 py-2 text-center border text-[11px] font-semibold transition-colors ${
                        active
                          ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                          : passed
                            ? 'bg-slate-900 border-emerald-900/60 text-emerald-300/80'
                            : 'bg-slate-900/50 border-slate-800 text-slate-400'
                      }`}
                    >
                      {t(`cropCalendar.stages.${stageKey}`)}
                    </div>
                  );
                })}
              </div>

              <div className="w-full h-2 rounded-full bg-slate-900 overflow-hidden border border-slate-800">
                <div
                  className="h-full bg-gradient-to-r from-emerald-500 to-teal-400"
                  style={{ width: `${progress.percent}%` }}
                />
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                <span className="text-slate-400">
                  {t('cropCalendar.elapsedLabel', { percent: progress.percent })}
                </span>
                <div className="flex flex-wrap gap-2">
                  <Link
                    to="/farmer/spray-window"
                    className="inline-flex items-center gap-1 text-cyan-300 hover:underline font-medium"
                  >
                    <Wind className="w-3.5 h-3.5" aria-hidden="true" />
                    <span>{t('cropCalendar.checkSprayLink')}</span>
                  </Link>
                  {nearHarvest && (
                    <Link
                      to="/farmer/equipment"
                      className="inline-flex items-center gap-1 text-amber-300 hover:underline font-medium"
                    >
                      <Truck className="w-3.5 h-3.5" aria-hidden="true" />
                      <span>{t('cropCalendar.poolLink')}</span>
                    </Link>
                  )}
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};

export default CropCalendar;
