import React from 'react';
import { useTranslation } from 'react-i18next';
import { Skeleton } from './ui';

export const SkeletonBlock = ({ className = 'h-4 w-full' }) => (
  <Skeleton className={className} />
);

export const SkeletonCardGrid = ({ count = 4, columns = 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-4' }) => {
  const { t } = useTranslation();
  return (
    <div role="status" aria-busy="true" aria-label={t('common.loading')} className={`grid gap-4 ${columns}`}>
      {Array.from({ length: count }).map((_, idx) => (
        <div
          key={idx}
          className="rounded-2xl border border-slate-800 bg-slate-900/70 p-5 space-y-3"
        >
          <SkeletonBlock className="h-3 w-1/3" />
          <SkeletonBlock className="h-7 w-1/2" />
          <SkeletonBlock className="h-3 w-2/3" />
        </div>
      ))}
    </div>
  );
};
