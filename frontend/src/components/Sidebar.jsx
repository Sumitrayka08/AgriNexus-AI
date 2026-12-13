import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTranslation } from 'react-i18next';
import {
  LayoutDashboard,
  User,
  Tractor,
  Wheat,
  Droplet,
  CloudSun,
  Sparkles,
  Camera,
  History,
  MessageSquare,
  Bot,
  Users,
  BookOpen,
  BarChart3,
  Activity,
} from 'lucide-react';

const Sidebar = () => {
  const { user } = useAuth();
  const { t } = useTranslation();
  const role = user?.role;

  const farmerLinks = [
    { to: '/farmer/dashboard', label: t('sidebar.dashboard'), icon: LayoutDashboard },
    { to: '/farmer/profile', label: t('sidebar.profile'), icon: User },
    { to: '/farmer/farms', label: t('sidebar.farms'), icon: Tractor },
    { to: '/farmer/crops', label: t('sidebar.crops'), icon: Wheat },
    { to: '/farmer/soil', label: t('sidebar.soil'), icon: CloudSun },
    { to: '/farmer/irrigation', label: t('sidebar.irrigation'), icon: Droplet },
    { to: '/farmer/recommendation', label: t('sidebar.recommendation'), icon: Sparkles },
    { to: '/farmer/image-analysis', label: t('sidebar.scanner'), icon: Camera },
    { to: '/farmer/history', label: t('sidebar.history'), icon: History },
    { to: '/farmer/queries', label: t('sidebar.queries'), icon: MessageSquare },
    { to: '/farmer/assistant', label: t('sidebar.assistant'), icon: Bot },
  ];

  const expertLinks = [
    { to: '/expert/dashboard', label: t('sidebar.dashboard'), icon: LayoutDashboard },
    { to: '/expert/queries', label: t('sidebar.farmerQueries'), icon: MessageSquare },
  ];

  const adminLinks = [
    { to: '/admin/dashboard', label: t('sidebar.dashboard'), icon: LayoutDashboard },
    { to: '/admin/users', label: t('sidebar.userManagement'), icon: Users },
    { to: '/admin/knowledge', label: t('sidebar.knowledgeBase'), icon: BookOpen },
    { to: '/admin/analytics', label: t('sidebar.analytics'), icon: BarChart3 },
    { to: '/admin/evaluation', label: t('sidebar.modelEvaluation'), icon: Activity },
  ];

  let links = [];
  if (role === 'FARMER') links = farmerLinks;
  else if (role === 'EXPERT') links = expertLinks;
  else if (role === 'ADMIN') links = adminLinks;

  const localizedRole = role ? t(`nav.roles.${role}`, role) : '';

  return (
    <aside className="w-64 bg-slate-900/60 border-r border-slate-800 flex flex-col justify-between min-h-[calc(100vh-4rem)] p-4">
      <div className="space-y-1">
        <p className="px-3 text-xs font-semibold text-slate-500 uppercase tracking-wider mb-3">
          {t('sidebar.portal', { role: localizedRole })}
        </p>
        {links.map((link) => {
          const Icon = link.icon;
          return (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 shadow-sm'
                    : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/50'
                }`
              }
            >
              <Icon className="w-4 h-4 stroke-[2]" />
              <span>{link.label}</span>
            </NavLink>
          );
        })}
      </div>

      <div className="mt-8 p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 text-xs text-slate-500">
        <p className="font-semibold text-slate-400">AgriNexus AI v1.0</p>
        <p className="mt-0.5">{t('sidebar.footerTagline')}</p>
      </div>
    </aside>
  );
};

export default Sidebar;
