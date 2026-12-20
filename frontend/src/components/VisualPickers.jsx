import React from 'react';
import { useTranslation } from 'react-i18next';
import { CheckCircle2, AlertTriangle, Ban, Minus, Plus } from 'lucide-react';

export const VISUAL_CROPS = [
  { id: 'Rice', key: 'rice', emoji: '🌾' },
  { id: 'Wheat', key: 'wheat', emoji: '🌾' },
  { id: 'Cotton', key: 'cotton', emoji: '☁️' },
  { id: 'Maize', key: 'maize', emoji: '🌽' },
  { id: 'Tomato', key: 'tomato', emoji: '🍅' },
  { id: 'Potato', key: 'potato', emoji: '🥔' },
  { id: 'Chilli', key: 'chilli', emoji: '🌶️' },
  { id: 'Apple', key: 'apple', emoji: '🍎' },
  { id: 'Grape', key: 'grape', emoji: '🍇' },
  { id: 'Onion', key: 'onion', emoji: '🧅' },
];

export const CropIconPicker = ({ value, onChange, allowAll = false }) => {
  const { t } = useTranslation();
  const normalized = (value || '').trim().toLowerCase();

  return (
    <div className="flex flex-wrap gap-2" role="group" aria-label={t('accessibility.pickCrop')}>
      {allowAll && (
        <button
          type="button"
          onClick={() => onChange('')}
          className={`min-h-11 px-3.5 py-2 rounded-xl border text-xs font-semibold flex items-center gap-1.5 transition-all ${
            normalized === ''
              ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
              : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-900'
          }`}
        >
          <span aria-hidden="true">🌱</span>
          <span>{t('accessibility.allCrops')}</span>
        </button>
      )}
      {VISUAL_CROPS.map((item) => {
        const selected = normalized === item.id.toLowerCase();
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => onChange(item.id)}
            aria-pressed={selected}
            className={`min-h-11 px-3.5 py-2 rounded-xl border text-xs font-semibold flex items-center gap-1.5 transition-all ${
              selected
                ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200 ring-1 ring-emerald-400/40'
                : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-900'
            }`}
          >
            <span aria-hidden="true" className="text-base leading-none">{item.emoji}</span>
            <span>{t(`accessibility.crops.${item.key}`, item.id)}</span>
          </button>
        );
      })}
    </div>
  );
};

export const NumberStepper = ({
  id,
  label,
  value,
  onChange,
  min = 0,
  max = 10000,
  step = 1,
  unit = '',
}) => {
  const { t } = useTranslation();
  const numeric = Number(value) || 0;

  const adjust = (delta) => {
    const next = Math.min(max, Math.max(min, Number((numeric + delta).toFixed(2))));
    onChange(next);
  };

  return (
    <div>
      {label && (
        <label htmlFor={id} className="block text-xs font-medium text-slate-300 mb-1.5">
          {label} {unit ? `(${unit})` : ''}
        </label>
      )}
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => adjust(-step)}
          aria-label={`${t('accessibility.decrease')} ${label || ''}`}
          className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white shrink-0"
        >
          <Minus className="w-4 h-4" />
        </button>
        <input
          id={id}
          type="number"
          min={min}
          max={max}
          step={step}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          className="w-full min-h-11 bg-slate-950 border border-slate-800 rounded-xl px-3 text-center text-white font-semibold focus:outline-none focus:ring-2 focus:ring-emerald-500"
        />
        <button
          type="button"
          onClick={() => adjust(step)}
          aria-label={`${t('accessibility.increase')} ${label || ''}`}
          className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white shrink-0"
        >
          <Plus className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
};

export const SeverityBadge = ({ status, label }) => {
  const normalized = (status || 'YELLOW').toUpperCase();
  const styles = {
    GREEN: 'bg-emerald-950/90 text-emerald-200 border-emerald-600/60',
    YELLOW: 'bg-amber-950/90 text-amber-200 border-amber-500/60',
    RED: 'bg-rose-950/90 text-rose-200 border-rose-500/60',
  };
  const Icon = normalized === 'GREEN' ? CheckCircle2 : normalized === 'RED' ? Ban : AlertTriangle;

  return (
    <span
      className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold border ${
        styles[normalized] || styles.YELLOW
      }`}
    >
      <Icon className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
      <span>{label}</span>
    </span>
  );
};
