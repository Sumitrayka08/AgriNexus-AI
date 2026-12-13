import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { adminService } from '../../services/adminService';
import StatCard from '../../components/StatCard';
import { Users, Tractor, Wheat, Camera, BookOpen, Shield, ArrowRight } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { formatNumber } from '../../utils/formatters';

const AdminDashboard = () => {
  const { t, i18n } = useTranslation();
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);

  const navigate = useNavigate();
  const lang = i18n.language || 'en';

  useEffect(() => {
    const fetchAnalytics = async () => {
      try {
        const data = await adminService.getAnalytics();
        setAnalytics(data);
      } catch (err) {
        console.error('Failed to load admin analytics:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchAnalytics();
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-gradient-to-r from-red-950/60 to-slate-900/80 p-6 rounded-3xl border border-red-900/50">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <span>{t('admin.dashboardTitle')}</span>
            <Shield className="w-6 h-6 text-red-400 shrink-0" />
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('admin.dashboardSubtitle')}</p>
        </div>
        <button
          type="button"
          onClick={() => navigate('/admin/users')}
          className="flex items-center justify-center gap-2 bg-red-600 hover:bg-red-500 text-white font-bold px-4 min-h-11 rounded-xl text-sm shadow-lg shadow-red-950 transition-all shrink-0"
        >
          <Users className="w-4 h-4" />
          <span>{t('admin.manageUsersBtn')}</span>
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          title={t('admin.totalPlatformUsers')}
          value={loading ? '...' : formatNumber(analytics?.totalUsers ?? 0, lang)}
          icon={Users}
          color="purple"
          description={t('admin.totalPlatformUsersDesc')}
        />
        <StatCard
          title={t('admin.registeredFarms')}
          value={loading ? '...' : formatNumber(analytics?.totalFarms ?? 0, lang)}
          icon={Tractor}
          color="emerald"
          description={t('admin.mappedFarmsDesc')}
        />
        <StatCard
          title={t('admin.totalCropsPlanted')}
          value={loading ? '...' : formatNumber(analytics?.totalCrops ?? 0, lang)}
          icon={Wheat}
          color="amber"
          description={t('admin.activeCropsDesc')}
        />
        <StatCard
          title={t('admin.neuralScans')}
          value={loading ? '...' : formatNumber(analytics?.totalAnalyses ?? 0, lang)}
          icon={Camera}
          color="blue"
          description={t('admin.leafDiagnosesDesc')}
        />
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-lg font-bold text-white flex items-center gap-2">
              <Users className="w-5 h-5 text-purple-400" />
              <span>{t('admin.rolesBreakdown')}</span>
            </h3>
            <button
              type="button"
              onClick={() => navigate('/admin/users')}
              className="text-xs text-purple-300 hover:underline flex items-center gap-1 min-h-9"
            >
              <span>{t('admin.viewUsersList')}</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="space-y-3">
            <div className="p-3 rounded-xl bg-slate-950/80 border border-slate-800 flex items-center justify-between text-xs">
              <span className="font-semibold text-slate-300">{t('admin.farmers')}</span>
              <span className="font-bold text-emerald-400 bg-emerald-950 px-2.5 py-0.5 rounded-full border border-emerald-800/50">
                {formatNumber(analytics?.totalFarmers || 0, lang)}
              </span>
            </div>
            <div className="p-3 rounded-xl bg-slate-950/80 border border-slate-800 flex items-center justify-between text-xs">
              <span className="font-semibold text-slate-300">{t('admin.experts')}</span>
              <span className="font-bold text-blue-400 bg-blue-950 px-2.5 py-0.5 rounded-full border border-blue-800/50">
                {formatNumber(analytics?.totalExperts || 0, lang)}
              </span>
            </div>
            <div className="p-3 rounded-xl bg-slate-950/80 border border-slate-800 flex items-center justify-between text-xs">
              <span className="font-semibold text-slate-300">{t('admin.admins')}</span>
              <span className="font-bold text-red-400 bg-red-950 px-2.5 py-0.5 rounded-full border border-red-800/50">
                {formatNumber(analytics?.totalAdmins || 0, lang)}
              </span>
            </div>
          </div>
        </div>

        <div className="bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-lg font-bold text-white flex items-center gap-2">
              <BookOpen className="w-5 h-5 text-emerald-400" />
              <span>{t('admin.ragEngineTitle')}</span>
            </h3>
            <button
              type="button"
              onClick={() => navigate('/admin/knowledge')}
              className="text-xs text-emerald-400 hover:underline flex items-center gap-1 min-h-9"
            >
              <span>{t('admin.manageKbBtn')}</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="p-4 rounded-xl bg-slate-950/80 border border-slate-800 text-xs space-y-2">
            <div className="flex justify-between items-center text-slate-300">
              <span>{t('admin.indexedDocs')}</span>
              <span className="font-bold text-emerald-400">{formatNumber(analytics?.totalKnowledgeDocuments || 0, lang)}</span>
            </div>
            <div className="flex justify-between items-center text-slate-300">
              <span>{t('admin.totalExpertQueries')}</span>
              <span className="font-bold text-blue-400">{formatNumber(analytics?.totalQueries || 0, lang)}</span>
            </div>
            <div className="flex justify-between items-center text-slate-300">
              <span>{t('admin.pendingTickets')}</span>
              <span className="font-bold text-amber-400">{formatNumber(analytics?.pendingQueries || 0, lang)}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default AdminDashboard;
