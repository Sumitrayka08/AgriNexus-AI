import React, { useEffect, useState, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Activity,
  AlertCircle,
  CheckCircle2,
  ClipboardList,
  Database,
  RefreshCw,
  ThumbsDown,
  ThumbsUp,
} from 'lucide-react';
import { adminService } from '../../services/adminService';
import StatCard from '../../components/StatCard';

const formatDiseaseLabel = (name) => (name ? name.replace(/___/g, ' ').replace(/_/g, ' ') : '');

const AdminModelEvaluation = () => {
  const { t } = useTranslation();
  const [evaluation, setEvaluation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadEvaluation = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getModelEvaluation();
      setEvaluation(data);
    } catch (err) {
      setError(err.response?.data?.message || t('modelEval.loadError'));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const data = await adminService.getModelEvaluation();
        if (active) {
          setEvaluation(data);
        }
      } catch (err) {
        if (active) {
          setError(err.response?.data?.message || t('modelEval.loadError'));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    })();
    return () => {
      active = false;
    };
  }, [t]);

  const offline = evaluation?.offlineEvaluation;
  const offlineWithout = offline?.without_crop_filter;
  const offlineWith = offline?.with_crop_filter;
  const perClassEntries = Object.entries(
    offlineWith?.per_class || offlineWithout?.per_class || {}
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <Activity className="w-6 h-6 text-emerald-400" />
            <span>{t('modelEval.title')}</span>
          </h2>
          <p className="text-slate-400 text-sm mt-1">{t('modelEval.subtitle')}</p>
        </div>
        <button
          type="button"
          onClick={loadEvaluation}
          disabled={loading}
          className="inline-flex items-center gap-2 bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 px-4 py-2.5 rounded-xl text-sm font-semibold transition-all disabled:opacity-60"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          <span>{t('common.refresh')}</span>
        </button>
      </div>

      {error && (
        <div className="bg-red-500/10 border border-red-500/20 text-red-400 p-4 rounded-xl flex items-center gap-3 text-sm font-medium">
          <AlertCircle className="w-5 h-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          title={t('modelEval.totalFeedback')}
          value={loading ? '...' : (evaluation?.totalFeedback ?? 0)}
          icon={ClipboardList}
          color="purple"
          description={t('modelEval.totalFeedbackDesc')}
        />
        <StatCard
          title={t('modelEval.markedCorrect')}
          value={loading ? '...' : (evaluation?.correctCount ?? 0)}
          icon={ThumbsUp}
          color="emerald"
          description={t('modelEval.markedCorrectDesc')}
        />
        <StatCard
          title={t('modelEval.markedIncorrect')}
          value={loading ? '...' : (evaluation?.incorrectCount ?? 0)}
          icon={ThumbsDown}
          color="amber"
          description={t('modelEval.markedIncorrectDesc')}
        />
        <StatCard
          title={t('modelEval.agreementRate')}
          value={
            loading
              ? '...'
              : evaluation?.agreementRate != null
                ? `${Number(evaluation.agreementRate).toFixed(1)}%`
                : t('modelEval.noDataShort')
          }
          icon={CheckCircle2}
          color="blue"
          description={t('modelEval.agreementRateDesc')}
        />
      </div>

      <div className="bg-slate-900/80 rounded-3xl p-6 border border-slate-800 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <h3 className="text-lg font-bold text-white flex items-center gap-2">
              <Database className="w-5 h-5 text-blue-400" />
              <span>{t('modelEval.offlineSectionTitle')}</span>
            </h3>
            <p className="text-xs text-slate-400 mt-1">{t('modelEval.fieldVsLabNote')}</p>
          </div>
          {offline?.generated_at && (
            <span className="text-xs text-slate-400">
              {t('modelEval.generatedAt')}: {new Date(offline.generated_at).toLocaleString()}
            </span>
          )}
        </div>

        {!loading && (!evaluation?.offlineEvaluationAvailable || !offline) ? (
          <div className="bg-slate-950/60 border border-slate-800 rounded-2xl p-6 text-slate-300 space-y-2">
            <p className="font-semibold text-white">{t('modelEval.noOfflineTitle')}</p>
            <p className="text-sm text-slate-400">{t('modelEval.noOfflineBody')}</p>
            <code className="block text-xs bg-slate-900 border border-slate-800 rounded-lg px-3 py-2 text-emerald-300 overflow-x-auto">
              python evaluate.py --data eval_data --output model/evaluation_report.json
            </code>
          </div>
        ) : offline ? (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div className="bg-slate-950/60 border border-slate-800 rounded-2xl p-4">
                <p className="text-xs text-slate-400">{t('modelEval.imagesEvaluated')}</p>
                <p className="text-2xl font-bold text-white mt-1">{offline.image_count ?? 0}</p>
              </div>
              <div className="bg-slate-950/60 border border-slate-800 rounded-2xl p-4">
                <p className="text-xs text-slate-400">{t('modelEval.accuracyUnfiltered')}</p>
                <p className="text-2xl font-bold text-amber-400 mt-1">
                  {offlineWithout?.overall_accuracy != null
                    ? `${Number(offlineWithout.overall_accuracy).toFixed(2)}%`
                    : t('modelEval.noDataShort')}
                </p>
              </div>
              <div className="bg-slate-950/60 border border-slate-800 rounded-2xl p-4">
                <p className="text-xs text-slate-400">{t('modelEval.accuracyCropFiltered')}</p>
                <p className="text-2xl font-bold text-emerald-400 mt-1">
                  {offlineWith?.overall_accuracy != null
                    ? `${Number(offlineWith.overall_accuracy).toFixed(2)}%`
                    : t('modelEval.noDataShort')}
                </p>
              </div>
            </div>

            {perClassEntries.length > 0 && (
              <div className="overflow-x-auto border border-slate-800 rounded-2xl">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-950/80 text-slate-400 uppercase tracking-wider">
                    <tr>
                      <th className="px-4 py-3">{t('modelEval.classCol')}</th>
                      <th className="px-4 py-3">{t('modelEval.supportCol')}</th>
                      <th className="px-4 py-3">{t('modelEval.precisionCol')}</th>
                      <th className="px-4 py-3">{t('modelEval.recallCol')}</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800 text-slate-200">
                    {perClassEntries.map(([className, metrics]) => (
                      <tr key={className} className="hover:bg-slate-800/40">
                        <td className="px-4 py-2.5 font-medium">{formatDiseaseLabel(className)}</td>
                        <td className="px-4 py-2.5">{metrics.support ?? 0}</td>
                        <td className="px-4 py-2.5">
                          {metrics.precision != null ? `${Number(metrics.precision).toFixed(1)}%` : '—'}
                        </td>
                        <td className="px-4 py-2.5">
                          {metrics.recall != null ? `${Number(metrics.recall).toFixed(1)}%` : '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        ) : null}
      </div>

      <div className="bg-slate-900/80 rounded-3xl p-6 border border-slate-800 space-y-4">
        <h3 className="text-lg font-bold text-white flex items-center gap-2">
          <ClipboardList className="w-5 h-5 text-emerald-400" />
          <span>{t('modelEval.recentFeedbackTitle')}</span>
        </h3>

        {!loading && (!evaluation?.recentFeedback || evaluation.recentFeedback.length === 0) ? (
          <div className="bg-slate-950/60 border border-slate-800 rounded-2xl p-6 text-slate-400 text-sm">
            {t('modelEval.noFeedbackEmpty')}
          </div>
        ) : (
          <div className="overflow-x-auto border border-slate-800 rounded-2xl">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-950/80 text-slate-400 uppercase tracking-wider">
                <tr>
                  <th className="px-4 py-3">{t('modelEval.predictedCol')}</th>
                  <th className="px-4 py-3">{t('modelEval.selectedCropCol')}</th>
                  <th className="px-4 py-3">{t('modelEval.verdictCol')}</th>
                  <th className="px-4 py-3">{t('modelEval.actualDiseaseCol')}</th>
                  <th className="px-4 py-3">{t('modelEval.updatedAtCol')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800 text-slate-200">
                {(evaluation?.recentFeedback || []).map((row) => (
                  <tr key={row.id} className="hover:bg-slate-800/40">
                    <td className="px-4 py-2.5 font-medium">{formatDiseaseLabel(row.predictedDisease)}</td>
                    <td className="px-4 py-2.5">{row.selectedCrop || t('analysis.notSure')}</td>
                    <td className="px-4 py-2.5">
                      <span
                        className={`px-2 py-0.5 rounded-full font-semibold ${
                          row.isCorrect
                            ? 'bg-emerald-500/15 text-emerald-300'
                            : 'bg-amber-500/15 text-amber-300'
                        }`}
                      >
                        {row.isCorrect ? t('common.yes') : t('common.no')}
                      </span>
                    </td>
                    <td className="px-4 py-2.5">{row.actualDisease ? formatDiseaseLabel(row.actualDisease) : '—'}</td>
                    <td className="px-4 py-2.5 text-slate-400">
                      {row.updatedAt ? new Date(row.updatedAt).toLocaleString() : '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};

export default AdminModelEvaluation;
