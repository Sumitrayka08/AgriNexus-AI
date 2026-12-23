import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { imageAnalysisService } from '../../services/imageAnalysisService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SpeakButton } from '../../components/VoiceButtons';
import { formatDateTime, formatPercent } from '../../utils/formatters';
import { buildPlainScanExplanation } from '../../utils/scanExplain';
import { History, Camera, Search, FileDown, BarChart3, TrendingUp, AlertTriangle, FilterX } from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';

const FarmerHistory = () => {
  const { t, i18n } = useTranslation();
  const [history, setHistory] = useState([]);
  const [summary, setSummary] = useState({ totalAnalyses: 0, diseaseFrequency: [], confidenceTrend: [] });
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 10 });
  const [filters, setFilters] = useState({ disease: '', crop: '', from: '', to: '' });
  const [appliedFilters, setAppliedFilters] = useState({ disease: '', crop: '', from: '', to: '' });
  const [loading, setLoading] = useState(true);
  const [downloadingId, setDownloadingId] = useState(null);
  const [expandedExplainId, setExpandedExplainId] = useState(null);
  const [error, setError] = useState('');

  const fetchData = useCallback(async () => {
    setLoading(true);
    try {
      const [pageData, summaryData] = await Promise.all([
        imageAnalysisService.getHistory({ ...appliedFilters, lang: i18n.language || 'en', page, size: 10 }),
        imageAnalysisService.getHistorySummary(appliedFilters),
      ]);
      setHistory(pageData?.content || []);
      setPagination({
        totalPages: pageData?.totalPages || 0,
        totalElements: pageData?.totalElements || 0,
        size: pageData?.size || 10,
      });
      setSummary(summaryData || { totalAnalyses: 0, diseaseFrequency: [], confidenceTrend: [] });
    } catch {
      setError(t('history.loadError'));
    } finally {
      setLoading(false);
    }
  }, [page, appliedFilters, i18n.language, t]);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  const handleApplyFilters = (e) => {
    e.preventDefault();
    setPage(0);
    setAppliedFilters({ ...filters });
  };

  const handleClearFilters = () => {
    const empty = { disease: '', crop: '', from: '', to: '' };
    setFilters(empty);
    setAppliedFilters(empty);
    setPage(0);
  };

  const handleDownloadPdf = async (id) => {
    setDownloadingId(id);
    try {
      await imageAnalysisService.downloadReport(id);
    } catch {
      setError(t('history.pdfError'));
    } finally {
      setDownloadingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="bg-slate-900/80 p-6 rounded-3xl border border-slate-800 space-y-4">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <History className="w-6 h-6 text-purple-400" /> {t('history.title')}
          </h2>
          <p className="text-slate-400 text-sm mt-1">
            {t('history.subtitle')}
          </p>
        </div>

        <form onSubmit={handleApplyFilters} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-500 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={filters.disease}
              onChange={(e) => setFilters({ ...filters, disease: e.target.value })}
              placeholder={t('history.diseasePlaceholder')}
              className="pl-9 pr-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 w-full"
            />
          </div>

          <input
            type="text"
            value={filters.crop}
            onChange={(e) => setFilters({ ...filters, crop: e.target.value })}
            placeholder={t('history.cropPlaceholder')}
            className="px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 w-full"
          />

          <input
            type="date"
            value={filters.from}
            onChange={(e) => setFilters({ ...filters, from: e.target.value })}
            aria-label="From date"
            className="px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white focus:outline-none focus:ring-2 focus:ring-emerald-500 w-full"
          />

          <input
            type="date"
            value={filters.to}
            onChange={(e) => setFilters({ ...filters, to: e.target.value })}
            aria-label="To date"
            className="px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white focus:outline-none focus:ring-2 focus:ring-emerald-500 w-full"
          />

          <div className="flex items-center gap-2">
            <button
              type="submit"
              className="flex-1 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold rounded-xl py-2 px-3 text-xs transition-colors"
            >
              {t('history.filterBtn')}
            </button>
            <button
              type="button"
              onClick={handleClearFilters}
              className="p-2 bg-slate-800 hover:bg-slate-700 text-slate-300 rounded-xl border border-slate-700"
              title="Clear filters"
            >
              <FilterX className="w-4 h-4" />
            </button>
          </div>
        </form>
      </div>

      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {summary.totalAnalyses > 0 && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3">
            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
              <BarChart3 className="w-4 h-4 text-purple-400" /> {t('history.diseaseChart')}
            </h3>
            <div className="h-60 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={(summary.diseaseFrequency || []).slice(0, 6)}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="disease" tick={{ fill: '#94a3b8', fontSize: 10 }} interval={0} angle={-15} textAnchor="end" height={55} />
                  <YAxis allowDecimals={false} tick={{ fill: '#94a3b8', fontSize: 11 }} />
                  <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#fff', fontSize: 12 }} />
                  <Bar dataKey="count" fill="#a855f7" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3">
            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
              <TrendingUp className="w-4 h-4 text-emerald-400" /> {t('history.confidenceChart')}
            </h3>
            <div className="h-60 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={summary.confidenceTrend || []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="date" tick={{ fill: '#94a3b8', fontSize: 10 }} />
                  <YAxis domain={[0, 100]} tick={{ fill: '#94a3b8', fontSize: 11 }} />
                  <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#fff', fontSize: 12 }} />
                  <Line type="monotone" dataKey="confidence" stroke="#10b981" strokeWidth={2} dot={{ r: 3 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <div className="text-slate-400 text-sm p-6">{t('common.loading')}</div>
      ) : history.length === 0 ? (
        <div className="text-center py-12 bg-slate-900/40 rounded-2xl border border-dashed border-slate-800">
          <Camera className="w-12 h-12 text-slate-600 mx-auto mb-3" />
          <h3 className="text-lg font-semibold text-white">{t('history.emptyTitle')}</h3>
          <p className="text-slate-400 text-sm mt-1">{t('history.emptySubtitle')}</p>
        </div>
      ) : (
        <div className="space-y-4">
          {history.map((item) => (
            <div key={item.id} className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-800 pb-3">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <h3 className="text-base font-bold text-white">{item.disease?.replace(/_/g, ' ')}</h3>
                    {item.selectedCrop && (
                      <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold bg-emerald-950 text-emerald-300 border border-emerald-800/60">
                        {t('history.selectedCropBadge', { crop: item.selectedCrop })}
                      </span>
                    )}
                    {item.feedback && (
                      <span
                        className={`inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold border ${
                          item.feedback.isCorrect
                            ? 'bg-blue-950 text-blue-300 border-blue-800/60'
                            : 'bg-amber-950 text-amber-300 border-amber-800/60'
                        }`}
                      >
                        {item.feedback.isCorrect
                          ? t('history.feedbackCorrectBadge')
                          : t('history.feedbackIncorrectBadge')}
                      </span>
                    )}
                    {item.lowConfidence && (
                      <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] font-semibold bg-amber-950 text-amber-300 border border-amber-800/60">
                        <AlertTriangle className="w-3 h-3" /> {t('history.lowConfidenceBadge')}
                      </span>
                    )}
                    <button
                      type="button"
                      onClick={() => setExpandedExplainId((prev) => (prev === item.id ? null : item.id))}
                      className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-slate-950 text-emerald-300 border border-emerald-700/50 hover:bg-slate-800"
                    >
                      {t('analysis.explainBtn')}
                    </button>
                  </div>
                  <p className="text-xs text-slate-400 mt-0.5">{t('history.filePrefix')}: {item.imageName}</p>
                  {expandedExplainId === item.id && (
                    <div className="mt-2 rounded-xl bg-emerald-950/40 border border-emerald-700/50 p-3 flex items-start justify-between gap-2">
                      <p className="text-xs text-slate-200 leading-relaxed">
                        {buildPlainScanExplanation(item, t, i18n.language)}
                      </p>
                      <SpeakButton text={buildPlainScanExplanation(item, t, i18n.language)} />
                    </div>
                  )}
                </div>
                <div className="flex flex-wrap items-center gap-3">
                  <span className="px-3 py-1 bg-purple-950 text-purple-300 border border-purple-800/60 rounded-full font-bold text-xs">
                    {formatPercent(item.confidence, i18n.language)} {t('history.confidenceSuffix')}
                  </span>
                  <span className="text-xs text-slate-400">{formatDateTime(item.createdAt, i18n.language)}</span>
                  <button
                    type="button"
                    onClick={() => handleDownloadPdf(item.id)}
                    disabled={downloadingId === item.id}
                    className="inline-flex items-center gap-1.5 px-3 min-h-11 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 text-emerald-300 border border-emerald-700/50 text-xs font-semibold disabled:opacity-50"
                    title={t('analysis.pdfEnglishNote')}
                  >
                    <FileDown className="w-3.5 h-3.5" />
                    {downloadingId === item.id ? t('history.exporting') : t('history.pdfBtn')}
                  </button>
                </div>
              </div>

              <div className="flex flex-col md:flex-row gap-4">
                <div className="flex-1 space-y-2">
                  <p className="text-xs font-semibold text-slate-400 uppercase">{t('analysis.remedyTitle')}</p>
                  <p className="text-xs text-slate-300 bg-slate-950/60 p-3 rounded-xl border border-slate-800/80 leading-relaxed">
                    {item.recommendation}
                  </p>
                  {Array.isArray(item.topPredictions) && item.topPredictions.length > 0 && (
                    <div className="flex flex-wrap gap-2 pt-1">
                      {item.topPredictions.map((tp, idx) => (
                        <span key={tp.disease + idx} className="text-[11px] px-2.5 py-1 rounded-lg bg-slate-950 border border-slate-800 text-slate-300">
                          {idx + 1}. {tp.disease?.replace(/_/g, ' ')} ({formatPercent(tp.confidence, i18n.language)})
                        </span>
                      ))}
                    </div>
                  )}
                </div>
                {item.heatmapBase64 && (
                  <div className="w-full md:w-36 shrink-0 rounded-xl border border-purple-800/40 bg-slate-950 p-1.5 text-center">
                    <p className="text-[10px] text-purple-300 font-semibold uppercase mb-1">{t('history.gradcamLabel')}</p>
                    <img
                      src={`data:image/png;base64,${item.heatmapBase64}`}
                      alt="Grad-CAM heatmap"
                      className="w-full h-28 object-cover rounded-lg"
                    />
                  </div>
                )}
              </div>
            </div>
          ))}
          <PaginationControls
            page={page}
            totalPages={pagination.totalPages}
            totalElements={pagination.totalElements}
            size={pagination.size}
            onPageChange={setPage}
            itemLabel="scans"
          />
        </div>
      )}
    </div>
  );
};

export default FarmerHistory;
