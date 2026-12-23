import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../../context/AuthContext';
import { adminService } from '../../services/adminService';
import Alert from '../../components/Alert';
import PaginationControls from '../../components/PaginationControls';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { useToast } from '../../context/ToastContext';
import { Users, Search, Shield, Award, Sprout, Edit2, X, CheckCircle2, AlertTriangle } from 'lucide-react';

const AdminUsers = () => {
  const { t } = useTranslation();
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();

  const [users, setUsers] = useState([]);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0, size: 10 });
  const [roleFilter, setRoleFilter] = useState('');
  const [searchTerm, setSearchTerm] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  // Modal state: step === 'select' (choose role) or 'confirm' (explicit confirmation dialog)
  const [modalState, setModalState] = useState(null);

  const fetchUsers = useCallback(async (targetPage = page) => {
    try {
      const data = await adminService.getUsers(roleFilter, { page: targetPage, size: 10 });
      setUsers(data?.content || []);
      setPagination({
        totalPages: data?.totalPages || 0,
        totalElements: data?.totalElements || 0,
        size: data?.size || 10,
      });
    } catch {
      setError(t('adminUsers.loadError'));
    } finally {
      setLoading(false);
    }
  }, [roleFilter, page, t]);

  useEffect(() => {
    fetchUsers(page);
  }, [page, fetchUsers]);

  const adminCountOnPage = users.filter((u) => u.role === 'ADMIN').length;

  const isSelfAdminDemotion = (targetUser, nextRole) => {
    if (!targetUser || !currentUser?.email) return false;
    return (
      targetUser.email?.toLowerCase() === currentUser.email.toLowerCase() &&
      targetUser.role === 'ADMIN' &&
      nextRole !== 'ADMIN'
    );
  };

  const isOnlyVisibleAdminDemotion = (targetUser, nextRole) =>
    targetUser?.role === 'ADMIN' && nextRole !== 'ADMIN' && adminCountOnPage <= 1;

  const openRoleEditor = (targetUser) => {
    setError('');
    setModalState({
      user: targetUser,
      targetRole: targetUser.role,
      step: 'select',
    });
  };

  const openConfirmDialog = (targetUser, targetRole) => {
    setError('');
    setModalState({
      user: targetUser,
      targetRole,
      step: 'confirm',
    });
  };

  const handleConfirmRoleChange = async () => {
    if (!modalState) return;
    const { user: targetUser, targetRole } = modalState;

    if (isSelfAdminDemotion(targetUser, targetRole)) {
      setError(t('adminUsers.selfGuardNote'));
      return;
    }
    if (isOnlyVisibleAdminDemotion(targetUser, targetRole)) {
      setError(t('adminUsers.lastAdminGuardNote'));
      return;
    }

    setError('');
    setMessage('');
    setSaving(true);

    try {
      await adminService.updateUserRole(targetUser.id, targetRole);
      const okMsg = t('adminUsers.updateSuccess', {
        name: targetUser.name,
        role: t(`nav.roles.${targetRole}`, targetRole),
      });
      setMessage(okMsg);
      showToast({ type: 'success', message: okMsg });
      setModalState(null);
      await fetchUsers(page);
    } catch (err) {
      const errMsg = err.response?.data?.message || t('adminUsers.updateError');
      setError(errMsg);
      showToast({ type: 'error', message: errMsg });
      setModalState(null);
    } finally {
      setSaving(false);
    }
  };

  const filteredUsers = users.filter((u) =>
    u.name?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    u.email?.toLowerCase().includes(searchTerm.toLowerCase())
  );

  const getRoleBadge = (role) => {
    switch (role) {
      case 'ADMIN':
        return (
          <span className="px-2.5 py-1 bg-red-950 text-red-400 border border-red-800/60 rounded-full font-bold text-xs flex items-center gap-1 w-max">
            <Shield className="w-3 h-3" /> {t('nav.roles.ADMIN')}
          </span>
        );
      case 'EXPERT':
        return (
          <span className="px-2.5 py-1 bg-blue-950 text-blue-400 border border-blue-800/60 rounded-full font-bold text-xs flex items-center gap-1 w-max">
            <Award className="w-3 h-3" /> {t('nav.roles.EXPERT')}
          </span>
        );
      default:
        return (
          <span className="px-2.5 py-1 bg-emerald-950 text-emerald-400 border border-emerald-800/60 rounded-full font-bold text-xs flex items-center gap-1 w-max">
            <Sprout className="w-3 h-3" /> {t('nav.roles.FARMER')}
          </span>
        );
    }
  };

  const blockedReason = modalState
    ? isSelfAdminDemotion(modalState.user, modalState.targetRole)
      ? t('adminUsers.selfGuardNote')
      : isOnlyVisibleAdminDemotion(modalState.user, modalState.targetRole)
        ? t('adminUsers.lastAdminGuardNote')
        : ''
    : '';

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900/80 p-6 rounded-3xl border border-slate-800">
        <div>
          <h2 className="text-2xl font-bold text-white flex items-center gap-2">
            <Users className="w-6 h-6 text-purple-400" /> {t('adminUsers.title')}
          </h2>
          <p className="text-slate-400 text-sm mt-1">{t('adminUsers.subtitle')}</p>
        </div>

        <div className="flex flex-col sm:flex-row items-center gap-3">
          <div className="relative w-full sm:w-auto">
            <Search className="w-4 h-4 text-slate-500 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              placeholder={t('adminUsers.searchPlaceholder')}
              className="pl-9 pr-4 py-2 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-purple-500 w-full sm:w-56"
            />
          </div>

          <select
            aria-label={t('adminUsers.allRoles')}
            value={roleFilter}
            onChange={(e) => { setRoleFilter(e.target.value); setPage(0); }}
            className="bg-slate-950 border border-slate-800 text-slate-300 text-xs rounded-xl px-3 py-2 focus:outline-none focus:ring-2 focus:ring-purple-500 shrink-0 w-full sm:w-auto"
          >
            <option value="">{t('adminUsers.allRoles')}</option>
            <option value="FARMER">{t('adminUsers.roleFarmers')}</option>
            <option value="EXPERT">{t('adminUsers.roleExperts')}</option>
            <option value="ADMIN">{t('adminUsers.roleAdmins')}</option>
          </select>
        </div>
      </div>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      {loading ? (
        <SkeletonCardGrid count={4} columns="grid-cols-1 sm:grid-cols-2" />
      ) : (
        <div className="bg-slate-900/80 rounded-2xl border border-slate-800 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="block md:table w-full text-left text-xs text-slate-300">
              <thead className="hidden md:table-header-group bg-slate-950/80 text-slate-400 font-semibold uppercase tracking-wider border-b border-slate-800">
                <tr>
                  <th className="p-4">{t('adminUsers.colId')}</th>
                  <th className="p-4">{t('adminUsers.colName')}</th>
                  <th className="p-4">{t('adminUsers.colEmail')}</th>
                  <th className="p-4">{t('adminUsers.colRole')}</th>
                  <th className="p-4">{t('adminUsers.colDate')}</th>
                  <th className="p-4 text-right">{t('adminUsers.colActions')}</th>
                </tr>
              </thead>
              <tbody className="block md:table-row-group divide-y divide-slate-800/80">
                {filteredUsers.map((u) => {
                  const isSelf =
                    currentUser?.email &&
                    u.email &&
                    currentUser.email.toLowerCase() === u.email.toLowerCase();
                  return (
                    <tr
                      key={u.id}
                      className="block md:table-row p-4 md:p-0 space-y-2 md:space-y-0 hover:bg-slate-800/30 transition-colors"
                    >
                      <td className="hidden md:table-cell p-4 font-mono text-slate-500">#{u.id}</td>
                      <td className="block md:table-cell md:p-4 font-bold text-white text-sm md:text-xs">
                        {u.name}
                        {isSelf && (
                          <span className="ml-2 px-1.5 py-0.5 text-[10px] font-semibold bg-purple-950 text-purple-300 border border-purple-800/60 rounded">
                            {t('adminUsers.selfBadge')}
                          </span>
                        )}
                      </td>
                      <td className="block md:table-cell md:p-4 font-mono text-slate-400 break-all">
                        {u.email}
                      </td>
                      <td className="block md:table-cell md:p-4">{getRoleBadge(u.role)}</td>
                      <td className="hidden md:table-cell p-4 text-slate-500">
                        {u.createdAt ? new Date(u.createdAt).toLocaleDateString() : '-'}
                      </td>
                      <td className="block md:table-cell md:p-4 md:text-right pt-2 md:pt-4">
                        <div className="flex flex-wrap md:inline-flex items-center md:justify-end gap-2">
                          {u.role === 'FARMER' && (
                            <button
                              type="button"
                              onClick={() => openConfirmDialog(u, 'EXPERT')}
                              className="min-h-11 md:min-h-0 px-3 py-1.5 bg-blue-600/20 hover:bg-blue-600/35 text-blue-300 border border-blue-700/60 rounded-lg font-medium inline-flex items-center gap-1 transition-colors"
                            >
                              <Award className="w-3.5 h-3.5" /> {t('adminUsers.promoteToExpert')}
                            </button>
                          )}
                          {u.role === 'EXPERT' && (
                            <button
                              type="button"
                              onClick={() => openConfirmDialog(u, 'FARMER')}
                              className="min-h-11 md:min-h-0 px-3 py-1.5 bg-emerald-600/20 hover:bg-emerald-600/35 text-emerald-300 border border-emerald-700/60 rounded-lg font-medium inline-flex items-center gap-1 transition-colors"
                            >
                              <Sprout className="w-3.5 h-3.5" /> {t('adminUsers.changeToFarmer')}
                            </button>
                          )}
                          <button
                            type="button"
                            disabled={isSelf && u.role === 'ADMIN'}
                            title={isSelf && u.role === 'ADMIN' ? t('adminUsers.selfGuardNote') : ''}
                            onClick={() => openRoleEditor(u)}
                            className="min-h-11 md:min-h-0 px-3 py-1.5 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-lg font-medium border border-slate-700 inline-flex items-center gap-1 disabled:opacity-40 disabled:cursor-not-allowed"
                          >
                            <Edit2 className="w-3.5 h-3.5" /> {t('adminUsers.editRole')}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <PaginationControls
            page={page}
            totalPages={pagination.totalPages}
            totalElements={pagination.totalElements}
            size={pagination.size}
            onPageChange={setPage}
            itemLabel="users"
          />
        </div>
      )}

      {modalState && (
        <div
          role="dialog"
          aria-modal="true"
          className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4"
        >
          <div className="bg-slate-900 border border-slate-800 rounded-2xl w-full max-w-md p-6 space-y-5">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-white">
                {modalState.step === 'confirm'
                  ? t('adminUsers.confirmTitle')
                  : t('adminUsers.modalTitle', { name: modalState.user.name })}
              </h3>
              <button
                type="button"
                aria-label={t('common.dismiss')}
                onClick={() => setModalState(null)}
                className="text-slate-400 hover:text-white"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {modalState.step === 'select' ? (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (modalState.targetRole === modalState.user.role || blockedReason) return;
                  setModalState((prev) => ({ ...prev, step: 'confirm' }));
                }}
                className="space-y-4"
              >
                <div>
                  <label
                    htmlFor="admin-role-select"
                    className="block text-xs font-semibold text-slate-300 uppercase mb-1"
                  >
                    {t('adminUsers.selectRoleLabel')}
                  </label>
                  <select
                    id="admin-role-select"
                    value={modalState.targetRole}
                    onChange={(e) =>
                      setModalState((prev) => ({ ...prev, targetRole: e.target.value }))
                    }
                    className="w-full px-3.5 py-2.5 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-purple-500"
                  >
                    <option value="FARMER">{t('adminUsers.roleOptFarmer')}</option>
                    <option value="EXPERT">{t('adminUsers.roleOptExpert')}</option>
                    <option value="ADMIN">{t('adminUsers.roleOptAdmin')}</option>
                  </select>
                </div>

                {blockedReason && (
                  <div className="p-3 rounded-xl bg-amber-950/60 border border-amber-700/60 text-amber-200 text-xs flex items-start gap-2">
                    <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-amber-400" />
                    <span>{blockedReason}</span>
                  </div>
                )}

                <div className="flex justify-end gap-3 pt-3">
                  <button
                    type="button"
                    onClick={() => setModalState(null)}
                    className="px-4 py-2 bg-slate-800 hover:bg-slate-700 text-slate-300 font-medium rounded-xl text-xs"
                  >
                    {t('common.cancel')}
                  </button>
                  <button
                    type="submit"
                    disabled={modalState.targetRole === modalState.user.role || Boolean(blockedReason)}
                    className="flex items-center gap-1.5 px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white font-semibold rounded-xl text-xs shadow-lg shadow-purple-950 disabled:opacity-40"
                  >
                    <CheckCircle2 className="w-4 h-4" /> {t('adminUsers.confirmBtn')}
                  </button>
                </div>
              </form>
            ) : (
              <div className="space-y-4">
                <p className="text-sm text-slate-300">
                  {t('adminUsers.confirmBody', {
                    name: modalState.user.name,
                    fromRole: t(`nav.roles.${modalState.user.role}`, modalState.user.role),
                    toRole: t(`nav.roles.${modalState.targetRole}`, modalState.targetRole),
                  })}
                </p>

                <div className="flex items-center gap-2 text-xs text-slate-400 bg-slate-950/70 p-3 rounded-xl border border-slate-800">
                  {getRoleBadge(modalState.user.role)}
                  <span>→</span>
                  {getRoleBadge(modalState.targetRole)}
                </div>

                {blockedReason && (
                  <div className="p-3 rounded-xl bg-amber-950/60 border border-amber-700/60 text-amber-200 text-xs flex items-start gap-2">
                    <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-amber-400" />
                    <span>{blockedReason}</span>
                  </div>
                )}

                <div className="flex justify-end gap-3 pt-2">
                  <button
                    type="button"
                    onClick={() => setModalState(null)}
                    className="px-4 py-2 bg-slate-800 hover:bg-slate-700 text-slate-300 font-medium rounded-xl text-xs"
                  >
                    {t('common.cancel')}
                  </button>
                  <button
                    type="button"
                    disabled={saving || Boolean(blockedReason)}
                    onClick={handleConfirmRoleChange}
                    className="flex items-center gap-1.5 px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white font-semibold rounded-xl text-xs shadow-lg shadow-purple-950 disabled:opacity-40"
                  >
                    <CheckCircle2 className="w-4 h-4" />
                    {saving ? t('common.loading') : t('adminUsers.confirmBtn')}
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export default AdminUsers;
