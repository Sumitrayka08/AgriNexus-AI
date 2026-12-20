import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { schemeService } from '../../services/schemeService';
import { SeverityBadge } from '../../components/VisualPickers';
import { SpeakButton } from '../../components/VoiceButtons';
import { useAccessibility } from '../../context/AccessibilityContext';
import { Award, ExternalLink, Info, IndianRupee, UserCheck } from 'lucide-react';

const FarmerSchemes = () => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = i18n.language || 'en';
  const { lowLiteracyMode } = useAccessibility();

  const [schemes, setSchemes] = useState([]);
  const [mspList, setMspList] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    Promise.all([
      schemeService.getMatchedSchemes(lang),
      schemeService.getMspPrices(),
    ])
      .then(([schemeRes, mspRes]) => {
        if (!active) return;
        setSchemes(schemeRes?.schemes || []);
        setMspList(Array.isArray(mspRes) ? mspRes : []);
      })
      .catch(() => {
        if (active) setError(t('schemesPage.loadError'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [lang, t]);

  const visibleSchemes = schemes.filter((s) => {
    if (filter === 'ELIGIBLE') return s.matchState === 'ELIGIBLE';
    if (filter === 'NEEDS_PROFILE') return s.matchState === 'NEEDS_PROFILE';
    return true;
  });

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className={`font-bold text-white flex items-center gap-2 ${lowLiteracyMode ? 'text-2xl' : 'text-xl'}`}>
              <Award className="w-6 h-6 text-emerald-400" aria-hidden="true" />
              <span>{t('schemesPage.title')}</span>
            </h2>
            <p className="text-sm text-slate-300 mt-1">{t('schemesPage.subtitle')}</p>
          </div>
          <button
            type="button"
            onClick={() => navigate('/farmer/profile')}
            className="min-h-11 px-4 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs font-semibold text-emerald-300 inline-flex items-center gap-2 self-start"
          >
            <UserCheck className="w-4 h-4" aria-hidden="true" />
            <span>{t('schemesPage.updateProfileBtn')}</span>
          </button>
        </div>

        <div className="rounded-2xl bg-amber-950/40 border border-amber-700/50 p-3.5 flex items-start gap-2.5 text-xs text-amber-100">
          <Info className="w-4 h-4 text-amber-300 shrink-0 mt-0.5" aria-hidden="true" />
          <span>{t('schemesPage.disclaimer')}</span>
        </div>

        <div className="flex flex-wrap gap-2">
          {[
            { id: 'ALL', label: t('schemesPage.filterAll') },
            { id: 'ELIGIBLE', label: t('schemesPage.filterEligible') },
            { id: 'NEEDS_PROFILE', label: t('schemesPage.filterNeedsProfile') },
          ].map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setFilter(tab.id)}
              className={`min-h-11 px-4 rounded-xl border text-xs font-semibold ${
                filter === tab.id
                  ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                  : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-800'
              }`}
            >
              {tab.label}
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
      ) : visibleSchemes.length === 0 ? (
        <div className="rounded-2xl bg-slate-900/80 border border-dashed border-slate-700 p-8 text-center text-sm text-slate-300">
          {t('schemesPage.emptySchemes')}
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {visibleSchemes.map((s) => {
            const matchBadgeStatus =
              s.matchState === 'ELIGIBLE' ? 'GREEN' : s.matchState === 'NEEDS_PROFILE' ? 'YELLOW' : 'RED';
            const matchBadgeLabel =
              s.matchState === 'ELIGIBLE'
                ? t('schemesPage.matchEligible')
                : s.matchState === 'NEEDS_PROFILE'
                ? t('schemesPage.matchNeedsProfile')
                : t('schemesPage.matchIneligible');

            return (
              <div
                key={s.id}
                className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 flex flex-col justify-between gap-4"
              >
                <div className="space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <SeverityBadge status={matchBadgeStatus} label={matchBadgeLabel} />
                      <SeverityBadge status={s.urgency} label={s.urgencyLabel} />
                      {s.isSample && (
                        <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-amber-950 text-amber-200 border border-amber-600/60">
                          {t('schemesPage.sampleBadge')}
                        </span>
                      )}
                    </div>
                    <SpeakButton text={`${s.name}. ${matchBadgeLabel}. ${s.benefitSummary}. ${(s.reasons || []).join(' ')}`} />
                  </div>

                  <h3 className={`font-bold text-white ${lowLiteracyMode ? 'text-lg' : 'text-base'}`}>{s.name}</h3>
                  <p className="text-sm text-slate-200 leading-relaxed">{s.benefitSummary}</p>

                  {s.reasons?.length > 0 && (
                    <ul className="text-xs text-slate-300 list-disc pl-4 space-y-1">
                      {s.reasons.map((r, i) => (
                        <li key={i}>{r}</li>
                      ))}
                    </ul>
                  )}

                  <div className="rounded-xl bg-slate-950/80 border border-slate-800 p-3 text-xs text-slate-300 space-y-1">
                    <p>{s.sourceNote}</p>
                    {s.lastVerifiedOn && (
                      <p className="text-slate-400">
                        {t('schemesPage.verifiedOn')}: {s.lastVerifiedOn}
                      </p>
                    )}
                  </div>
                </div>

                <div className="flex items-center justify-between gap-2 pt-3 border-t border-slate-800">
                  <span className="text-xs text-slate-400">
                    {s.state || 'ALL'} {s.deadlineDate ? `· ${s.deadlineDate}` : ''}
                  </span>
                  <a
                    href={s.officialUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="min-h-11 px-3.5 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/40 text-emerald-200 text-xs font-semibold inline-flex items-center gap-1.5"
                  >
                    <span>{t('schemesPage.officialPortal')}</span>
                    <ExternalLink className="w-3.5 h-3.5" aria-hidden="true" />
                  </a>
                </div>
              </div>
            );
          })}
        </div>
      )}

      <section className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 sm:p-6 space-y-4">
        <div className="flex items-center justify-between gap-3">
          <div>
            <h3 className="text-lg font-bold text-white flex items-center gap-2">
              <IndianRupee className="w-5 h-5 text-amber-400" aria-hidden="true" />
              <span>{t('schemesPage.mspTitle')}</span>
            </h3>
            <p className="text-xs text-slate-300 mt-0.5">{t('schemesPage.mspSubtitle')}</p>
          </div>
        </div>

        {mspList.length === 0 ? (
          <div className="rounded-2xl bg-slate-950/70 border border-dashed border-slate-700 p-5 text-sm text-slate-300 space-y-1">
            <p className="font-semibold text-amber-200">{t('schemesPage.mspEmptyTitle')}</p>
            <p className="text-xs text-slate-400">{t('schemesPage.mspEmptyDesc')}</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs text-slate-200">
              <thead className="border-b border-slate-800 text-slate-400 uppercase">
                <tr>
                  <th className="py-2 pr-4">{t('schemesPage.mspColCrop')}</th>
                  <th className="py-2 pr-4">{t('schemesPage.mspColSeason')}</th>
                  <th className="py-2 pr-4">{t('schemesPage.mspColYear')}</th>
                  <th className="py-2 pr-4">{t('schemesPage.mspColPrice')}</th>
                  <th className="py-2 pr-4">{t('schemesPage.mspColSource')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800">
                {mspList.map((m) => (
                  <tr key={m.id}>
                    <td className="py-2.5 pr-4 font-semibold text-white">{m.crop}</td>
                    <td className="py-2.5 pr-4">{m.season}</td>
                    <td className="py-2.5 pr-4">{m.marketingYear}</td>
                    <td className="py-2.5 pr-4 font-bold text-emerald-300">₹{m.pricePerQuintalInr}</td>
                    <td className="py-2.5 pr-4">
                      <a href={m.officialUrl} target="_blank" rel="noreferrer" className="text-cyan-300 underline">
                        {m.sourceNote}
                      </a>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
};

export default FarmerSchemes;
