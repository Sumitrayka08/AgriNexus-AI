import React from 'react';
import { useTranslation } from 'react-i18next';
import { ALERT_VARIANTS } from './alertStyles';

const Alert = ({ type = 'info', message, onClose }) => {
  const { t } = useTranslation();
  if (!message) return null;

  const variant = ALERT_VARIANTS[type] || ALERT_VARIANTS.info;
  const Icon = variant.icon;

  return (
    <div
      role={variant.role}
      className={`p-4 rounded-xl border flex items-center justify-between gap-3 text-sm font-medium ${variant.container}`}
    >
      <div className="flex items-center gap-2.5">
        <Icon className="w-5 h-5 shrink-0" />
        <span>{message}</span>
      </div>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          aria-label={t('common.dismiss')}
          className="hover:opacity-75 transition-opacity text-xs underline ml-2 shrink-0"
        >
          {t('common.dismiss')}
        </button>
      )}
    </div>
  );
};

export default Alert;
