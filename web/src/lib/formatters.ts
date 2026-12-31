export function todayIso(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function currentMonthKey(): string {
  return todayIso().slice(0, 7);
}

export function isValidIsoDate(value?: string): boolean {
  if (!value || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const [y, m, d] = value.split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  return dt.getFullYear() === y && dt.getMonth() === m - 1 && dt.getDate() === d;
}

export function isoToDisplay(iso?: string, format: string = 'DD/MM/YYYY'): string {
  if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return iso || '—';
  const [y, m, d] = iso.split('-');
  if (format === 'MM/DD/YYYY') return `${m}/${d}/${y}`;
  if (format === 'YYYY-MM-DD') return iso;
  return `${d}/${m}/${y}`;
}

export function monthKeyToLabel(mk: string): string {
  if (!/^\d{4}-\d{2}$/.test(mk)) return mk;
  const [y, m] = mk.split('-').map(Number);
  const dt = new Date(y, m - 1, 1);
  return dt.toLocaleDateString('en-IN', { month: 'short', year: 'numeric' });
}

export function recentMonthKeys(count: number = 6): string[] {
  const keys: string[] = [];
  const now = new Date();
  for (let i = count - 1; i >= 0; i--) {
    const dt = new Date(now.getFullYear(), now.getMonth() - i, 1);
    keys.push(`${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}`);
  }
  return keys;
}

export function daysFromToday(iso?: string): number | null {
  if (!isValidIsoDate(iso) || !iso) return null;
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const [y, m, d] = iso.split('-').map(Number);
  const target = new Date(y, m - 1, d).getTime();
  return Math.round((target - today) / (1000 * 60 * 60 * 24));
}

export function addDaysToIso(iso: string, days: number): string {
  if (!isValidIsoDate(iso)) return iso;
  const [y, m, d] = iso.split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  dt.setDate(dt.getDate() + days);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`;
}

export function addMonthsToKey(mk: string, months: number): string {
  if (!/^\d{4}-\d{2}$/.test(mk)) return mk;
  const [y, m] = mk.split('-').map(Number);
  const dt = new Date(y, m - 1 + months, 1);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}`;
}

export function formatMoney(
  amount: number,
  options?: {
    currency?: 'INR' | 'USD' | 'EUR';
    numberFormat?: 'INDIAN' | 'INTL';
    hide?: boolean;
    compact?: boolean;
    showSign?: boolean;
  }
): string {
  if (options?.hide) return '••••••';
  const safe = Number.isFinite(amount) ? amount : 0;
  const currency = options?.currency || 'INR';
  const numFmt = options?.numberFormat || 'INDIAN';
  const symbol = currency === 'USD' ? '$' : currency === 'EUR' ? '€' : '₹';
  const sign = safe < 0 ? '-' : options?.showSign && safe > 0 ? '+' : '';
  const abs = Math.abs(safe);

  if (options?.compact) {
    if (currency === 'INR' && numFmt === 'INDIAN') {
      if (abs >= 1e7) return `${sign}${symbol}${(abs / 1e7).toFixed(2)} Cr`;
      if (abs >= 1e5) return `${sign}${symbol}${(abs / 1e5).toFixed(2)} L`;
      if (abs >= 1e3) return `${sign}${symbol}${(abs / 1e3).toFixed(1)}k`;
    } else {
      if (abs >= 1e9) return `${sign}${symbol}${(abs / 1e9).toFixed(2)}B`;
      if (abs >= 1e6) return `${sign}${symbol}${(abs / 1e6).toFixed(2)}M`;
      if (abs >= 1e3) return `${sign}${symbol}${(abs / 1e3).toFixed(1)}k`;
    }
  }

  const locale = numFmt === 'INDIAN' ? 'en-IN' : 'en-US';
  const formatted = abs.toLocaleString(locale, {
    minimumFractionDigits: abs % 1 === 0 ? 0 : 2,
    maximumFractionDigits: 2,
  });
  return `${sign}${symbol}${formatted}`;
}

export function formatPercent(pct: number, showSign = false): string {
  const safe = Number.isFinite(pct) ? pct : 0;
  const sign = showSign && safe > 0 ? '+' : '';
  return `${sign}${safe.toFixed(2)}%`;
}

export function maskIdentifier(value?: string): string {
  if (!value) return '—';
  const trimmed = value.trim();
  if (trimmed.length <= 4) return trimmed;
  return `${'•'.repeat(Math.min(6, trimmed.length - 4))}${trimmed.slice(-4)}`;
}

export function csvEscape(value: unknown): string {
  const s = String(value ?? '');
  if (/[",\n\r]/.test(s)) return `"${s.replace(/"/g, '""')}"`;
  return s;
}

export function labelize(enumStr: string): string {
  return enumStr
    .replace(/_/g, ' ')
    .toLowerCase()
    .replace(/\b\w/g, (c) => c.toUpperCase());
}

export function formatBytes(bytes: number): string {
  if (!bytes || bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}
