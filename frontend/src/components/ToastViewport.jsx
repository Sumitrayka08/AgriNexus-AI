import React from 'react';
import { useTranslation } from 'react-i18next';
import { X } from 'lucide-react';
import { ALERT_VARIANTS } from './alertStyles';

const ToastViewport = ({ toasts, onDismiss }) => {
  const { t } = useTranslation();

  if (!toasts || toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 max-w-sm w-[calc(100%-2rem)] pointer-events-none"
    >
      {toasts.map((toast) => {
        const variant = ALERT_VARIANTS[toast.type] || ALERT_VARIANTS.info;
        const Icon = variant.icon;
        return (
          <div
            key={toast.id}
            role={variant.role}
            className={`pointer-events-auto p-3.5 rounded-xl border shadow-xl flex items-center justify-between gap-3 text-xs font-medium backdrop-blur ${variant.container}`}
          >
            <div className="flex items-center gap-2.5 min-w-0">
              <Icon className="w-4 h-4 shrink-0" />
              <span className="break-words">{toast.message}</span>
            </div>
            <button
              type="button"
              onClick={() => onDismiss(toast.id)}
              aria-label={t('common.dismiss')}
              className="hover:opacity-75 transition-opacity shrink-0 p-1"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        );
      })}
    </div>
  );
};

export default ToastViewport;
