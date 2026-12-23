import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { farmService } from '../../services/farmService';
import { cropService } from '../../services/cropService';
import { imageAnalysisService } from '../../services/imageAnalysisService';
import { expertService } from '../../services/expertService';
import { weatherService } from '../../services/weatherService';
import StatCard from '../../components/StatCard';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { EmptyState } from '../../components/ui';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip } from 'recharts';
import { Tractor, Wheat, Camera, MessageSquare, ArrowRight, Sparkles, Sprout, CloudRain, Thermometer, Droplets, Wind, Sun } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { formatDate, formatNumber, formatPercent, formatTemperatureC, resolveIntlLocale } from '../../utils/formatters';

const FarmerDashboard = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const [farms, setFarms] = useState([]);
  const [selectedWeatherFarmId, setSelectedWeatherFarmId] = useState('');
  const [weather, setWeather] = useState(null);
  const [weatherLoading, setWeatherLoading] = useState(false);
  const [farmsCount, setFarmsCount] = useState(0);
  const [cropsCount, setCropsCount] = useState(0);
  const [scansCount, setScansCount] = useState(0);
  const [queriesCount, setQueriesCount] = useState(0);
  const [recentScans, setRecentScans] = useState([]);
  const [loading, setLoading] = useState(true);

  const navigate = useNavigate();

  useEffect(() => {
    const fetchDashboardData = async () => {
      try {
        const [farmsRes, cropsRes, scansRes, queriesRes] = await Promise.all([
          farmService.getFarms({ page: 0, size: 100 }),
          cropService.getCrops({ page: 0, size: 100 }),
          imageAnalysisService.getHistory({ page: 0, size: 100 }),
          expertService.getMyQueries({ page: 0, size: 100 }),
        ]);

        const farmsList = farmsRes?.content || [];
        const crops = cropsRes?.content || [];
        const scans = scansRes?.content || [];
        const queries = queriesRes?.content || [];

        setFarms(farmsList);
        if (farmsList.length > 0) {
          setSelectedWeatherFarmId(String(farmsList[0].id));
        }
        setFarmsCount(farmsRes?.totalElements ?? farmsList.length);
        setCropsCount(cropsRes?.totalElements ?? crops.length);
        setScansCount(scansRes?.totalElements ?? scans.length);
        setQueriesCount(queriesRes?.totalElements ?? queries.length);
        setRecentScans(scans.slice(0, 4));
      } catch (err) {
        console.error('Failed to load dashboard data:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchDashboardData();
  }, []);

  useEffect(() => {
    if (!selectedWeatherFarmId) return;
    let active = true;
    const fetchWeather = async () => {
      setWeatherLoading(true);
      try {
        const data = await weatherService.getFarmWeather(selectedWeatherFarmId);
        if (active) setWeather(data);
      } catch (err) {
        console.error('Failed to fetch farm weather:', err);
      } finally {
        if (active) setWeatherLoading(false);
      }
    };
    fetchWeather();
    return () => { active = false; };
  }, [selectedWeatherFarmId]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-gradient-to-r from-emerald-950/60 to-slate-900/80 p-6 rounded-3xl border border-emerald-900/40">
        <div>
          <h2 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
            {t('dashboard.welcome')} <Sprout className="w-6 h-6 text-emerald-400" />
          </h2>
          <p className="text-slate-400 text-sm mt-1">{t('dashboard.tagline')}</p>
        </div>
        <button
          onClick={() => navigate('/farmer/image-analysis')}
          className="flex items-center gap-2 bg-gradient-to-r from-emerald-500 to-teal-400 text-slate-950 font-semibold px-4 py-2.5 rounded-xl text-sm shadow-lg shadow-emerald-950 hover:from-emerald-400 hover:to-teal-300 transition-all shrink-0"
        >
          <Camera className="w-4 h-4" />
          <span>{t('dashboard.scanCta')}</span>
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title={t('dashboard.totalFarms')} value={loading ? '...' : farmsCount} icon={Tractor} color="emerald" description={t('dashboard.totalFarmsDesc')} />
        <StatCard title={t('dashboard.activeCrops')} value={loading ? '...' : cropsCount} icon={Wheat} color="amber" description={t('dashboard.activeCropsDesc')} />
        <StatCard title={t('dashboard.diseaseScans')} value={loading ? '...' : scansCount} icon={Camera} color="purple" description={t('dashboard.diseaseScansDesc')} />
        <StatCard title={t('dashboard.expertQueries')} value={loading ? '...' : queriesCount} icon={MessageSquare} color="blue" description={t('dashboard.expertQueriesDesc')} />
      </div>

      {/* 7-Day Farm Weather Forecast Card */}
      <div className="bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h3 className="text-lg font-semibold text-white flex items-center gap-2">
              <Sun className="w-5 h-5 text-amber-400" /> {t('dashboard.weatherTitle')}
            </h3>
            <p className="text-xs text-slate-400 mt-0.5">
              {t('dashboard.weatherSubtitle')}
            </p>
          </div>
          {farms.length > 0 && (
            <select
              aria-label={t('farmerPages.crops.targetFarmLabel')}
              value={selectedWeatherFarmId}
              onChange={(e) => setSelectedWeatherFarmId(e.target.value)}
              className="bg-slate-950 border border-slate-800 text-slate-200 text-xs rounded-xl px-3 min-h-11 focus:outline-none focus:ring-2 focus:ring-emerald-500 shrink-0"
            >
              {farms.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.farmName} ({f.location || t('farmerPages.farms.locationUnspecified')})
                </option>
              ))}
            </select>
          )}
        </div>

        {farms.length === 0 && !loading ? (
          <EmptyState
            icon={CloudRain}
            title={t('dashboard.noFarmWeather')}
            actionLabel={t('dashboard.addFarmLink')}
            onAction={() => navigate('/farmer/farms')}
          />
        ) : weatherLoading ? (
          <SkeletonCardGrid count={3} columns="grid-cols-1 sm:grid-cols-3" />
        ) : weather ? (
          <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3 bg-slate-950/70 p-4 rounded-xl border border-slate-800/80">
              <div className="flex flex-wrap items-center gap-4 text-xs">
                <span className="flex items-center gap-1.5 text-white font-semibold">
                  <Thermometer className="w-4 h-4 text-amber-400" />
                  {weather.current?.temperatureC != null ? formatTemperatureC(weather.current.temperatureC, lang) : t('dashboardExt.notAvailable')}
                </span>
                <span className="flex items-center gap-1.5 text-slate-300">
                  <Droplets className="w-4 h-4 text-blue-400" />
                  {weather.current?.humidityPercent != null ? `${formatNumber(weather.current.humidityPercent, lang)}%` : t('dashboardExt.notAvailable')}
                </span>
                <span className="flex items-center gap-1.5 text-slate-300">
                  <CloudRain className="w-4 h-4 text-cyan-400" />
                  {weather.current?.precipitationMm != null ? `${formatNumber(weather.current.precipitationMm, lang)} mm` : '0 mm'}
                </span>
                <span className="flex items-center gap-1.5 text-slate-300">
                  <Wind className="w-4 h-4 text-slate-400" />
                  {weather.current?.windSpeedKmh != null ? `${formatNumber(weather.current.windSpeedKmh, lang)} km/h` : t('dashboardExt.notAvailable')}
                </span>
                <span className="px-2 py-0.5 rounded-full text-[11px] font-semibold bg-slate-800 text-slate-200">
                  {weather.current?.conditionLabel || t('dashboardExt.fairCondition')}
                </span>
              </div>
              {weather.fallbackUsed && (
                <span className="text-[11px] text-amber-300 bg-amber-950/60 border border-amber-800/60 px-2.5 py-0.5 rounded-full">
                  {t('dashboard.fallbackBadge')}
                </span>
              )}
            </div>

            {weather.advisorySummary && (
              <p className="text-xs text-emerald-300 bg-emerald-950/30 border border-emerald-900/50 rounded-xl px-3.5 py-2.5">
                {weather.advisorySummary}
              </p>
            )}

            <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-2.5">
              {(weather.dailyForecast || []).slice(0, 7).map((day) => (
                <div key={day.date} className="rounded-xl bg-slate-950/80 border border-slate-800 p-3 text-center space-y-1">
                  <p className="text-[11px] font-semibold text-slate-300">
                    {new Date(day.date + 'T00:00:00').toLocaleDateString(resolveIntlLocale(lang), { weekday: 'short', month: 'short', day: 'numeric' })}
                  </p>
                  <p className="text-[11px] text-amber-300 font-medium truncate">{day.conditionLabel}</p>
                  <p className="text-xs font-bold text-white">
                    {day.tempMaxC != null ? `${Math.round(day.tempMaxC)}°` : '-'} /{' '}
                    <span className="text-slate-400 font-normal">{day.tempMinC != null ? `${Math.round(day.tempMinC)}°` : '-'}</span>
                  </p>
                  <p className="text-[11px] text-cyan-400">
                    {day.precipitationMm != null ? `${day.precipitationMm}mm` : '0mm'}
                    {day.rainProbabilityPercent != null ? ` (${day.rainProbabilityPercent}%)` : ''}
                  </p>
                </div>
              ))}
            </div>
          </div>
        ) : null}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-lg font-semibold text-white flex items-center gap-2">
              <Camera className="w-5 h-5 text-emerald-400" /> {t('dashboard.recentScans')}
            </h3>
            <button onClick={() => navigate('/farmer/history')} className="text-xs font-semibold text-emerald-400 hover:underline flex items-center gap-1">
              {t('dashboard.viewAllHistory')} <ArrowRight className="w-3 h-3" />
            </button>
          </div>

          {loading ? (
            <SkeletonCardGrid count={2} columns="grid-cols-1 sm:grid-cols-2" />
          ) : recentScans.length === 0 ? (
            <EmptyState
              icon={Camera}
              title={t('dashboard.noScans')}
              actionLabel={t('dashboard.uploadFirst')}
              onAction={() => navigate('/farmer/image-analysis')}
            />
          ) : (
            <div className="space-y-4">
              <div className="h-44 w-full rounded-2xl bg-slate-950/60 border border-slate-800 p-3">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={recentScans.map((s) => ({ name: (s.disease || '').split('___').pop()?.replace(/_/g, ' ').slice(0, 14) || 'Scan', confidence: Math.round(Number(s.confidence || 0)) }))}>
                    <XAxis dataKey="name" tick={{ fill: '#94a3b8', fontSize: 11 }} />
                    <YAxis domain={[0, 100]} tick={{ fill: '#94a3b8', fontSize: 11 }} width={32} />
                    <Tooltip />
                    <Bar dataKey="confidence" fill="#10b981" radius={[8, 8, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
              <div className="space-y-3">
                {recentScans.map((scan) => (
                  <div key={scan.id} className="ui-card-interactive p-4 rounded-xl bg-slate-950/80 border border-slate-800 flex items-center justify-between gap-4">
                    <div>
                      <h4 className="font-semibold text-white text-sm">{scan.disease?.replace(/_/g, ' ')}</h4>
                      <p className="text-xs text-slate-400 mt-0.5">{scan.imageName}</p>
                    </div>
                    <div className="text-right shrink-0">
                      <span className="inline-block px-2.5 py-1 rounded-full text-xs font-bold bg-emerald-950 text-emerald-300 border border-emerald-800/50">
                        {formatPercent(scan.confidence, lang)} {t('dashboardExt.matchSuffix')}
                      </span>
                      <p className="text-[11px] text-slate-400 mt-1">{formatDate(scan.createdAt, lang)}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>

        <div className="bg-gradient-to-b from-slate-900 to-slate-950 rounded-2xl p-6 border border-slate-800 flex flex-col justify-between space-y-4">
          <div>
            <div className="w-10 h-10 rounded-xl bg-emerald-500/10 border border-emerald-500/20 flex items-center justify-center mb-3">
              <Sparkles className="w-5 h-5 text-emerald-400" />
            </div>
            <h3 className="text-lg font-bold text-white">{t('dashboard.assistantTitle')}</h3>
            <p className="text-xs text-slate-400 mt-1 leading-relaxed">
              {t('dashboard.assistantDesc')}
            </p>
          </div>
          <button
            onClick={() => navigate('/farmer/assistant')}
            className="w-full flex items-center justify-center gap-2 bg-slate-800 hover:bg-slate-700 text-white font-medium py-2.5 rounded-xl text-sm border border-slate-700 transition-all"
          >
            <span>{t('dashboard.openChatbot')}</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
};

export default FarmerDashboard;

