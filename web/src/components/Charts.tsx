import React from 'react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { formatMoney } from '../lib/formatters';

interface MoneyFmtOpts {
  currency: 'INR' | 'USD' | 'EUR';
  numberFormat: 'INDIAN' | 'INTL';
  hide: boolean;
}

function ChartEmpty({ text }: { text: string }) {
  return (
    <div className="flex h-52 items-center justify-center rounded-xl bg-slate-50 text-xs text-slate-400 dark:bg-vault-elevatedDark/40">
      {text}
    </div>
  );
}

export function NetWorthTrendChart({
  data,
  fmt,
}: {
  data: Array<{ label: string; netWorth: number; assets: number; liabilities: number }>;
  fmt: MoneyFmtOpts;
}) {
  if (!data.length) return <ChartEmpty text="Net worth snapshots build automatically as you record assets and liabilities." />;
  return (
    <div className="h-60 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
          <defs>
            <linearGradient id="nwGrad" x1="0" y1="0" x2="0" y2="1">
              <stop offset="5%" stopColor="#2563EB" stopOpacity={0.28} />
              <stop offset="95%" stopColor="#2563EB" stopOpacity={0.0} />
            </linearGradient>
          </defs>
          <CartesianGrid strokeDasharray="3 3" stroke="#cbd5e1" strokeOpacity={0.35} />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} stroke="#64748b" />
          <YAxis
            tick={{ fontSize: 11 }}
            stroke="#64748b"
            tickFormatter={(v) => formatMoney(v, { ...fmt, compact: true })}
          />
          <Tooltip
            formatter={(v: number) => formatMoney(v, fmt)}
            contentStyle={{ borderRadius: 12, borderColor: '#cbd5e1', fontSize: 12 }}
          />
          <Area type="monotone" dataKey="netWorth" name="Net Worth" stroke="#2563EB" strokeWidth={2.5} fill="url(#nwGrad)" />
          <Area type="monotone" dataKey="assets" name="Assets" stroke="#0D9488" strokeWidth={1.5} fill="none" strokeDasharray="4 3" />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}

export function IncomeExpenseBarChart({
  data,
  fmt,
}: {
  data: Array<{ label: string; income: number; expense: number }>;
  fmt: MoneyFmtOpts;
}) {
  if (!data.some((d) => d.income > 0 || d.expense > 0)) {
    return <ChartEmpty text="Add income or expense transactions to view 6-month cash flow." />;
  }
  return (
    <div className="h-60 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#cbd5e1" strokeOpacity={0.35} />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} stroke="#64748b" />
          <YAxis tick={{ fontSize: 11 }} stroke="#64748b" tickFormatter={(v) => formatMoney(v, { ...fmt, compact: true })} />
          <Tooltip formatter={(v: number) => formatMoney(v, fmt)} contentStyle={{ borderRadius: 12, fontSize: 12 }} />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          <Bar dataKey="income" name="Income" fill="#047857" radius={[6, 6, 0, 0]} />
          <Bar dataKey="expense" name="Expenses" fill="#BE123C" radius={[6, 6, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function AllocationPieChart({
  data,
  fmt,
  emptyText,
}: {
  data: Array<{ name: string; value: number; color: string }>;
  fmt: MoneyFmtOpts;
  emptyText: string;
}) {
  if (!data.length) return <ChartEmpty text={emptyText} />;
  const total = data.reduce((s, d) => s + d.value, 0);
  return (
    <div className="grid grid-cols-1 items-center gap-4 sm:grid-cols-2">
      <div className="h-52 w-full">
        <ResponsiveContainer width="100%" height="100%">
          <PieChart>
            <Pie data={data} dataKey="value" nameKey="name" innerRadius={48} outerRadius={78} paddingAngle={2}>
              {data.map((entry) => (
                <Cell key={entry.name} fill={entry.color} />
              ))}
            </Pie>
            <Tooltip formatter={(v: number) => formatMoney(v, fmt)} contentStyle={{ borderRadius: 12, fontSize: 12 }} />
          </PieChart>
        </ResponsiveContainer>
      </div>
      <div className="space-y-2">
        {data.map((item) => {
          const pct = total > 0 ? ((item.value / total) * 100).toFixed(1) : '0.0';
          return (
            <div key={item.name} className="flex items-center justify-between gap-2 text-xs">
              <div className="flex items-center gap-2 truncate">
                <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ backgroundColor: item.color }} />
                <span className="truncate text-slate-700 dark:text-slate-300">{item.name}</span>
              </div>
              <div className="shrink-0 text-right tabular-nums">
                <span className="font-semibold text-slate-900 dark:text-white">{formatMoney(item.value, { ...fmt, compact: true })}</span>
                <span className="ml-1.5 text-slate-400">{pct}%</span>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

export function InvestmentPerformanceChart({
  invested,
  current,
  fmt,
}: {
  invested: number;
  current: number;
  fmt: MoneyFmtOpts;
}) {
  if (invested <= 0 && current <= 0) {
    return <ChartEmpty text="Add investments or SIPs to compare invested cost vs current value." />;
  }
  const rows = [
    { label: 'Total Invested', amount: invested, fill: '#0B1F3A' },
    { label: 'Current Value', amount: current, fill: current >= invested ? '#047857' : '#BE123C' },
  ];
  return (
    <div className="h-52 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={rows} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#cbd5e1" strokeOpacity={0.35} />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} stroke="#64748b" />
          <YAxis tick={{ fontSize: 11 }} stroke="#64748b" tickFormatter={(v) => formatMoney(v, { ...fmt, compact: true })} />
          <Tooltip formatter={(v: number) => formatMoney(v, fmt)} contentStyle={{ borderRadius: 12, fontSize: 12 }} />
          <Bar dataKey="amount" name="Amount" radius={[8, 8, 0, 0]}>
            {rows.map((r) => (
              <Cell key={r.label} fill={r.fill} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function SavingsTrendChart({
  data,
  fmt,
}: {
  data: Array<{ label: string; savings: number }>;
  fmt: MoneyFmtOpts;
}) {
  if (!data.some((d) => d.savings !== 0)) return <ChartEmpty text="Monthly savings appear here once cash flows are recorded." />;
  return (
    <div className="h-52 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
          <defs>
            <linearGradient id="savGrad" x1="0" y1="0" x2="0" y2="1">
              <stop offset="5%" stopColor="#C9A227" stopOpacity={0.32} />
              <stop offset="95%" stopColor="#C9A227" stopOpacity={0.0} />
            </linearGradient>
          </defs>
          <CartesianGrid strokeDasharray="3 3" stroke="#cbd5e1" strokeOpacity={0.35} />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} stroke="#64748b" />
          <YAxis tick={{ fontSize: 11 }} stroke="#64748b" tickFormatter={(v) => formatMoney(v, { ...fmt, compact: true })} />
          <Tooltip formatter={(v: number) => formatMoney(v, fmt)} contentStyle={{ borderRadius: 12, fontSize: 12 }} />
          <Area type="monotone" dataKey="savings" name="Net Savings" stroke="#C9A227" strokeWidth={2.5} fill="url(#savGrad)" />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}

export function SipContributionsChart({
  data,
  fmt,
}: {
  data: Array<{ label: string; paid: number; scheduled: number }>;
  fmt: MoneyFmtOpts;
}) {
  if (!data.some((d) => d.paid > 0 || d.scheduled > 0)) {
    return <ChartEmpty text="Create a SIP plan to track scheduled vs paid monthly contributions." />;
  }
  return (
    <div className="h-52 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#cbd5e1" strokeOpacity={0.35} />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} stroke="#64748b" />
          <YAxis tick={{ fontSize: 11 }} stroke="#64748b" tickFormatter={(v) => formatMoney(v, { ...fmt, compact: true })} />
          <Tooltip formatter={(v: number) => formatMoney(v, fmt)} contentStyle={{ borderRadius: 12, fontSize: 12 }} />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          <Bar dataKey="scheduled" name="Scheduled" fill="#94A3B8" radius={[6, 6, 0, 0]} />
          <Bar dataKey="paid" name="Paid" fill="#4338CA" radius={[6, 6, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
