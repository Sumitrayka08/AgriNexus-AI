import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import { SUPPORTED_LANGUAGES } from '../i18n';
import { useAccessibility } from '../context/AccessibilityContext';
import { farmerService } from '../services/farmerService';
import { farmService } from '../services/farmService';
import { CropIconPicker } from './VisualPickers';
import { Button, Stepper } from './ui';
import { Globe, MapPin, Sprout, CheckCircle2, ArrowRight, ArrowLeft, X, Sparkles } from 'lucide-react';

const SOIL_TYPES = ['Alluvial', 'Black Cotton', 'Red Laterite', 'Loamy', 'Clayey', 'Sandy'];

const DRAFT_KEY_PREFIX = 'agrinexus_onboarding_draft_';
const DISMISS_KEY_PREFIX = 'agrinexus_onboarding_done_';

export const resetOnboardingDismiss = (userId) => {
  try {
    localStorage.removeItem(`${DISMISS_KEY_PREFIX}${userId || 'anon'}`);
  } catch {
    // Ignore storage error
  }
};

const FarmerOnboardingWizard = ({ open, onClose, onCompleted }) => {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const { lowLiteracyMode, toggleLowLiteracyMode } = useAccessibility();

  const userKey = user?.id || user?.email || 'anon';
  const draftKey = `${DRAFT_KEY_PREFIX}${userKey}`;
  const doneKey = `${DISMISS_KEY_PREFIX}${userKey}`;

  const [step, setStep] = useState(0);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState(() => {
    try {
      const saved = localStorage.getItem(draftKey);
      if (saved) return JSON.parse(saved);
    } catch {
      // Ignore invalid JSON
    }
    return {
      farmName: '',
      state: 'Telangana',
      district: '',
      village: '',
      landArea: '2.5',
      soilType: 'Loamy',
      preferredCrops: 'Rice',
    };
  });

  useEffect(() => {
    if (!open) return;
    try {
      localStorage.setItem(draftKey, JSON.stringify(form));
    } catch {
      // Ignore storage quota failures
    }
  }, [form, draftKey, open]);

  if (!open) return null;

  const steps = [
    t('onboarding.step1'),
    t('onboarding.step2'),
    t('onboarding.step3'),
    t('onboarding.step4'),
  ];

  const handleDismiss = () => {
    try {
      localStorage.setItem(doneKey, '1');
    } catch {
      // Ignore
    }
    onClose?.();
  };

  const handleUseGps = () => {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setForm((prev) => ({
          ...prev,
          latitude: Number(pos.coords.latitude.toFixed(5)),
          longitude: Number(pos.coords.longitude.toFixed(5)),
        }));
      },
      () => {},
      { timeout: 6000 }
    );
  };

  const handleFinish = async () => {
    setSaving(true);
    setError('');
    try {
      const landNum = Math.max(0.1, Number(form.landArea) || 2.0);
      await farmerService.updateProfile({
        preferredLanguage: i18n.language || 'en',
        state: form.state || 'Telangana',
        district: form.district || 'Karimnagar',
        village: form.village || '',
        landArea: landNum,
        soilType: form.soilType || 'Loamy',
        preferredCrops: form.preferredCrops || 'Rice',
        lowLiteracyMode,
      });

      const plotLocation = [form.district, form.state].filter(Boolean).join(', ') || form.state || 'Telangana';
      await farmService.createFarm({
        farmName: (form.farmName || '').trim() || t('onboarding.defaultPlotName'),
        location: plotLocation,
        area: landNum,
        soilType: form.soilType || 'Loamy',
        irrigationMethod: 'Rainfed / Canal',
        latitude: form.latitude ?? null,
        longitude: form.longitude ?? null,
      });

      try {
        localStorage.removeItem(draftKey);
        localStorage.setItem(doneKey, '1');
      } catch {
        // Ignore
      }
      onCompleted?.();
      onClose?.();
    } catch (err) {
      setError(err?.response?.data?.message || t('onboarding.saveErr'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="onboarding-wizard-title"
      className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4"
    >
      <div className="w-full max-w-xl rounded-3xl bg-slate-900 border border-slate-800 p-6 space-y-5 shadow-2xl max-h-[92vh] overflow-y-auto">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 id="onboarding-wizard-title" className="text-xl font-bold text-white flex items-center gap-2">
              <Sprout className="w-5 h-5 text-emerald-400" aria-hidden="true" />
              <span>{t('onboarding.title')}</span>
            </h2>
            <p className="text-xs text-slate-300 mt-0.5">{t('onboarding.subtitle')}</p>
          </div>
          <button
            type="button"
            aria-label={t('onboarding.skipBtn')}
            onClick={handleDismiss}
            className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-xl text-slate-400 hover:text-white hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <Stepper steps={steps} current={step} />

        {error && (
          <div className="rounded-xl bg-rose-950/60 border border-rose-700/60 p-3 text-xs text-rose-200">
            {error}
          </div>
        )}

        {step === 0 && (
          <div className="space-y-4">
            <div>
              <p className="text-xs font-semibold uppercase text-slate-300 mb-2 flex items-center gap-1.5">
                <Globe className="w-4 h-4 text-emerald-400" aria-hidden="true" />
                <span>{t('onboarding.chooseLangLabel')}</span>
              </p>
              <div className="grid grid-cols-3 gap-2">
                {SUPPORTED_LANGUAGES.map((l) => (
                  <button
                    key={l.code}
                    type="button"
                    onClick={() => i18n.changeLanguage(l.code)}
                    className={`min-h-12 rounded-xl border text-sm font-bold transition-colors ${
                      (i18n.language || 'en') === l.code
                        ? 'bg-emerald-500 text-slate-950 border-emerald-400'
                        : 'bg-slate-950 border-slate-800 text-slate-200 hover:bg-slate-800'
                    }`}
                  >
                    {l.label}
                  </button>
                ))}
              </div>
            </div>

            <button
              type="button"
              onClick={toggleLowLiteracyMode}
              aria-pressed={lowLiteracyMode}
              className={`w-full min-h-12 px-4 rounded-xl border flex items-center justify-between text-xs font-semibold ${
                lowLiteracyMode
                  ? 'bg-amber-500/20 border-amber-400 text-amber-200'
                  : 'bg-slate-950 border-slate-800 text-slate-200 hover:bg-slate-800'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <Sparkles className="w-4 h-4" aria-hidden="true" />
                <span>{t('onboarding.simpleModeToggle')}</span>
              </span>
              <span>{lowLiteracyMode ? t('accessibility.simpleShortOn') : t('accessibility.simpleShortOff')}</span>
            </button>
          </div>
        )}

        {step === 1 && (
          <div className="space-y-3">
            <div>
              <label htmlFor="onb-farm-name" className="block text-xs font-semibold uppercase text-slate-300 mb-1">
                {t('onboarding.plotNameLabel')}
              </label>
              <input
                id="onb-farm-name"
                type="text"
                value={form.farmName}
                onChange={(e) => setForm((p) => ({ ...p, farmName: e.target.value }))}
                placeholder={t('onboarding.defaultPlotName')}
                className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label htmlFor="onb-state" className="block text-xs font-semibold uppercase text-slate-300 mb-1">
                  {t('onboarding.stateLabel')}
                </label>
                <input
                  id="onb-state"
                  type="text"
                  value={form.state}
                  onChange={(e) => setForm((p) => ({ ...p, state: e.target.value }))}
                  className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                />
              </div>
              <div>
                <label htmlFor="onb-district" className="block text-xs font-semibold uppercase text-slate-300 mb-1">
                  {t('onboarding.districtLabel')}
                </label>
                <input
                  id="onb-district"
                  type="text"
                  value={form.district}
                  onChange={(e) => setForm((p) => ({ ...p, district: e.target.value }))}
                  placeholder="Karimnagar"
                  className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                />
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
              <Button variant="secondary" size="sm" onClick={handleUseGps}>
                <MapPin className="w-4 h-4 text-emerald-400" aria-hidden="true" />
                <span>{t('onboarding.gpsBtn')}</span>
              </Button>
              {form.latitude && (
                <span className="text-xs font-mono text-emerald-300">
                  {form.latitude}, {form.longitude}
                </span>
              )}
            </div>
          </div>
        )}

        {step === 2 && (
          <div className="space-y-4">
            <div>
              <label htmlFor="onb-land" className="block text-xs font-semibold uppercase text-slate-300 mb-1">
                {t('onboarding.landAreaLabel')}
              </label>
              <input
                id="onb-land"
                type="number"
                step="0.1"
                min="0.1"
                value={form.landArea}
                onChange={(e) => setForm((p) => ({ ...p, landArea: e.target.value }))}
                className="w-full min-h-11 px-3 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
              />
            </div>

            <div className="space-y-1.5">
              <span className="block text-xs font-semibold uppercase text-slate-300">{t('onboarding.soilLabel')}</span>
              <div className="flex flex-wrap gap-2">
                {SOIL_TYPES.map((soil) => (
                  <button
                    key={soil}
                    type="button"
                    onClick={() => setForm((p) => ({ ...p, soilType: soil }))}
                    className={`min-h-10 px-3 py-1.5 rounded-xl border text-xs font-semibold ${
                      form.soilType === soil
                        ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                        : 'bg-slate-950 border-slate-800 text-slate-300 hover:bg-slate-800'
                    }`}
                  >
                    {soil}
                  </button>
                ))}
              </div>
            </div>

            <div className="space-y-1.5">
              <span className="block text-xs font-semibold uppercase text-slate-300">{t('onboarding.cropLabel')}</span>
              <CropIconPicker value={form.preferredCrops} onChange={(c) => setForm((p) => ({ ...p, preferredCrops: c }))} />
            </div>
          </div>
        )}

        {step === 3 && (
          <div className="rounded-2xl bg-slate-950 border border-slate-800 p-4 space-y-2 text-xs text-slate-200">
            <p className="font-bold text-emerald-300 flex items-center gap-1.5 text-sm">
              <CheckCircle2 className="w-4 h-4" aria-hidden="true" />
              <span>{t('onboarding.summaryHeading')}</span>
            </p>
            <p><strong>{t('onboarding.plotNameLabel')}:</strong> {form.farmName || t('onboarding.defaultPlotName')}</p>
            <p><strong>{t('onboarding.stateLabel')}:</strong> {form.state}{form.district ? `, ${form.district}` : ''}</p>
            <p><strong>{t('onboarding.landAreaLabel')}:</strong> {form.landArea} ac · {form.soilType}</p>
            <p><strong>{t('onboarding.cropLabel')}:</strong> {form.preferredCrops}</p>
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-800">
          <button
            type="button"
            onClick={handleDismiss}
            className="min-h-11 px-3 text-xs font-semibold text-slate-400 hover:text-white"
          >
            {t('onboarding.skipBtn')}
          </button>

          <div className="flex items-center gap-2">
            {step > 0 && (
              <Button variant="secondary" onClick={() => setStep((s) => Math.max(0, s - 1))}>
                <ArrowLeft className="w-4 h-4" aria-hidden="true" />
                <span>{t('onboarding.backBtn')}</span>
              </Button>
            )}
            {step < steps.length - 1 ? (
              <Button onClick={() => setStep((s) => Math.min(steps.length - 1, s + 1))}>
                <span>{t('onboarding.nextBtn')}</span>
                <ArrowRight className="w-4 h-4" aria-hidden="true" />
              </Button>
            ) : (
              <Button loading={saving} onClick={handleFinish}>
                <span>{t('onboarding.finishBtn')}</span>
              </Button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export function shouldAutoShowOnboarding(userKey) {
  try {
    return localStorage.getItem(`${DISMISS_KEY_PREFIX}${userKey || 'anon'}`) !== '1';
  } catch {
    return true;
  }
}

export default FarmerOnboardingWizard;
