import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { adminService } from '../../services/adminService';
import StatCard from '../../components/StatCard';
import { BarChart3, Users, Tractor, Wheat, Camera, MessageSquare, BookOpen, Shield } from 'lucide-react';
import { formatNumber } from '../../utils/formatters';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  LineChart,
  Line,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  Legend,
} from 'recharts';

const ROLE_COLORS = ['#10b981', '#3b82f6', '#ef4444'];

const AdminAnalytics = () => {
  const { t, i18n } = useTranslation();
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const lang = i18n.language || 'en';

  useEffect(() => {
    const fetchAnalytics = async () => {
      try {
        const data = await adminService.getAnalytics();
        setAnalytics(data);
      } catch (err) {
        console.error('Failed to load analytics:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchAnalytics();
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <BarChart3 className="w-6 h-6 text-purple-400 shrink-0" />
            <span>{t('admin.analyticsTitle')}</span>
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('admin.analyticsSubtitle')}</p>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title={t('admin.totalUsers')} value={loading ? '...' : formatNumber(analytics?.totalUsers ?? 0, lang)} icon={Users} color="purple" description={t('admin.totalUsersDesc')} />
        <StatCard title={t('admin.totalFarmers')} value={loading ? '...' : formatNumber(analytics?.totalFarmers ?? 0, lang)} icon={Users} color="emerald" description={t('admin.totalFarmersDesc')} />
        <StatCard title={t('admin.totalExperts')} value={loading ? '...' : formatNumber(analytics?.totalExperts ?? 0, lang)} icon={Shield} color="blue" description={t('admin.totalExpertsDesc')} />
        <StatCard title={t('admin.totalFarms')} value={loading ? '...' : formatNumber(analytics?.totalFarms ?? 0, lang)} icon={Tractor} color="amber" description={t('admin.mappedFarmsDesc')} />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title={t('admin.plantedCrops')} value={loading ? '...' : formatNumber(analytics?.totalCrops ?? 0, lang)} icon={Wheat} color="amber" description={t('admin.cropCyclesTracked')} />
        <StatCard title={t('admin.neuralScans')} value={loading ? '...' : formatNumber(analytics?.totalAnalyses ?? 0, lang)} icon={Camera} color="purple" description={t('admin.leafDiagnosesDesc')} />
        <StatCard title={t('admin.expertTickets')} value={loading ? '...' : formatNumber(analytics?.totalQueries ?? 0, lang)} icon={MessageSquare} color="blue" description={t('admin.totalFarmerTickets')} />
        <StatCard title={t('admin.ragIndexedDocs')} value={loading ? '...' : formatNumber(analytics?.totalKnowledgeDocuments ?? 0, lang)} icon={BookOpen} color="emerald" description={t('admin.kbEntries')} />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3">
          <h3 className="text-sm font-semibold text-white">{t('admin.usersByRoleChart')}</h3>
          <div className="h-64 w-full min-w-0">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={analytics?.usersByRole || []}
                  dataKey="count"
                  nameKey="role"
                  cx="50%"
                  cy="50%"
                  outerRadius={75}
                  label
                >
                  {(analytics?.usersByRole || []).map((entry, idx) => (
                    <Cell key={entry.role} fill={ROLE_COLORS[idx % ROLE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#fff', fontSize: 12 }} />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3">
          <h3 className="text-sm font-semibold text-white">{t('admin.analysesPerDayChart')}</h3>
          <div className="h-64 w-full min-w-0">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={analytics?.analysesPerDay || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="date" tick={{ fill: '#94a3b8', fontSize: 10 }} />
                <YAxis allowDecimals={false} tick={{ fill: '#94a3b8', fontSize: 11 }} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#fff', fontSize: 12 }} />
                <Line type="monotone" dataKey="count" stroke="#a855f7" strokeWidth={2} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 space-y-3">
          <h3 className="text-sm font-semibold text-white">{t('admin.topDiseasesChart')}</h3>
          <div className="h-64 w-full min-w-0">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={analytics?.topDiseases || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="disease" tick={{ fill: '#94a3b8', fontSize: 10 }} interval={0} angle={-15} textAnchor="end" height={55} />
                <YAxis allowDecimals={false} tick={{ fill: '#94a3b8', fontSize: 11 }} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#fff', fontSize: 12 }} />
                <Bar dataKey="count" fill="#10b981" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
    </div>
  );
};

export default AdminAnalytics;
