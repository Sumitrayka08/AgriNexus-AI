import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { useTranslation } from 'react-i18next';
import {
  SUPPORTED_LANGUAGES,
  detectSuggestedLanguage,
  dismissLanguageSuggestion,
} from '../i18n';
import { Sprout, LogOut, Shield, Award, Globe, Menu, X, QrCode, Bell, Sparkles, Mic, Sun, Moon } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { useEffect } from 'react';
import { alertService } from '../services/alertService';
import { useAccessibility } from '../context/AccessibilityContext';
import { useTheme } from '../context/ThemeContext';
import QrModal from './QrModal';
import OfflineQueueBanner from './OfflineQueueBanner';

const Navbar = ({ onToggleSidebar, mobileMenuOpen = false }) => {
  const { user, logout } = useAuth();
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const { lowLiteracyMode, toggleLowLiteracyMode } = useAccessibility();
  const { isLight, toggleTheme } = useTheme();
  const [suggestedLang, setSuggestedLang] = useState(() => detectSuggestedLanguage());
  const [qrOpen, setQrOpen] = useState(false);
  const [urgentCount, setUrgentCount] = useState(0);
  const [activeAlertCount, setActiveAlertCount] = useState(0);

  useEffect(() => {
    if (!user || user.role !== 'FARMER') return undefined;
    let active = true;
    const refreshAlerts = () => {
      alertService
        .getAlerts({ lang: i18n.language || 'en', includeDismissed: false })
        .then((res) => {
          if (!active || !res) return;
          setUrgentCount(res.urgentCount || 0);
          setActiveAlertCount(res.activeCount || 0);
        })
        .catch(() => {});
    };
    refreshAlerts();
    window.addEventListener('agrinexus-alerts-updated', refreshAlerts);
    return () => {
      active = false;
      window.removeEventListener('agrinexus-alerts-updated', refreshAlerts);
    };
  }, [user, i18n.language]);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const handleLanguageChange = (e) => {
    const next = e.target.value;
    i18n.changeLanguage(next);
    setSuggestedLang(null);
  };

  const handleAcceptSuggestion = () => {
    if (!suggestedLang) return;
    i18n.changeLanguage(suggestedLang);
    dismissLanguageSuggestion();
    setSuggestedLang(null);
  };

  const handleDismissSuggestion = () => {
    dismissLanguageSuggestion();
    setSuggestedLang(null);
  };

  const suggestedInfo = SUPPORTED_LANGUAGES.find((l) => l.code === suggestedLang);

  const getRoleBadge = (role) => {
    switch (role) {
      case 'ADMIN':
        return (
          <span className="hidden lg:flex items-center gap-1 bg-red-950 text-red-400 text-xs px-2.5 py-1 rounded-full font-semibold border border-red-800/50">
            <Shield className="w-3 h-3" /> {t('nav.roles.ADMIN')}
          </span>
        );
      case 'EXPERT':
        return (
          <span className="hidden lg:flex items-center gap-1 bg-blue-950 text-blue-400 text-xs px-2.5 py-1 rounded-full font-semibold border border-blue-800/50">
            <Award className="w-3 h-3" /> {t('nav.roles.EXPERT')}
          </span>
        );
      default:
        return (
          <span className="hidden lg:flex items-center gap-1 bg-emerald-950 text-emerald-400 text-xs px-2.5 py-1 rounded-full font-semibold border border-emerald-800/50">
            <Sprout className="w-3 h-3" /> {t('nav.roles.FARMER')}
          </span>
        );
    }
  };

  return (
    <>
      <header className="min-h-16 bg-slate-900/90 backdrop-blur-md border-b border-slate-800 px-3 sm:px-6 flex items-center justify-between gap-2 sticky top-0 z-40">
        <div className="flex items-center gap-2 sm:gap-3 min-w-0">
          {user && onToggleSidebar && (
            <button
              type="button"
              onClick={onToggleSidebar}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-sidebar"
              aria-label={mobileMenuOpen ? t('nav.closeMenu') : t('nav.openMenu')}
              className="md:hidden inline-flex items-center justify-center min-h-11 min-w-11 rounded-xl border border-slate-700 bg-slate-800/90 text-slate-200 hover:bg-slate-700 shrink-0"
            >
              {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
            </button>
          )}
          <button
            type="button"
            aria-label="AgriNexus AI"
            className="flex items-center gap-2.5 text-left min-w-0 min-h-11 rounded-xl px-1"
            onClick={() => navigate('/')}
          >
            <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-gradient-to-tr from-emerald-600 to-teal-400 flex items-center justify-center shadow-lg shadow-emerald-900/30 shrink-0">
              <Sprout className="w-5 h-5 sm:w-6 sm:h-6 text-slate-950 stroke-[2.5]" />
            </div>
            <div className="min-w-0 hidden md:block">
              <h1 className="text-base sm:text-xl font-bold tracking-tight text-white flex items-center gap-1 truncate">
                AgriNexus <span className="text-emerald-400 text-xs sm:text-sm font-semibold px-1.5 py-0.5 bg-emerald-950/80 rounded border border-emerald-500/30">AI</span>
              </h1>
              <p className="text-xs text-slate-400 font-medium hidden xl:block truncate">{t('nav.subtitle')}</p>
            </div>
          </button>
        </div>

        <div className="flex items-center gap-1.5 sm:gap-2.5 shrink-0">
          {user?.role === 'FARMER' && (
            <>
              <button
                type="button"
                onClick={() => navigate('/farmer/voice')}
                aria-label={t('sidebar.voice')}
                title={t('sidebar.voice')}
                className="hidden sm:inline-flex items-center justify-center bg-slate-950 hover:bg-slate-800 border border-slate-700 text-violet-300 min-w-11 min-h-11 rounded-lg transition-colors shrink-0"
              >
                <Mic className="w-4 h-4 shrink-0" />
              </button>

              <button
                type="button"
                onClick={() => navigate('/farmer/alerts')}
                aria-label={t('sidebar.alerts')}
                title={t('sidebar.alerts')}
                className="relative inline-flex items-center justify-center bg-slate-950 hover:bg-slate-800 border border-slate-700 text-amber-300 min-w-11 min-h-11 rounded-lg transition-colors shrink-0"
              >
                <Bell className="w-4 h-4 shrink-0" />
                {activeAlertCount > 0 && (
                  <span
                    className={`absolute -top-1 -right-1 min-w-5 h-5 px-1 rounded-full text-[10px] font-bold flex items-center justify-center border ${
                      urgentCount > 0
                        ? 'bg-rose-500 text-white border-rose-200'
                        : 'bg-amber-400 text-slate-950 border-amber-200'
                    }`}
                  >
                    {activeAlertCount}
                  </span>
                )}
              </button>

              <button
                type="button"
                onClick={toggleLowLiteracyMode}
                aria-pressed={lowLiteracyMode}
                aria-label={t('accessibility.toggleLabel')}
                title={t('accessibility.toggleLabel')}
                className={`hidden sm:inline-flex items-center gap-1.5 px-2.5 min-h-11 rounded-lg text-xs font-medium border transition-colors ${
                  lowLiteracyMode
                    ? 'bg-amber-500/20 border-amber-400 text-amber-200'
                    : 'bg-slate-950 border-slate-700 text-slate-200 hover:bg-slate-800'
                }`}
              >
                <Sparkles className="w-4 h-4 shrink-0" />
                <span className="hidden xl:inline">
                  {lowLiteracyMode ? t('accessibility.simpleShortOn') : t('accessibility.simpleShortOff')}
                </span>
              </button>
            </>
          )}

          <button
            type="button"
            onClick={toggleTheme}
            aria-label={t('theme.toggleLabel')}
            title={t('theme.toggleLabel')}
            className="inline-flex items-center justify-center gap-1 bg-slate-950 hover:bg-slate-800 border border-slate-700 text-slate-200 min-w-11 min-h-11 px-2 rounded-lg text-xs font-medium transition-colors"
          >
            {isLight ? <Moon className="w-4 h-4 shrink-0" /> : <Sun className="w-4 h-4 text-amber-300 shrink-0" />}
          </button>

          <button
            type="button"
            onClick={() => setQrOpen(true)}
            aria-label={t('pwa.openOnPhone')}
            title={t('pwa.openOnPhone')}
            className="hidden sm:flex items-center gap-1.5 bg-slate-950 hover:bg-slate-800 border border-slate-700 text-slate-200 px-2.5 min-h-11 rounded-lg text-xs font-medium transition-colors"
          >
            <QrCode className="w-4 h-4 text-emerald-400 shrink-0" />
            <span className="hidden xl:inline">{t('pwa.openOnPhone')}</span>
          </button>

          <div className="flex items-center gap-1.5 bg-slate-950 border border-slate-700 rounded-lg px-2 min-h-11">
            <Globe className="hidden sm:block w-4 h-4 text-emerald-400 shrink-0" />
            <select
              aria-label={t('nav.language')}
              value={i18n.language || 'en'}
              onChange={handleLanguageChange}
              className="bg-transparent text-xs font-medium text-slate-100 focus:outline-none cursor-pointer py-2"
            >
              {SUPPORTED_LANGUAGES.map((lang) => (
                <option key={lang.code} value={lang.code} className="bg-slate-900 text-slate-100">
                  {lang.label}
                </option>
              ))}
            </select>
          </div>

          {user && (
            <div className="flex items-center gap-2 sm:gap-3">
              {getRoleBadge(user.role)}
              <div className="hidden md:flex flex-col text-right">
                <span className="text-sm font-medium text-slate-200">{user.name}</span>
                <span className="text-xs text-slate-400">{user.email}</span>
              </div>
              <button
                type="button"
                onClick={handleLogout}
                className="flex items-center gap-1.5 bg-slate-800 hover:bg-slate-700 text-slate-200 hover:text-white px-3 min-h-11 rounded-lg text-xs font-medium transition-colors border border-slate-700"
                title={t('nav.logout')}
                aria-label={t('nav.logout')}
              >
                <LogOut className="w-4 h-4" />
                <span className="hidden sm:inline">{t('nav.logout')}</span>
              </button>
            </div>
          )}
        </div>
      </header>

      {suggestedInfo && i18n.language !== suggestedInfo.code && (
        <div
          role="region"
          aria-label={t('nav.language')}
          className="bg-emerald-950/90 border-b border-emerald-700/60 px-4 py-2 text-xs text-emerald-100 flex flex-wrap items-center justify-between gap-2"
        >
          <span>{t('nav.suggestLangPrompt', { language: suggestedInfo.label })}</span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={handleAcceptSuggestion}
              className="px-3 min-h-9 rounded-lg bg-emerald-500 text-slate-950 font-semibold hover:bg-emerald-400 transition-colors"
            >
              {t('nav.switchToLang', { language: suggestedInfo.label })}
            </button>
            <button
              type="button"
              onClick={handleDismissSuggestion}
              className="px-2.5 min-h-9 rounded-lg border border-emerald-600/50 text-emerald-200 hover:bg-emerald-900/60"
            >
              {t('common.dismiss')}
            </button>
          </div>
        </div>
      )}
      <OfflineQueueBanner />
      <QrModal open={qrOpen} onClose={() => setQrOpen(false)} />
    </>
  );
};

export default Navbar;
