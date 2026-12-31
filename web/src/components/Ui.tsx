import React, { useEffect } from 'react';
import { X } from 'lucide-react';

export function VaultCard({
  children,
  className = '',
  onClick,
}: {
  children: React.ReactNode;
  className?: string;
  onClick?: () => void;
}) {
  return (
    <div
      onClick={onClick}
      className={`rounded-2xl border border-vault-border bg-white p-5 shadow-sm transition-colors dark:border-vault-borderDark dark:bg-vault-cardDark ${
        onClick ? 'cursor-pointer hover:border-blue-500/60 dark:hover:border-blue-400/60' : ''
      } ${className}`}
    >
      {children}
    </div>
  );
}

export function SectionHeader({
  title,
  subtitle,
  action,
}: {
  title: string;
  subtitle?: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">{title}</h2>
        {subtitle && <p className="text-xs text-slate-500 dark:text-slate-400">{subtitle}</p>}
      </div>
      {action}
    </div>
  );
}

export type PillTone = 'neutral' | 'navy' | 'blue' | 'green' | 'red' | 'amber' | 'gold';

const PILL_STYLES: Record<PillTone, string> = {
  neutral: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300',
  navy: 'bg-blue-100 text-navy-900 dark:bg-navy-800 dark:text-blue-100',
  blue: 'bg-blue-50 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300',
  green: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300',
  red: 'bg-rose-50 text-rose-700 dark:bg-rose-950/60 dark:text-rose-300',
  amber: 'bg-amber-50 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300',
  gold: 'bg-gold-soft text-amber-900 dark:bg-amber-950/40 dark:text-gold-400',
};

export function StatusPill({ label, tone = 'neutral' }: { label: string; tone?: PillTone }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${PILL_STYLES[tone]}`}>
      {label}
    </span>
  );
}

export function KpiCard({
  label,
  value,
  subtext,
  icon,
  tone = 'default',
  onClick,
}: {
  label: string;
  value: string;
  subtext?: string;
  icon: React.ReactNode;
  tone?: 'default' | 'hero' | 'positive' | 'negative';
  onClick?: () => void;
}) {
  const isHero = tone === 'hero';
  return (
    <button
      type="button"
      onClick={onClick}
      className={`group flex w-full flex-col justify-between rounded-2xl border p-4 text-left transition-all ${
        isHero
          ? 'border-navy-800 bg-gradient-to-br from-navy-900 via-navy-800 to-navy-950 text-white shadow-md hover:shadow-lg'
          : 'border-vault-border bg-white text-slate-900 shadow-sm hover:border-blue-500/60 hover:shadow dark:border-vault-borderDark dark:bg-vault-cardDark dark:text-slate-100 dark:hover:border-blue-400/60'
      }`}
    >
      <div className="flex items-start justify-between gap-2">
        <span className={`text-xs font-medium ${isHero ? 'text-blue-100' : 'text-slate-500 dark:text-slate-400'}`}>
          {label}
        </span>
        <span
          className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-xl ${
            isHero
              ? 'bg-white/10 text-gold-400'
              : tone === 'positive'
                ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300'
                : tone === 'negative'
                  ? 'bg-rose-50 text-rose-700 dark:bg-rose-950/60 dark:text-rose-300'
                  : 'bg-slate-100 text-navy-900 dark:bg-vault-elevatedDark dark:text-blue-300'
          }`}
        >
          {icon}
        </span>
      </div>
      <div className="mt-3">
        <div
          className={`tabular-nums text-xl font-bold tracking-tight ${
            isHero
              ? 'text-white'
              : tone === 'positive'
                ? 'text-emerald-700 dark:text-emerald-400'
                : tone === 'negative'
                  ? 'text-rose-700 dark:text-rose-400'
                  : 'text-slate-900 dark:text-white'
          }`}
        >
          {value}
        </div>
        {subtext && (
          <div className={`mt-1 text-[11px] ${isHero ? 'text-blue-200/80' : 'text-slate-500 dark:text-slate-400'}`}>
            {subtext}
          </div>
        )}
      </div>
    </button>
  );
}

export function Modal({
  open,
  title,
  subtitle,
  onClose,
  maxWidth = 'max-w-xl',
  children,
}: {
  open: boolean;
  title: string;
  subtitle?: string;
  onClose: () => void;
  maxWidth?: string;
  children: React.ReactNode;
}) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
      <div
        className={`flex max-h-[90vh] w-full ${maxWidth} flex-col overflow-hidden rounded-2xl border border-vault-border bg-white shadow-2xl dark:border-vault-borderDark dark:bg-vault-cardDark`}
      >
        <div className="flex items-start justify-between gap-4 border-b border-vault-border px-5 py-4 dark:border-vault-borderDark">
          <div>
            <h3 className="text-base font-semibold text-slate-900 dark:text-white">{title}</h3>
            {subtitle && <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">{subtitle}</p>}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="flex h-8 w-8 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100 hover:text-slate-900 dark:hover:bg-slate-800 dark:hover:text-white"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        <div className="overflow-y-auto px-5 py-4">{children}</div>
      </div>
    </div>
  );
}

export function Field({
  label,
  required,
  children,
}: {
  label: string;
  required?: boolean;
  children: React.ReactNode;
}) {
  return (
    <label className="block space-y-1">
      <span className="text-xs font-medium text-slate-700 dark:text-slate-300">
        {label} {required && <span className="text-rose-600">*</span>}
      </span>
      {children}
    </label>
  );
}

export const inputCls =
  'w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-blue-600 focus:ring-2 focus:ring-blue-600/20 dark:border-vault-borderDark dark:bg-vault-elevatedDark dark:text-slate-100 dark:focus:border-blue-400';

export const btnPrimary =
  'inline-flex items-center justify-center gap-2 rounded-xl bg-navy-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-navy-800 disabled:cursor-not-allowed disabled:opacity-50 dark:bg-blue-600 dark:hover:bg-blue-500';

export const btnSecondary =
  'inline-flex items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:opacity-50 dark:border-vault-borderDark dark:bg-vault-elevatedDark dark:text-slate-200 dark:hover:bg-slate-700';

export const btnDanger =
  'inline-flex items-center justify-center gap-2 rounded-xl bg-rose-700 px-4 py-2 text-sm font-semibold text-white transition hover:bg-rose-800 disabled:cursor-not-allowed disabled:opacity-50';

export function EmptyState({
  icon,
  title,
  description,
  action,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-slate-300 bg-slate-50/70 px-6 py-12 text-center dark:border-vault-borderDark dark:bg-vault-elevatedDark/40">
      <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-white text-navy-900 shadow-sm dark:bg-vault-cardDark dark:text-blue-300">
        {icon}
      </div>
      <h4 className="text-sm font-semibold text-slate-900 dark:text-white">{title}</h4>
      <p className="mt-1 max-w-sm text-xs text-slate-500 dark:text-slate-400">{description}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
