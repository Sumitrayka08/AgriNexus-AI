import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { imageAnalysisService } from '../../services/imageAnalysisService';
import Alert from '../../components/Alert';
import { SpeakButton } from '../../components/VoiceButtons';
import { formatDateTime } from '../../utils/formatters';
import { buildPlainScanExplanation } from '../../utils/scanExplain';
import {
  QUEUE_CHANGED_EVENT,
  enqueueOfflineScan,
  listOfflineScans,
  syncOfflineScans,
} from '../../utils/offlineQueue';
import {
  Camera,
  UploadCloud,
  ShieldAlert,
  Sparkles,
  Image as ImageIcon,
  AlertTriangle,
  BarChart3,
  FileDown,
  RefreshCw,
  Clock,
  ThumbsUp,
  ThumbsDown,
  CheckCircle2,
  WifiOff,
} from 'lucide-react';

const AUTO_RETRY_DELAY_SECONDS = 20;
const MAX_AUTO_RETRIES = 3;

const FarmerImageAnalysis = () => {
  const { t, i18n } = useTranslation();
  const [file, setFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState('');
  const [includeGradcam, setIncludeGradcam] = useState(true);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [wakingUp, setWakingUp] = useState(null);
  const [aiStatus, setAiStatus] = useState('checking'); // 'checking' | 'ready' | 'warming'
  const [crops, setCrops] = useState([]);
  const [selectedCrop, setSelectedCrop] = useState('');
  const [showPlainExplain, setShowPlainExplain] = useState(false);
  const [feedbackVerdict, setFeedbackVerdict] = useState(null);
  const [actualDisease, setActualDisease] = useState('');
  const [feedbackSaving, setFeedbackSaving] = useState(false);
  const [feedbackSaved, setFeedbackSaved] = useState(false);
  const [feedbackError, setFeedbackError] = useState('');
  const [isOnline, setIsOnline] = useState(
    typeof navigator !== 'undefined' ? navigator.onLine !== false : true
  );
  const [queuedScans, setQueuedScans] = useState([]);
  const [offlineNotice, setOfflineNotice] = useState('');
  const [syncingQueue, setSyncingQueue] = useState(false);

  const runAnalysisRef = useRef(null);

  useEffect(() => {
    let active = true;
    const refreshQueued = async () => {
      try {
        const items = await listOfflineScans();
        if (active) setQueuedScans(items);
      } catch {
        // Ignore IndexedDB unavailability
      }
    };
    refreshQueued();

    const handleOnline = () => {
      if (active) setIsOnline(true);
    };
    const handleOffline = () => {
      if (active) setIsOnline(false);
    };
    const handleQueueChange = () => {
      refreshQueued();
    };

    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    window.addEventListener(QUEUE_CHANGED_EVENT, handleQueueChange);
    return () => {
      active = false;
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
      window.removeEventListener(QUEUE_CHANGED_EVENT, handleQueueChange);
    };
  }, []);

  useEffect(() => {
    let active = true;
    let pollTimer = null;
    let polls = 0;

    const checkWarmup = async () => {
      if (typeof imageAnalysisService.warmup !== 'function') {
        if (active) setAiStatus('ready');
        return;
      }
      try {
        const res = await imageAnalysisService.warmup();
        if (!active) return;
        const nextState = res?.state === 'ready' ? 'ready' : 'warming';
        setAiStatus(nextState);
        if (nextState === 'warming' && polls < 3) {
          polls += 1;
          pollTimer = window.setTimeout(checkWarmup, AUTO_RETRY_DELAY_SECONDS * 1000);
        }
      } catch {
        if (active) setAiStatus('warming');
      }
    };

    checkWarmup();

    const loadCrops = async () => {
      if (typeof imageAnalysisService.getCrops !== 'function') return;
      try {
        const res = await imageAnalysisService.getCrops();
        if (active && Array.isArray(res?.crops)) {
          setCrops(res.crops);
        }
      } catch {
        // Keep "Not sure" default if crop catalog fails to load
      }
    };
    loadCrops();

    return () => {
      active = false;
      if (pollTimer) {
        window.clearTimeout(pollTimer);
      }
    };
  }, []);

  const handleFileChange = (e) => {
    const selectedFile = e.target.files[0];
    if (!selectedFile) return;

    if (!selectedFile.type.startsWith('image/')) {
      setError(t('analysis.invalidTypeError'));
      return;
    }

    if (selectedFile.size > 5 * 1024 * 1024) {
      setError(t('analysis.maxSizeError'));
      return;
    }

    setError('');
    setWakingUp(null);
    setFile(selectedFile);
    setPreviewUrl(URL.createObjectURL(selectedFile));
    setResult(null);
    setFeedbackVerdict(null);
    setActualDisease('');
    setFeedbackSaved(false);
    setFeedbackError('');
  };

  const runAnalysis = useCallback(async (currentAttempt = 0) => {
    if (!file) {
      setError(t('analysis.missingFileError'));
      return;
    }

    setError('');
    setWakingUp(null);
    setLoading(true);

    try {
      const response = await imageAnalysisService.analyzeImage(file, {
        gradcam: includeGradcam,
        crop: selectedCrop,
      });
      setResult(response);
      setFeedbackVerdict(response?.feedback ? Boolean(response.feedback.isCorrect) : null);
      setActualDisease(response?.feedback?.actualDisease || '');
      setFeedbackSaved(Boolean(response?.feedback));
      setFeedbackError('');
      setWakingUp(null);
      setAiStatus('ready');
    } catch (err) {
      if (err.response?.status === 503) {
        setAiStatus('warming');
        const message = err.response?.data?.message || t('analysis.wakingUpBody');
        if (currentAttempt < MAX_AUTO_RETRIES) {
          const nextAttempt = currentAttempt + 1;
          setWakingUp({
            message,
            attempt: nextAttempt,
            secondsLeft: AUTO_RETRY_DELAY_SECONDS,
            autoScheduled: true,
          });
        } else {
          setWakingUp({
            message,
            attempt: MAX_AUTO_RETRIES,
            secondsLeft: 0,
            autoScheduled: false,
          });
        }
      } else {
        setError(err.response?.data?.message || err.message || t('analysis.failedError'));
      }
    } finally {
      setLoading(false);
    }
  }, [file, includeGradcam, selectedCrop, t]);

  useEffect(() => {
    runAnalysisRef.current = runAnalysis;
  }, [runAnalysis]);

  useEffect(() => {
    if (!wakingUp?.autoScheduled) {
      return undefined;
    }

    const attemptToRun = wakingUp.attempt;
    const retryTimer = window.setTimeout(() => {
      runAnalysisRef.current?.(attemptToRun);
    }, AUTO_RETRY_DELAY_SECONDS * 1000);

    const countdownInterval = window.setInterval(() => {
      setWakingUp((prev) =>
        prev && prev.autoScheduled && prev.secondsLeft > 0
          ? { ...prev, secondsLeft: prev.secondsLeft - 1 }
          : prev
      );
    }, 1000);

    return () => {
      window.clearTimeout(retryTimer);
      window.clearInterval(countdownInterval);
    };
  }, [wakingUp?.autoScheduled, wakingUp?.attempt]);

  const handleQueueOffline = useCallback(async () => {
    if (!file) {
      setError(t('analysis.missingFileError'));
      return;
    }
    try {
      await enqueueOfflineScan({
        file,
        crop: selectedCrop,
        gradcam: includeGradcam,
      });
      setError('');
      setWakingUp(null);
      setOfflineNotice(t('pwa.savedOfflineConfirm', { name: file.name }));
    } catch {
      setError(t('analysis.failedError'));
    }
  }, [file, includeGradcam, selectedCrop, t]);

  const handleSyncQueuedNow = useCallback(async () => {
    if (syncingQueue || !isOnline) return;
    setSyncingQueue(true);
    try {
      const { syncedResults, failedCount } = await syncOfflineScans(
        imageAnalysisService.analyzeImage
      );
      if (syncedResults.length > 0) {
        const latest = syncedResults[syncedResults.length - 1].result;
        setResult(latest);
        setOfflineNotice(t('pwa.syncedSuccess', { count: syncedResults.length }));
      } else if (failedCount > 0) {
        setError(t('pwa.syncPartial', { synced: 0, failed: failedCount }));
      }
    } finally {
      setSyncingQueue(false);
    }
  }, [isOnline, syncingQueue, t]);

  const handleAnalyze = (e) => {
    e.preventDefault();
    if (!isOnline || (typeof navigator !== 'undefined' && navigator.onLine === false)) {
      handleQueueOffline();
      return;
    }
    runAnalysis(0);
  };

  const handleTryAgainNow = () => {
    runAnalysis(0);
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div className="bg-gradient-to-r from-purple-950/70 to-slate-900/80 p-6 rounded-3xl border border-purple-900/50 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <Camera className="w-6 h-6 text-purple-400" /> {t('analysis.title')}
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('analysis.subtitle')}</p>
        </div>
        <span
          data-testid="ai-warmup-chip"
          className={`inline-flex items-center gap-2 px-3 py-1.5 rounded-full text-xs font-semibold border shrink-0 w-max ${
            aiStatus === 'ready'
              ? 'bg-emerald-950/80 text-emerald-300 border-emerald-700/60'
              : 'bg-amber-950/80 text-amber-300 border-amber-700/60'
          }`}
        >
          <span
            className={`w-2 h-2 rounded-full ${
              aiStatus === 'ready' ? 'bg-emerald-400' : 'bg-amber-400 animate-pulse'
            }`}
          />
          {aiStatus === 'ready'
            ? t('analysis.aiStatusReady')
            : aiStatus === 'warming'
              ? t('analysis.aiStatusWarming')
              : t('analysis.aiStatusChecking')}
        </span>
      </div>

      {offlineNotice && (
        <Alert type="success" message={offlineNotice} onClose={() => setOfflineNotice('')} />
      )}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {wakingUp && (
        <div
          role="status"
          aria-live="polite"
          className="rounded-2xl border border-amber-500/40 bg-amber-950/35 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
        >
          <div className="flex items-start gap-3">
            <Clock className="w-5 h-5 text-amber-400 shrink-0 mt-0.5" />
            <div className="space-y-1">
              <h3 className="text-sm font-bold text-amber-200">{t('analysis.wakingUpTitle')}</h3>
              <p className="text-xs text-amber-100/90">{wakingUp.message}</p>
              <p className="text-[11px] text-amber-300/80">
                {wakingUp.autoScheduled
                  ? t('analysis.wakingUpAutoRetry', {
                      seconds: wakingUp.secondsLeft,
                      attempt: wakingUp.attempt,
                      max: MAX_AUTO_RETRIES,
                    })
                  : t('analysis.wakingUpManualHint')}
              </p>
            </div>
          </div>

          <button
            type="button"
            disabled={loading}
            onClick={handleTryAgainNow}
            className="inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 font-semibold text-xs shrink-0 transition-colors disabled:opacity-50"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>{t('analysis.tryAgainBtn')}</span>
          </button>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <form onSubmit={handleAnalyze} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-4">
          <label htmlFor="leaf-file-upload" className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">{t('analysis.uploadLabel')}</label>

          <div className="border-2 border-dashed border-slate-800 hover:border-emerald-500/50 rounded-2xl p-6 text-center cursor-pointer transition-all bg-slate-950/60 relative">
            <input
              id="leaf-file-upload"
              aria-label={t('analysis.uploadLabel')}
              type="file"
              accept="image/*"
              onChange={handleFileChange}
              className="absolute inset-0 opacity-0 cursor-pointer w-full h-full"
            />
            {previewUrl ? (
              <div className="space-y-2">
                <img src={previewUrl} alt="Crop Preview" className="max-h-48 rounded-xl mx-auto shadow-md object-cover" />
                <p className="text-xs text-slate-400 font-medium truncate">{file?.name}</p>
              </div>
            ) : (
              <div className="space-y-2 py-4">
                <UploadCloud className="w-10 h-10 text-emerald-400 mx-auto" />
                <p className="text-sm font-semibold text-white">{t('analysis.dropPrompt')}</p>
                <p className="text-xs text-slate-400">{t('analysis.dropHint')}</p>
              </div>
            )}
          </div>

          <div className="space-y-1.5">
            <label htmlFor="crop-select" className="block text-xs font-semibold text-slate-300 uppercase tracking-wider">
              {t('analysis.cropSelectLabel')}
            </label>
            <select
              id="crop-select"
              value={selectedCrop}
              onChange={(e) => setSelectedCrop(e.target.value)}
              className="w-full rounded-xl border border-slate-800 bg-slate-950/80 px-3.5 py-2.5 text-sm text-slate-100 focus:border-emerald-500 focus:outline-none"
            >
              <option value="">{t('analysis.notSure')}</option>
              {crops.map((cropName) => (
                <option key={cropName} value={cropName}>
                  {cropName}
                </option>
              ))}
            </select>
          </div>

          <label className="flex items-center gap-2.5 text-xs text-slate-300 cursor-pointer select-none bg-slate-950/60 border border-slate-800 rounded-xl px-3.5 py-2.5">
            <input
              type="checkbox"
              checked={includeGradcam}
              onChange={(e) => setIncludeGradcam(e.target.checked)}
              className="rounded border-slate-700 bg-slate-900 text-emerald-500 focus:ring-emerald-500"
            />
            <span>{t('analysis.gradcamToggle')}</span>
          </label>

          <button
            type="submit"
            disabled={!file || loading}
            className="w-full flex justify-center items-center gap-2 min-h-11 px-4 border border-transparent rounded-xl text-sm font-semibold text-slate-950 bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 shadow-lg shadow-emerald-950 transition-all disabled:opacity-50"
          >
            {loading ? (
              t('analysis.analyzing')
            ) : !isOnline ? (
              <>
                <WifiOff className="w-4 h-4" />
                <span>{t('pwa.saveOfflineBtn')}</span>
              </>
            ) : (
              <>
                <span>{t('analysis.analyzeBtn')}</span>
                <Sparkles className="w-4 h-4" />
              </>
            )}
          </button>

          {file && !isOnline && (
            <p className="text-xs text-amber-300 bg-amber-950/40 border border-amber-800/50 rounded-xl p-3">
              {t('pwa.offlineAnalyzeOffer')}
            </p>
          )}
        </form>

        <div>
          {result ? (
            <div className="bg-slate-900/90 rounded-2xl p-6 border border-emerald-500/40 shadow-xl space-y-4">
              {result.lowConfidence && (
                <div className="flex items-start gap-2.5 rounded-xl border border-amber-500/50 bg-amber-950/40 p-3 text-xs text-amber-200">
                  <AlertTriangle className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
                  <div>
                    <p className="font-semibold text-amber-300">{t('analysis.lowConfidenceTitle')}</p>
                    <p className="text-amber-200/80 mt-0.5">
                      {t('analysis.lowConfidenceBody')}
                    </p>
                  </div>
                </div>
              )}

              {(previewUrl || result.heatmapBase64) && (
                <div className={`grid gap-3 ${previewUrl && result.heatmapBase64 ? 'grid-cols-1 sm:grid-cols-2' : 'grid-cols-1'}`}>
                  {previewUrl && (
                    <div className="rounded-xl overflow-hidden border border-slate-800 bg-slate-950 p-2">
                      <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400 mb-1.5">{t('analysis.originalLeaf')}</p>
                      <img src={previewUrl} alt="Analyzed Leaf" className="w-full max-h-44 object-cover rounded-lg" />
                    </div>
                  )}
                  {result.heatmapBase64 && (
                    <div className="rounded-xl overflow-hidden border border-purple-800/50 bg-slate-950 p-2">
                      <p className="text-[10px] font-semibold uppercase tracking-wider text-purple-300 mb-1.5">{t('analysis.gradcamHeatmap')}</p>
                      <img
                        src={`data:image/png;base64,${result.heatmapBase64}`}
                        alt="Grad-CAM Attention Heatmap"
                        className="w-full max-h-44 object-cover rounded-lg"
                      />
                    </div>
                  )}
                </div>
              )}

              <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                <div>
                  <span className="text-xs font-semibold text-purple-400 uppercase tracking-wider">{t('analysis.detectedCondition')}</span>
                  <h3 className="text-xl font-bold text-white mt-1">
                    {result.disease?.replace(/_/g, ' ')}
                  </h3>
                  {result.selectedCrop && (
                    <div className="flex flex-wrap items-center gap-2 mt-2">
                      <span className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-emerald-950 text-emerald-300 border border-emerald-800/60">
                        {t('analysis.selectedCropBadge', { crop: result.selectedCrop })}
                      </span>
                      {result.cropFilterApplied === true && (
                        <span className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-blue-950 text-blue-300 border border-blue-800/60">
                          {t('analysis.cropFilterApplied')}
                        </span>
                      )}
                    </div>
                  )}
                </div>
                {result.confidence != null && (
                  <span className={`px-3 py-1 border rounded-full font-bold text-xs ${
                    result.lowConfidence
                      ? 'bg-amber-950 text-amber-300 border-amber-700/60'
                      : 'bg-emerald-950 text-emerald-400 border-emerald-800/60'
                  }`}>
                    {Number(result.confidence).toFixed(1)}%
                  </span>
                )}
              </div>

              {Array.isArray(result.topPredictions) && result.topPredictions.length > 0 && (
                <div className="space-y-2">
                  <h4 className="font-semibold text-slate-300 text-xs uppercase flex items-center gap-1.5">
                    <BarChart3 className="w-4 h-4 text-purple-400" /> {t('analysis.top3Title')}
                  </h4>
                  <div className="space-y-2 bg-slate-950/70 p-3 rounded-xl border border-slate-800">
                    {result.topPredictions.map((pred, idx) => (
                      <div key={pred.disease + idx} className="space-y-1">
                        <div className="flex items-center justify-between text-xs">
                          <span className="text-slate-200 font-medium truncate pr-2">
                            {idx + 1}. {pred.disease?.replace(/_/g, ' ')}
                          </span>
                          <span className="text-slate-400 font-semibold shrink-0">
                            {Number(pred.confidence).toFixed(1)}%
                          </span>
                        </div>
                        <div className="h-1.5 w-full rounded-full bg-slate-800 overflow-hidden">
                          <div
                            className={`h-full rounded-full ${idx === 0 ? 'bg-emerald-400' : 'bg-purple-400/70'}`}
                            style={{ width: `${Math.min(100, Math.max(0, Number(pred.confidence) || 0))}%` }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div>
                <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
                  <h4 className="font-semibold text-slate-300 text-xs uppercase flex items-center gap-1.5">
                    <ShieldAlert className="w-4 h-4 text-emerald-400" /> {t('analysis.remedyTitle')}
                  </h4>
                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setShowPlainExplain((prev) => !prev)}
                      className="min-h-9 px-3 rounded-lg bg-slate-950 hover:bg-slate-800 border border-emerald-700/50 text-xs font-semibold text-emerald-300"
                    >
                      {t('analysis.explainBtn')}
                    </button>
                    <SpeakButton text={result.recommendation} />
                  </div>
                </div>
                <p className="text-xs text-slate-300 bg-slate-950/80 p-3.5 rounded-xl border border-slate-800 leading-relaxed">
                  {result.recommendation}
                </p>
                {showPlainExplain && (
                  <div className="mt-2.5 rounded-xl bg-emerald-950/40 border border-emerald-700/50 p-3.5 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-emerald-300">{t('analysis.explainTitle')}</span>
                      <SpeakButton text={buildPlainScanExplanation(result, t, i18n.language)} />
                    </div>
                    <p className="text-xs text-slate-200 leading-relaxed">
                      {buildPlainScanExplanation(result, t, i18n.language)}
                    </p>
                  </div>
                )}
              </div>

              {result.id && (
                <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-4 space-y-3">
                  <div>
                    <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-200">
                      {t('analysis.feedbackTitle')}
                    </h4>
                    <p className="text-xs text-slate-400 mt-0.5">{t('analysis.feedbackPrompt')}</p>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setFeedbackVerdict(true);
                        setFeedbackSaved(false);
                        setFeedbackError('');
                      }}
                      className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors ${
                        feedbackVerdict === true
                          ? 'bg-emerald-500/20 border-emerald-500 text-emerald-200'
                          : 'bg-slate-900 border-slate-700 text-slate-300 hover:border-slate-500'
                      }`}
                    >
                      <ThumbsUp className="w-3.5 h-3.5" />
                      <span>{t('analysis.feedbackYes')}</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setFeedbackVerdict(false);
                        setFeedbackSaved(false);
                        setFeedbackError('');
                      }}
                      className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors ${
                        feedbackVerdict === false
                          ? 'bg-amber-500/20 border-amber-500 text-amber-200'
                          : 'bg-slate-900 border-slate-700 text-slate-300 hover:border-slate-500'
                      }`}
                    >
                      <ThumbsDown className="w-3.5 h-3.5" />
                      <span>{t('analysis.feedbackNo')}</span>
                    </button>
                  </div>

                  {feedbackVerdict === false && (
                    <div className="space-y-1">
                      <label htmlFor="actual-disease-input" className="block text-xs text-slate-300">
                        {t('analysis.actualDiseaseLabel')}
                      </label>
                      <input
                        id="actual-disease-input"
                        type="text"
                        value={actualDisease}
                        onChange={(e) => {
                          setActualDisease(e.target.value);
                          setFeedbackSaved(false);
                        }}
                        placeholder={t('analysis.actualDiseasePlaceholder')}
                        className="w-full rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-slate-100 focus:border-amber-500 focus:outline-none"
                      />
                    </div>
                  )}

                  {feedbackError && (
                    <p className="text-xs text-red-400">{feedbackError}</p>
                  )}

                  <div className="flex flex-wrap items-center gap-3">
                    <button
                      type="button"
                      disabled={feedbackVerdict === null || feedbackSaving}
                      onClick={async () => {
                        if (feedbackVerdict === null) return;
                        setFeedbackSaving(true);
                        setFeedbackError('');
                        try {
                          const saved = await imageAnalysisService.submitFeedback(result.id, {
                            isCorrect: feedbackVerdict,
                            actualDisease: feedbackVerdict ? '' : actualDisease,
                          });
                          setResult((prev) => (prev ? { ...prev, feedback: saved } : prev));
                          setFeedbackSaved(true);
                        } catch (err) {
                          setFeedbackError(err.response?.data?.message || t('analysis.feedbackError'));
                        } finally {
                          setFeedbackSaving(false);
                        }
                      }}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-100 border border-slate-700 text-xs font-semibold disabled:opacity-50"
                    >
                      {feedbackSaving ? t('analysis.feedbackSaving') : t('analysis.feedbackSubmit')}
                    </button>
                    {feedbackSaved && (
                      <span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-400">
                        <CheckCircle2 className="w-3.5 h-3.5" />
                        <span>{t('analysis.feedbackSaved')}</span>
                      </span>
                    )}
                  </div>
                </div>
              )}

              {result.id && (
                <div className="space-y-1.5">
                  <button
                    type="button"
                    onClick={() => imageAnalysisService.downloadReport(result.id)}
                    className="w-full inline-flex items-center justify-center gap-2 min-h-11 px-4 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 text-emerald-300 border border-emerald-700/50 text-xs font-semibold transition-colors"
                  >
                    <FileDown className="w-4 h-4" />
                    <span>{t('analysis.downloadPdf')}</span>
                  </button>
                  <p className="text-[11px] text-slate-400 text-center">{t('analysis.pdfEnglishNote')}</p>
                </div>
              )}
            </div>
          ) : (
            <div className="h-full bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 p-8 flex flex-col items-center justify-center text-center">
              <ImageIcon className="w-12 h-12 text-slate-700 mb-3" />
              <h4 className="text-base font-semibold text-white">{t('analysis.emptyTitle')}</h4>
              <p className="text-xs text-slate-400 mt-1 max-w-xs">
                {t('analysis.emptySubtitle')}
              </p>
            </div>
          )}
        </div>
      </div>

      {queuedScans.length > 0 && (
        <div className="bg-slate-900/80 rounded-2xl border border-emerald-800/50 p-5 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h3 className="text-sm font-bold text-white flex items-center gap-2">
              <Clock className="w-4 h-4 text-emerald-400" />
              <span>{t('pwa.queuePanelTitle', { count: queuedScans.length })}</span>
            </h3>
            {isOnline && (
              <button
                type="button"
                onClick={handleSyncQueuedNow}
                disabled={syncingQueue}
                className="inline-flex items-center gap-1.5 px-3 min-h-9 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-bold disabled:opacity-50"
              >
                <RefreshCw className={`w-3.5 h-3.5 ${syncingQueue ? 'animate-spin' : ''}`} />
                <span>{t('pwa.syncNowBtn')}</span>
              </button>
            )}
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {queuedScans.map((item) => (
              <div
                key={item.id}
                className="rounded-xl bg-slate-950/70 border border-slate-800 px-3.5 py-2.5 text-xs flex items-center justify-between gap-2"
              >
                <div className="min-w-0">
                  <p className="font-semibold text-slate-100 truncate">{item.fileName}</p>
                  <p className="text-[11px] text-slate-400">
                    {t('pwa.queuedItemLabel', {
                      date: formatDateTime(item.createdAt, i18n.language),
                    })}
                  </p>
                </div>
                {item.crop && (
                  <span className="px-2 py-0.5 rounded-full bg-emerald-950 text-emerald-300 border border-emerald-800/60 text-[11px] shrink-0">
                    {item.crop}
                  </span>
                )}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

export default FarmerImageAnalysis;
