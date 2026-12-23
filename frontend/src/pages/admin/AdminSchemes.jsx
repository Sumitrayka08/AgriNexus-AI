import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { schemeService } from '../../services/schemeService';
import Alert from '../../components/Alert';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { useToast } from '../../context/ToastContext';
import { Award, Plus, Trash2, Upload, IndianRupee, CheckCircle2, FileDown, AlertTriangle, X } from 'lucide-react';

const AdminSchemes = () => {
  const { t } = useTranslation();
  const { showToast } = useToast();
  const [schemes, setSchemes] = useState([]);
  const [mspList, setMspList] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [verifyModal, setVerifyModal] = useState(null);
  const [verifyChecked, setVerifyChecked] = useState(false);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const [schemeForm, setSchemeForm] = useState({
    code: '',
    name: '',
    state: 'Telangana',
    crop: '',
    deadlineDate: '',
    officialUrl: 'https://pmkisan.gov.in/',
    sourceNote: '',
    benefitSummary: '',
    isSample: false,
  });

  const [mspForm, setMspForm] = useState({
    crop: '',
    season: 'Kharif',
    marketingYear: '2026-27',
    pricePerQuintalInr: '',
    state: 'ALL',
    officialUrl: 'https://cacp.dacnet.nic.in/',
    sourceNote: '',
  });

  const [csvText, setCsvText] = useState('');

  const loadData = async () => {
    try {
      const [sRes, mRes] = await Promise.all([
        schemeService.adminListSchemes(),
        schemeService.adminListMsp(),
      ]);
      setSchemes(sRes || []);
      setMspList(mRes || []);
    } catch {
      setError(t('adminSchemesPage.loadError'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleCreateScheme = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      await schemeService.adminSaveScheme({
        ...schemeForm,
        deadlineDate: schemeForm.deadlineDate || null,
        lastVerifiedOn: new Date().toISOString().split('T')[0],
      });
      setSchemeForm({
        code: '',
        name: '',
        state: 'Telangana',
        crop: '',
        deadlineDate: '',
        officialUrl: 'https://pmkisan.gov.in/',
        sourceNote: '',
        benefitSummary: '',
        isSample: false,
      });
      const okMsg = t('adminSchemesPage.schemeSaved');
      setMessage(okMsg);
      showToast({ type: 'success', message: okMsg });
      await loadData();
    } catch (err) {
      const errMsg = err?.response?.data?.message || t('adminSchemesPage.saveError');
      setError(errMsg);
      showToast({ type: 'error', message: errMsg });
    }
  };

  const handleAddMsp = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      await schemeService.adminAddMsp({
        ...mspForm,
        pricePerQuintalInr: Number(mspForm.pricePerQuintalInr),
        lastVerifiedOn: new Date().toISOString().split('T')[0],
      });
      setMspForm({
        crop: '',
        season: 'Kharif',
        marketingYear: '2026-27',
        pricePerQuintalInr: '',
        state: 'ALL',
        officialUrl: 'https://cacp.dacnet.nic.in/',
        sourceNote: '',
      });
      setMessage(t('adminSchemesPage.mspSaved'));
      await loadData();
    } catch (err) {
      setError(err?.response?.data?.message || t('adminSchemesPage.saveError'));
    }
  };

  const handleCsvImport = async (e) => {
    e.preventDefault();
    if (!csvText.trim()) return;
    setMessage('');
    setError('');
    try {
      const res = await schemeService.adminImportSchemesCsv(csvText);
      setCsvText('');
      setMessage(t('adminSchemesPage.csvImported', { count: res.importedCount }));
      await loadData();
    } catch (err) {
      setError(err?.response?.data?.message || t('adminSchemesPage.saveError'));
    }
  };

  const handleImportDrafts = async () => {
    setMessage('');
    setError('');
    try {
      const res = await schemeService.adminImportDrafts();
      const okMsg = t('adminSchemesPage.draftsImported', {
        count: res?.importedCount ?? 0,
        skipped: res?.skippedExisting ?? 0,
      });
      setMessage(okMsg);
      showToast({ type: 'success', message: okMsg });
      await loadData();
    } catch (err) {
      const errMsg = err?.response?.data?.message || t('adminSchemesPage.saveError');
      setError(errMsg);
      showToast({ type: 'error', message: errMsg });
    }
  };

  const handleConfirmVerifyActivate = async (e) => {
    e.preventDefault();
    if (!verifyModal || !verifyChecked) return;
    setMessage('');
    setError('');
    try {
      await schemeService.adminVerifyActivateScheme(verifyModal.id, {
        confirmedOfficialSource: true,
        officialUrl: verifyModal.officialUrl,
        sourceNote: verifyModal.sourceNote,
      });
      const okMsg = t('adminSchemesPage.verifiedMsg', { name: verifyModal.name });
      setMessage(okMsg);
      showToast({ type: 'success', message: okMsg });
      setVerifyModal(null);
      setVerifyChecked(false);
      await loadData();
    } catch (err) {
      const errMsg = err?.response?.data?.message || t('adminSchemesPage.saveError');
      setError(errMsg);
      showToast({ type: 'error', message: errMsg });
    }
  };

  const visibleSchemes = statusFilter === 'ALL'
    ? schemes
    : schemes.filter((s) => String(s.status || '').toUpperCase() === statusFilter);

  return (
    <div className="space-y-6">
      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-6">
        <h2 className="text-xl font-bold text-white flex items-center gap-2">
          <Award className="w-6 h-6 text-emerald-400" aria-hidden="true" />
          <span>{t('adminSchemesPage.title')}</span>
        </h2>
        <p className="text-sm text-slate-300 mt-1">{t('adminSchemesPage.subtitle')}</p>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <form onSubmit={handleCreateScheme} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 space-y-3">
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Plus className="w-4 h-4 text-emerald-400" aria-hidden="true" />
            <span>{t('adminSchemesPage.addSchemeHeading')}</span>
          </h3>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input
              type="text"
              required
              value={schemeForm.code}
              onChange={(e) => setSchemeForm({ ...schemeForm, code: e.target.value })}
              placeholder={t('adminSchemesPage.codePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              required
              value={schemeForm.name}
              onChange={(e) => setSchemeForm({ ...schemeForm, name: e.target.value })}
              placeholder={t('adminSchemesPage.namePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              value={schemeForm.state}
              onChange={(e) => setSchemeForm({ ...schemeForm, state: e.target.value })}
              placeholder={t('adminSchemesPage.statePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="date"
              value={schemeForm.deadlineDate}
              onChange={(e) => setSchemeForm({ ...schemeForm, deadlineDate: e.target.value })}
              aria-label={t('adminSchemesPage.deadlineLabel')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
          </div>
          <input
            type="url"
            required
            value={schemeForm.officialUrl}
            onChange={(e) => setSchemeForm({ ...schemeForm, officialUrl: e.target.value })}
            placeholder={t('adminSchemesPage.urlPh')}
            className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
          />
          <input
            type="text"
            required
            value={schemeForm.sourceNote}
            onChange={(e) => setSchemeForm({ ...schemeForm, sourceNote: e.target.value })}
            placeholder={t('adminSchemesPage.sourceNotePh')}
            className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
          />
          <textarea
            rows={2}
            required
            value={schemeForm.benefitSummary}
            onChange={(e) => setSchemeForm({ ...schemeForm, benefitSummary: e.target.value })}
            placeholder={t('adminSchemesPage.benefitPh')}
            className="w-full p-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
          />
          <button type="submit" className="min-h-11 px-5 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs">
            {t('adminSchemesPage.saveSchemeBtn')}
          </button>
        </form>

        <form onSubmit={handleAddMsp} className="rounded-3xl bg-slate-900/85 border border-slate-800 p-5 space-y-3">
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <IndianRupee className="w-4 h-4 text-amber-400" aria-hidden="true" />
            <span>{t('adminSchemesPage.addMspHeading')}</span>
          </h3>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input
              type="text"
              required
              value={mspForm.crop}
              onChange={(e) => setMspForm({ ...mspForm, crop: e.target.value })}
              placeholder={t('adminSchemesPage.mspCropPh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="number"
              required
              min="1"
              value={mspForm.pricePerQuintalInr}
              onChange={(e) => setMspForm({ ...mspForm, pricePerQuintalInr: e.target.value })}
              placeholder={t('adminSchemesPage.mspPricePh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              required
              value={mspForm.season}
              onChange={(e) => setMspForm({ ...mspForm, season: e.target.value })}
              placeholder={t('adminSchemesPage.mspSeasonPh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              required
              value={mspForm.marketingYear}
              onChange={(e) => setMspForm({ ...mspForm, marketingYear: e.target.value })}
              placeholder={t('adminSchemesPage.mspYearPh')}
              className="min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
          </div>
          <input
            type="url"
            required
            value={mspForm.officialUrl}
            onChange={(e) => setMspForm({ ...mspForm, officialUrl: e.target.value })}
            placeholder={t('adminSchemesPage.urlPh')}
            className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
          />
          <input
            type="text"
            required
            value={mspForm.sourceNote}
            onChange={(e) => setMspForm({ ...mspForm, sourceNote: e.target.value })}
            placeholder={t('adminSchemesPage.sourceNotePh')}
            className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
          />
          <button type="submit" className="min-h-11 px-5 rounded-xl bg-amber-400 hover:bg-amber-300 text-slate-950 font-bold text-xs">
            {t('adminSchemesPage.saveMspBtn')}
          </button>
        </form>
      </div>

      <form onSubmit={handleCsvImport} className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-3">
        <h3 className="text-base font-bold text-white flex items-center gap-2">
          <Upload className="w-4 h-4 text-cyan-400" aria-hidden="true" />
          <span>{t('adminSchemesPage.csvHeading')}</span>
        </h3>
        <textarea
          rows={3}
          value={csvText}
          onChange={(e) => setCsvText(e.target.value)}
          placeholder={t('adminSchemesPage.csvPh')}
          className="w-full p-3 rounded-xl bg-slate-950 border border-slate-800 text-xs font-mono text-white"
        />
        <button type="submit" className="min-h-11 px-4 rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs font-semibold text-white">
          {t('adminSchemesPage.importCsvBtn')}
        </button>
      </form>

      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="space-y-1">
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <FileDown className="w-4 h-4 text-emerald-400" aria-hidden="true" />
            <span>{t('adminSchemesPage.importDraftsTitle')}</span>
          </h3>
          <p className="text-xs text-slate-300">{t('adminSchemesPage.importDraftsDesc')}</p>
        </div>
        <button
          type="button"
          onClick={handleImportDrafts}
          className="min-h-11 px-4 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs shrink-0"
        >
          {t('adminSchemesPage.importDraftsBtn')}
        </button>
      </div>

      {loading ? (
        <SkeletonCardGrid count={2} columns="grid-cols-1 lg:grid-cols-2" />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 className="text-sm font-bold text-white">{t('adminSchemesPage.catalogCount', { count: visibleSchemes.length })}</h3>
              <div className="flex gap-1.5">
                {['ALL', 'DRAFT', 'ACTIVE'].map((st) => (
                  <button
                    key={st}
                    type="button"
                    onClick={() => setStatusFilter(st)}
                    className={`min-h-9 px-2.5 rounded-lg text-[11px] font-semibold border ${
                      statusFilter === st
                        ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                        : 'bg-slate-950 border-slate-800 text-slate-300'
                    }`}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>
            <div className="space-y-2 max-h-96 overflow-y-auto">
              {visibleSchemes.map((s) => (
                <div key={s.id} className="rounded-xl bg-slate-950 border border-slate-800 p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs">
                  <div className="min-w-0 space-y-1">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <p className="font-bold text-white truncate">{s.name}</p>
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                        s.status === 'DRAFT'
                          ? 'bg-amber-950 text-amber-200 border-amber-700/60'
                          : 'bg-emerald-950 text-emerald-300 border-emerald-800/60'
                      }`}>
                        {s.status || 'ACTIVE'}
                      </span>
                      {s.needsReverification && (
                        <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold bg-rose-950 text-rose-200 border border-rose-700/60">
                          <AlertTriangle className="w-3 h-3" aria-hidden="true" />
                          {t('adminSchemesPage.staleVerifyBadge')}
                        </span>
                      )}
                    </div>
                    <p className="text-slate-400">{s.code} · {s.state}{s.lastVerifiedOn ? ` · Verified ${s.lastVerifiedOn}` : ''}</p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    {(s.status === 'DRAFT' || s.isSample || s.needsReverification) && (
                      <button
                        type="button"
                        onClick={() => {
                          setVerifyModal({
                            id: s.id,
                            name: s.name,
                            officialUrl: s.officialUrl || '',
                            sourceNote: s.sourceNote || '',
                          });
                          setVerifyChecked(false);
                        }}
                        className="min-h-11 px-3 rounded-lg bg-emerald-500/20 hover:bg-emerald-500/35 text-emerald-200 border border-emerald-600/60 text-xs font-semibold inline-flex items-center gap-1"
                      >
                        <CheckCircle2 className="w-3.5 h-3.5" aria-hidden="true" />
                        <span>{t('adminSchemesPage.verifyActivateBtn')}</span>
                      </button>
                    )}
                    <button
                      type="button"
                      aria-label={t('common.delete')}
                      onClick={async () => {
                        await schemeService.adminDeleteScheme(s.id);
                        await loadData();
                      }}
                      className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-lg bg-rose-950/70 text-rose-300 border border-rose-800/50"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-3">
            <h3 className="text-sm font-bold text-white">{t('adminSchemesPage.mspCount', { count: mspList.length })}</h3>
            <div className="space-y-2 max-h-80 overflow-y-auto">
              {mspList.map((m) => (
                <div key={m.id} className="rounded-xl bg-slate-950 border border-slate-800 p-3 flex items-center justify-between gap-2 text-xs">
                  <div>
                    <p className="font-bold text-white">{m.crop} — ₹{m.pricePerQuintalInr}</p>
                    <p className="text-slate-400">{m.season} · {m.marketingYear}</p>
                  </div>
                  <button
                    type="button"
                    aria-label={t('common.delete')}
                    onClick={async () => {
                      await schemeService.adminDeleteMsp(m.id);
                      await loadData();
                    }}
                    className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-lg bg-rose-950/70 text-rose-300 border border-rose-800/50"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {verifyModal && (
        <div role="dialog" aria-modal="true" className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4">
          <form onSubmit={handleConfirmVerifyActivate} className="w-full max-w-md rounded-2xl bg-slate-900 border border-slate-800 p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-white">{t('adminSchemesPage.verifyModalTitle')}</h3>
              <button type="button" onClick={() => setVerifyModal(null)} aria-label={t('common.dismiss')} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <p className="text-xs font-semibold text-emerald-300">{verifyModal.name}</p>
            <input
              type="url"
              required
              value={verifyModal.officialUrl}
              onChange={(e) => setVerifyModal((p) => ({ ...p, officialUrl: e.target.value }))}
              placeholder={t('adminSchemesPage.urlPh')}
              className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <input
              type="text"
              required
              value={verifyModal.sourceNote}
              onChange={(e) => setVerifyModal((p) => ({ ...p, sourceNote: e.target.value }))}
              placeholder={t('adminSchemesPage.sourceNotePh')}
              className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
            />
            <label className="flex items-start gap-2.5 text-xs text-slate-200 cursor-pointer">
              <input
                type="checkbox"
                checked={verifyChecked}
                onChange={(e) => setVerifyChecked(e.target.checked)}
                className="mt-0.5 rounded border-slate-700 bg-slate-950 text-emerald-500"
              />
              <span>{t('adminSchemesPage.verifyCheckLabel')}</span>
            </label>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setVerifyModal(null)} className="min-h-11 px-4 rounded-xl bg-slate-800 text-xs font-semibold text-slate-200">
                {t('adminUsers.cancel')}
              </button>
              <button
                type="submit"
                disabled={!verifyChecked}
                className="min-h-11 px-4 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-bold disabled:opacity-40"
              >
                {t('adminSchemesPage.verifyActivateBtn')}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};

export default AdminSchemes;
