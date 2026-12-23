import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { alertService } from '../../services/alertService';
import { adviceService } from '../../services/adviceService';
import { farmService } from '../../services/farmService';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useAccessibility, useLongPressSpeak } from '../../context/AccessibilityContext';
import { SpeakButton } from '../../components/VoiceButtons';
import { SeverityBadge } from '../../components/VisualPickers';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { StatusPill } from '../../components/ui';
import FarmerOnboardingWizard, { shouldAutoShowOnboarding } from '../../components/FarmerOnboardingWizard';
import { speakText } from '../../utils/speech';
import { shareOrCopy } from '../../utils/share';
import {
  Camera,
  Wind,
  Droplets,
  Mic,
  Bell,
  LayoutDashboard,
  Volume2,
  ArrowRight,
  Sparkles,
  Sun,
  Award,
  ShieldCheck,
  Tractor,
  Share2,
  SlidersHorizontal,
} from 'lucide-react';

const TodayTile = ({ title, subtitle, speechText, badgeStatus, badgeLabel, icon, route, accentClass }) => {
  const navigate = useNavigate();
  const { lowLiteracyMode } = useAccessibility();
  const { handlers, consumeIfLongPressed } = useLongPressSpeak(speechText || `${title}. ${subtitle}`);
  const Icon = icon;

  return (
    <article
      {...handlers}
      className={`group rounded-3xl border border-slate-800 bg-slate-900/85 hover:bg-slate-900 hover:border-emerald-500/50 transition-all p-5 flex flex-col justify-between gap-4 ${
        lowLiteracyMode ? 'min-h-48 p-6' : 'min-h-40'
      }`}
    >
      <div className="flex items-start justify-between gap-3">
        <div className={`w-14 h-14 rounded-2xl flex items-center justify-center shrink-0 ${accentClass}`}>
          <Icon className="w-7 h-7" aria-hidden="true" />
        </div>
        <div className="flex items-center gap-2">
          {badgeStatus && badgeLabel && <SeverityBadge status={badgeStatus} label={badgeLabel} />}
          <SpeakButton text={speechText || `${title}. ${subtitle}`} />
        </div>
      </div>

      <button
        type="button"
        onClick={(e) => {
          if (consumeIfLongPressed(e)) return;
          navigate(route);
        }}
        className="w-full text-left flex-1 flex flex-col justify-between gap-3 rounded-2xl focus:outline-none focus:ring-2 focus:ring-emerald-400 p-1"
      >
        <div>
          <h3 className={`font-bold text-white group-hover:text-emerald-300 transition-colors ${lowLiteracyMode ? 'text-xl' : 'text-lg'}`}>
            {title}
          </h3>
          <p className={`text-slate-300 mt-1 leading-relaxed ${lowLiteracyMode ? 'text-base' : 'text-sm'}`}>
            {subtitle}
          </p>
        </div>

        <div className="flex items-center justify-between pt-2 border-t border-slate-800/80 text-xs font-semibold text-emerald-300 w-full">
          <span>{title}</span>
          <span className="inline-flex items-center gap-1 min-h-11 px-1">
            <ArrowRight className="w-4 h-4" aria-hidden="true" />
          </span>
        </div>
      </button>
    </article>
  );
};

const FarmerToday = () => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { showToast } = useToast();
  const lang = i18n.language || 'en';
  const { lowLiteracyMode, toggleLowLiteracyMode } = useAccessibility();

  const [brief, setBrief] = useState(null);
  const [sprayStrip, setSprayStrip] = useState([]);
  const [wizardOpen, setWizardOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadTodayData = React.useCallback(() => {
    let active = true;
    setLoading(true);
    Promise.all([
      alertService.getDailyBrief({ lang }),
      adviceService.getSprayWindow({ lang }).catch(() => null),
      farmService.getFarms({ page: 0, size: 1 }).catch(() => null),
    ])
      .then(([data, sprayData, farmsData]) => {
        if (!active) return;
        setBrief(data);
        const slots = Array.isArray(sprayData?.slots) ? sprayData.slots : Array.isArray(sprayData?.hourly) ? sprayData.hourly : [];
        setSprayStrip(slots.slice(0, 6));
        const hasFarmsArray = Array.isArray(farmsData?.content);
        const farmCount = farmsData?.totalElements ?? (hasFarmsArray ? farmsData.content.length : 1);
        if (hasFarmsArray && farmCount === 0 && shouldAutoShowOnboarding(user?.id || user?.email)) {
          setWizardOpen(true);
        }
        setError('');
      })
      .catch(() => {
        if (active) setError(t('today.loadError'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [lang, t, user?.id, user?.email]);

  useEffect(() => loadTodayData(), [loadTodayData]);

  const handlePlayBrief = () => {
    if (!brief?.spokenText) return;
    speakText({ text: brief.spokenText, lang });
  };

  const handleShareBrief = async () => {
    if (!brief?.spokenText) return;
    const outcome = await shareOrCopy({
      title: t('today.title'),
      text: `${brief.weatherLine || ''} ${brief.spokenText}`.trim(),
      url: `${window.location.origin}/farmer/today`,
    });
    if (outcome.status === 'shared' || outcome.status === 'copied') {
      showToast({ type: 'success', message: t('today.sharedToast') });
    }
  };

  const urgentCount = brief?.urgentAlertsCount ?? 0;
  const sprayStatus = brief?.sprayStatus || 'YELLOW';
  const sprayLabel =
    sprayStatus === 'GREEN'
      ? t('spray.statusGreen')
      : sprayStatus === 'RED'
      ? t('spray.statusRed')
      : t('spray.statusYellow');

  return (
    <div className="space-y-6">
      <section className="rounded-3xl bg-gradient-to-br from-emerald-950/80 via-slate-900 to-slate-950 border border-emerald-700/40 p-5 sm:p-7 space-y-4">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div className="space-y-1.5">
            <div className="inline-flex items-center gap-2 text-xs font-semibold text-emerald-300 bg-emerald-950/90 border border-emerald-700/50 px-3 py-1 rounded-full">
              <Sun className="w-3.5 h-3.5" aria-hidden="true" />
              <span>{t('today.badge')}</span>
            </div>
            <h2 className={`font-bold text-white tracking-tight ${lowLiteracyMode ? 'text-2xl sm:text-3xl' : 'text-xl sm:text-2xl'}`}>
              {t('today.title')}
            </h2>
            <p className="text-sm text-slate-300">{t('today.subtitle')}</p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={handlePlayBrief}
              disabled={!brief?.spokenText}
              className="min-h-12 px-5 py-3 rounded-2xl bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 text-slate-950 font-bold text-sm sm:text-base inline-flex items-center gap-2.5 shadow-lg shadow-emerald-950/60 disabled:opacity-50"
            >
              <Volume2 className="w-5 h-5 shrink-0" aria-hidden="true" />
              <span>{t('today.playBriefBtn')}</span>
            </button>

            <button
              type="button"
              onClick={toggleLowLiteracyMode}
              aria-pressed={lowLiteracyMode}
              className={`min-h-12 px-4 py-3 rounded-2xl border text-xs sm:text-sm font-semibold inline-flex items-center gap-2 transition-colors ${
                lowLiteracyMode
                  ? 'bg-amber-500/20 border-amber-400 text-amber-200'
                  : 'bg-slate-900 border-slate-700 text-slate-200 hover:bg-slate-800'
              }`}
            >
              <Sparkles className="w-4 h-4 shrink-0" aria-hidden="true" />
              <span>{lowLiteracyMode ? t('accessibility.simpleOn') : t('accessibility.simpleOff')}</span>
            </button>
            <button
              type="button"
              onClick={handleShareBrief}
              disabled={!brief?.spokenText}
              className="min-h-12 px-4 py-3 rounded-2xl border bg-slate-900 border-slate-700 text-slate-200 hover:bg-slate-800 text-xs sm:text-sm font-semibold inline-flex items-center gap-2 transition-colors disabled:opacity-50"
            >
              <Share2 className="w-4 h-4 text-emerald-400 shrink-0" aria-hidden="true" />
              <span>{t('today.shareBriefBtn')}</span>
            </button>

            <button
              type="button"
              onClick={() => setWizardOpen(true)}
              className="min-h-12 px-4 py-3 rounded-2xl border bg-slate-900 border-slate-700 text-slate-200 hover:bg-slate-800 text-xs sm:text-sm font-semibold inline-flex items-center gap-2 transition-colors"
            >
              <SlidersHorizontal className="w-4 h-4 text-cyan-400 shrink-0" aria-hidden="true" />
              <span>{t('onboarding.openBtn')}</span>
            </button>
          </div>
        </div>

        <FarmerOnboardingWizard
          open={wizardOpen}
          onClose={() => setWizardOpen(false)}
          onCompleted={() => loadTodayData()}
        />

        {loading ? (
          <SkeletonCardGrid count={3} columns="grid-cols-1 md:grid-cols-3" />
        ) : error ? (
          <div className="rounded-2xl bg-rose-950/50 border border-rose-700/60 p-4 text-sm text-rose-200">
            {error}
          </div>
        ) : brief ? (
          <div className="space-y-3">
            <div className="rounded-2xl bg-slate-950/75 border border-slate-800 p-4 space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-xs font-semibold uppercase tracking-wider text-emerald-300">
                  {t('today.briefHeading')}
                </p>
                <SpeakButton text={brief.spokenText} />
              </div>
              <p className={`text-slate-100 leading-relaxed ${lowLiteracyMode ? 'text-base sm:text-lg' : 'text-sm'}`}>
                {brief.spokenText}
              </p>
            </div>

            {sprayStrip.length > 0 && (
              <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2" aria-label={t('sidebar.sprayWindow')}>
                {sprayStrip.map((slot, idx) => {
                  const st = String(slot.status || 'YELLOW').toUpperCase();
                  const stLbl = st === 'GREEN' ? t('spray.statusGreen') : st === 'RED' ? t('spray.statusRed') : t('spray.statusYellow');
                  return (
                    <div key={`${slot.timeLabel || idx}`} className="rounded-2xl bg-slate-950/80 border border-slate-800 p-2.5 space-y-1.5">
                      <p className="text-[11px] font-semibold text-slate-300 truncate">{slot.timeLabel || slot.hourLabel || `+${idx * 3}h`}</p>
                      <StatusPill status={st} label={stLbl} pulseRed={st === 'RED'} className="text-[11px]" />
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        ) : null}

        {lowLiteracyMode && (
          <p className="text-xs text-amber-200/90">
            {t('accessibility.longPressTip')}
          </p>
        )}
      </section>

      <section aria-label={t('today.actionsLabel')} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        <TodayTile
          title={t('today.cards.scanTitle')}
          subtitle={t('today.cards.scanDesc')}
          speechText={`${t('today.cards.scanTitle')}. ${t('today.cards.scanDesc')}`}
          icon={Camera}
          route="/farmer/image-analysis"
          accentClass="bg-emerald-500/20 text-emerald-300 border border-emerald-500/30"
        />

        <TodayTile
          title={t('today.cards.sprayTitle')}
          subtitle={brief?.sprayLine || t('today.cards.sprayDesc')}
          speechText={`${t('today.cards.sprayTitle')}. ${brief?.sprayLine || t('today.cards.sprayDesc')}`}
          badgeStatus={sprayStatus}
          badgeLabel={sprayLabel}
          icon={Wind}
          route="/farmer/spray-window"
          accentClass="bg-cyan-500/20 text-cyan-300 border border-cyan-500/30"
        />

        <TodayTile
          title={t('today.cards.voiceTitle')}
          subtitle={t('today.cards.voiceDesc')}
          speechText={`${t('today.cards.voiceTitle')}. ${t('today.cards.voiceDesc')}`}
          icon={Mic}
          route="/farmer/voice"
          accentClass="bg-violet-500/20 text-violet-300 border border-violet-500/30"
        />

        <TodayTile
          title={t('today.cards.alertsTitle')}
          subtitle={brief?.alertsLine || t('today.cards.alertsDesc')}
          speechText={`${t('today.cards.alertsTitle')}. ${brief?.alertsLine || t('today.cards.alertsDesc')}`}
          badgeStatus={urgentCount > 0 ? 'RED' : 'GREEN'}
          badgeLabel={urgentCount > 0 ? t('today.urgentBadge', { count: urgentCount }) : t('today.allClearBadge')}
          icon={Bell}
          route="/farmer/alerts"
          accentClass="bg-amber-500/20 text-amber-300 border border-amber-500/30"
        />

        <TodayTile
          title={t('today.cards.waterTitle')}
          subtitle={brief?.weatherLine || t('today.cards.waterDesc')}
          speechText={`${t('today.cards.waterTitle')}. ${brief?.weatherLine || t('today.cards.waterDesc')}`}
          icon={Droplets}
          route="/farmer/irrigation"
          accentClass="bg-sky-500/20 text-sky-300 border border-sky-500/30"
        />

        <TodayTile
          title={t('today.cards.dashboardTitle')}
          subtitle={t('today.cards.dashboardDesc')}
          speechText={`${t('today.cards.dashboardTitle')}. ${t('today.cards.dashboardDesc')}`}
          icon={LayoutDashboard}
          route="/farmer/dashboard"
          accentClass="bg-slate-700/60 text-slate-200 border border-slate-600/50"
        />
      </section>

      <section className="flex flex-wrap gap-3" aria-label={t('today.actionsLabel')}>
        <button
          type="button"
          onClick={() => navigate('/farmer/schemes')}
          className="min-h-11 px-4 py-2.5 rounded-2xl bg-slate-900/90 hover:bg-slate-800 border border-emerald-700/40 text-sm font-semibold text-emerald-200 inline-flex items-center gap-2 transition-colors"
        >
          <Award className="w-4 h-4 shrink-0" aria-hidden="true" />
          <span>{t('sidebar.schemes')}</span>
          {brief?.upcomingSchemeCount > 0 && (
            <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-amber-400 text-slate-950">
              {brief.upcomingSchemeCount}
            </span>
          )}
        </button>

        <button
          type="button"
          onClick={() => navigate('/farmer/loss-report')}
          className="min-h-11 px-4 py-2.5 rounded-2xl bg-slate-900/90 hover:bg-slate-800 border border-cyan-700/40 text-sm font-semibold text-cyan-200 inline-flex items-center gap-2 transition-colors"
        >
          <ShieldCheck className="w-4 h-4 shrink-0" aria-hidden="true" />
          <span>{t('sidebar.lossReport')}</span>
        </button>

        <button
          type="button"
          onClick={() => navigate('/farmer/equipment')}
          className="min-h-11 px-4 py-2.5 rounded-2xl bg-slate-900/90 hover:bg-slate-800 border border-amber-700/40 text-sm font-semibold text-amber-200 inline-flex items-center gap-2 transition-colors"
        >
          <Tractor className="w-4 h-4 shrink-0" aria-hidden="true" />
          <span>{t('sidebar.equipment')}</span>
        </button>
      </section>

      {brief?.topAlerts?.length > 0 && (
        <section className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-3">
          <div className="flex items-center justify-between gap-3">
            <h3 className="text-base font-bold text-white flex items-center gap-2">
              <Bell className="w-4 h-4 text-amber-400" aria-hidden="true" />
              <span>{t('today.priorityAlerts')}</span>
            </h3>
            <button
              type="button"
              onClick={() => navigate('/farmer/alerts')}
              className="min-h-11 px-3 text-xs font-semibold text-emerald-300 hover:underline inline-flex items-center gap-1"
            >
              <span>{t('today.viewAllAlerts')}</span>
              <ArrowRight className="w-3.5 h-3.5" aria-hidden="true" />
            </button>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {brief.topAlerts.map((item) => (
              <div
                key={item.alertKey}
                className="rounded-2xl bg-slate-950/80 border border-slate-800 p-4 flex items-start justify-between gap-3"
              >
                <div className="space-y-1.5 min-w-0">
                  <SeverityBadge status={item.severity} label={item.severityLabel} />
                  <p className="text-sm font-semibold text-white">{item.title}</p>
                  <p className="text-xs text-slate-300">{item.message}</p>
                </div>
                <SpeakButton text={`${item.severityLabel}. ${item.title}. ${item.message}`} />
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};

export default FarmerToday;
