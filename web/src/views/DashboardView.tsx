import React, { useState } from 'react';
import {
  ArrowDownRight,
  ArrowUpRight,
  Bell,
  Building2,
  Calendar,
  CreditCard,
  Landmark,
  PiggyBank,
  Plus,
  Repeat,
  TrendingUp,
  Wallet,
} from 'lucide-react';
import type { DashboardPeriod, NavTab, PortfolioSubTab, WealthData } from '../types/wealth';
import { deriveMetrics } from '../lib/calculators';
import { formatMoney, formatPercent, isoToDisplay } from '../lib/formatters';
import {
  AllocationPieChart,
  IncomeExpenseBarChart,
  InvestmentPerformanceChart,
  NetWorthTrendChart,
  SavingsTrendChart,
  SipContributionsChart,
} from '../components/Charts';
import { KpiCard, Modal, SectionHeader, StatusPill, VaultCard, btnPrimary, btnSecondary, inputCls } from '../components/Ui';

type QuickModalType = null | 'income' | 'expense' | 'sip' | 'fd' | 'investment' | 'property' | 'loan';

export function DashboardView({
  data,
  period,
  customStart,
  customEnd,
  onChangePeriod,
  fmt,
  avatarDataUrl,
  onNavigate,
  onOpenQuickAction,
}: {
  data: WealthData;
  period: DashboardPeriod;
  customStart: string;
  customEnd: string;
  onChangePeriod: (p: DashboardPeriod, start?: string, end?: string) => void;
  fmt: { currency: 'INR' | 'USD' | 'EUR'; numberFormat: 'INDIAN' | 'INTL'; hide: boolean };
  avatarDataUrl?: string | null;
  onNavigate: (tab: NavTab, subTab?: PortfolioSubTab) => void;
  onOpenQuickAction: (type: Exclude<QuickModalType, null>) => void;
}) {
  const [showBreakdown, setShowBreakdown] = useState(false);
  const [showCustomRange, setShowCustomRange] = useState(false);
  const [tmpStart, setTmpStart] = useState(customStart);
  const [tmpEnd, setTmpEnd] = useState(customEnd);

  const m = deriveMetrics(data, period, customStart, customEnd);
  const profile = data.profile;
  const hour = new Date().getHours();
  const greeting = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';
  const showQuick = profile?.dashShowQuickActions !== false;
  const showCharts = profile?.dashShowCharts !== false;
  const showRecent = profile?.dashShowRecentActivity !== false;

  const periodPills: Array<{ id: DashboardPeriod; label: string }> = [
    { id: 'THIS_MONTH', label: 'This Month' },
    { id: 'LAST_MONTH', label: 'Last Month' },
    { id: 'LAST_3_MONTHS', label: 'Last 3M' },
    { id: 'THIS_FY', label: profile?.financialYearStart === 'JANUARY' ? 'This Year' : 'This FY' },
    { id: 'LAST_FY', label: profile?.financialYearStart === 'JANUARY' ? 'Last Year' : 'Last FY' },
    { id: 'CUSTOM', label: 'Custom' },
  ];

  const recentFeed = [
    ...data.transactions
      .slice()
      .sort((a, b) => b.txnDate.localeCompare(a.txnDate))
      .slice(0, 6)
      .map((t) => ({
        id: `t_${t.id}`,
        title: t.description || t.category,
        sub: `${t.paymentMethod} • ${t.txnType}`,
        date: t.txnDate,
        amount: t.amount,
        pos: t.txnType === 'INCOME' ? true : t.txnType === 'EXPENSE' ? false : null,
      })),
    ...data.auditLogs
      .slice()
      .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0))
      .slice(0, 4)
      .map((l) => ({
        id: `l_${l.id}`,
        title: l.entitySummary,
        sub: `${l.action} • ${l.entityType}`,
        date: l.createdAt ? l.createdAt.toDate().toISOString().slice(0, 10) : '',
        amount: undefined,
        pos: null,
      })),
  ].slice(0, 8);

  return (
    <div className="space-y-6">
      {/* Greeting & Period Filter */}
      <VaultCard className="flex flex-col justify-between gap-4 md:flex-row md:items-center">
        <div className="flex items-center gap-3.5">
          <button
            type="button"
            onClick={() => onNavigate('settings')}
            className="h-12 w-12 shrink-0 overflow-hidden rounded-full border-2 border-gold-500/50 bg-navy-900 text-sm font-bold text-gold-400"
            title="Open Settings"
          >
            {avatarDataUrl ? (
              <img src={avatarDataUrl} alt="" className="h-full w-full object-cover" />
            ) : (
              (profile?.displayName || 'WV').slice(0, 2).toUpperCase()
            )}
          </button>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">
              {greeting}, {(profile?.displayName || 'Owner').split(' ')[0]}
            </h2>
            <p className="flex items-center gap-1.5 text-xs text-slate-500 dark:text-slate-400">
              <Calendar className="h-3.5 w-3.5" />
              {new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}
              {m.overdueReminders.length > 0 && (
                <button
                  type="button"
                  onClick={() => onNavigate('vault')}
                  className="ml-2 inline-flex items-center gap-1 rounded-full bg-rose-50 px-2 py-0.5 text-[11px] font-semibold text-rose-700 hover:bg-rose-100"
                >
                  <Bell className="h-3 w-3" /> {m.overdueReminders.length} overdue
                </button>
              )}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {periodPills.map((p) => (
            <button
              key={p.id}
              type="button"
              onClick={() => {
                if (p.id === 'CUSTOM') {
                  setTmpStart(customStart || m.periodInfo.start);
                  setTmpEnd(customEnd || m.periodInfo.end);
                  setShowCustomRange(true);
                } else {
                  onChangePeriod(p.id);
                }
              }}
              className={`rounded-full px-3 py-1.5 text-xs font-medium transition ${
                period === p.id
                  ? 'bg-navy-900 text-white shadow-sm dark:bg-blue-600'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-vault-elevatedDark dark:text-slate-300'
              }`}
            >
              {p.label}
            </button>
          ))}
        </div>
      </VaultCard>

      {/* 8 Clickable KPI Cards */}
      <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2 lg:grid-cols-4">
        <KpiCard
          tone="hero"
          label="Net Worth (Current)"
          value={formatMoney(m.netWorth, fmt)}
          subtext={`Assets ${formatMoney(m.totalAssets, { ...fmt, compact: true })} • Tap for breakdown`}
          icon={<Wallet className="h-4 w-4" />}
          onClick={() => setShowBreakdown(true)}
        />
        <KpiCard
          label="Total Assets"
          value={formatMoney(m.totalAssets, fmt)}
          subtext={`${data.properties.length} properties • ${data.fixedDeposits.length} FDs`}
          icon={<Building2 className="h-4 w-4" />}
          onClick={() => onNavigate('portfolio', 'properties')}
        />
        <KpiCard
          label="Total Liabilities"
          value={formatMoney(m.totalLiabilities, fmt)}
          subtext={`${data.liabilities.filter((l) => l.status === 'ACTIVE').length} active loan(s)`}
          tone={m.totalLiabilities > 0 ? 'negative' : 'default'}
          icon={<CreditCard className="h-4 w-4" />}
          onClick={() => onNavigate('portfolio', 'loans')}
        />
        <KpiCard
          label="Investments & SIPs"
          value={formatMoney(m.totalInvestmentValue, fmt)}
          subtext={`P/L ${formatMoney(m.investmentProfitLoss, { ...fmt, compact: true, showSign: true })} (${formatPercent(m.investmentReturnPct, true)})`}
          tone={m.investmentProfitLoss >= 0 ? 'positive' : 'negative'}
          icon={<TrendingUp className="h-4 w-4" />}
          onClick={() => onNavigate('portfolio', 'investments')}
        />
        <KpiCard
          label={`Income (${m.periodInfo.label})`}
          value={formatMoney(m.periodIncome, fmt)}
          subtext="Actual confirmed inflow"
          tone="positive"
          icon={<ArrowDownRight className="h-4 w-4" />}
          onClick={() => onNavigate('cashflow')}
        />
        <KpiCard
          label={`Expenses (${m.periodInfo.label})`}
          value={formatMoney(m.periodExpenses, fmt)}
          subtext="Actual confirmed outflow"
          tone="negative"
          icon={<ArrowUpRight className="h-4 w-4" />}
          onClick={() => onNavigate('cashflow')}
        />
        <KpiCard
          label={`Net Savings (${m.periodInfo.label})`}
          value={formatMoney(m.periodSavings, fmt)}
          subtext={`Savings Balance: ${formatMoney(m.savingsBalance, { ...fmt, compact: true })}`}
          tone={m.periodSavings >= 0 ? 'positive' : 'negative'}
          icon={<PiggyBank className="h-4 w-4" />}
          onClick={() => onNavigate('portfolio', 'savings')}
        />
        <KpiCard
          label="Monthly SIP Commitment"
          value={formatMoney(m.monthlySipCommitment, fmt)}
          subtext={`${m.runningSipPlans.length} running • Paid total ${formatMoney(m.totalSipInvested, { ...fmt, compact: true })}`}
          icon={<Repeat className="h-4 w-4" />}
          onClick={() => onNavigate('portfolio', 'sips')}
        />
      </div>

      {/* Quick Actions */}
      {showQuick && (
        <VaultCard>
          <SectionHeader title="Quick Actions" subtitle="Add real financial records directly from the Dashboard" />
          <div className="mt-3 flex flex-wrap gap-2">
            {(
              [
                { id: 'income', label: 'Add Income' },
                { id: 'expense', label: 'Add Expense' },
                { id: 'sip', label: 'Add SIP' },
                { id: 'fd', label: 'Add FD' },
                { id: 'investment', label: 'Add Investment' },
                { id: 'property', label: 'Add Property' },
                { id: 'loan', label: 'Add Loan' },
              ] as const
            ).map((a) => (
              <button key={a.id} type="button" onClick={() => onOpenQuickAction(a.id)} className={btnSecondary}>
                <Plus className="h-3.5 w-3.5 text-blue-600 dark:text-blue-400" />
                {a.label}
              </button>
            ))}
          </div>
        </VaultCard>
      )}

      {/* Charts */}
      {showCharts && (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          <VaultCard>
            <SectionHeader title="Net Worth Trend" subtitle="Monthly recorded snapshots" />
            <div className="mt-3"><NetWorthTrendChart data={m.netWorthSeries} fmt={fmt} /></div>
          </VaultCard>
          <VaultCard>
            <SectionHeader title="Income vs Expenses (6M)" subtitle="Actual confirmed cash flows" />
            <div className="mt-3"><IncomeExpenseBarChart data={m.sixMonthFlows} fmt={fmt} /></div>
          </VaultCard>
          <VaultCard>
            <SectionHeader title="Asset Distribution" subtitle="Current share of total assets" />
            <div className="mt-3"><AllocationPieChart data={m.assetDistribution} fmt={fmt} emptyText="Add assets to see distribution." /></div>
          </VaultCard>
          <VaultCard>
            <SectionHeader title="Investment Allocation" subtitle="Combined investments & SIPs" />
            <div className="mt-3"><AllocationPieChart data={m.investmentAllocation} fmt={fmt} emptyText="Add investments or SIPs to view allocation." /></div>
          </VaultCard>
          <VaultCard>
            <SectionHeader title="Investment Performance" subtitle="Invested cost vs current value" />
            <div className="mt-3"><InvestmentPerformanceChart invested={m.totalInvestmentCost} current={m.totalInvestmentValue} fmt={fmt} /></div>
          </VaultCard>
          <VaultCard>
            <SectionHeader title="Monthly Savings Trend (6M)" subtitle="Income minus expenses per month" />
            <div className="mt-3"><SavingsTrendChart data={m.sixMonthFlows} fmt={fmt} /></div>
          </VaultCard>
          <VaultCard className="lg:col-span-2">
            <SectionHeader title="SIP Contributions (6M)" subtitle="Scheduled vs confirmed paid installments" />
            <div className="mt-3"><SipContributionsChart data={m.sipTrend} fmt={fmt} /></div>
          </VaultCard>
        </div>
      )}

      {/* Upcoming & Recent Activity */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <VaultCard>
          <SectionHeader
            title="Upcoming Financial Activities"
            subtitle="SIPs, FD maturities (90d), EMIs & reminders"
            action={
              <button type="button" onClick={() => onNavigate('vault')} className="text-xs font-medium text-blue-600 hover:underline dark:text-blue-400">
                View all
              </button>
            }
          />
          <div className="mt-3 space-y-2">
            {m.upcomingActivities.length === 0 ? (
              <p className="py-6 text-center text-xs text-slate-400">No upcoming obligations scheduled.</p>
            ) : (
              m.upcomingActivities.map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onNavigate(item.targetTab, item.targetSubTab as PortfolioSubTab | undefined)}
                  className="flex w-full items-center justify-between gap-3 rounded-xl border border-slate-100 bg-slate-50/70 px-3 py-2.5 text-left transition hover:border-blue-300 dark:border-vault-borderDark dark:bg-vault-elevatedDark/60"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="truncate text-xs font-semibold text-slate-900 dark:text-white">{item.title}</span>
                      <StatusPill label={item.isOverdue ? 'OVERDUE' : item.category} tone={item.isOverdue ? 'red' : 'navy'} />
                    </div>
                    <div className="text-[11px] text-slate-500 dark:text-slate-400">
                      Due {isoToDisplay(item.dueDate, profile?.dateFormat)}
                    </div>
                  </div>
                  {item.amount != null && (
                    <span className="shrink-0 tabular-nums text-xs font-bold text-slate-900 dark:text-white">
                      {formatMoney(item.amount, fmt)}
                    </span>
                  )}
                </button>
              ))
            )}
          </div>
        </VaultCard>

        {showRecent && (
          <VaultCard>
            <SectionHeader title="Recent Activity" subtitle="Latest transactions & vault audit trail" />
            <div className="mt-3 space-y-2">
              {recentFeed.length === 0 ? (
                <p className="py-6 text-center text-xs text-slate-400">Activity appears here once you add records.</p>
              ) : (
                recentFeed.map((item) => (
                  <div
                    key={item.id}
                    className="flex items-center justify-between gap-3 rounded-xl border border-slate-100 px-3 py-2 dark:border-vault-borderDark"
                  >
                    <div className="min-w-0">
                      <div className="truncate text-xs font-medium text-slate-900 dark:text-white">{item.title}</div>
                      <div className="text-[11px] text-slate-500 dark:text-slate-400">
                        {item.sub} {item.date ? `• ${isoToDisplay(item.date, profile?.dateFormat)}` : ''}
                      </div>
                    </div>
                    {item.amount !== undefined && (
                      <span
                        className={`shrink-0 tabular-nums text-xs font-semibold ${
                          item.pos === true
                            ? 'text-emerald-700 dark:text-emerald-400'
                            : item.pos === false
                              ? 'text-rose-700 dark:text-rose-400'
                              : 'text-slate-700 dark:text-slate-300'
                        }`}
                      >
                        {item.pos === true ? '+' : item.pos === false ? '-' : ''}
                        {formatMoney(item.amount, fmt)}
                      </span>
                    )}
                  </div>
                ))
              )}
            </div>
          </VaultCard>
        )}
      </div>

      {/* Net Worth Breakdown Modal */}
      <Modal open={showBreakdown} title="Net Worth Breakdown" subtitle="Live current balance sheet" onClose={() => setShowBreakdown(false)}>
        <div className="space-y-2.5 text-sm">
          {[
            ['Real Estate (owned share)', m.totalPropertyValue, 'text-slate-900 dark:text-white'],
            ['Fixed Deposits (active principal)', m.totalFdValue, 'text-slate-900 dark:text-white'],
            ['Investments (non-SIP)', m.totalNonSipValue, 'text-slate-900 dark:text-white'],
            ['SIP Plans (current value)', m.totalSipCurrentValue, 'text-slate-900 dark:text-white'],
            ['Savings Balance', m.savingsBalance, 'text-slate-900 dark:text-white'],
            ['Other Assets', m.totalOtherAssets, 'text-slate-900 dark:text-white'],
          ].map(([label, val, cls]) => (
            <div key={label as string} className="flex items-center justify-between border-b border-slate-100 pb-2 dark:border-vault-borderDark">
              <span className="text-slate-600 dark:text-slate-300">{label}</span>
              <span className={`tabular-nums font-semibold ${cls}`}>{formatMoney(val as number, fmt)}</span>
            </div>
          ))}
          <div className="flex items-center justify-between border-b border-slate-100 pb-2 dark:border-vault-borderDark">
            <span className="font-medium text-slate-800 dark:text-slate-200">Total Assets</span>
            <span className="tabular-nums font-bold text-emerald-700 dark:text-emerald-400">{formatMoney(m.totalAssets, fmt)}</span>
          </div>
          <div className="flex items-center justify-between border-b border-slate-100 pb-2 dark:border-vault-borderDark">
            <span className="text-rose-700 dark:text-rose-400">Less: Active Liabilities</span>
            <span className="tabular-nums font-semibold text-rose-700 dark:text-rose-400">-{formatMoney(m.totalLiabilities, fmt)}</span>
          </div>
          <div className="flex items-center justify-between pt-1 text-base font-bold">
            <span>Net Worth</span>
            <span className="tabular-nums">{formatMoney(m.netWorth, fmt)}</span>
          </div>
        </div>
      </Modal>

      {/* Custom Date Range Modal */}
      <Modal open={showCustomRange} title="Custom Period Filter" onClose={() => setShowCustomRange(false)} maxWidth="max-w-sm">
        <div className="space-y-3">
          <label className="block text-xs font-medium">
            Start Date
            <input type="date" value={tmpStart} onChange={(e) => setTmpStart(e.target.value)} className={`${inputCls} mt-1`} />
          </label>
          <label className="block text-xs font-medium">
            End Date
            <input type="date" value={tmpEnd} onChange={(e) => setTmpEnd(e.target.value)} className={`${inputCls} mt-1`} />
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setShowCustomRange(false)} className={btnSecondary}>Cancel</button>
            <button
              type="button"
              onClick={() => {
                onChangePeriod('CUSTOM', tmpStart, tmpEnd);
                setShowCustomRange(false);
              }}
              className={btnPrimary}
            >
              Apply Range
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
