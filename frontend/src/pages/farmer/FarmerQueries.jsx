import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { expertService } from '../../services/expertService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { MicButton, SpeakButton, VoicePrivacyNote } from '../../components/VoiceButtons';
import { MessageSquare, Send, CheckCircle2, Clock, UserCheck } from 'lucide-react';
import { formatDate, formatDateTime } from '../../utils/formatters';

const FarmerQueries = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const [queries, setQueries] = useState([]);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 10 });
  const [question, setQuestion] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const fetchQueries = useCallback(async (targetPage = page) => {
    try {
      const data = await expertService.getMyQueries({ page: targetPage, size: 10 });
      setQueries(data?.content || []);
      setPagination({
        totalPages: data?.totalPages || 0,
        totalElements: data?.totalElements || 0,
        size: data?.size || 10,
      });
    } catch {
      setError(t('farmerPages.queries.loadError'));
    } finally {
      setLoading(false);
    }
  }, [page, t]);

  useEffect(() => {
    fetchQueries(page);
  }, [page, fetchQueries]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!question.trim()) return;

    setError('');
    setMessage('');
    setSubmitting(true);

    try {
      await expertService.createQuery(question);
      setQuestion('');
      setMessage(t('farmerPages.queries.submittedSuccess'));
      fetchQueries();
    } catch {
      setError(t('farmerPages.queries.submitError'));
    } finally {
      setSubmitting(false);
    }
  };

  const getStatusBadge = (status) => {
    switch (status) {
      case 'ANSWERED':
        return (
          <span className="flex items-center gap-1 text-xs px-2.5 py-1 rounded-full font-bold bg-emerald-950 text-emerald-300 border border-emerald-800/60 shrink-0">
            <CheckCircle2 className="w-3.5 h-3.5" />
            <span>{t('expert.statusAnswered')}</span>
          </span>
        );
      case 'IN_PROGRESS':
        return (
          <span className="flex items-center gap-1 text-xs px-2.5 py-1 rounded-full font-bold bg-blue-950 text-blue-300 border border-blue-800/60 shrink-0">
            <UserCheck className="w-3.5 h-3.5" />
            <span>{t('expert.statusInReview')}</span>
          </span>
        );
      default:
        return (
          <span className="flex items-center gap-1 text-xs px-2.5 py-1 rounded-full font-bold bg-amber-950 text-amber-300 border border-amber-800/60 shrink-0">
            <Clock className="w-3.5 h-3.5" />
            <span>{t('expert.statusPending')}</span>
          </span>
        );
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div className="bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <h2 className="text-2xl font-bold text-white flex items-center gap-2">
          <MessageSquare className="w-6 h-6 text-blue-400 shrink-0" />
          <span>{t('forms.queriesTitle')}</span>
        </h2>
        <p className="text-slate-300 text-sm mt-1">{t('farmerPages.queries.subtitle')}</p>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      <form onSubmit={handleSubmit} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <label htmlFor="farmer-query-input" className="block text-xs font-semibold text-slate-300 uppercase tracking-wider">
            {t('farmerPages.queries.askLabel')}
          </label>
          <MicButton
            disabled={submitting}
            onTranscript={(text) => setQuestion((prev) => (prev ? `${prev} ${text}` : text))}
            onVoiceError={(msg) => setError(msg)}
          />
        </div>
        <textarea
          id="farmer-query-input"
          rows={3}
          required
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          className="w-full px-4 py-3 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 placeholder-slate-500"
          placeholder={t('farmerPages.queries.askPlaceholder')}
        />
        <div className="flex flex-wrap items-center justify-between gap-3">
          <VoicePrivacyNote />
          <button
            type="submit"
            disabled={submitting || !question.trim()}
            className="flex items-center gap-2 px-5 min-h-11 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold rounded-xl text-sm transition-colors shadow-lg shadow-emerald-950 disabled:opacity-50"
          >
            <Send className="w-4 h-4" />
            <span>{submitting ? t('farmerPages.queries.submitting') : t('farmerPages.queries.submitBtn')}</span>
          </button>
        </div>
      </form>

      <div className="space-y-4">
        <h3 className="text-lg font-bold text-white">{t('farmerPages.queries.yourQueriesTitle')}</h3>

        {loading ? (
          <SkeletonCardGrid count={2} columns="grid-cols-1" />
        ) : queries.length === 0 ? (
          <div className="text-center py-12 bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 px-4">
            <MessageSquare className="w-12 h-12 text-slate-600 mx-auto mb-3" />
            <p className="text-slate-400 text-sm">{t('farmerPages.queries.noQueries')}</p>
          </div>
        ) : (
          queries.map((q) => (
            <div key={q.id} className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-4">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div className="space-y-1 min-w-0">
                  <span className="text-[11px] text-slate-400">{formatDateTime(q.createdAt, lang)}</span>
                  <p className="text-white text-sm font-semibold leading-relaxed break-words">{q.question}</p>
                </div>
                {getStatusBadge(q.status)}
              </div>

              {q.response ? (
                <div className="bg-slate-950/80 p-4 rounded-xl border border-emerald-900/50 space-y-1">
                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-emerald-400 font-semibold mb-1">
                    <span>
                      {t('farmerPages.queries.expertAdvice')}{' '}
                      {q.expert ? t('farmerPages.queries.byExpert', { name: q.expert.name }) : ''}
                    </span>
                    <span>{formatDate(q.updatedAt || q.createdAt, lang)}</span>
                  </div>
                  <p className="text-slate-200 text-xs leading-relaxed whitespace-pre-line">{q.response}</p>
                  <div className="pt-2">
                    <SpeakButton text={q.response} />
                  </div>
                </div>
              ) : (
                <p className="text-xs text-slate-400 italic bg-slate-950/40 p-3 rounded-xl border border-slate-800/60">
                  {t('farmerPages.queries.waitingResponse')}
                </p>
              )}
            </div>
          ))
        )}
        <PaginationControls
          page={page}
          totalPages={pagination.totalPages}
          totalElements={pagination.totalElements}
          size={pagination.size}
          onPageChange={setPage}
          itemLabel="queries"
        />
      </div>
    </div>
  );
};

export default FarmerQueries;
