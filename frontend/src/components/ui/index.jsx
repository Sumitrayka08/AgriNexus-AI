import React, { useEffect, useState } from 'react';
import { CheckCircle2, AlertTriangle, Ban, Info, X } from 'lucide-react';
import { useToast } from '../../context/ToastContext';

export const Button = ({
  variant = 'primary',
  size = 'md',
  className = '',
  type = 'button',
  children,
  ...rest
}) => {
  const variants = {
    primary: 'bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold shadow-lg shadow-emerald-950/30',
    secondary: 'bg-slate-800 hover:bg-slate-700 text-slate-100 border border-slate-700 font-semibold',
    outline: 'bg-transparent border border-slate-700 hover:border-emerald-500/60 text-slate-200 font-semibold',
    danger: 'bg-rose-600 hover:bg-rose-500 text-white font-semibold',
    ghost: 'bg-transparent hover:bg-slate-800/70 text-slate-200 font-medium',
  };
  const sizes = {
    sm: 'min-h-10 px-3 py-1.5 text-xs rounded-xl',
    md: 'min-h-11 px-4 py-2 text-sm rounded-xl',
    lg: 'min-h-12 px-5 py-2.5 text-base rounded-2xl',
  };

  return (
    <button
      type={type}
      className={`inline-flex items-center justify-center gap-2 transition-colors disabled:opacity-50 disabled:cursor-not-allowed ${variants[variant] || variants.primary} ${sizes[size] || sizes.md} ${className}`}
      {...rest}
    >
      {children}
    </button>
  );
};

export const Card = ({ interactive = false, className = '', children, ...rest }) => (
  <div
    className={`rounded-3xl border border-slate-800 bg-slate-900/85 p-5 ${interactive ? 'ui-card-interactive' : ''} ${className}`}
    {...rest}
  >
    {children}
  </div>
);

export const Badge = ({ variant = 'neutral', className = '', children }) => {
  const styles = {
    emerald: 'bg-emerald-950 text-emerald-300 border-emerald-700/60',
    amber: 'bg-amber-950 text-amber-200 border-amber-700/60',
    rose: 'bg-rose-950 text-rose-200 border-rose-700/60',
    sky: 'bg-sky-950 text-sky-300 border-sky-700/60',
    neutral: 'bg-slate-800 text-slate-200 border-slate-700',
  };
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold border ${styles[variant] || styles.neutral} ${className}`}>
      {children}
    </span>
  );
};

export const StatusPill = ({ status = 'NEUTRAL', label, pulseRed = false, className = '' }) => {
  const norm = String(status).toUpperCase();
  let cls = 'bg-slate-800 border-slate-700 text-slate-200';
  let Icon = Info;
  if (norm === 'GREEN' || norm === 'GOOD' || norm === 'ELIGIBLE' || norm === 'READY' || norm === 'ACTIVE') {
    cls = 'bg-emerald-950/90 border-emerald-600/70 text-emerald-200';
    Icon = CheckCircle2;
  } else if (norm === 'YELLOW' || norm === 'CAUTION' || norm === 'WARNING' || norm === 'WAKING') {
    cls = 'bg-amber-950/90 border-amber-500/70 text-amber-200';
    Icon = AlertTriangle;
  } else if (norm === 'RED' || norm === 'AVOID' || norm === 'URGENT' || norm === 'CRITICAL') {
    cls = `bg-rose-950/90 border-rose-500/70 text-rose-200 ${pulseRed ? 'urgent-pulse' : ''}`;
    Icon = Ban;
  }

  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border text-xs font-bold ${cls} ${className}`}>
      <Icon className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
      <span>{label}</span>
    </span>
  );
};

export const IconTile = ({ icon: Icon, title, subtitle, statusPill, accentClass = 'bg-emerald-500/15 text-emerald-300', children, onClick, className = '' }) => (
  <article
    onClick={onClick}
    className={`ui-card-interactive rounded-3xl border border-slate-800 bg-slate-900/85 hover:border-emerald-500/50 p-5 flex flex-col justify-between gap-4 ${onClick ? 'cursor-pointer' : ''} ${className}`}
  >
    <div className="flex items-start justify-between gap-3">
      {Icon && (
        <div className={`w-12 h-12 rounded-2xl flex items-center justify-center shrink-0 ${accentClass}`}>
          <Icon className="w-6 h-6" aria-hidden="true" />
        </div>
      )}
      {statusPill}
    </div>
    <div className="space-y-1">
      <h3 className="text-base font-bold text-white leading-snug">{title}</h3>
      {subtitle && <p className="text-xs text-slate-300 leading-relaxed">{subtitle}</p>}
    </div>
    {children}
  </article>
);

export const Skeleton = ({ className = 'h-4 w-full' }) => (
  <div aria-hidden="true" className={`ui-shimmer rounded-xl ${className}`} />
);

export const EmptyState = ({ icon: Icon, title, description, actionLabel, onAction }) => (
  <div className="text-center py-12 px-5 rounded-3xl border border-dashed border-slate-800 bg-slate-900/40 space-y-3">
    {Icon && <Icon className="w-11 h-11 text-slate-400 mx-auto" aria-hidden="true" />}
    <h3 className="text-lg font-bold text-white">{title}</h3>
    {description && <p className="text-sm text-slate-400 max-w-md mx-auto">{description}</p>}
    {actionLabel && onAction && (
      <div className="pt-1">
        <Button onClick={onAction} size="md">{actionLabel}</Button>
      </div>
    )}
  </div>
);

export const Modal = ({ open, onClose, title, closeLabel = 'Close', maxWidthClass = 'max-w-lg', children }) => {
  useEffect(() => {
    if (!open || typeof window === 'undefined') return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4" role="dialog" aria-modal="true" aria-label={title}>
      <div className={`w-full ${maxWidthClass} rounded-3xl bg-slate-900 border border-slate-800 p-6 space-y-4 max-h-[90vh] overflow-y-auto shadow-2xl`}>
        <div className="flex items-center justify-between gap-3">
          <h3 className="text-lg font-bold text-white">{title}</h3>
          {onClose && (
            <button
              type="button"
              onClick={onClose}
              aria-label={closeLabel}
              className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-xl text-slate-400 hover:text-white hover:bg-slate-800"
            >
              <X className="w-5 h-5" aria-hidden="true" />
            </button>
          )}
        </div>
        {children}
      </div>
    </div>
  );
};

export const Stepper = ({ steps = [], currentStep = 0 }) => (
  <ol className="flex flex-wrap items-center gap-2 sm:gap-4" aria-label="Steps">
    {steps.map((label, idx) => {
      const done = idx < currentStep;
      const active = idx === currentStep;
      return (
        <li key={label} className="flex items-center gap-2">
          <span
            className={`w-7 h-7 rounded-full inline-flex items-center justify-center text-xs font-bold border ${
              done
                ? 'bg-emerald-500 text-slate-950 border-emerald-400'
                : active
                ? 'bg-emerald-500/20 text-emerald-300 border-emerald-400'
                : 'bg-slate-900 text-slate-400 border-slate-700'
            }`}
          >
            {done ? '✓' : idx + 1}
          </span>
          <span className={`text-xs font-semibold ${active ? 'text-white' : 'text-slate-400'}`}>{label}</span>
          {idx < steps.length - 1 && <span aria-hidden="true" className="hidden sm:inline text-slate-600">→</span>}
        </li>
      );
    })}
  </ol>
);

export const Tabs = ({ tabs = [], activeId, onChange, ariaLabel = 'Tabs' }) => (
  <div role="tablist" aria-label={ariaLabel} className="flex flex-wrap gap-2">
    {tabs.map((tab) => {
      const selected = tab.id === activeId;
      return (
        <button
          key={tab.id}
          type="button"
          role="tab"
          aria-selected={selected}
          onClick={() => onChange(tab.id)}
          className={`min-h-11 px-4 rounded-xl text-xs font-bold border transition-colors ${
            selected
              ? 'bg-emerald-500 text-slate-950 border-emerald-400'
              : 'bg-slate-900 text-slate-200 border-slate-800 hover:border-slate-700'
          }`}
        >
          {tab.label}
        </button>
      );
    })}
  </div>
);

export const CountUpNumber = ({ value, durationMs = 450 }) => {
  const numeric = typeof value === 'number' && Number.isFinite(value) ? value : null;
  const [display, setDisplay] = useState(numeric ?? 0);

  useEffect(() => {
    if (numeric === null) return undefined;
    const reduced = typeof window !== 'undefined' && typeof window.matchMedia === 'function'
      && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced || numeric === 0 || durationMs <= 0) {
      setDisplay(numeric);
      return undefined;
    }
    let raf = 0;
    const start = performance.now();
    const tick = (now) => {
      const progress = Math.min(1, (now - start) / durationMs);
      setDisplay(Math.round(numeric * progress));
      if (progress < 1) raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [numeric, durationMs]);

  return numeric === null ? <>{value}</> : <>{display}</>;
};

export const Toast = { useToast };
