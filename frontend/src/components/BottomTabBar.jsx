import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTranslation } from 'react-i18next';
import { Sun, Camera, Wind, Award, Menu, LayoutDashboard, MessageSquare, Users, ShieldAlert } from 'lucide-react';

const BottomTabBar = ({ onOpenMore }) => {
  const { user } = useAuth();
  const { t } = useTranslation();

  if (!user) return null;

  let items = [];
  if (user.role === 'FARMER') {
    items = [
      { to: '/farmer/today', label: t('sidebar.today'), icon: Sun },
      { to: '/farmer/image-analysis', label: t('nav.scan'), icon: Camera },
      { to: '/farmer/spray-window', label: t('nav.weather'), icon: Wind },
      { to: '/farmer/schemes', label: t('sidebar.schemes'), icon: Award },
    ];
  } else if (user.role === 'EXPERT') {
    items = [
      { to: '/expert/dashboard', label: t('sidebar.dashboard'), icon: LayoutDashboard },
      { to: '/expert/queries', label: t('sidebar.farmerQueries'), icon: MessageSquare },
    ];
  } else {
    items = [
      { to: '/admin/dashboard', label: t('sidebar.dashboard'), icon: LayoutDashboard },
      { to: '/admin/users', label: t('sidebar.userManagement'), icon: Users },
      { to: '/admin/schemes', label: t('sidebar.adminSchemes'), icon: Award },
      { to: '/admin/moderation', label: t('sidebar.adminModeration'), icon: ShieldAlert },
    ];
  }

  return (
    <nav
      aria-label={t('nav.bottomBarLabel')}
      className="md:hidden fixed bottom-0 inset-x-0 z-40 bg-slate-900/95 backdrop-blur-md border-t border-slate-800 px-1 py-1 grid grid-flow-col auto-cols-fr gap-0.5"
    >
      {items.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) =>
              `min-h-12 flex flex-col items-center justify-center gap-0.5 rounded-xl px-1 text-[11px] font-semibold transition-colors ${
                isActive ? 'text-emerald-300 bg-emerald-500/10' : 'text-slate-300 hover:text-white'
              }`
            }
          >
            <Icon className="w-4 h-4 shrink-0" aria-hidden="true" />
            <span className="truncate max-w-full">{item.label}</span>
          </NavLink>
        );
      })}
      <button
        type="button"
        onClick={onOpenMore}
        aria-label={t('nav.more')}
        className="min-h-12 flex flex-col items-center justify-center gap-0.5 rounded-xl px-1 text-[11px] font-semibold text-slate-300 hover:text-white transition-colors"
      >
        <Menu className="w-4 h-4 shrink-0" aria-hidden="true" />
        <span className="truncate max-w-full">{t('nav.more')}</span>
      </button>
    </nav>
  );
};

export default BottomTabBar;
