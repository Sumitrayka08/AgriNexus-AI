import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { lossReportService } from '../../services/lossReportService';
import { shareOrCopy } from '../../utils/share';
import { useToast } from '../../context/ToastContext';
import { ShieldCheck, ShieldAlert, Search, ArrowLeft, Share2 } from 'lucide-react';

const PublicVerifyReport = () => {
  const { reportId } = useParams();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [lookupId, setLookupId] = useState(reportId || '');
  const [result, setResult] = useState(null);
  const [notFound, setNotFound] = useState(false);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!reportId) return;
    let active = true;
    lossReportService
      .verifyPublicReport(reportId)
      .then((res) => {
        if (!active) return;
        setResult(res);
        setNotFound(false);
      })
      .catch(() => {
        if (!active) return;
        setResult(null);
        setNotFound(true);
      });
    return () => {
      active = false;
    };
  }, [reportId]);

  const handleSearch = (e) => {
    e.preventDefault();
    if (!lookupId.trim()) return;
    setLoading(true);
    navigate(`/verify/${encodeURIComponent(lookupId.trim())}`);
    setLoading(false);
  };

  return (
    <main className="min-h-screen bg-slate-950 text-slate-100 p-4 sm:p-8 flex items-center justify-center">
      <div className="w-full max-w-2xl rounded-3xl bg-slate-900/90 border border-slate-800 p-6 sm:p-8 space-y-6">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <ShieldCheck className="w-7 h-7 text-emerald-400" aria-hidden="true" />
            <div>
              <h1 className="text-xl font-bold text-white">{t('verifyPage.title')}</h1>
              <p className="text-xs text-slate-400">{t('verifyPage.subtitle')}</p>
            </div>
          </div>
          <Link to="/login" className="min-h-11 px-3 inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-300 hover:underline">
            <ArrowLeft className="w-3.5 h-3.5" aria-hidden="true" />
            <span>{t('verifyPage.backToApp')}</span>
          </Link>
        </div>

        <form onSubmit={handleSearch} className="flex flex-col sm:flex-row gap-2.5">
          <input
            type="text"
            value={lookupId}
            onChange={(e) => setLookupId(e.target.value)}
            placeholder={t('verifyPage.placeholder')}
            aria-label={t('verifyPage.placeholder')}
            className="flex-1 min-h-11 px-4 rounded-xl bg-slate-950 border border-slate-700 text-sm text-white font-mono"
          />
          <button
            type="submit"
            disabled={loading}
            className="min-h-11 px-5 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs inline-flex items-center justify-center gap-2"
          >
            <Search className="w-4 h-4" aria-hidden="true" />
            <span>{t('verifyPage.verifyBtn')}</span>
          </button>
        </form>

        {result && (
          <div className="rounded-2xl bg-emerald-950/35 border border-emerald-600/50 p-5 space-y-3">
            <div className="flex items-center gap-2 text-emerald-300 font-bold text-sm">
              <ShieldCheck className="w-5 h-5" aria-hidden="true" />
              <span>{t('verifyPage.verifiedBanner', { id: result.reportId })}</span>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div className="rounded-xl bg-slate-950/80 border border-slate-800 p-3">
                <p className="text-slate-400">{t('verifyPage.finalizedLabel')}</p>
                <p className="font-semibold text-white mt-0.5">{result.finalizedAtIst}</p>
              </div>
              <div className="rounded-xl bg-slate-950/80 border border-slate-800 p-3">
                <p className="text-slate-400">{t('verifyPage.photosLabel')}</p>
                <p className="font-semibold text-white mt-0.5">{result.photoCount}</p>
              </div>
            </div>
            <div className="rounded-xl bg-slate-950/80 border border-slate-800 p-3 text-xs">
              <p className="text-slate-400">{t('verifyPage.fingerprintLabel')}</p>
              <p className="font-mono text-emerald-300 break-all mt-1">{result.reportSha256}</p>
            </div>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <p className="text-xs text-slate-300 leading-relaxed flex-1">{result.notice}</p>
              <button
                type="button"
                onClick={async () => {
                  const outcome = await shareOrCopy({
                    title: result.reportId,
                    url: window.location.href,
                  });
                  if (outcome.status === 'shared' || outcome.status === 'copied') {
                    showToast({ type: 'success', message: t('lossPage.copiedToast') });
                  }
                }}
                className="min-h-11 px-3.5 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs font-semibold text-emerald-300 inline-flex items-center gap-1.5 shrink-0"
              >
                <Share2 className="w-4 h-4" aria-hidden="true" />
                <span>{t('verifyPage.shareBtn')}</span>
              </button>
            </div>
          </div>
        )}

        {notFound && (
          <div className="rounded-2xl bg-rose-950/40 border border-rose-700/60 p-4 flex items-start gap-2.5 text-xs text-rose-200">
            <ShieldAlert className="w-5 h-5 shrink-0" aria-hidden="true" />
            <span>{t('verifyPage.notFoundMsg')}</span>
          </div>
        )}
      </div>
    </main>
  );
};

export default PublicVerifyReport;
