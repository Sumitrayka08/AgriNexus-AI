import React from 'react';
import { useTranslation } from 'react-i18next';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { formatNumber } from '../utils/formatters';

const PaginationControls = ({
  page = 0,
  totalPages = 0,
  totalElements = 0,
  size = 10,
  onPageChange,
  itemLabel = 'items',
}) => {
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';
  const translatedLabel = t(`common.${itemLabel}Label`, { defaultValue: itemLabel });

  if (!totalPages || totalPages <= 1) {
    return totalElements > 0 ? (
      <div className="mt-4 text-xs text-slate-400">
        {t('common.showingTotal', {
          count: formatNumber(totalElements, lang),
          label: translatedLabel,
        })}
      </div>
    ) : null;
  }

  const startItem = page * size + 1;
  const endItem = Math.min((page + 1) * size, totalElements);

  return (
    <div className="mt-6 flex flex-col sm:flex-row items-center justify-between gap-3 rounded-2xl border border-slate-800 bg-slate-900/80 px-4 py-3 text-xs text-slate-400">
      <div>
        {t('common.showingRange', {
          start: formatNumber(startItem, lang),
          end: formatNumber(endItem, lang),
          total: formatNumber(totalElements, lang),
          label: translatedLabel,
        })}
      </div>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => onPageChange(page - 1)}
          disabled={page <= 0}
          className="inline-flex items-center gap-1 rounded-xl border border-slate-700 bg-slate-800 px-3 min-h-11 text-xs font-medium text-slate-200 hover:bg-slate-700 disabled:cursor-not-allowed disabled:opacity-40"
        >
          <ChevronLeft className="h-4 w-4" />
          <span>{t('common.previous')}</span>
        </button>

        <span className="px-2 text-xs font-semibold text-slate-200">
          {formatNumber(page + 1, lang)} / {formatNumber(totalPages, lang)}
        </span>

        <button
          type="button"
          onClick={() => onPageChange(page + 1)}
          disabled={page + 1 >= totalPages}
          className="inline-flex items-center gap-1 rounded-xl border border-slate-700 bg-slate-800 px-3 min-h-11 text-xs font-medium text-slate-200 hover:bg-slate-700 disabled:cursor-not-allowed disabled:opacity-40"
        >
          <span>{t('common.next')}</span>
          <ChevronRight className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
};

export default PaginationControls;
