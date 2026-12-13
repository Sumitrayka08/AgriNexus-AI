import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { irrigationService } from '../../services/irrigationService';
import { farmService } from '../../services/farmService';
import Alert from '../../components/Alert';
import { Droplet, Save, CloudRain } from 'lucide-react';
import { formatNumber, formatTemperatureC } from '../../utils/formatters';

const FarmerIrrigation = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const [farms, setFarms] = useState([]);
  const [selectedFarmId, setSelectedFarmId] = useState('');
  const [advice, setAdvice] = useState(null);
  const [irrigationInfo, setIrrigationInfo] = useState({
    id: null,
    irrigationType: 'Drip Irrigation',
    frequency: 'Every 3 days',
    waterSource: 'Borewell',
    lastIrrigationDate: '',
    nextIrrigationDate: '',
    notes: '',
  });

  const [, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchFarms = async () => {
      try {
        const farmsRes = await farmService.getFarms({ page: 0, size: 100 });
        const farmsData = farmsRes?.content || [];
        setFarms(farmsData);
        if (farmsData.length > 0) {
          setSelectedFarmId(farmsData[0].id.toString());
        }
      } catch {
        setError(t('farmerPages.irrigation.loadFarmsErr'));
      } finally {
        setLoading(false);
      }
    };

    fetchFarms();
  }, [t]);

  useEffect(() => {
    if (!selectedFarmId) return;

    const fetchIrrigationData = async () => {
      setLoading(true);
      try {
        const [list, weatherAdvice] = await Promise.all([
          irrigationService.getIrrigationByFarm(selectedFarmId),
          irrigationService.getAdviceByFarm(selectedFarmId, { lang }).catch(() => null),
        ]);
        setAdvice(weatherAdvice);
        if (list && list.length > 0) {
          const latest = list[list.length - 1];
          setIrrigationInfo({
            id: latest.id,
            irrigationType: latest.irrigationType || 'Drip Irrigation',
            frequency: latest.frequency || 'Every 3 days',
            waterSource: latest.waterSource || 'Borewell',
            lastIrrigationDate: latest.lastIrrigationDate || '',
            nextIrrigationDate: latest.nextIrrigationDate || '',
            notes: latest.notes || '',
          });
        } else {
          setIrrigationInfo({
            id: null,
            irrigationType: 'Drip Irrigation',
            frequency: 'Every 3 days',
            waterSource: 'Borewell',
            lastIrrigationDate: '',
            nextIrrigationDate: '',
            notes: '',
          });
        }
      } catch {
        setError(t('farmerPages.irrigation.fetchErr'));
      } finally {
        setLoading(false);
      }
    };

    fetchIrrigationData();
  }, [selectedFarmId, lang, t]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setSaving(true);

    try {
      if (irrigationInfo.id) {
        await irrigationService.updateIrrigation(irrigationInfo.id, irrigationInfo);
        setMessage(t('farmerPages.irrigation.updatedMsg'));
      } else {
        const saved = await irrigationService.saveIrrigation(irrigationInfo, selectedFarmId);
        setIrrigationInfo((prev) => ({ ...prev, id: saved.id }));
        setMessage(t('farmerPages.irrigation.savedMsg'));
      }
    } catch {
      setError(t('farmerPages.irrigation.saveErr'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <Droplet className="w-6 h-6 text-blue-400 shrink-0" />
            <span>{t('forms.irrigationTitle')}</span>
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('farmerPages.irrigation.subtitle')}</p>
        </div>
        {farms.length > 0 && (
          <select
            aria-label={t('farmerPages.crops.targetFarmLabel')}
            value={selectedFarmId}
            onChange={(e) => setSelectedFarmId(e.target.value)}
            className="bg-slate-950 border border-slate-800 text-slate-200 text-sm rounded-xl px-4 min-h-11 focus:outline-none focus:ring-2 focus:ring-emerald-500 shrink-0"
          >
            {farms.map((f) => (
              <option key={f.id} value={f.id}>{f.farmName} ({f.location || t('farmerPages.farms.locationUnspecified')})</option>
            ))}
          </select>
        )}
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {advice && (
        <div className={`rounded-2xl p-5 border space-y-2 ${
          advice.irrigationNeededToday
            ? 'bg-blue-950/30 border-blue-800/50'
            : 'bg-emerald-950/30 border-emerald-800/50'
        }`}>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-sm font-bold text-white flex items-center gap-2">
              <CloudRain className="w-4 h-4 text-cyan-400" />
              <span>{t('farmerPages.irrigation.weatherAdviceTitle')}</span>
            </h3>
            <span className={`text-xs font-semibold px-2.5 py-0.5 rounded-full border ${
              advice.irrigationNeededToday
                ? 'bg-amber-950 text-amber-300 border-amber-800/60'
                : 'bg-emerald-950 text-emerald-300 border-emerald-800/60'
            }`}>
              {advice.irrigationNeededToday ? t('farmerPages.irrigation.irrigateToday') : t('farmerPages.irrigation.delayWatering')}
            </span>
          </div>
          <p className="text-xs font-semibold text-slate-200">{advice.recommendedAction}</p>
          <p className="text-xs text-slate-300 leading-relaxed">{advice.weatherImpactReason}</p>
          <p className="text-[11px] text-slate-400">
            {t('farmerPages.irrigation.forecastSummary', {
              temp: formatTemperatureC(advice.forecastTemperatureC, lang),
              humidity: formatNumber(advice.forecastHumidityPercent, lang),
              threeDay: formatNumber(advice.threeDayRainMm, lang, { maximumFractionDigits: 1 }),
              sevenDay: formatNumber(advice.sevenDayRainMm, lang, { maximumFractionDigits: 1 }),
            })}
          </p>
        </div>
      )}

      {farms.length === 0 ? (
        <Alert type="warning" message={t('farmerPages.irrigation.needFarmWarning')} />
      ) : (
        <form onSubmit={handleSubmit} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.irrigation.methodLabel')}</label>
              <select
                value={irrigationInfo.irrigationType}
                onChange={(e) => setIrrigationInfo({ ...irrigationInfo, irrigationType: e.target.value })}
                className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              >
                <option value="Drip Irrigation">{t('recommendationExt.irrigDrip')}</option>
                <option value="Sprinkler System">{t('recommendationExt.irrigSprinkler')}</option>
                <option value="Canal / Flood">{t('recommendationExt.irrigCanal')}</option>
                <option value="Borewell Pump">{t('recommendationExt.irrigBorewell')}</option>
                <option value="Rainfed">{t('recommendationExt.irrigRainfed')}</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.irrigation.frequencyLabel')}</label>
              <input
                type="text"
                value={irrigationInfo.frequency}
                onChange={(e) => setIrrigationInfo({ ...irrigationInfo, frequency: e.target.value })}
                className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                placeholder={t('farmerPages.irrigation.frequencyPh')}
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.irrigation.waterSourceLabel')}</label>
              <input
                type="text"
                value={irrigationInfo.waterSource}
                onChange={(e) => setIrrigationInfo({ ...irrigationInfo, waterSource: e.target.value })}
                className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                placeholder={t('farmerPages.irrigation.waterSourcePh')}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.irrigation.lastDateLabel')}</label>
              <input
                type="date"
                value={irrigationInfo.lastIrrigationDate}
                onChange={(e) => setIrrigationInfo({ ...irrigationInfo, lastIrrigationDate: e.target.value })}
                className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.irrigation.nextDateLabel')}</label>
              <input
                type="date"
                value={irrigationInfo.nextIrrigationDate}
                onChange={(e) => setIrrigationInfo({ ...irrigationInfo, nextIrrigationDate: e.target.value })}
                className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.irrigation.notesLabel')}</label>
            <textarea
              rows={2}
              value={irrigationInfo.notes}
              onChange={(e) => setIrrigationInfo({ ...irrigationInfo, notes: e.target.value })}
              className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
              placeholder={t('farmerPages.irrigation.notesPh')}
            />
          </div>

          <button
            type="submit"
            disabled={saving}
            className="flex items-center justify-center gap-2 px-5 min-h-11 bg-blue-500 hover:bg-blue-400 text-slate-950 font-semibold rounded-xl text-sm shadow-lg shadow-blue-950 disabled:opacity-60"
          >
            <Save className="w-4 h-4" />
            <span>{saving ? t('farmerPages.irrigation.saving') : t('farmerPages.irrigation.saveBtn')}</span>
          </button>
        </form>
      )}
    </div>
  );
};

export default FarmerIrrigation;
