import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { cropService } from '../../services/cropService';
import { farmService } from '../../services/farmService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { CropIconPicker } from '../../components/VisualPickers';
import CropCalendar from '../../components/CropCalendar';
import { Wheat, Plus, Edit2, Trash2, Calendar, Tag, X, Save, Layers } from 'lucide-react';
import { formatDate, formatNumber } from '../../utils/formatters';

const FarmerCrops = () => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const [crops, setCrops] = useState([]);
  const [farms, setFarms] = useState([]);
  const [selectedFarmId, setSelectedFarmId] = useState('');
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 9 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [showModal, setShowModal] = useState(false);
  const [editingCrop, setEditingCrop] = useState(null);
  const [formData, setFormData] = useState({
    farmId: '',
    cropName: '',
    variety: '',
    season: 'Kharif',
    sowingDate: '',
    expectedHarvestDate: '',
    status: 'PLANTED',
    notes: '',
  });

  const fetchData = useCallback(async (targetPage = page, targetFarmId = selectedFarmId) => {
    try {
      const farmsRes = await farmService.getFarms({ page: 0, size: 100 });
      setFarms(farmsRes?.content || []);

      const cropsRes = targetFarmId
        ? await cropService.getCropsByFarm(targetFarmId, { page: targetPage, size: 9 })
        : await cropService.getCrops({ page: targetPage, size: 9 });
      setCrops(cropsRes?.content || []);
      setPagination({
        totalPages: cropsRes?.totalPages || 0,
        totalElements: cropsRes?.totalElements || 0,
        size: cropsRes?.size || 9,
      });
    } catch {
      setError(t('farmerPages.crops.loadErr'));
    } finally {
      setLoading(false);
    }
  }, [page, selectedFarmId, t]);

  useEffect(() => {
    fetchData(page, selectedFarmId);
  }, [page, selectedFarmId, fetchData]);

  const openAddModal = () => {
    setEditingCrop(null);
    setFormData({
      farmId: farms.length > 0 ? farms[0].id : '',
      cropName: '',
      variety: '',
      season: 'Kharif',
      sowingDate: new Date().toISOString().split('T')[0],
      expectedHarvestDate: '',
      status: 'PLANTED',
      notes: '',
    });
    setShowModal(true);
  };

  const openEditModal = (crop) => {
    setEditingCrop(crop);
    setFormData({
      farmId: crop.farm?.id || '',
      cropName: crop.cropName || '',
      variety: crop.variety || '',
      season: crop.season || 'Kharif',
      sowingDate: crop.sowingDate || '',
      expectedHarvestDate: crop.expectedHarvestDate || '',
      status: crop.status || 'PLANTED',
      notes: crop.notes || '',
    });
    setShowModal(true);
  };

  const handleDelete = async (id) => {
    if (!window.confirm(t('farmerPages.crops.deleteConfirm'))) return;
    try {
      await cropService.deleteCrop(id);
      setMessage(t('farmerPages.crops.deletedMsg'));
      fetchData();
    } catch {
      setError(t('farmerPages.crops.deleteErr'));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    try {
      if (editingCrop) {
        await cropService.updateCrop(editingCrop.id, formData);
        setMessage(t('farmerPages.crops.updatedMsg'));
      } else {
        await cropService.addCrop(formData, formData.farmId);
        setMessage(t('farmerPages.crops.addedMsg'));
      }
      setShowModal(false);
      fetchData();
    } catch {
      setError(t('farmerPages.crops.saveErr'));
    }
  };

  const filteredCrops = selectedFarmId
    ? crops.filter((c) => String(c.farm?.id || c.farmId) === String(selectedFarmId))
    : crops;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <Wheat className="w-6 h-6 text-amber-400 shrink-0" />
            <span>{t('forms.myCropsTitle')}</span>
          </h2>
          <p className="text-slate-300 text-sm mt-1">{t('farmerPages.crops.subtitle')}</p>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          {farms.length > 0 && (
            <select
              aria-label={t('farmerPages.crops.targetFarmLabel')}
              value={selectedFarmId}
              onChange={(e) => { setSelectedFarmId(e.target.value); setPage(0); }}
              className="bg-slate-950 border border-slate-800 text-slate-200 text-xs rounded-xl px-3 min-h-11 focus:outline-none focus:ring-2 focus:ring-emerald-500"
            >
              <option value="">{t('farmerPages.crops.allFarms', { count: formatNumber(farms.length, lang) })}</option>
              {farms.map((f) => (
                <option key={f.id} value={f.id}>{f.farmName}</option>
              ))}
            </select>
          )}
          <button
            type="button"
            onClick={openAddModal}
            disabled={farms.length === 0}
            className="flex items-center justify-center gap-2 bg-gradient-to-r from-emerald-500 to-teal-400 text-slate-950 font-semibold px-4 min-h-11 rounded-xl text-sm shadow-lg shadow-emerald-950 disabled:opacity-50"
          >
            <Plus className="w-4 h-4 stroke-[3]" />
            <span>{t('forms.plantCrop')}</span>
          </button>
        </div>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {!loading && filteredCrops.length > 0 && <CropCalendar crops={filteredCrops} />}

      {loading ? (
        <SkeletonCardGrid count={3} columns="grid-cols-1 md:grid-cols-2 lg:grid-cols-3" />
      ) : farms.length === 0 ? (
        <Alert type="warning" message={t('farmerPages.crops.needFarmWarning')} />
      ) : filteredCrops.length === 0 ? (
        <div className="text-center py-12 bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 px-4">
          <Wheat className="w-12 h-12 text-slate-600 mx-auto mb-3" />
          <h3 className="text-lg font-semibold text-white">{t('farmerPages.crops.emptyTitle')}</h3>
          <p className="text-slate-400 text-sm mt-1">{t('farmerPages.crops.emptySubtitle')}</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {filteredCrops.map((crop) => (
              <div key={crop.id} className="bg-slate-900/80 rounded-2xl p-5 border border-slate-800 flex flex-col justify-between hover:border-slate-700 transition-all space-y-4">
                <div>
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <h3 className="text-lg font-bold text-white">{crop.cropName}</h3>
                      <p className="text-xs text-emerald-400 font-medium">{crop.variety || t('farmerPages.crops.standardVariety')}</p>
                    </div>
                    <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-amber-950 text-amber-300 border border-amber-800/50">
                      {crop.status || 'PLANTED'}
                    </span>
                  </div>

                  <div className="mt-4 space-y-1.5 text-xs text-slate-300">
                    <div className="flex items-center gap-2"><Layers className="w-3.5 h-3.5 text-slate-400 shrink-0" /><span>{t('farmerPages.crops.farmPrefix')}: {crop.farm?.farmName}</span></div>
                    <div className="flex items-center gap-2"><Tag className="w-3.5 h-3.5 text-slate-400 shrink-0" /><span>{t('farmerPages.crops.seasonPrefix')}: {crop.season}</span></div>
                    <div className="flex items-center gap-2"><Calendar className="w-3.5 h-3.5 text-slate-400 shrink-0" /><span>{t('farmerPages.crops.sownPrefix')}: {crop.sowingDate ? formatDate(crop.sowingDate, lang) : t('farmerPages.farms.notAvailable')}</span></div>
                    {crop.expectedHarvestDate && <div className="flex items-center gap-2"><Calendar className="w-3.5 h-3.5 text-emerald-500 shrink-0" /><span>{t('farmerPages.crops.harvestPrefix')}: {formatDate(crop.expectedHarvestDate, lang)}</span></div>}
                  </div>
                  {crop.notes && <p className="text-xs text-slate-300 mt-3 p-2 rounded-lg bg-slate-950/60 border border-slate-800">{crop.notes}</p>}
                </div>

                <div className="flex items-center gap-2 pt-3 border-t border-slate-800/80">
                  <button type="button" onClick={() => openEditModal(crop)} className="flex-1 flex items-center justify-center gap-1.5 min-h-11 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-lg text-xs font-medium border border-slate-700">
                    <Edit2 className="w-3.5 h-3.5" />
                    <span>{t('common.edit')}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(crop.id)}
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
            itemLabel="crops"
          />
        </>
      )}

      {showModal && (
        <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-2xl w-full max-w-lg p-6 space-y-5 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-white">{editingCrop ? t('farmerPages.crops.editTitle') : t('farmerPages.crops.addTitle')}</h3>
              <button type="button" onClick={() => setShowModal(false)} aria-label={t('common.cancel')} className="text-slate-400 hover:text-white min-h-11 min-w-11 inline-flex items-center justify-center">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.targetFarmLabel')}</label>
                <select
                  required
                  value={formData.farmId}
                  onChange={(e) => setFormData({ ...formData, farmId: e.target.value })}
                  className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  {farms.map((f) => (
                    <option key={f.id} value={f.id}>{f.farmName} ({f.location || t('farmerPages.farms.locationUnspecified')})</option>
                  ))}
                </select>
              </div>

              <div className="space-y-3">
                <div>
                  <p className="text-xs font-semibold text-slate-300 uppercase mb-1.5">{t('accessibility.pickCrop')}</p>
                  <CropIconPicker
                    value={formData.cropName}
                    onChange={(selected) => setFormData({ ...formData, cropName: selected })}
                  />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.cropNameLabel')}</label>
                    <input
                      type="text"
                      required
                      value={formData.cropName}
                      onChange={(e) => setFormData({ ...formData, cropName: e.target.value })}
                      className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                      placeholder={t('farmerPages.crops.cropNamePh')}
                    />
                  </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.varietyLabel')}</label>
                  <input
                    type="text"
                    value={formData.variety}
                    onChange={(e) => setFormData({ ...formData, variety: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                    placeholder={t('farmerPages.crops.varietyPh')}
                  />
                </div>
              </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.seasonLabel')}</label>
                  <select
                    value={formData.season}
                    onChange={(e) => setFormData({ ...formData, season: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  >
                    <option value="Kharif">{t('recommendationExt.seasonKharif')}</option>
                    <option value="Rabi">{t('recommendationExt.seasonRabi')}</option>
                    <option value="Zaid">{t('recommendationExt.seasonZaid')}</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.statusLabel')}</label>
                  <select
                    value={formData.status}
                    onChange={(e) => setFormData({ ...formData, status: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  >
                    <option value="PLANTED">{t('farmerPages.crops.statusPlanted')}</option>
                    <option value="VEGETATIVE">{t('farmerPages.crops.statusVegetative')}</option>
                    <option value="FLOWERING">{t('farmerPages.crops.statusFlowering')}</option>
                    <option value="HARVEST_READY">{t('farmerPages.crops.statusHarvestReady')}</option>
                    <option value="HARVESTED">{t('farmerPages.crops.statusHarvested')}</option>
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.sowingDateLabel')}</label>
                  <input
                    type="date"
                    value={formData.sowingDate}
                    onChange={(e) => setFormData({ ...formData, sowingDate: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.harvestDateLabel')}</label>
                  <input
                    type="date"
                    value={formData.expectedHarvestDate}
                    onChange={(e) => setFormData({ ...formData, expectedHarvestDate: e.target.value })}
                    className="w-full px-3.5 min-h-11 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 uppercase mb-1">{t('farmerPages.crops.notesLabel')}</label>
                <textarea
                  rows={2}
                  value={formData.notes}
                  onChange={(e) => setFormData({ ...formData, notes: e.target.value })}
                  className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  placeholder={t('farmerPages.crops.notesPh')}
                />
              </div>

              <div className="flex justify-end gap-3 pt-3">
                <button type="button" onClick={() => setShowModal(false)} className="px-4 min-h-11 bg-slate-800 hover:bg-slate-700 text-slate-200 font-medium rounded-xl text-xs">
                  {t('common.cancel')}
                </button>
                <button type="submit" className="flex items-center gap-1.5 px-4 min-h-11 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold rounded-xl text-xs shadow-lg shadow-emerald-950">
                  <Save className="w-4 h-4" />
                  <span>{t('farmerPages.crops.saveBtn')}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default FarmerCrops;
