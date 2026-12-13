import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { adminService } from '../../services/adminService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { BookOpen, Plus, Trash2, X, Sparkles } from 'lucide-react';

const AdminKnowledge = () => {
  const { t } = useTranslation();
  const [documents, setDocuments] = useState([]);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 9 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [showModal, setShowModal] = useState(false);
  const [formData, setFormData] = useState({
    title: '',
    category: 'CROP_MANAGEMENT',
    content: '',
    source: 'ICAR Bulletin',
  });

  const fetchDocuments = useCallback(async (targetPage = page) => {
    try {
      const data = await adminService.getKnowledgeDocuments({ page: targetPage, size: 9 });
      setDocuments(data?.content || []);
      setPagination({
        totalPages: data?.totalPages || 0,
        totalElements: data?.totalElements || 0,
        size: data?.size || 9,
      });
    } catch {
      setError(t('admin.loadDocsError'));
    } finally {
      setLoading(false);
    }
  }, [page, t]);

  useEffect(() => {
    fetchDocuments(page);
  }, [page, fetchDocuments]);

  const handleDelete = async (id) => {
    if (!window.confirm(t('admin.deleteConfirm'))) return;
    try {
      await adminService.deleteKnowledgeDocument(id);
      setMessage(t('admin.deletedMsg'));
      fetchDocuments();
    } catch {
      setError(t('admin.deleteDocError'));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    try {
      await adminService.addKnowledgeDocument(formData);
      setMessage(t('admin.indexedMsg'));
      setShowModal(false);
      setFormData({ title: '', category: 'CROP_MANAGEMENT', content: '', source: 'ICAR Bulletin' });
      fetchDocuments();
    } catch {
      setError(t('admin.indexDocError'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <BookOpen className="w-6 h-6 text-emerald-400 shrink-0" />
            <span>{t('admin.kbTitle')}</span>
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('admin.kbSubtitle')}</p>
        </div>
        <button
          type="button"
          onClick={() => setShowModal(true)}
          className="flex items-center justify-center gap-2 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold px-4 min-h-11 rounded-xl text-sm transition-colors shadow-lg shadow-emerald-950 shrink-0"
        >
          <Plus className="w-4 h-4 stroke-[3]" />
          <span>{t('admin.uploadDocBtn')}</span>
        </button>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {loading ? (
        <SkeletonCardGrid count={4} columns="grid-cols-1 md:grid-cols-2" />
      ) : documents.length === 0 ? (
        <div className="text-center py-12 bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 px-4">
          <BookOpen className="w-12 h-12 text-slate-600 mx-auto mb-3" />
          <h3 className="text-lg font-semibold text-white">{t('admin.noDocsTitle')}</h3>
          <p className="text-slate-400 text-sm mt-1">{t('admin.noDocsSubtitle')}</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            {documents.map((doc) => (
              <div key={doc.id} className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 flex flex-col justify-between space-y-4 hover:border-slate-700 transition-all">
                <div>
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <h3 className="text-base font-bold text-white min-w-0 break-words">{doc.title}</h3>
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-emerald-950 text-emerald-400 border border-emerald-800/50 shrink-0">
                      {doc.category}
                    </span>
                  </div>
                  <p className="text-xs text-slate-300 mt-2 line-clamp-4 bg-slate-950/60 p-3 rounded-xl border border-slate-800/80 leading-relaxed">
                    {doc.content}
                  </p>
                </div>

                <div className="flex items-center justify-between pt-3 border-t border-slate-800/80 text-xs">
                  <span className="text-slate-400 font-medium">{t('admin.sourcePrefix')}: {doc.source || 'Admin'}</span>
                  <button
                    type="button"
                    onClick={() => handleDelete(doc.id)}
                    className="min-h-11 min-w-11 inline-flex items-center justify-center bg-rose-950/60 hover:bg-rose-900/80 text-rose-400 rounded-lg border border-rose-800/50"
                    title={t('admin.unindexDeleteTitle')}
                    aria-label={t('admin.unindexDeleteTitle')}
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
          <PaginationControls
            page={page}
            totalPages={pagination.totalPages}
            totalElements={pagination.totalElements}
            size={pagination.size}
            onPageChange={setPage}
            itemLabel="documents"
          />
        </>
      )}

      {showModal && (
        <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-2xl w-full max-w-xl p-6 space-y-5 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-white">{t('admin.modalDocTitle')}</h3>
              <button
                type="button"
                onClick={() => setShowModal(false)}
                aria-label={t('common.cancel')}
                className="text-slate-400 hover:text-white min-h-11 min-w-11 inline-flex items-center justify-center"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('admin.docTitleLabel')}</label>
                <input
                  type="text"
                  required
                  value={formData.title}
                  onChange={(e) => setFormData({ ...formData, title: e.target.value })}
                  className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  placeholder={t('admin.docTitlePh')}
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('admin.categoryLabel')}</label>
                  <select
                    value={formData.category}
                    onChange={(e) => setFormData({ ...formData, category: e.target.value })}
                    className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  >
                    <option value="CROP_MANAGEMENT">{t('admin.catCrop')}</option>
                    <option value="SOIL_HEALTH">{t('admin.catSoil')}</option>
                    <option value="DISEASE_MANAGEMENT">{t('admin.catDisease')}</option>
                    <option value="IRRIGATION">{t('admin.catIrrigation')}</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('admin.sourceRefLabel')}</label>
                  <input
                    type="text"
                    value={formData.source}
                    onChange={(e) => setFormData({ ...formData, source: e.target.value })}
                    className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                    placeholder={t('admin.sourceRefPh')}
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('admin.docContentLabel')}</label>
                <textarea
                  rows={6}
                  required
                  value={formData.content}
                  onChange={(e) => setFormData({ ...formData, content: e.target.value })}
                  className="w-full p-3.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 leading-relaxed"
                  placeholder={t('admin.docContentPh')}
                />
              </div>

              <div className="flex justify-end gap-3 pt-3">
                <button type="button" onClick={() => setShowModal(false)} className="px-4 min-h-11 bg-slate-800 hover:bg-slate-700 text-slate-200 font-medium rounded-xl text-xs">
                  {t('common.cancel')}
                </button>
                <button type="submit" className="flex items-center gap-1.5 px-4 min-h-11 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold rounded-xl text-xs shadow-lg shadow-emerald-950">
                  <Sparkles className="w-4 h-4" />
                  <span>{t('admin.indexBtn')}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default AdminKnowledge;
