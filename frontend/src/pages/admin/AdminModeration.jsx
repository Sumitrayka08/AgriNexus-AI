import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { equipmentService } from '../../services/equipmentService';
import Alert from '../../components/Alert';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { EmptyState } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import { ShieldAlert, EyeOff, RotateCcw, Ban } from 'lucide-react';

const AdminModeration = () => {
  const { t } = useTranslation();
  const { showToast } = useToast();
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadReports = async () => {
    try {
      const data = await equipmentService.adminGetReports();
      setReports(Array.isArray(data) ? data : []);
    } catch {
      setError(t('adminModPage.loadError'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReports();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleModerate = async (equipmentId, status) => {
    setError('');
    setMessage('');
    try {
      await equipmentService.adminModerateListing(equipmentId, status, `Moderated: ${status}`);
      const okMsg = t('adminModPage.updatedMsg');
      setMessage(okMsg);
      showToast({ type: 'success', message: okMsg });
      await loadReports();
    } catch {
      const errMsg = t('adminModPage.actionError');
      setError(errMsg);
      showToast({ type: 'error', message: errMsg });
    }
  };

  const handleBanOwner = async (userId) => {
    setError('');
    setMessage('');
    try {
      await equipmentService.adminBanUser(userId, 'Flagged marketplace listing violation');
      const okMsg = t('adminModPage.bannedMsg');
      setMessage(okMsg);
      showToast({ type: 'success', message: okMsg });
      await loadReports();
    } catch {
      const errMsg = t('adminModPage.actionError');
      setError(errMsg);
      showToast({ type: 'error', message: errMsg });
    }
  };

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-6">
        <h2 className="text-xl font-bold text-white flex items-center gap-2">
          <ShieldAlert className="w-6 h-6 text-rose-400" aria-hidden="true" />
          <span>{t('adminModPage.title')}</span>
        </h2>
        <p className="text-sm text-slate-300 mt-1">{t('adminModPage.subtitle')}</p>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {loading ? (
        <SkeletonCardGrid count={3} columns="grid-cols-1" />
      ) : reports.length === 0 ? (
        <EmptyState icon={ShieldAlert} title={t('adminModPage.empty')} />
      ) : (
        <div className="space-y-3">
          {reports.map((r) => (
            <div key={r.id} className="ui-card-interactive rounded-2xl bg-slate-900/85 border border-slate-800 p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1 text-xs">
                <p className="text-sm font-bold text-white">{r.equipmentTitle} ({r.moderationStatus})</p>
                <p className="text-slate-300">{r.reason}</p>
                <p className="text-slate-400">{r.ownerName} · {r.status}</p>
              </div>
              <div className="flex flex-wrap gap-2">
                <button type="button" onClick={() => handleModerate(r.equipmentId, 'HIDDEN')} className="min-h-11 px-3 rounded-xl bg-amber-950 text-amber-200 border border-amber-700 text-xs font-semibold inline-flex items-center gap-1.5">
                  <EyeOff className="w-3.5 h-3.5" /> {t('adminModPage.hideBtn')}
                </button>
                <button type="button" onClick={() => handleModerate(r.equipmentId, 'ACTIVE')} className="min-h-11 px-3 rounded-xl bg-emerald-950 text-emerald-200 border border-emerald-700 text-xs font-semibold inline-flex items-center gap-1.5">
                  <RotateCcw className="w-3.5 h-3.5" /> {t('adminModPage.restoreBtn')}
                </button>
                <button type="button" onClick={() => handleBanOwner(r.ownerId)} className="min-h-11 px-3 rounded-xl bg-rose-950 text-rose-200 border border-rose-700 text-xs font-semibold inline-flex items-center gap-1.5">
                  <Ban className="w-3.5 h-3.5" /> {t('adminModPage.banBtn')}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default AdminModeration;
