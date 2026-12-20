import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { farmerService } from '../../services/farmerService';
import Alert from '../../components/Alert';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { NumberStepper } from '../../components/VisualPickers';
import { INDIAN_STATES_AND_DISTRICTS, LOCATION_DATA_SOURCE } from '../../data/indianLocations';
import { User, Save } from 'lucide-react';

const FarmerProfile = () => {
  const { t } = useTranslation();
  const [profile, setProfile] = useState({
    phone: '',
    address: '',
    state: '',
    district: '',
    village: '',
    landArea: '',
    preferredLanguage: 'English',
  });
  const [userInfo, setUserInfo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const data = await farmerService.getProfile();
        setUserInfo({ name: data.name, email: data.email, role: data.role });
        setProfile({
          phone: data.phone || '',
          address: data.address || '',
          state: data.state || '',
          district: data.district || '',
          village: data.village || '',
          landArea: data.landArea || '',
          preferredLanguage: data.preferredLanguage || 'English',
        });
      } catch {
        setError(t('farmerPages.profile.loadErr'));
      } finally {
        setLoading(false);
      }
    };

    fetchProfile();
  }, [t]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    setSaving(true);

    try {
      await farmerService.updateProfile({
        ...profile,
        landArea: profile.landArea ? parseFloat(profile.landArea) : null,
      });
      setMessage(t('farmerPages.profile.savedMsg'));
    } catch {
      setError(t('farmerPages.profile.saveErr'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <SkeletonCardGrid count={2} columns="grid-cols-1" />;

  return (
    <div className="max-w-4xl space-y-6">
      <div className="bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <h2 className="text-2xl font-bold text-white flex items-center gap-2">
          <User className="w-6 h-6 text-emerald-400 shrink-0" />
          <span>{t('farmerPages.profile.title')}</span>
        </h2>
        <p className="text-slate-300 text-sm mt-1">{t('farmerPages.profile.subtitle')}</p>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      <form onSubmit={handleSubmit} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-6">
        <div className="p-4 rounded-xl bg-slate-950/60 border border-slate-800 grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="min-w-0">
            <span className="text-xs font-semibold text-slate-400 uppercase">{t('farmerPages.profile.accountName')}</span>
            <p className="text-white font-medium text-sm mt-0.5 truncate">{userInfo?.name}</p>
          </div>
          <div className="min-w-0">
            <span className="text-xs font-semibold text-slate-400 uppercase">{t('farmerPages.profile.registeredEmail')}</span>
            <p className="text-white font-medium text-sm mt-0.5 truncate">{userInfo?.email}</p>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.profile.phoneLabel')}</label>
            <input
              type="text"
              value={profile.phone}
              onChange={(e) => setProfile({ ...profile, phone: e.target.value })}
              className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              placeholder="+91 9876543210"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.profile.preferredLanguage')}</label>
            <select
              value={profile.preferredLanguage}
              onChange={(e) => setProfile({ ...profile, preferredLanguage: e.target.value })}
              className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
            >
              <option value="English">{t('nav.roles.FARMER') ? 'English' : 'English'}</option>
              <option value="Hindi">हिन्दी (Hindi)</option>
              <option value="Telugu">తెలుగు (Telugu)</option>
              <option value="Punjabi">{t('recommendationExt.langPunjabi')}</option>
              <option value="Marathi">{t('recommendationExt.langMarathi')}</option>
              <option value="Tamil">{t('recommendationExt.langTamil')}</option>
            </select>
          </div>

          <NumberStepper
            id="profile-land-area"
            label={t('farmerPages.profile.landArea')}
            value={profile.landArea}
            onChange={(val) => setProfile({ ...profile, landArea: val })}
            min={0}
            max={500}
            step={0.5}
          />

          <div className="md:col-span-2 space-y-3 rounded-2xl bg-slate-950/60 border border-slate-800 p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-semibold text-slate-300 uppercase">
                {t('farmerPages.profile.statePickerTitle')}
              </span>
              <span className="text-[11px] text-slate-400">{LOCATION_DATA_SOURCE}</span>
            </div>
            <div className="flex flex-wrap gap-2">
              {INDIAN_STATES_AND_DISTRICTS.map((st) => {
                const selected = (profile.state || '').toLowerCase() === st.state.toLowerCase();
                return (
                  <button
                    key={st.state}
                    type="button"
                    onClick={() => setProfile({ ...profile, state: st.state, district: '' })}
                    className={`min-h-11 px-3 rounded-xl border text-xs font-semibold flex items-center gap-1.5 transition-colors ${
                      selected
                        ? 'bg-emerald-500/20 border-emerald-400 text-emerald-200'
                        : 'bg-slate-900 border-slate-800 text-slate-300 hover:bg-slate-800'
                    }`}
                  >
                    <span aria-hidden="true">{st.icon}</span>
                    <span>{st.state}</span>
                  </button>
                );
              })}
            </div>

            {(() => {
              const matched = INDIAN_STATES_AND_DISTRICTS.find(
                (st) => st.state.toLowerCase() === (profile.state || '').toLowerCase()
              );
              if (!matched) return null;
              return (
                <div className="space-y-1.5 pt-2 border-t border-slate-800">
                  <span className="text-xs font-semibold text-slate-400 uppercase block">
                    {t('farmerPages.profile.districtPickerTitle', { state: matched.state })}
                  </span>
                  <div className="flex flex-wrap gap-2">
                    {matched.districts.map((dist) => (
                      <button
                        key={dist}
                        type="button"
                        onClick={() => setProfile({ ...profile, district: dist })}
                        className={`min-h-11 px-3 rounded-xl border text-xs font-medium ${
                          (profile.district || '').toLowerCase() === dist.toLowerCase()
                            ? 'bg-cyan-500/20 border-cyan-400 text-cyan-200'
                            : 'bg-slate-900 border-slate-800 text-slate-300 hover:bg-slate-800'
                        }`}
                      >
                        {dist}
                      </button>
                    ))}
                  </div>
                </div>
              );
            })()}
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.profile.state')}</label>
            <input
              type="text"
              value={profile.state}
              onChange={(e) => setProfile({ ...profile, state: e.target.value })}
              className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              placeholder={t('farmerPages.profile.statePh')}
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.profile.district')}</label>
            <input
              type="text"
              value={profile.district}
              onChange={(e) => setProfile({ ...profile, district: e.target.value })}
              className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              placeholder={t('farmerPages.profile.districtPh')}
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.profile.village')}</label>
            <input
              type="text"
              value={profile.village}
              onChange={(e) => setProfile({ ...profile, village: e.target.value })}
              className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              placeholder={t('farmerPages.profile.villagePh')}
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.profile.address')}</label>
          <textarea
            rows={2}
            value={profile.address}
            onChange={(e) => setProfile({ ...profile, address: e.target.value })}
            className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
            placeholder={t('farmerPages.profile.addressPh')}
          />
        </div>

        <button
          type="submit"
          disabled={saving}
          className="flex items-center justify-center gap-2 px-5 min-h-11 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold rounded-xl text-sm transition-colors shadow-lg shadow-emerald-950 disabled:opacity-60"
        >
          <Save className="w-4 h-4" />
          <span>{saving ? t('farmerPages.profile.saving') : t('farmerPages.profile.saveBtn')}</span>
        </button>
      </form>
    </div>
  );
};

export default FarmerProfile;
