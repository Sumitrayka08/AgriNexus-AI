import React from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import { Compass, ArrowLeft } from 'lucide-react';

const NotFound = () => {
  const { t } = useTranslation();
  const { isAuthenticated, role } = useAuth();

  const homePath = !isAuthenticated
    ? '/login'
    : role === 'ADMIN'
      ? '/admin/dashboard'
      : role === 'EXPERT'
        ? '/expert/dashboard'
        : '/farmer/dashboard';

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex items-center justify-center p-6">
      <div className="max-w-md w-full bg-slate-900/90 border border-slate-800 rounded-3xl p-8 text-center space-y-5 shadow-2xl">
        <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-emerald-950 border border-emerald-800 text-emerald-400">
          <Compass className="w-7 h-7" />
        </div>
        <div className="space-y-2">
          <p className="text-xs font-bold tracking-widest uppercase text-emerald-400">
            {t('errors.notFoundCode')}
          </p>
          <h1 className="text-2xl font-extrabold text-white">{t('errors.notFoundTitle')}</h1>
          <p className="text-sm text-slate-400 leading-relaxed">{t('errors.notFoundBody')}</p>
        </div>
        <Link
          to={homePath}
          className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold text-sm transition-colors"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>{isAuthenticated ? t('errors.backToDashboard') : t('errors.backToLogin')}</span>
        </Link>
      </div>
    </div>
  );
};

export default NotFound;
