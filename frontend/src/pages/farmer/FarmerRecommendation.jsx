import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { recommendationService } from '../../services/recommendationService';
import { farmService } from '../../services/farmService';
import Alert from '../../components/Alert';
import { Sparkles, Sprout, Compass, Lightbulb, CloudSun } from 'lucide-react';

const FarmerRecommendation = () => {
  const { t } = useTranslation();
  const [farms, setFarms] = useState([]);
  const [selectedFarmId, setSelectedFarmId] = useState('');
  const [useLiveWeather, setUseLiveWeather] = useState(true);
  const [formData, setFormData] = useState({
    soilType: 'Loamy',
    ph: '6.5',
    nitrogen: '90',
    phosphorus: '42',
    potassium: '43',
    temperature: '26',
    humidity: '75',
    rainfall: '200',
    location: '',
    season: 'Kharif',
  });

  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const loadFarms = async () => {
      try {
        const res = await farmService.getFarms({ page: 0, size: 100 });
        const list = res?.content || [];
        setFarms(list);
        if (list.length > 0) {
          setSelectedFarmId(String(list[0].id));
        }
      } catch (err) {
        console.error('Failed to load farms:', err);
      }
    };
    loadFarms();
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    setResult(null);

    const payload = {
      soilType: formData.soilType,
      ph: parseFloat(formData.ph),
      nitrogen: parseFloat(formData.nitrogen),
      phosphorus: parseFloat(formData.phosphorus),
      potassium: parseFloat(formData.potassium),
      temperature: parseFloat(formData.temperature),
      humidity: parseFloat(formData.humidity),
      rainfall: parseFloat(formData.rainfall),
      location: formData.location,
      season: formData.season,
      farmId: selectedFarmId ? Number(selectedFarmId) : null,
      useLiveWeather: Boolean(selectedFarmId && useLiveWeather),
    };

    try {
      const response = await recommendationService.recommendCrop(payload);
      setResult(response);
    } catch (err) {
      setError(err.response?.data?.message || t('recommendation.errorFetch'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div className="bg-gradient-to-r from-emerald-950/80 to-slate-900/80 p-6 rounded-3xl border border-emerald-900/50">
        <h2 className="text-2xl font-bold text-white flex items-center gap-2">
          <Sparkles className="w-6 h-6 text-emerald-400" /> {t('recommendation.title')}
        </h2>
        <p className="text-slate-300 text-sm mt-1">{t('recommendation.subtitle')}</p>
      </div>

      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <form onSubmit={handleSubmit} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-4">
          <h3 className="text-sm font-semibold text-white uppercase tracking-wider mb-2">{t('recommendation.sectionTitle')}</h3>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1">{t('recommendation.soilType')}</label>
              <select
                value={formData.soilType}
                onChange={(e) => setFormData({ ...formData, soilType: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              >
                <option value="Loamy">{t('recommendationExt.soilLoamy')}</option>
                <option value="Alluvial">{t('recommendationExt.soilAlluvial')}</option>
                <option value="Black Cotton">{t('recommendationExt.soilBlackCotton')}</option>
                <option value="Red Soil">{t('recommendationExt.soilRed')}</option>
                <option value="Sandy Loam">{t('recommendationExt.soilSandyLoam')}</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1">{t('recommendation.season')}</label>
              <select
                value={formData.season}
                onChange={(e) => setFormData({ ...formData, season: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              >
                <option value="Kharif">{t('recommendationExt.seasonKharif')}</option>
                <option value="Rabi">{t('recommendationExt.seasonRabi')}</option>
                <option value="Zaid">{t('recommendationExt.seasonZaid')}</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-emerald-400 mb-1">{t('recommendation.nitrogen')}</label>
              <input
                type="number"
                required
                value={formData.nitrogen}
                onChange={(e) => setFormData({ ...formData, nitrogen: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-amber-400 mb-1">{t('recommendation.phosphorus')}</label>
              <input
                type="number"
                required
                value={formData.phosphorus}
                onChange={(e) => setFormData({ ...formData, phosphorus: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-purple-400 mb-1">{t('recommendation.potassium')}</label>
              <input
                type="number"
                required
                value={formData.potassium}
                onChange={(e) => setFormData({ ...formData, potassium: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1">{t('recommendation.ph')}</label>
              <input
                type="number"
                step="0.1"
                required
                value={formData.ph}
                onChange={(e) => setFormData({ ...formData, ph: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1">{t('recommendation.temperature')}</label>
              <input
                type="number"
                required
                value={formData.temperature}
                onChange={(e) => setFormData({ ...formData, temperature: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1">{t('recommendation.humidity')}</label>
              <input
                type="number"
                required
                value={formData.humidity}
                onChange={(e) => setFormData({ ...formData, humidity: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1">{t('recommendation.rainfall')}</label>
              <input
                type="number"
                required
                value={formData.rainfall}
                onChange={(e) => setFormData({ ...formData, rainfall: e.target.value })}
                className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-white text-xs"
              />
            </div>
          </div>

          {farms.length > 0 && (
            <div className="rounded-xl bg-slate-950/70 border border-slate-800 p-3 space-y-2">
              <div className="flex items-center justify-between gap-2">
                <label className="text-xs font-medium text-slate-300 flex items-center gap-1.5">
                  <CloudSun className="w-4 h-4 text-amber-400" /> {t('recommendation.weatherContext')}
                </label>
                <label className="flex items-center gap-1.5 text-[11px] text-emerald-400 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={useLiveWeather}
                    onChange={(e) => setUseLiveWeather(e.target.checked)}
                    className="rounded border-slate-700 bg-slate-900 text-emerald-500"
                  />
                  {t('recommendation.blendWeather')}
                </label>
              </div>
              <select
                value={selectedFarmId}
                onChange={(e) => setSelectedFarmId(e.target.value)}
                disabled={!useLiveWeather}
                className="w-full px-3 py-2 bg-slate-900 border border-slate-800 rounded-lg text-slate-200 text-xs disabled:opacity-50"
              >
                <option value="">{t('recommendation.manualWeatherOption')}</option>
                {farms.map((f) => (
                  <option key={f.id} value={f.id}>{f.farmName} ({f.location || 'Farm'})</option>
                ))}
              </select>
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full flex justify-center items-center gap-2 py-3 px-4 border border-transparent rounded-xl text-sm font-semibold text-slate-950 bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 shadow-lg shadow-emerald-950 transition-all disabled:opacity-50 mt-2"
          >
            {loading ? t('recommendation.submitting') : <><span>{t('recommendation.submit')}</span><Sparkles className="w-4 h-4" /></>}
          </button>
        </form>

        <div className="space-y-4">
          {result ? (
            <div className="bg-slate-900/90 rounded-2xl p-6 border border-emerald-500/40 shadow-xl space-y-4">
              <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                <div>
                  <span className="text-xs font-semibold text-emerald-400 uppercase tracking-wider">{t('recommendation.optimalCrop')}</span>
                  <h3 className="text-3xl font-extrabold text-white mt-1 flex items-center gap-2">
                    <Sprout className="w-8 h-8 text-emerald-400" /> {result.recommendedCrop}
                  </h3>
                </div>
                {result.confidenceScore && (
                  <span className="px-3 py-1 bg-emerald-950 text-emerald-400 border border-emerald-800/60 rounded-full font-bold text-xs">
                    {result.confidenceScore.toFixed(1)}%
                  </span>
                )}
              </div>

              <div className="space-y-3 text-xs">
                {result.weatherApplied && result.weatherAdjustmentNote && (
                  <div className="bg-amber-950/30 border border-amber-800/50 p-3 rounded-xl text-amber-200 leading-relaxed">
                    <span className="font-semibold text-amber-300 flex items-center gap-1.5 mb-1">
                      <CloudSun className="w-4 h-4 text-amber-400" /> {t('recommendation.weatherImpact')}
                    </span>
                    {result.weatherAdjustmentNote}
                  </div>
                )}

                <div>
                  <h4 className="font-semibold text-slate-300 flex items-center gap-1.5 mb-1">
                    <Compass className="w-4 h-4 text-emerald-400" /> {t('recommendation.rationale')}
                  </h4>
                  <p className="text-slate-400 bg-slate-950/80 p-3 rounded-xl border border-slate-800 leading-relaxed">
                    {result.reason}
                  </p>
                </div>

                <div>
                  <h4 className="font-semibold text-slate-300 flex items-center gap-1.5 mb-1">
                    <Lightbulb className="w-4 h-4 text-amber-400" /> {t('recommendation.guidance')}
                  </h4>
                  <p className="text-slate-400 bg-slate-950/80 p-3 rounded-xl border border-slate-800 leading-relaxed">
                    {result.guidance}
                  </p>
                </div>
              </div>
            </div>
          ) : (
            <div className="h-full bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 p-8 flex flex-col items-center justify-center text-center">
              <Sparkles className="w-12 h-12 text-slate-700 mb-3" />
              <h4 className="text-base font-semibold text-white">{t('recommendation.emptyTitle')}</h4>
              <p className="text-xs text-slate-400 mt-1 max-w-xs">
                {t('recommendation.emptySubtitle')}
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default FarmerRecommendation;

