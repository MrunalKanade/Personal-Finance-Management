import React, { useMemo, useState } from 'react';
import { ArrowLeftRight, Edit3, Plus, Trash2 } from 'lucide-react';
import type { CashTransaction, WealthData } from '../types/wealth';
import { exactDiff, exactSum } from '../lib/calculators';
import { formatMoney, isoToDisplay, recentMonthKeys, monthKeyToLabel } from '../lib/formatters';
import { IncomeExpenseBarChart } from '../components/Charts';
import { EmptyState, SectionHeader, StatusPill, VaultCard, btnPrimary, btnSecondary, inputCls } from '../components/Ui';

export function CashFlowView({
  data,
  fmt,
  dateFormat,
  onAddTxn,
  onEditTxn,
  onDeleteTxn,
}: {
  data: WealthData;
  fmt: { currency: 'INR' | 'USD' | 'EUR'; numberFormat: 'INDIAN' | 'INTL'; hide: boolean };
  dateFormat?: string;
  onAddTxn: (type: 'INCOME' | 'EXPENSE' | 'TRANSFER') => void;
  onEditTxn: (t: CashTransaction) => void;
  onDeleteTxn: (t: CashTransaction) => void;
}) {
  const [typeFilter, setTypeFilter] = useState<'ALL' | 'INCOME' | 'EXPENSE' | 'TRANSFER'>('ALL');
  const [sortBy, setSortBy] = useState<'DATE' | 'AMOUNT'>('DATE');
  const [search, setSearch] = useState('');

  const rows = useMemo(() => {
    const q = search.trim().toLowerCase();
    return data.transactions
      .filter((t) => (typeFilter === 'ALL' ? true : t.txnType === typeFilter))
      .filter((t) => (!q ? true : `${t.description || ''} ${t.category} ${t.paymentMethod}`.toLowerCase().includes(q)))
      .sort((a, b) => (sortBy === 'AMOUNT' ? b.amount - a.amount : b.txnDate.localeCompare(a.txnDate)));
  }, [data.transactions, typeFilter, search, sortBy]);

  const totalIncome = exactSum(data.transactions.filter((t) => t.txnType === 'INCOME' && (t.status || 'ACTUAL') === 'ACTUAL').map((t) => t.amount));
  const totalExpense = exactSum(data.transactions.filter((t) => t.txnType === 'EXPENSE' && (t.status || 'ACTUAL') === 'ACTUAL').map((t) => t.amount));
  const chartData = recentMonthKeys(6).map((mk) => {
    const mRows = data.transactions.filter((t) => t.txnDate.startsWith(mk) && (t.status || 'ACTUAL') === 'ACTUAL');
    return {
      label: monthKeyToLabel(mk).slice(0, 3),
      income: exactSum(mRows.filter((t) => t.txnType === 'INCOME').map((t) => t.amount)),
      expense: exactSum(mRows.filter((t) => t.txnType === 'EXPENSE').map((t) => t.amount)),
    };
  });

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <VaultCard>
          <div className="text-xs text-slate-500">All-Time Confirmed Income</div>
          <div className="mt-1 tabular-nums text-xl font-bold text-emerald-700 dark:text-emerald-400">{formatMoney(totalIncome, fmt)}</div>
        </VaultCard>
        <VaultCard>
          <div className="text-xs text-slate-500">All-Time Confirmed Expenses</div>
          <div className="mt-1 tabular-nums text-xl font-bold text-rose-700 dark:text-rose-400">{formatMoney(totalExpense, fmt)}</div>
        </VaultCard>
        <VaultCard>
          <div className="text-xs text-slate-500">Net Cash Flow</div>
          <div className={`mt-1 tabular-nums text-xl font-bold ${exactDiff(totalIncome, totalExpense) >= 0 ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
            {formatMoney(exactDiff(totalIncome, totalExpense), fmt)}
          </div>
        </VaultCard>
      </div>

      <VaultCard>
        <SectionHeader title="6-Month Cash Flow" subtitle="Internal transfers are excluded from income & expense totals" />
        <div className="mt-3"><IncomeExpenseBarChart data={chartData} fmt={fmt} /></div>
      </VaultCard>

      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          {(['ALL', 'INCOME', 'EXPENSE', 'TRANSFER'] as const).map((f) => (
            <button
              key={f}
              type="button"
              onClick={() => setTypeFilter(f)}
              className={`rounded-full px-3 py-1.5 text-xs font-medium ${typeFilter === f ? 'bg-navy-900 text-white dark:bg-blue-600' : 'bg-slate-100 text-slate-600 dark:bg-vault-elevatedDark dark:text-slate-300'}`}
            >
              {f}
            </button>
          ))}
          <input
            type="text"
            placeholder="Filter note/category..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className={`${inputCls} w-48 py-1.5 text-xs`}
          />
          <button type="button" onClick={() => setSortBy(sortBy === 'DATE' ? 'AMOUNT' : 'DATE')} className={`${btnSecondary} py-1.5 text-xs`}>
            Sort: {sortBy === 'DATE' ? 'Newest' : 'Highest'}
          </button>
        </div>
        <div className="flex gap-2">
          <button type="button" onClick={() => onAddTxn('INCOME')} className={btnSecondary}><Plus className="h-3.5 w-3.5 text-emerald-600" /> Income</button>
          <button type="button" onClick={() => onAddTxn('EXPENSE')} className={btnPrimary}><Plus className="h-3.5 w-3.5" /> Expense</button>
        </div>
      </div>

      {rows.length === 0 ? (
        <EmptyState icon={<ArrowLeftRight className="h-5 w-5" />} title="No matching transactions" description="Add income, expenses, or internal transfers to track cash flow." />
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-vault-border bg-white dark:border-vault-borderDark dark:bg-vault-cardDark">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-600 dark:bg-vault-elevatedDark dark:text-slate-300">
              <tr>
                <th className="px-4 py-3">Date</th>
                <th className="px-4 py-3">Description / Category</th>
                <th className="px-4 py-3">Type</th>
                <th className="px-4 py-3">Method</th>
                <th className="px-4 py-3 text-right">Amount</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-vault-borderDark">
              {rows.map((t) => (
                <tr key={t.id}>
                  <td className="whitespace-nowrap px-4 py-3 text-slate-500">{isoToDisplay(t.txnDate, dateFormat)}</td>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-slate-900 dark:text-white">{t.description || t.category}</div>
                    <div className="text-[11px] text-slate-500">{t.category}</div>
                  </td>
                  <td className="px-4 py-3">
                    <StatusPill
                      label={t.status === 'EXPECTED' ? `${t.txnType} (EST)` : t.txnType}
                      tone={t.txnType === 'INCOME' ? 'green' : t.txnType === 'EXPENSE' ? 'red' : 'neutral'}
                    />
                  </td>
                  <td className="px-4 py-3 text-slate-500">{t.paymentMethod}</td>
                  <td className={`whitespace-nowrap px-4 py-3 text-right tabular-nums font-bold ${t.txnType === 'INCOME' ? 'text-emerald-700 dark:text-emerald-400' : t.txnType === 'EXPENSE' ? 'text-rose-700 dark:text-rose-400' : 'text-slate-700 dark:text-slate-300'}`}>
                    {t.txnType === 'INCOME' ? '+' : t.txnType === 'EXPENSE' ? '-' : ''}{formatMoney(t.amount, fmt)}
                  </td>
                  <td className="whitespace-nowrap px-4 py-3 text-right">
                    <button type="button" onClick={() => onEditTxn(t)} className="rounded p-1.5 text-slate-500 hover:bg-slate-100"><Edit3 className="h-3.5 w-3.5" /></button>
                    <button type="button" onClick={() => onDeleteTxn(t)} className="rounded p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-3.5 w-3.5" /></button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
