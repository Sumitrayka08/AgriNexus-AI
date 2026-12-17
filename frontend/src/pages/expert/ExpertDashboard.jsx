import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { expertService } from '../../services/expertService';
import StatCard from '../../components/StatCard';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { MessageSquare, Clock, CheckCircle2, UserCheck, ArrowRight, Award } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { formatNumber } from '../../utils/formatters';

const ExpertDashboard = () => {
  const { t, i18n } = useTranslation();
  const [allQueries, setAllQueries] = useState([]);
  const [loading, setLoading] = useState(true);

  const navigate = useNavigate();
  const lang = i18n.language || 'en';

  useEffect(() => {
    const fetchQueries = async () => {
      try {
        const data = await expertService.getAllQueries({ page: 0, size: 100 });
        setAllQueries(data?.content || []);
      } catch (err) {
        console.error('Failed to load expert dashboard data:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchQueries();
  }, []);

  const pendingCount = allQueries.filter((q) => q.status === 'PENDING').length;
  const answeredCount = allQueries.filter((q) => q.status === 'ANSWERED').length;
  const inProgressCount = allQueries.filter((q) => q.status === 'IN_PROGRESS').length;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-gradient-to-r from-blue-950/70 to-slate-900/80 p-6 rounded-3xl border border-blue-900/50">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <span>{t('expert.portalTitle')}</span>
            <Award className="w-6 h-6 text-blue-400 shrink-0" />
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('expert.portalSubtitle')}</p>
        </div>
        <button
          type="button"
          onClick={() => navigate('/expert/queries')}
          className="flex items-center justify-center gap-2 bg-blue-500 hover:bg-blue-400 text-slate-950 font-bold px-4 min-h-11 rounded-xl text-sm shadow-lg shadow-blue-950 transition-all shrink-0"
        >
          <MessageSquare className="w-4 h-4" />
          <span>{t('expert.viewPendingBtn')}</span>
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard title={t('expert.pendingQueries')} value={loading ? '...' : formatNumber(pendingCount, lang)} icon={Clock} color="amber" description={t('expert.pendingDesc')} />
        <StatCard title={t('expert.inReview')} value={loading ? '...' : formatNumber(inProgressCount, lang)} icon={UserCheck} color="purple" description={t('expert.inReviewDesc')} />
        <StatCard title={t('expert.answeredQueries')} value={loading ? '...' : formatNumber(answeredCount, lang)} icon={CheckCircle2} color="emerald" description={t('expert.answeredDesc')} />
      </div>

      <div className="bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
        <h3 className="text-lg font-bold text-white">{t('expert.recentQuestions')}</h3>

        {loading ? (
          <SkeletonCardGrid count={3} columns="grid-cols-1" />
        ) : allQueries.length === 0 ? (
          <p className="text-slate-400 text-sm">{t('expert.noQueriesYet')}</p>
        ) : (
          <div className="space-y-3">
            {allQueries.slice(0, 5).map((q) => (
              <div key={q.id} className="p-4 rounded-xl bg-slate-950/80 border border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="min-w-0">
                  <span className="text-[11px] text-slate-400">
                    {t('expert.submittedBy', { name: q.farmer?.name, email: q.farmer?.email })}
                  </span>
                  <p className="text-white text-sm font-medium mt-0.5 break-words">{q.question}</p>
                </div>
                <button
                  type="button"
                  onClick={() => navigate(`/expert/queries/${q.id}`)}
                  className="flex items-center gap-1 text-xs font-semibold text-blue-300 hover:underline shrink-0 min-h-11"
                >
                  <span>{t('expert.reviewAndAnswer')}</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export default ExpertDashboard;
