import React, { useEffect } from 'react';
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
  X,
} from 'lucide-react';

const Sidebar = ({ mobileOpen = false, onClose }) => {
  const { user } = useAuth();
  const { t } = useTranslation();
  const role = user?.role;

  useEffect(() => {
    if (!mobileOpen || typeof window === 'undefined') return undefined;
    const handleKey = (e) => {
      if (e.key === 'Escape') {
        onClose?.();
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [mobileOpen, onClose]);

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

  const navContent = (
    <>
      <div className="space-y-1">
        <div className="flex items-center justify-between px-3 mb-3">
          <p className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
            {t('sidebar.portal', { role: localizedRole })}
          </p>
          {onClose && (
            <button
              type="button"
              onClick={onClose}
              aria-label={t('nav.closeMenu')}
              className="md:hidden inline-flex items-center justify-center min-h-11 min-w-11 rounded-lg text-slate-300 hover:text-white hover:bg-slate-800"
            >
              <X className="w-5 h-5" />
            </button>
          )}
        </div>
        {links.map((link) => {
          const Icon = link.icon;
          return (
            <NavLink
              key={link.to}
              to={link.to}
              onClick={() => onClose?.()}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 min-h-11 rounded-xl text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-emerald-500/10 text-emerald-300 border border-emerald-500/30 shadow-sm'
                    : 'text-slate-300 hover:text-white hover:bg-slate-800/60'
                }`
              }
            >
              <Icon className="w-4 h-4 stroke-[2] shrink-0" />
              <span className="min-w-0 break-words">{link.label}</span>
            </NavLink>
          );
        })}
      </div>

      <div className="mt-8 p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 text-xs text-slate-400">
        <p className="font-semibold text-slate-300">AgriNexus AI v1.0</p>
        <p className="mt-0.5">{t('sidebar.footerTagline')}</p>
      </div>
    </>
  );

  return (
    <>
      <aside className="hidden md:flex w-64 shrink-0 bg-slate-900/60 border-r border-slate-800 flex-col justify-between min-h-[calc(100vh-4rem)] p-4">
        {navContent}
      </aside>

      {mobileOpen && (
        <div
          id="mobile-sidebar"
          role="dialog"
          aria-modal="true"
          aria-label={t('sidebar.portal', { role: localizedRole })}
          className="fixed inset-0 z-50 flex md:hidden"
        >
          <button
            type="button"
            aria-label={t('nav.closeMenu')}
            onClick={onClose}
            className="fixed inset-0 bg-slate-950/80 backdrop-blur-xs"
          />
          <aside className="relative z-10 w-72 max-w-[85vw] bg-slate-900 border-r border-slate-800 flex flex-col justify-between h-full overflow-y-auto p-4 shadow-2xl">
            {navContent}
          </aside>
        </div>
      )}
    </>
  );
};

export default Sidebar;
