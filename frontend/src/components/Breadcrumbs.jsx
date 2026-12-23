import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { ChevronRight, Home } from 'lucide-react';

const ROUTE_LABEL_KEY = {
  '/farmer/today': 'sidebar.today',
  '/farmer/dashboard': 'sidebar.dashboard',
  '/farmer/spray-window': 'sidebar.sprayWindow',
  '/farmer/voice': 'sidebar.voice',
  '/farmer/alerts': 'sidebar.alerts',
  '/farmer/schemes': 'sidebar.schemes',
  '/farmer/loss-report': 'sidebar.lossReport',
  '/farmer/equipment': 'sidebar.equipment',
  '/farmer/profile': 'sidebar.profile',
  '/farmer/farms': 'sidebar.farms',
  '/farmer/crops': 'sidebar.crops',
  '/farmer/soil': 'sidebar.soil',
  '/farmer/irrigation': 'sidebar.irrigation',
  '/farmer/recommendation': 'sidebar.recommendation',
  '/farmer/image-analysis': 'sidebar.scanner',
  '/farmer/history': 'sidebar.history',
  '/farmer/queries': 'sidebar.queries',
  '/farmer/assistant': 'sidebar.assistant',
  '/expert/dashboard': 'sidebar.dashboard',
  '/expert/queries': 'sidebar.farmerQueries',
  '/admin/dashboard': 'sidebar.dashboard',
  '/admin/users': 'sidebar.userManagement',
  '/admin/knowledge': 'sidebar.knowledgeBase',
  '/admin/analytics': 'sidebar.analytics',
  '/admin/evaluation': 'sidebar.modelEvaluation',
  '/admin/schemes': 'sidebar.adminSchemes',
  '/admin/moderation': 'sidebar.adminModeration',
};

const Breadcrumbs = () => {
  const { pathname } = useLocation();
  const { t } = useTranslation();

  // Show on deep pages (skip primary Today / main dashboards)
  if (pathname === '/farmer/today' || pathname === '/expert/dashboard' || pathname === '/admin/dashboard') {
    return null;
  }

  let section = { label: t('breadcrumbs.farmer'), to: '/farmer/today' };
  if (pathname.startsWith('/expert')) {
    section = { label: t('breadcrumbs.expert'), to: '/expert/dashboard' };
  } else if (pathname.startsWith('/admin')) {
    section = { label: t('breadcrumbs.admin'), to: '/admin/dashboard' };
  }

  let currentLabel = ROUTE_LABEL_KEY[pathname] ? t(ROUTE_LABEL_KEY[pathname]) : null;
  if (!currentLabel && pathname.startsWith('/expert/queries/')) {
    currentLabel = t('sidebar.farmerQueries');
  }
  if (!currentLabel) return null;

  return (
    <nav aria-label={t('breadcrumbs.ariaLabel')} className="mb-4 flex items-center gap-1.5 text-xs text-slate-400">
      <Link to={section.to} className="inline-flex items-center gap-1 hover:text-emerald-400 transition-colors min-h-8">
        <Home className="w-3.5 h-3.5" aria-hidden="true" />
        <span>{section.label}</span>
      </Link>
      <ChevronRight className="w-3.5 h-3.5 text-slate-600 shrink-0" aria-hidden="true" />
      <span className="font-semibold text-slate-200 truncate">{currentLabel}</span>
    </nav>
  );
};

export default Breadcrumbs;
