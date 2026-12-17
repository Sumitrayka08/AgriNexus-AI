import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { farmService } from '../../services/farmService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { Tractor, Plus, Edit2, Trash2, MapPin, Layers, Droplet, X, Save } from 'lucide-react';
import { formatNumber } from '../../utils/formatters';

const FarmerFarms = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const [farms, setFarms] = useState([]);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 9 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [showModal, setShowModal] = useState(false);
  const [editingFarm, setEditingFarm] = useState(null);
  const [formData, setFormData] = useState({
    farmName: '',
    location: '',
    area: '',
    soilType: 'Loamy',
    irrigationMethod: 'Drip Irrigation',
    latitude: '',
    longitude: '',
  });

  const fetchFarms = useCallback(async (targetPage = page) => {
    try {
      const data = await farmService.getFarms({ page: targetPage, size: 9 });
      setFarms(data?.content || []);
      setPagination({
        totalPages: data?.totalPages || 0,
        totalElements: data?.totalElements || 0,
        size: data?.size || 9,
      });
    } catch {
      setError(t('farmerPages.farms.loadErr'));
    } finally {
      setLoading(false);
    }
  }, [page, t]);

  useEffect(() => {
    fetchFarms(page);
  }, [page, fetchFarms]);

  const openAddModal = () => {
    setEditingFarm(null);
    setFormData({ farmName: '', location: '', area: '', soilType: 'Loamy', irrigationMethod: 'Drip Irrigation', latitude: '', longitude: '' });
    setShowModal(true);
  };

  const openEditModal = (farm) => {
    setEditingFarm(farm);
    setFormData({
      farmName: farm.farmName || '',
      location: farm.location || '',
      area: farm.area || '',
      soilType: farm.soilType || 'Loamy',
      irrigationMethod: farm.irrigationMethod || 'Drip Irrigation',
      latitude: farm.latitude ?? '',
      longitude: farm.longitude ?? '',
    });
    setShowModal(true);
  };

  const handleDelete = async (id) => {
    if (!window.confirm(t('farmerPages.farms.deleteConfirm'))) return;
    try {
      await farmService.deleteFarm(id);
      setMessage(t('farmerPages.farms.deletedMsg'));
      fetchFarms();
    } catch {
      setError(t('farmerPages.farms.deleteErr'));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    const payload = {
      ...formData,
      area: formData.area ? parseFloat(formData.area) : null,
      latitude: formData.latitude !== '' && formData.latitude != null ? parseFloat(formData.latitude) : null,
      longitude: formData.longitude !== '' && formData.longitude != null ? parseFloat(formData.longitude) : null,
    };

    try {
      if (editingFarm) {
        await farmService.updateFarm(editingFarm.id, payload);
        setMessage(t('farmerPages.farms.updatedMsg'));
      } else {
        await farmService.addFarm(payload);
        setMessage(t('farmerPages.farms.addedMsg'));
      }
      setShowModal(false);
      fetchFarms();
    } catch {
      setError(t('farmerPages.farms.saveErr'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <Tractor className="w-6 h-6 text-emerald-400 shrink-0" />
            <span>{t('forms.myFarmsTitle')}</span>
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('farmerPages.farms.subtitle')}</p>
        </div>
        <button
          type="button"
          onClick={openAddModal}
          className="flex items-center justify-center gap-2 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold px-4 min-h-11 rounded-xl text-sm transition-colors shadow-lg shadow-emerald-950 shrink-0"
        >
          <Plus className="w-4 h-4 stroke-[3]" />
          <span>{t('forms.registerFarm')}</span>
        </button>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {loading ? (
        <SkeletonCardGrid count={3} columns="grid-cols-1 md:grid-cols-2 lg:grid-cols-3" />
      ) : farms.length === 0 ? (
        <div className="text-center py-12 bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 px-4">
          <Tractor className="w-12 h-12 text-slate-600 mx-auto mb-3" />
          <h3 className="text-lg font-semibold text-white">{t('farmerPages.farms.emptyTitle')}</h3>
          <p className="text-slate-400 text-sm mt-1">{t('farmerPages.farms.emptySubtitle')}</p>
          <button type="button" onClick={openAddModal} className="mt-4 px-4 min-h-11 bg-emerald-500 text-slate-950 font-semibold rounded-xl text-xs">
            {t('farmerPages.farms.registerFirst')}
          </button>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {farms.map((farm) => (
              <div key={farm.id} className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 flex flex-col justify-between hover:border-slate-700 transition-all space-y-4">
                <div>
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <h3 className="text-lg font-bold text-white min-w-0 break-words">{farm.farmName}</h3>
                    <span className="text-xs px-2.5 py-0.5 rounded-full font-semibold bg-emerald-950 text-emerald-300 border border-emerald-800/50 shrink-0">
                      {farm.area ? t('farmerPages.farms.acresValue', { area: formatNumber(farm.area, lang) }) : t('farmerPages.farms.notAvailable')}
                    </span>
                  </div>
                  <div className="mt-3 space-y-1.5 text-xs text-slate-300">
                    <div className="flex items-center gap-2"><MapPin className="w-3.5 h-3.5 text-slate-400 shrink-0" /><span>{farm.location || t('farmerPages.farms.locationUnspecified')}</span></div>
                    <div className="flex items-center gap-2"><Layers className="w-3.5 h-3.5 text-slate-400 shrink-0" /><span>{t('farmerPages.farms.soilPrefix')}: {farm.soilType || 'Loamy'}</span></div>
                    <div className="flex items-center gap-2"><Droplet className="w-3.5 h-3.5 text-slate-400 shrink-0" /><span>{t('farmerPages.farms.irrigationPrefix')}: {farm.irrigationMethod || 'Drip'}</span></div>
                  </div>
                </div>

                <div className="flex items-center gap-2 pt-3 border-t border-slate-800/80">
                  <button
                    type="button"
                    onClick={() => openEditModal(farm)}
                    className="flex-1 flex items-center justify-center gap-1.5 min-h-11 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-lg text-xs font-medium border border-slate-700"
                  >
                    <Edit2 className="w-3.5 h-3.5" />
                    <span>{t('common.edit')}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(farm.id)}
                    className="min-h-11 min-w-11 inline-flex items-center justify-center bg-rose-950/60 hover:bg-rose-900/80 text-rose-400 rounded-lg border border-rose-800/50"
                    title={t('common.delete')}
                    aria-label={t('common.delete')}
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
          <PaginationControls
            page={page}
            totalPages={pagination.totalPages}
            totalElements={pagination.totalElements}
            size={pagination.size}
            onPageChange={setPage}
            itemLabel="farms"
          />
        </>
      )}

      {showModal && (
        <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-2xl w-full max-w-lg p-6 space-y-5 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-white">{editingFarm ? t('farmerPages.farms.editTitle') : t('farmerPages.farms.addTitle')}</h3>
              <button type="button" onClick={() => setShowModal(false)} aria-label={t('common.cancel')} className="text-slate-400 hover:text-white min-h-11 min-w-11 inline-flex items-center justify-center">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.farmNameLabel')}</label>
                <input
                  type="text"
                  required
                  value={formData.farmName}
                  onChange={(e) => setFormData({ ...formData, farmName: e.target.value })}
                  className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  placeholder={t('farmerPages.farms.farmNamePh')}
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.locationLabel')}</label>
                <input
                  type="text"
                  value={formData.location}
                  onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                  className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  placeholder={t('farmerPages.farms.locationPh')}
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.areaLabel')}</label>
                  <input
                    type="number"
                    step="0.1"
                    value={formData.area}
                    onChange={(e) => setFormData({ ...formData, area: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                    placeholder="4.5"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.soilTypeLabel')}</label>
                  <select
                    value={formData.soilType}
                    onChange={(e) => setFormData({ ...formData, soilType: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  >
                    <option value="Alluvial">{t('recommendationExt.soilAlluvial')}</option>
                    <option value="Loamy">{t('recommendationExt.soilLoamy')}</option>
                    <option value="Black Cotton">{t('recommendationExt.soilBlackCotton')}</option>
                    <option value="Red Soil">{t('recommendationExt.soilRed')}</option>
                    <option value="Sandy Loam">{t('recommendationExt.soilSandyLoam')}</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.irrigationMethodLabel')}</label>
                <select
                  value={formData.irrigationMethod}
                  onChange={(e) => setFormData({ ...formData, irrigationMethod: e.target.value })}
                  className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="Drip Irrigation">{t('recommendationExt.irrigDrip')}</option>
                  <option value="Sprinkler System">{t('recommendationExt.irrigSprinkler')}</option>
                  <option value="Canal / Flood">{t('recommendationExt.irrigCanal')}</option>
                  <option value="Borewell Pump">{t('recommendationExt.irrigBorewell')}</option>
                  <option value="Rainfed">{t('recommendationExt.irrigRainfed')}</option>
                </select>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.latLabel')}</label>
                  <input
                    type="number"
                    step="0.0001"
                    value={formData.latitude}
                    onChange={(e) => setFormData({ ...formData, latitude: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                    placeholder={t('farmerPages.farms.coordsPh')}
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.farms.lngLabel')}</label>
                  <input
                    type="number"
                    step="0.0001"
                    value={formData.longitude}
                    onChange={(e) => setFormData({ ...formData, longitude: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                    placeholder={t('farmerPages.farms.coordsPh')}
                  />
                </div>
              </div>

              <div className="flex justify-end gap-3 pt-3">
                <button type="button" onClick={() => setShowModal(false)} className="px-4 min-h-11 bg-slate-800 hover:bg-slate-700 text-slate-200 font-medium rounded-xl text-xs">
                  {t('common.cancel')}
                </button>
                <button type="submit" className="flex items-center gap-1.5 px-4 min-h-11 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold rounded-xl text-xs shadow-lg shadow-emerald-950">
                  <Save className="w-4 h-4" />
                  <span>{t('farmerPages.farms.saveBtn')}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default FarmerFarms;
