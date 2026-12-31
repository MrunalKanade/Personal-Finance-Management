import React, { useMemo, useState } from 'react';
import { Search } from 'lucide-react';
import type { NavTab, PortfolioSubTab, WealthData } from '../types/wealth';
import { formatMoney } from '../lib/formatters';
import { Modal, StatusPill, inputCls } from './Ui';

export function GlobalSearchModal({
  open,
  onClose,
  data,
  fmt,
  onNavigate,
}: {
  open: boolean;
  onClose: () => void;
  data: WealthData;
  fmt: { currency: 'INR' | 'USD' | 'EUR'; numberFormat: 'INDIAN' | 'INTL'; hide: boolean };
  onNavigate: (tab: NavTab, subTab?: PortfolioSubTab) => void;
}) {
  const [query, setQuery] = useState('');

  const results = useMemo(() => {
    const q = query.trim().toLowerCase();
    const items: Array<{ id: string; group: string; title: string; subtitle: string; amount?: number; tab: NavTab; sub?: PortfolioSubTab }> = [];
    data.properties.forEach((p) =>
      items.push({ id: `p_${p.id}`, group: 'Property', title: p.name, subtitle: p.city, amount: p.currentValue, tab: 'portfolio', sub: 'properties' })
    );
    data.fixedDeposits.forEach((f) =>
      items.push({ id: `f_${f.id}`, group: 'FD', title: f.bankName, subtitle: f.referenceNo, amount: f.principal, tab: 'portfolio', sub: 'fds' })
    );
    data.investments.forEach((i) =>
      items.push({ id: `i_${i.id}`, group: 'Investment', title: i.name, subtitle: i.provider, amount: i.currentValue, tab: 'portfolio', sub: 'investments' })
    );
    data.sipPlans.forEach((s) =>
      items.push({ id: `s_${s.id}`, group: 'SIP', title: s.name, subtitle: s.provider || s.frequency, amount: s.monthlyAmount, tab: 'portfolio', sub: 'sips' })
    );
    data.liabilities.forEach((l) =>
      items.push({ id: `l_${l.id}`, group: 'Loan', title: l.name, subtitle: l.lender, amount: l.outstandingAmount, tab: 'portfolio', sub: 'loans' })
    );
    data.otherAssets.forEach((a) =>
      items.push({ id: `o_${a.id}`, group: 'Other Asset', title: a.name, subtitle: a.category, amount: a.currentValue, tab: 'portfolio', sub: 'other' })
    );
    data.transactions.forEach((t) =>
      items.push({ id: `t_${t.id}`, group: t.txnType, title: t.description || t.category, subtitle: t.txnDate, amount: t.amount, tab: 'cashflow' })
    );
    data.documents.forEach((d) =>
      items.push({ id: `d_${d.id}`, group: 'Document', title: d.title, subtitle: d.fileName, tab: 'vault' })
    );
    data.reminders.forEach((r) =>
      items.push({ id: `r_${r.id}`, group: 'Reminder', title: r.title, subtitle: r.dueDate, amount: r.amount ?? undefined, tab: 'vault' })
    );
    if (!q) return items.slice(0, 14);
    return items.filter((i) => `${i.title} ${i.subtitle} ${i.group}`.toLowerCase().includes(q)).slice(0, 20);
  }, [data, query]);

  return (
    <Modal open={open} title="Global Search" subtitle="Jump straight to any record across WealthVault" onClose={onClose}>
      <div className="relative">
        <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search properties, FDs, SIPs, loans, reminders..."
          autoFocus
          className={`${inputCls} pl-9`}
        />
      </div>
      <div className="mt-4 max-h-80 space-y-1.5 overflow-y-auto">
        {results.length === 0 ? (
          <p className="py-8 text-center text-xs text-slate-400">No matching records found.</p>
        ) : (
          results.map((r) => (
            <button
              key={r.id}
              type="button"
              onClick={() => {
                onNavigate(r.tab, r.sub);
                onClose();
              }}
              className="flex w-full items-center justify-between gap-3 rounded-xl border border-transparent px-3 py-2.5 text-left transition hover:border-slate-200 hover:bg-slate-50 dark:hover:border-vault-borderDark dark:hover:bg-vault-elevatedDark"
            >
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="truncate text-sm font-medium text-slate-900 dark:text-white">{r.title}</span>
                  <StatusPill label={r.group} tone="navy" />
                </div>
                <div className="text-xs text-slate-500 dark:text-slate-400">{r.subtitle}</div>
              </div>
              {r.amount !== undefined && (
                <div className="shrink-0 tabular-nums text-sm font-semibold text-slate-900 dark:text-white">
                  {formatMoney(r.amount, fmt)}
                </div>
              )}
            </button>
          ))
        )}
      </div>
    </Modal>
  );
}
