import React, { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { WifiOff, UploadCloud, RefreshCw, CheckCircle2, X } from 'lucide-react';
import { imageAnalysisService } from '../services/imageAnalysisService';
import {
  QUEUE_CHANGED_EVENT,
  listOfflineScans,
  syncOfflineScans,
} from '../utils/offlineQueue';

const OfflineQueueBanner = () => {
  const { t } = useTranslation();
  const [isOnline, setIsOnline] = useState(
    typeof navigator !== 'undefined' ? navigator.onLine !== false : true
  );
  const [queuedCount, setQueuedCount] = useState(0);
  const [syncing, setSyncing] = useState(false);
  const [syncNotice, setSyncNotice] = useState('');

  const refreshQueueCount = useCallback(async () => {
    try {
      const items = await listOfflineScans();
      setQueuedCount(items.length);
      return items.length;
    } catch {
      return 0;
    }
  }, []);

  const runSync = useCallback(async () => {
    const token =
      typeof localStorage !== 'undefined' ? localStorage.getItem('agrinexus_token') : null;
    if (!token || syncing) return;
    if (typeof navigator !== 'undefined' && navigator.onLine === false) return;

    const currentItems = await listOfflineScans().catch(() => []);
    if (currentItems.length === 0) return;

    setSyncing(true);
    try {
      const { syncedResults, failedCount } = await syncOfflineScans(
        imageAnalysisService.analyzeImage
      );
      if (syncedResults.length > 0 && failedCount === 0) {
        setSyncNotice(t('pwa.syncedSuccess', { count: syncedResults.length }));
      } else if (syncedResults.length > 0 || failedCount > 0) {
        setSyncNotice(
          t('pwa.syncPartial', { synced: syncedResults.length, failed: failedCount })
        );
      }
      await refreshQueueCount();
    } finally {
      setSyncing(false);
    }
  }, [refreshQueueCount, syncing, t]);

  useEffect(() => {
    refreshQueueCount();

    const handleOnline = () => {
      setIsOnline(true);
      runSync();
    };
    const handleOffline = () => {
      setIsOnline(false);
    };
    const handleQueueChange = () => {
      refreshQueueCount();
    };

    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    window.addEventListener(QUEUE_CHANGED_EVENT, handleQueueChange);

    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
      window.removeEventListener(QUEUE_CHANGED_EVENT, handleQueueChange);
    };
  }, [refreshQueueCount, runSync]);

  if (isOnline && queuedCount === 0 && !syncing && !syncNotice) {
    return null;
  }

  return (
    <div
      role="status"
      aria-live="polite"
      className={`border-b px-4 py-2 text-xs flex flex-wrap items-center justify-between gap-2 ${
        !isOnline
          ? 'bg-amber-950/90 border-amber-700/60 text-amber-100'
          : 'bg-emerald-950/85 border-emerald-700/50 text-emerald-100'
      }`}
    >
      <div className="flex items-center gap-2 min-w-0">
        {!isOnline ? (
          <>
            <WifiOff className="w-4 h-4 text-amber-400 shrink-0" />
            <span>{t('pwa.offlineBanner')}</span>
          </>
        ) : syncing ? (
          <>
            <RefreshCw className="w-4 h-4 text-emerald-300 animate-spin shrink-0" />
            <span>{t('pwa.syncingBanner', { count: queuedCount })}</span>
          </>
        ) : queuedCount > 0 ? (
          <>
            <UploadCloud className="w-4 h-4 text-emerald-300 shrink-0" />
            <span>{t('pwa.queuedBanner', { count: queuedCount })}</span>
          </>
        ) : (
          <>
            <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0" />
            <span>{syncNotice}</span>
          </>
        )}
      </div>

      <div className="flex items-center gap-2 shrink-0">
        {isOnline && queuedCount > 0 && !syncing && (
          <button
            type="button"
            onClick={runSync}
            className="px-3 min-h-9 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold transition-colors"
          >
            {t('pwa.syncNowBtn')}
          </button>
        )}
        {syncNotice && queuedCount === 0 && !syncing && (
          <button
            type="button"
            onClick={() => setSyncNotice('')}
            aria-label={t('common.dismiss')}
            className="min-h-9 min-w-9 inline-flex items-center justify-center rounded-lg hover:bg-emerald-900/60 text-emerald-200"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>
    </div>
  );
};

export default OfflineQueueBanner;
