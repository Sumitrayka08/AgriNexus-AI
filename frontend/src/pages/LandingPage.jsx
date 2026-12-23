import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { SUPPORTED_LANGUAGES } from '../i18n';
import { useTheme } from '../context/ThemeContext';
import api from '../services/api';
import { Button, Card, StatusPill } from '../components/ui';
import {
  Sprout,
  Globe,
  Sun,
  Moon,
  ArrowRight,
  Camera,
  Wind,
  ShieldCheck,
  Info,
} from 'lucide-react';

const LandingPage = () => {
  const { t, i18n } = useTranslation();
  const { isLight, toggleTheme } = useTheme();
  const [serviceState, setServiceState] = useState('checking'); // checking | ready | waking

  useEffect(() => {
    let active = true;
    api
      .get('/public/status', { timeout: 6000 })
      .then((res) => {
        if (!active) return;
        const aiState = String(res?.data?.aiState || '').toLowerCase();
        setServiceState(aiState === 'ready' ? 'ready' : 'waking');
      })
      .catch(() => {
        if (active) setServiceState('waking');
      });
    return () => {
      active = false;
    };
  }, []);

  const statusLabel =
    serviceState === 'ready'
      ? t('landing.statusReady')
      : serviceState === 'waking'
      ? t('landing.statusWaking')
      : t('landing.statusChecking');
  const statusKind = serviceState === 'ready' ? 'READY' : 'WAKING';

  const features = [
    {
      icon: Camera,
      title: t('landing.f1Title'),
      desc: t('landing.f1Desc'),
      img: '/landing/scanner.webp',
      alt: t('landing.f1Alt'),
    },
    {
      icon: Wind,
      title: t('landing.f2Title'),
      desc: t('landing.f2Desc'),
      img: '/landing/spray.webp',
      alt: t('landing.f2Alt'),
    },
    {
      icon: ShieldCheck,
      title: t('landing.f3Title'),
      desc: t('landing.f3Desc'),
      img: '/landing/schemes.webp',
      alt: t('landing.f3Alt'),
    },
  ];

  const steps = [
    { num: '1', title: t('landing.how1Title'), desc: t('landing.how1Desc') },
    { num: '2', title: t('landing.how2Title'), desc: t('landing.how2Desc') },
    { num: '3', title: t('landing.how3Title'), desc: t('landing.how3Desc') },
  ];

  const trustNotes = [t('landing.trust1'), t('landing.trust2'), t('landing.trust3'), t('landing.trust4')];

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col">
      <header className="sticky top-0 z-30 border-b border-slate-800 bg-slate-900/90 backdrop-blur-md">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-2">
          <Link to="/" className="flex items-center gap-2.5 min-h-11">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-emerald-600 to-teal-400 flex items-center justify-center shrink-0">
              <Sprout className="w-5 h-5 text-slate-950 stroke-[2.5]" aria-hidden="true" />
            </div>
            <span className="text-lg font-extrabold tracking-tight text-white">AgriNexus AI</span>
          </Link>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={toggleTheme}
              aria-label={t('theme.toggleLabel')}
              className="min-h-11 min-w-11 px-2.5 rounded-xl bg-slate-950 border border-slate-800 text-slate-200 hover:bg-slate-800 inline-flex items-center justify-center gap-1.5 text-xs font-semibold"
            >
              {isLight ? <Moon className="w-4 h-4" aria-hidden="true" /> : <Sun className="w-4 h-4 text-amber-300" aria-hidden="true" />}
              <span className="hidden sm:inline">{isLight ? t('theme.dark') : t('theme.light')}</span>
            </button>

            <div className="flex items-center gap-1.5 bg-slate-950 border border-slate-800 rounded-xl px-2 min-h-11">
              <Globe className="w-4 h-4 text-emerald-400 shrink-0" aria-hidden="true" />
              <select
                aria-label={t('nav.language')}
                value={i18n.language || 'en'}
                onChange={(e) => i18n.changeLanguage(e.target.value)}
                className="bg-transparent text-xs font-semibold text-slate-100 focus:outline-none cursor-pointer py-2"
              >
                {SUPPORTED_LANGUAGES.map((lang) => (
                  <option key={lang.code} value={lang.code} className="bg-slate-900 text-slate-100">
                    {lang.label}
                  </option>
                ))}
              </select>
            </div>

            <Link to="/login" className="hidden sm:inline-flex items-center justify-center min-h-11 px-4 rounded-xl border border-slate-700 text-xs font-semibold text-slate-100 hover:border-emerald-500">
              {t('landing.signIn')}
            </Link>
          </div>
        </div>
      </header>

      <main className="flex-1">
        {/* Hero */}
        <section className="max-w-6xl mx-auto px-4 sm:px-6 py-12 sm:py-16 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
          <div className="lg:col-span-7 space-y-5">
            <div className="flex flex-wrap items-center gap-2.5">
              <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-950 border border-emerald-700/60 text-emerald-300 text-xs font-bold">
                <Sprout className="w-3.5 h-3.5" aria-hidden="true" />
                <span>{t('landing.badge')}</span>
              </span>
              <StatusPill status={statusKind} label={statusLabel} />
            </div>

            <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-white leading-tight">
              {t('landing.heroTitle')}
            </h1>

            <p className="text-base sm:text-lg text-slate-300 leading-relaxed max-w-2xl">
              {t('landing.heroSubtitle')}
            </p>

            <div className="flex flex-wrap items-center gap-3 pt-1">
              <Link to="/register">
                <Button size="lg">
                  <span>{t('landing.createAccount')}</span>
                  <ArrowRight className="w-4 h-4" aria-hidden="true" />
                </Button>
              </Link>
              <Link to="/login">
                <Button variant="secondary" size="lg">
                  <span>{t('landing.signIn')}</span>
                </Button>
              </Link>
            </div>
          </div>

          <div className="lg:col-span-5">
            <Card className="p-4 sm:p-6 bg-slate-900/80 border-slate-800">
              <svg
                viewBox="0 0 400 280"
                className="w-full h-auto rounded-2xl"
                role="img"
                aria-label={t('landing.illustrationAlt')}
              >
                <defs>
                  <linearGradient id="skyGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="#0f172a" />
                    <stop offset="100%" stopColor="#064e3b" stopOpacity="0.45" />
                  </linearGradient>
                  <linearGradient id="fieldGrad" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0%" stopColor="#10b981" />
                    <stop offset="100%" stopColor="#0d9488" />
                  </linearGradient>
                </defs>
                <rect width="400" height="280" rx="20" fill="url(#skyGrad)" />
                <circle cx="320" cy="64" r="34" fill="#f59e0b" opacity="0.9" />
                <circle cx="320" cy="64" r="50" fill="#fbbf24" opacity="0.18" />
                <path d="M0 190 Q110 145 230 180 T400 165 L400 280 L0 280 Z" fill="#065f46" />
                <path d="M0 220 Q140 185 260 215 T400 200 L400 280 L0 280 Z" fill="url(#fieldGrad)" opacity="0.88" />
                <path d="M0 250 Q160 230 400 245 L400 280 L0 280 Z" fill="#047857" />
                <g transform="translate(86, 78)">
                  <rect width="92" height="92" rx="22" fill="#022c22" stroke="#34d399" strokeWidth="2.5" />
                  <path d="M46 68 C46 44 64 28 74 26 C72 48 60 66 46 68 Z" fill="#34d399" />
                  <path d="M46 68 C46 48 30 36 20 34 C22 52 34 66 46 68 Z" fill="#10b981" />
                  <circle cx="46" cy="24" r="4" fill="#fbbf24" />
                </g>
              </svg>
            </Card>
          </div>
        </section>

        {/* Three Signature Features */}
        <section className="max-w-6xl mx-auto px-4 sm:px-6 py-10 space-y-6">
          <div className="space-y-1">
            <h2 className="text-2xl sm:text-3xl font-bold text-white">{t('landing.featuresTitle')}</h2>
            <p className="text-sm text-slate-400">{t('landing.featuresSubtitle')}</p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
            {features.map((feat) => {
              const Icon = feat.icon;
              return (
                <Card key={feat.title} interactive className="flex flex-col justify-between gap-4">
                  <div className="space-y-3">
                    <div className="w-11 h-11 rounded-2xl bg-emerald-500/15 text-emerald-300 flex items-center justify-center">
                      <Icon className="w-5 h-5" aria-hidden="true" />
                    </div>
                    <h3 className="text-lg font-bold text-white">{feat.title}</h3>
                    <p className="text-sm text-slate-300 leading-relaxed">{feat.desc}</p>
                  </div>
                  <img
                    src={feat.img}
                    alt={feat.alt}
                    loading="lazy"
                    width={480}
                    height={300}
                    className="w-full h-44 object-cover rounded-2xl border border-slate-800"
                  />
                </Card>
              );
            })}
          </div>
        </section>

        {/* How It Works */}
        <section className="max-w-6xl mx-auto px-4 sm:px-6 py-8">
          <Card className="p-6 sm:p-8 space-y-6">
            <h2 className="text-xl sm:text-2xl font-bold text-white">{t('landing.howTitle')}</h2>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
              {steps.map((s) => (
                <div key={s.num} className="rounded-2xl bg-slate-950/70 border border-slate-800 p-4 space-y-2">
                  <span className="w-8 h-8 rounded-full bg-emerald-500 text-slate-950 font-extrabold text-sm inline-flex items-center justify-center">
                    {s.num}
                  </span>
                  <h3 className="text-base font-bold text-white">{s.title}</h3>
                  <p className="text-xs text-slate-300 leading-relaxed">{s.desc}</p>
                </div>
              ))}
            </div>
          </Card>
        </section>

        {/* Trust & Honesty Notes */}
        <section className="max-w-6xl mx-auto px-4 sm:px-6 py-8">
          <Card className="p-6 space-y-4 border-amber-700/40 bg-amber-950/20">
            <h2 className="text-lg font-bold text-white flex items-center gap-2">
              <Info className="w-5 h-5 text-amber-300 shrink-0" aria-hidden="true" />
              <span>{t('landing.trustTitle')}</span>
            </h2>
            <ul className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs text-slate-300">
              {trustNotes.map((note) => (
                <li key={note} className="rounded-xl bg-slate-900/70 border border-slate-800 p-3 leading-relaxed">
                  {note}
                </li>
              ))}
            </ul>
          </Card>
        </section>
      </main>

      <footer className="border-t border-slate-800 bg-slate-900/60 py-6 px-4 sm:px-6">
        <div className="max-w-6xl mx-auto flex flex-wrap items-center justify-between gap-3 text-xs text-slate-400">
          <span>{t('landing.footerNote')}</span>
          <a
            href="https://github.com/Sumitrayka08/AgriNexus-AI"
            target="_blank"
            rel="noopener noreferrer"
            className="text-emerald-400 hover:underline font-semibold min-h-9 inline-flex items-center"
          >
            {t('landing.footerGithub')}
          </a>
        </div>
      </footer>
    </div>
  );
};

export default LandingPage;
