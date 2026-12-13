import { AlertCircle, CheckCircle2, Info, XCircle } from 'lucide-react';

export const ALERT_VARIANTS = {
  success: {
    container: 'bg-emerald-950/90 text-emerald-200 border-emerald-700/80',
    icon: CheckCircle2,
    role: 'status',
  },
  error: {
    container: 'bg-rose-950/90 text-rose-200 border-rose-700/80',
    icon: XCircle,
    role: 'alert',
  },
  warning: {
    container: 'bg-amber-950/90 text-amber-200 border-amber-700/80',
    icon: AlertCircle,
    role: 'status',
  },
  info: {
    container: 'bg-sky-950/90 text-sky-200 border-sky-700/80',
    icon: Info,
    role: 'status',
  },
};
