import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import QRCode from 'qrcode';
import { X, Copy, Check, Smartphone, Wifi } from 'lucide-react';

const QrModal = ({ open, onClose }) => {
  const { t } = useTranslation();
  const [qrDataUrl, setQrDataUrl] = useState('');
  const [copied, setCopied] = useState(false);

  const targetUrl =
    typeof window !== 'undefined' && window.location?.origin
      ? window.location.origin
      : 'https://agrinexus-ai-frontend.vercel.app';

  const isLocalHost = /^https?:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/i.test(targetUrl);

  useEffect(() => {
    if (!open) return undefined;
    let active = true;
    QRCode.toDataURL(targetUrl, {
      width: 240,
      margin: 2,
      color: {
        dark: '#0f172a',
        light: '#f8fafc',
      },
    })
      .then((url) => {
        if (active) setQrDataUrl(url);
      })
      .catch(() => {
        if (active) setQrDataUrl('');
      });

    const onKeyDown = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    window.addEventListener('keydown', onKeyDown);

    return () => {
      active = false;
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [open, targetUrl, onClose]);

  if (!open) return null;

  const handleCopy = async () => {
    try {
      await navigator.clipboard?.writeText(targetUrl);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2000);
    } catch {
      // Ignore clipboard failures in restricted contexts
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="qr-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 backdrop-blur-sm p-4"
    >
      <div className="bg-slate-900 border border-slate-800 rounded-3xl w-full max-w-md p-6 space-y-5 shadow-2xl">
        <div className="flex items-center justify-between gap-3">
          <h3 id="qr-modal-title" className="text-lg font-bold text-white flex items-center gap-2">
            <Smartphone className="w-5 h-5 text-emerald-400" />
            <span>{t('pwa.qrTitle')}</span>
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('common.cancel')}
            className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-xl text-slate-300 hover:text-white hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <p className="text-xs text-slate-300 leading-relaxed">{t('pwa.qrSubtitle')}</p>

        <div className="flex flex-col items-center justify-center bg-slate-950/70 border border-slate-800 rounded-2xl p-5 space-y-3">
          {qrDataUrl ? (
            <img
              src={qrDataUrl}
              alt={t('pwa.qrImageAlt', { url: targetUrl })}
              className="w-48 h-48 rounded-xl bg-white p-2 shadow-lg"
            />
          ) : (
            <div className="w-48 h-48 rounded-xl bg-slate-900 border border-slate-800 flex items-center justify-center text-xs text-slate-400">
              {t('common.loading')}
            </div>
          )}

          <div className="w-full flex items-center justify-between gap-2 bg-slate-900 border border-slate-800 rounded-xl px-3 py-2">
            <span className="text-xs text-emerald-300 font-mono truncate">{targetUrl}</span>
            <button
              type="button"
              onClick={handleCopy}
              className="inline-flex items-center gap-1 text-xs font-semibold text-slate-200 hover:text-white px-2 min-h-9 rounded-lg bg-slate-800 shrink-0"
            >
              {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
              <span>{copied ? t('pwa.copiedBtn') : t('pwa.copyBtn')}</span>
            </button>
          </div>
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-950/60 p-3.5 text-xs text-slate-300 flex items-start gap-2.5">
          <Wifi className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
          <span>{isLocalHost ? t('pwa.qrLocalhostNote') : t('pwa.qrNetworkNote')}</span>
        </div>
      </div>
    </div>
  );
};

export default QrModal;
