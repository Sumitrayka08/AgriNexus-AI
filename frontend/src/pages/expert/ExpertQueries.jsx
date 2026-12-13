import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { expertService } from '../../services/expertService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { MessageSquare, Clock, CheckCircle2, UserCheck, ArrowRight } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { formatDateTime, formatNumber } from '../../utils/formatters';

const ExpertQueries = () => {
  const { t, i18n } = useTranslation();
  const [queries, setQueries] = useState([]);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 10 });
  const [filter, setFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const navigate = useNavigate();
  const lang = i18n.language || 'en';

  useEffect(() => {
    const fetchQueries = async () => {
      try {
        const data = await expertService.getAllQueries({ page, size: 10 });
        setQueries(data?.content || []);
        setPagination({
          totalPages: data?.totalPages || 0,
          totalElements: data?.totalElements || 0,
          size: data?.size || 10,
        });
      } catch {
        setError(t('expert.loadListError'));
      } finally {
        setLoading(false);
      }
    };

    fetchQueries();
  }, [page, t]);

  const filteredQueries = queries.filter((q) => {
    if (filter === 'PENDING') return q.status === 'PENDING';
    if (filter === 'ANSWERED') return q.status === 'ANSWERED';
    return true;
  });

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
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <MessageSquare className="w-6 h-6 text-blue-400 shrink-0" />
            <span>{t('expert.queriesTitle')}</span>
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('expert.queriesSubtitle')}</p>
        </div>

        <div className="flex flex-wrap items-center gap-2 bg-slate-950 p-1.5 rounded-xl border border-slate-800 shrink-0">
          <button
            type="button"
            onClick={() => setFilter('ALL')}
            className={`px-3 min-h-10 text-xs font-semibold rounded-lg transition-all ${filter === 'ALL' ? 'bg-blue-500 text-slate-950' : 'text-slate-300 hover:text-white'}`}
          >
            {t('expert.filterAll', { count: formatNumber(queries.length, lang) })}
          </button>
          <button
            type="button"
            onClick={() => setFilter('PENDING')}
            className={`px-3 min-h-10 text-xs font-semibold rounded-lg transition-all ${filter === 'PENDING' ? 'bg-amber-500 text-slate-950' : 'text-slate-300 hover:text-white'}`}
          >
            {t('expert.filterPending', { count: formatNumber(queries.filter((q) => q.status === 'PENDING').length, lang) })}
          </button>
          <button
            type="button"
            onClick={() => setFilter('ANSWERED')}
            className={`px-3 min-h-10 text-xs font-semibold rounded-lg transition-all ${filter === 'ANSWERED' ? 'bg-emerald-500 text-slate-950' : 'text-slate-300 hover:text-white'}`}
          >
            {t('expert.filterAnswered', { count: formatNumber(queries.filter((q) => q.status === 'ANSWERED').length, lang) })}
          </button>
        </div>
      </div>

      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {loading ? (
        <SkeletonCardGrid count={3} columns="grid-cols-1" />
      ) : filteredQueries.length === 0 ? (
        <div className="text-center py-12 bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 px-4">
          <MessageSquare className="w-12 h-12 text-slate-600 mx-auto mb-3" />
          <h3 className="text-lg font-semibold text-white">{t('expert.noMatchingQueries')}</h3>
        </div>
      ) : (
        <div className="space-y-4">
          {filteredQueries.map((q) => (
            <div key={q.id} className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3 hover:border-slate-700 transition-all">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-800/80 pb-3">
                <div className="min-w-0">
                  <span className="text-xs font-semibold text-slate-300 break-words">
                    {t('expert.farmerLabel', { name: q.farmer?.name, email: q.farmer?.email })}
                  </span>
                  <p className="text-xs text-slate-400 mt-0.5">
                    {t('expert.submittedAt', { date: formatDateTime(q.createdAt, lang) })}
                  </p>
                </div>
                {getStatusBadge(q.status)}
              </div>

              <div>
                <p className="text-sm font-semibold text-white leading-relaxed">{q.question}</p>
              </div>

              {q.response && (
                <div className="bg-slate-950/80 p-3 rounded-xl border border-slate-800/80 text-xs text-slate-300">
                  <span className="font-semibold text-emerald-400">{t('expert.responsePrefix')} </span>
                  <span>{q.response}</span>
                </div>
              )}

              <div className="flex justify-end pt-2">
                <button
                  type="button"
                  onClick={() => navigate(`/expert/queries/${q.id}`)}
                  className="flex items-center gap-1.5 px-4 min-h-11 bg-blue-600 hover:bg-blue-500 text-white font-semibold rounded-xl text-xs transition-colors shadow-md"
                >
                  <span>{q.response ? t('expert.viewEditAnswer') : t('expert.respondBtn')}</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          ))}
          <PaginationControls
            page={page}
            totalPages={pagination.totalPages}
            totalElements={pagination.totalElements}
            size={pagination.size}
            onPageChange={setPage}
            itemLabel="queries"
          />
        </div>
      )}
    </div>
  );
};

export default ExpertQueries;
