import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { alertService } from '../../services/alertService';
import { SeverityBadge } from '../../components/VisualPickers';
import { SpeakButton } from '../../components/VoiceButtons';
import { useAccessibility } from '../../context/AccessibilityContext';
import { Bell, Check, ArrowRight, Eye, EyeOff } from 'lucide-react';

const FarmerAlerts = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const navigate = useNavigate();
  const { lowLiteracyMode } = useAccessibility();

  const [alertsData, setAlertsData] = useState(null);
  const [filter, setFilter] = useState('ALL');
  const [includeDismissed, setIncludeDismissed] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAlerts = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await alertService.getAlerts({ lang, includeDismissed });
      setAlertsData(res);
    } catch {
      setError(t('alertsPage.loadError'));
    } finally {
      setLoading(false);
    }
  }, [lang, includeDismissed, t]);

  useEffect(() => {
    loadAlerts();
  }, [loadAlerts]);

  const handleDismiss = async (alertKey) => {
    try {
      await alertService.dismissAlert(alertKey);
      window.dispatchEvent(new CustomEvent('agrinexus-alerts-updated'));
      await loadAlerts();
    } catch {
      setError(t('alertsPage.dismissError'));
    }
  };

  const alerts = (alertsData?.alerts || []).filter((item) =>
    filter === 'ALL' ? true : item.severity === filter
  );

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className={`font-bold text-white flex items-center gap-2 ${lowLiteracyMode ? 'text-2xl' : 'text-xl'}`}>
              <Bell className="w-6 h-6 text-amber-400" aria-hidden="true" />
              <span>{t('alertsPage.title')}</span>
            </h2>
            <p className="text-sm text-slate-300 mt-1">{t('alertsPage.subtitle')}</p>
          </div>

          <button
            type="button"
            onClick={() => setIncludeDismissed((prev) => !prev)}
            className="min-h-11 px-3.5 rounded-xl bg-slate-950 border border-slate-700 text-xs font-semibold text-slate-200 inline-flex items-center gap-2 self-start"
          >
            {includeDismissed ? <EyeOff className="w-4 h-4" aria-hidden="true" /> : <Eye className="w-4 h-4" aria-hidden="true" />}
            <span>{includeDismissed ? t('alertsPage.hideDismissed') : t('alertsPage.showDismissed')}</span>
          </button>
        </div>

        <div className="flex flex-wrap gap-2">
          {[
            { id: 'ALL', label: t('alertsPage.filterAll') },
            { id: 'RED', label: t('alertsPage.filterRed') },
            { id: 'YELLOW', label: t('alertsPage.filterYellow') },
            { id: 'GREEN', label: t('alertsPage.filterGreen') },
          ].map((btn) => (
            <button
              key={btn.id}
              type="button"
              onClick={() => setFilter(btn.id)}
              className={`min-h-11 px-3.5 rounded-xl border text-xs font-semibold transition-colors ${
                filter === btn.id
                  ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                  : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-800'
              }`}
            >
              {btn.label}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <div className="rounded-2xl bg-rose-950/60 border border-rose-700 p-4 text-sm text-rose-200">{error}</div>
      )}

      {loading ? (
        <div className="rounded-2xl bg-slate-900/80 border border-slate-800 p-6 text-sm text-slate-300">
          {t('common.loading')}
        </div>
      ) : alerts.length === 0 ? (
        <div className="rounded-3xl bg-slate-900/80 border border-dashed border-slate-700 p-8 text-center space-y-2">
          <Bell className="w-8 h-8 text-emerald-400 mx-auto" aria-hidden="true" />
          <p className="text-sm font-semibold text-white">{t('alertsPage.emptyTitle')}</p>
          <p className="text-xs text-slate-400">{t('alertsPage.emptyDesc')}</p>
        </div>
      ) : (
        <div className="space-y-3">
          {alerts.map((item) => (
            <div
              key={item.alertKey}
              className={`rounded-2xl border p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${
                item.dismissed
                  ? 'bg-slate-950/50 border-slate-800/70 opacity-70'
                  : 'bg-slate-900/85 border-slate-800'
              }`}
            >
              <div className="space-y-2 min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <SeverityBadge status={item.severity} label={item.severityLabel} />
                  <span className="text-xs font-semibold text-slate-400 uppercase">{item.source}</span>
                  {item.dueDate && (
                    <span className="text-xs text-slate-300 font-mono">{item.dueDate}</span>
                  )}
                </div>
                <h3 className={`font-bold text-white ${lowLiteracyMode ? 'text-lg' : 'text-base'}`}>
                  {item.title}
                </h3>
                <p className={`text-slate-300 ${lowLiteracyMode ? 'text-base' : 'text-sm'}`}>
                  {item.message}
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <SpeakButton text={`${item.severityLabel}. ${item.title}. ${item.message}`} />
                {item.actionRoute && (
                  <button
                    type="button"
                    onClick={() => navigate(item.actionRoute)}
                    className="min-h-11 px-3.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-white inline-flex items-center gap-1.5 border border-slate-700"
                  >
                    <span>{t('alertsPage.openAction')}</span>
                    <ArrowRight className="w-3.5 h-3.5" aria-hidden="true" />
                  </button>
                )}
                {!item.dismissed && (
                  <button
                    type="button"
                    onClick={() => handleDismiss(item.alertKey)}
                    className="min-h-11 px-3.5 rounded-xl bg-slate-950 hover:bg-slate-800 text-xs font-semibold text-emerald-300 border border-slate-700 inline-flex items-center gap-1.5"
                  >
                    <Check className="w-3.5 h-3.5" aria-hidden="true" />
                    <span>{t('alertsPage.dismissBtn')}</span>
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default FarmerAlerts;
