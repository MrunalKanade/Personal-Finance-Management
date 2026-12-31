import type {
  DashboardPeriod,
  FixedDeposit,
  PropertyRecord,
  SipAmountChange,
  SipInstallment,
  SipPlan,
  WealthData,
} from '../types/wealth';
import {
  addDaysToIso,
  addMonthsToKey,
  currentMonthKey,
  daysFromToday,
  isValidIsoDate,
  isoToDisplay,
  monthKeyToLabel,
  recentMonthKeys,
  todayIso,
} from './formatters';

export function roundMoney(val: number): number {
  if (!Number.isFinite(val)) return 0;
  return Math.round((val + Number.EPSILON) * 100) / 100;
}

export function exactSum(values: number[]): number {
  const paise = values.reduce((acc, v) => acc + (Number.isFinite(v) ? Math.round(v * 100) : 0), 0);
  return paise / 100;
}

export function exactDiff(a: number, b: number): number {
  return (Math.round((Number.isFinite(a) ? a : 0) * 100) - Math.round((Number.isFinite(b) ? b : 0) * 100)) / 100;
}

export function propertyOwnedValue(value: number, ownershipPct: number): number {
  const pct = Math.min(100, Math.max(0, ownershipPct || 0));
  return roundMoney(value * (pct / 100));
}

export function calculatePropertyEquity(p: PropertyRecord) {
  const share = Math.min(100, Math.max(0, p.ownershipPct || 0)) / 100;
  const totalAcquisitionCost = exactSum([
    p.purchasePrice,
    p.registrationCharges || 0,
    p.additionalCosts || 0,
  ]);
  const ownedCurrentValue = propertyOwnedValue(p.currentValue, p.ownershipPct);
  const ownedAcq = roundMoney(totalAcquisitionCost * share);
  const appreciation = exactDiff(p.currentValue, totalAcquisitionCost);
  const appreciationPct = totalAcquisitionCost > 0 ? (appreciation / totalAcquisitionCost) * 100 : 0;
  const outstandingLoan = roundMoney((p.outstandingLoanAmount || 0) * share);
  const netEquity = exactDiff(ownedCurrentValue, outstandingLoan);
  const annualRentalIncome = roundMoney((p.monthlyRentalIncome || 0) * 12);
  const netAnnualIncome = exactDiff(annualRentalIncome, p.annualMaintenance || 0);
  const netAnnualYield = ownedAcq > 0 ? ((netAnnualIncome * share) / ownedAcq) * 100 : 0;
  return {
    totalAcquisitionCost,
    ownedCurrentValue,
    appreciation,
    appreciationPct,
    outstandingLoan,
    netEquity,
    annualRentalIncome,
    netAnnualYield,
  };
}

function compoundingPerYear(freq: string): number {
  switch (freq) {
    case 'MONTHLY':
      return 12;
    case 'HALF_YEARLY':
      return 2;
    case 'YEARLY':
      return 1;
    default:
      return 4;
  }
}

export function calculateFdEstimate(fd: FixedDeposit) {
  const start = isValidIsoDate(fd.startDate) ? new Date(fd.startDate).getTime() : NaN;
  const end = isValidIsoDate(fd.maturityDate) ? new Date(fd.maturityDate).getTime() : NaN;
  const years = Number.isFinite(start) && Number.isFinite(end) && end > start ? (end - start) / (1000 * 60 * 60 * 24 * 365) : 0;
  const r = (fd.interestRate || 0) / 100;
  const daysRemaining = daysFromToday(fd.maturityDate);

  if (fd.fdType === 'NON_CUMULATIVE') {
    const totalInterest = roundMoney(fd.principal * r * years);
    const ppy = compoundingPerYear(fd.payoutFreq === 'ON_MATURITY' ? 'QUARTERLY' : fd.payoutFreq);
    const periodicPayout = roundMoney(fd.principal * (r / ppy));
    const maturityAmount = roundMoney(fd.confirmedMaturity ?? fd.principal);
    return {
      maturityAmount,
      totalInterest,
      periodicPayout,
      daysRemaining,
      isConfirmed: fd.confirmedMaturity != null,
    };
  }

  const n = compoundingPerYear(fd.compoundingFreq);
  const computed = years > 0 && r > 0 ? fd.principal * Math.pow(1 + r / n, n * years) : fd.principal;
  const finalMaturity = roundMoney(fd.confirmedMaturity ?? computed);
  return {
    maturityAmount: finalMaturity,
    totalInterest: Math.max(0, exactDiff(finalMaturity, fd.principal)),
    periodicPayout: 0,
    daysRemaining,
    isConfirmed: fd.confirmedMaturity != null,
  };
}

export function dueDateForMonth(monthKey: string, dayOfMonth: number): string {
  const [y, m] = monthKey.split('-').map(Number);
  if (!y || !m) return `${monthKey}-01`;
  const maxDay = new Date(y, m, 0).getDate();
  const safeDay = Math.min(Math.max(1, Math.round(dayOfMonth)), maxDay);
  return `${y}-${String(m).padStart(2, '0')}-${String(safeDay).padStart(2, '0')}`;
}

export function effectiveSipAmountForMonth(
  baseAmount: number,
  monthKey: string,
  changes: SipAmountChange[]
): number {
  let resolved = baseAmount;
  [...changes]
    .sort((a, b) => a.effectiveMonth.localeCompare(b.effectiveMonth))
    .forEach((c) => {
      if (c.effectiveMonth <= monthKey && c.newAmount > 0) resolved = c.newAmount;
    });
  return roundMoney(resolved);
}

export interface ScheduledInstallmentSpec {
  docId: string;
  installmentNumber: number;
  monthKey: string;
  dueDate: string;
  amount: number;
  status: 'DUE' | 'UPCOMING' | 'SCHEDULED';
}

export function generateSipSchedule(
  plan: Omit<SipPlan, 'id'>,
  sipId: string,
  amountChanges: SipAmountChange[] = [],
  today: string = todayIso(),
  horizonMonthsAhead = 12,
  maxEntries = 52
): ScheduledInstallmentSpec[] {
  if (plan.status === 'CANCELLED' || plan.status === 'COMPLETED') return [];
  const startIso = isValidIsoDate(plan.startDate) ? plan.startDate : `${plan.startMonth}-01`;
  const startMk = /^\d{4}-\d{2}$/.test(plan.startMonth) ? plan.startMonth : startIso.slice(0, 7);
  if (!/^\d{4}-\d{2}$/.test(startMk)) return [];
  const cap = plan.totalInstallments && plan.totalInstallments > 0 ? Math.min(maxEntries, plan.totalInstallments) : maxEntries;
  const endIsoLimit = isValidIsoDate(plan.endDate) ? plan.endDate! : null;
  const out: ScheduledInstallmentSpec[] = [];

  if (plan.frequency === 'WEEKLY') {
    const horizonEnd = dueDateForMonth(addMonthsToKey(today.slice(0, 7), horizonMonthsAhead), 28);
    const effectiveEnd =
      endIsoLimit && endIsoLimit < horizonEnd
        ? endIsoLimit
        : startIso > horizonEnd
          ? addDaysToIso(startIso, 7 * 11)
          : horizonEnd;
    let cursor = startIso;
    let num = 1;
    while (cursor <= effectiveEnd && out.length < cap) {
      const mk = cursor.slice(0, 7);
      const amt = effectiveSipAmountForMonth(plan.monthlyAmount, mk, amountChanges);
      const status = cursor <= today ? 'DUE' : plan.status === 'UPCOMING' || startIso > today ? 'UPCOMING' : 'SCHEDULED';
      out.push({ docId: `${sipId}_${cursor}`, installmentNumber: num++, monthKey: mk, dueDate: cursor, amount: amt, status });
      cursor = addDaysToIso(cursor, 7);
    }
    return out;
  }

  const step = plan.frequency === 'QUARTERLY' ? 3 : 1;
  const horizonMk = addMonthsToKey(today.slice(0, 7), horizonMonthsAhead);
  const lastMk = endIsoLimit ? (endIsoLimit.slice(0, 7) < horizonMk ? endIsoLimit.slice(0, 7) : horizonMk) : horizonMk;
  const effectiveLastMk = startMk > lastMk ? addMonthsToKey(startMk, 11) : lastMk;

  let cursor = startMk;
  let num = 1;
  while (cursor <= effectiveLastMk && out.length < cap) {
    const dueDate = dueDateForMonth(cursor, plan.installmentDay || 10);
    if (!endIsoLimit || dueDate <= endIsoLimit) {
      const amt = effectiveSipAmountForMonth(plan.monthlyAmount, cursor, amountChanges);
      const status = dueDate <= today ? 'DUE' : plan.status === 'UPCOMING' || startIso > today ? 'UPCOMING' : 'SCHEDULED';
      out.push({ docId: `${sipId}_${cursor}`, installmentNumber: num++, monthKey: cursor, dueDate, amount: amt, status });
    }
    cursor = addMonthsToKey(cursor, step);
  }
  return out;
}

export function calculateXirrPercent(cashFlows: Array<{ date: string; amount: number }>): number | null {
  const parsed = cashFlows
    .filter((f) => isValidIsoDate(f.date))
    .map((f) => ({ ms: new Date(f.date).getTime(), amount: f.amount }))
    .sort((a, b) => a.ms - b.ms);
  if (parsed.length < 2) return null;
  if (!parsed.some((p) => p.amount > 0) || !parsed.some((p) => p.amount < 0)) return null;
  const t0 = parsed[0].ms;
  const years = parsed.map((p) => (p.ms - t0) / (1000 * 60 * 60 * 24 * 365));
  if (years[years.length - 1] <= 0) return null;

  let rate = 0.12;
  for (let iter = 0; iter < 60; iter++) {
    let npv = 0;
    let dNpv = 0;
    for (let i = 0; i < parsed.length; i++) {
      const base = Math.max(1e-6, 1 + rate);
      npv += parsed[i].amount / Math.pow(base, years[i]);
      if (years[i] !== 0) dNpv -= (years[i] * parsed[i].amount) / Math.pow(base, years[i] + 1);
    }
    if (Math.abs(dNpv) < 1e-10) return null;
    const next = rate - npv / dNpv;
    if (!Number.isFinite(next) || next <= -0.99 || next > 10) return null;
    if (Math.abs(next - rate) < 1e-6) return roundMoney(next * 100);
    rate = next;
  }
  return rate >= -0.95 && rate <= 5 ? roundMoney(rate * 100) : null;
}

export interface SipSummary {
  actualInvested: number;
  totalScheduled: number;
  currentValue: number;
  profitLoss: number;
  returnPct: number;
  paidCount: number;
  pendingCount: number;
  missedCount: number;
  skippedCount: number;
  nextInstallmentDate: string | null;
  xirrPct: number | null;
}

export function calculateSipSummary(
  plan: SipPlan,
  installments: SipInstallment[],
  today: string = todayIso()
): SipSummary {
  const mine = installments.filter((i) => i.sipId === plan.id);
  const paid = mine.filter((i) => i.status === 'PAID');
  const pending = mine.filter((i) => i.status === 'SCHEDULED' || i.status === 'UPCOMING' || i.status === 'DUE');
  const missedCount = mine.filter((i) => i.status === 'MISSED').length;
  const skippedCount = mine.filter((i) => i.status === 'SKIPPED').length;
  const actualInvested = exactSum(paid.map((i) => i.actualAmountPaid ?? i.amount));
  const totalScheduled = exactSum(
    mine.filter((i) => i.status !== 'CANCELLED' && i.status !== 'SKIPPED').map((i) => i.amount)
  );
  const profitLoss = exactDiff(plan.currentValue, actualInvested);
  const returnPct = actualInvested > 0 ? (profitLoss / actualInvested) * 100 : 0;
  const nextInstallmentDate = pending.length ? [...pending].sort((a, b) => a.dueDate.localeCompare(b.dueDate))[0].dueDate : null;
  const xirrPct =
    paid.length && plan.currentValue > 0
      ? calculateXirrPercent([
          ...paid.map((r) => ({ date: r.paidDate || r.dueDate, amount: -(r.actualAmountPaid ?? r.amount) })),
          { date: today, amount: plan.currentValue },
        ])
      : null;

  return {
    actualInvested,
    totalScheduled,
    currentValue: plan.currentValue,
    profitLoss,
    returnPct,
    paidCount: paid.length,
    pendingCount: pending.length,
    missedCount,
    skippedCount,
    nextInstallmentDate,
    xirrPct,
  };
}

export function monthDateRange(year: number, monthIndex0: number): [string, string] {
  const mm = String(monthIndex0 + 1).padStart(2, '0');
  const lastDay = new Date(year, monthIndex0 + 1, 0).getDate();
  return [`${year}-${mm}-01`, `${year}-${mm}-${String(lastDay).padStart(2, '0')}`];
}

export function computePeriodRange(
  period: DashboardPeriod,
  fyStart: 'APRIL' | 'JANUARY' = 'APRIL',
  customStart = '',
  customEnd = ''
): { start: string; end: string; label: string } {
  const now = new Date();
  const y = now.getFullYear();
  const m = now.getMonth();

  switch (period) {
    case 'LAST_MONTH': {
      const dt = new Date(y, m - 1, 1);
      const [start, end] = monthDateRange(dt.getFullYear(), dt.getMonth());
      return { start, end, label: 'Last Month' };
    }
    case 'LAST_3_MONTHS': {
      const startDt = new Date(y, m - 2, 1);
      const [start] = monthDateRange(startDt.getFullYear(), startDt.getMonth());
      const [, end] = monthDateRange(y, m);
      return { start, end, label: 'Last 3 Months' };
    }
    case 'THIS_FY': {
      if (fyStart === 'JANUARY') return { start: `${y}-01-01`, end: `${y}-12-31`, label: 'This Year' };
      const sy = m >= 3 ? y : y - 1;
      return { start: `${sy}-04-01`, end: `${sy + 1}-03-31`, label: `FY ${sy}–${String(sy + 1).slice(-2)}` };
    }
    case 'LAST_FY': {
      if (fyStart === 'JANUARY') return { start: `${y - 1}-01-01`, end: `${y - 1}-12-31`, label: 'Last Year' };
      const sy = (m >= 3 ? y : y - 1) - 1;
      return { start: `${sy}-04-01`, end: `${sy + 1}-03-31`, label: `FY ${sy}–${String(sy + 1).slice(-2)}` };
    }
    case 'CUSTOM': {
      if (isValidIsoDate(customStart) && isValidIsoDate(customEnd)) {
        const [start, end] = customStart <= customEnd ? [customStart, customEnd] : [customEnd, customStart];
        return { start, end, label: `${isoToDisplay(start)} – ${isoToDisplay(end)}` };
      }
      const [start, end] = monthDateRange(y, m);
      return { start, end, label: 'This Month' };
    }
    default: {
      const [start, end] = monthDateRange(y, m);
      return { start, end, label: 'This Month' };
    }
  }
}

export function deriveMetrics(
  data: WealthData,
  period: DashboardPeriod,
  customStart = '',
  customEnd = '',
  selectedMonthKey = currentMonthKey()
) {
  const activeFds = data.fixedDeposits.filter((f) => f.status === 'ACTIVE');
  const totalPropertyValue = exactSum(data.properties.map((p) => propertyOwnedValue(p.currentValue, p.ownershipPct)));
  const totalPropertyNetEquity = exactSum(data.properties.map((p) => calculatePropertyEquity(p).netEquity));
  const totalFdValue = exactSum(activeFds.map((f) => f.principal));
  const totalFdMaturityEst = exactSum(activeFds.map((f) => calculateFdEstimate(f).maturityAmount));

  const activeNonSipInvestments = data.investments.filter((i) => i.status === 'ACTIVE' && i.category !== 'SIP');
  const legacySipInvestments = data.investments.filter(
    (i) =>
      i.status === 'ACTIVE' &&
      i.category === 'SIP' &&
      !data.sipPlans.some((p) => p.status !== 'CANCELLED' && p.name.toLowerCase() === i.name.toLowerCase())
  );
  const nonSipCombined = [...activeNonSipInvestments, ...legacySipInvestments];
  const totalNonSipValue = exactSum(nonSipCombined.map((i) => i.currentValue));
  const totalNonSipCost = exactSum(nonSipCombined.map((i) => i.investedAmount));

  const sipSummaries: Record<string, SipSummary> = {};
  data.sipPlans.forEach((plan) => {
    sipSummaries[plan.id] = calculateSipSummary(plan, data.sipInstallments);
  });
  const activeSipPlans = data.sipPlans.filter((p) => p.status !== 'CANCELLED');
  const runningSipPlans = data.sipPlans.filter((p) => p.status === 'ACTIVE' || p.status === 'UPCOMING');
  const monthlySipCommitment = exactSum(
    runningSipPlans.map((p) =>
      p.frequency === 'WEEKLY' ? p.monthlyAmount * 4.3333 : p.frequency === 'QUARTERLY' ? p.monthlyAmount / 3 : p.monthlyAmount
    )
  );
  const totalSipInvested = exactSum(activeSipPlans.map((p) => sipSummaries[p.id]?.actualInvested || 0));
  const totalSipCurrentValue = exactSum(activeSipPlans.map((p) => p.currentValue));
  const totalSipProfitLoss = exactDiff(totalSipCurrentValue, totalSipInvested);

  const totalInvestmentValue = exactSum([totalNonSipValue, totalSipCurrentValue]);
  const totalInvestmentCost = exactSum([totalNonSipCost, totalSipInvested]);
  const investmentProfitLoss = exactDiff(totalInvestmentValue, totalInvestmentCost);
  const investmentReturnPct = totalInvestmentCost > 0 ? (investmentProfitLoss / totalInvestmentCost) * 100 : 0;

  const savingsBalance = data.profile?.savingsBalance || 0;
  const totalOtherAssets = exactSum(data.otherAssets.map((a) => a.currentValue));
  const totalAssets = exactSum([totalPropertyValue, totalFdValue, totalInvestmentValue, savingsBalance, totalOtherAssets]);
  const activeLiabilities = data.liabilities.filter((l) => l.status === 'ACTIVE');
  const totalLiabilities = exactSum(activeLiabilities.map((l) => l.outstandingAmount));
  const netWorth = exactDiff(totalAssets, totalLiabilities);

  const periodInfo = computePeriodRange(period, data.profile?.financialYearStart || 'APRIL', customStart, customEnd);
  const periodTxns = data.transactions.filter((t) => t.txnDate >= periodInfo.start && t.txnDate <= periodInfo.end);
  const periodIncome = exactSum(
    periodTxns.filter((t) => t.txnType === 'INCOME' && (t.status || 'ACTUAL') === 'ACTUAL').map((t) => t.amount)
  );
  const periodExpenses = exactSum(
    periodTxns.filter((t) => t.txnType === 'EXPENSE' && (t.status || 'ACTUAL') === 'ACTUAL').map((t) => t.amount)
  );
  const periodSavings = exactDiff(periodIncome, periodExpenses);

  const monthTxns = data.transactions.filter((t) => t.txnDate.startsWith(selectedMonthKey));
  const monthlyIncome = exactSum(
    monthTxns.filter((t) => t.txnType === 'INCOME' && (t.status || 'ACTUAL') === 'ACTUAL').map((t) => t.amount)
  );
  const monthlyExpenses = exactSum(
    monthTxns.filter((t) => t.txnType === 'EXPENSE' && (t.status || 'ACTUAL') === 'ACTUAL').map((t) => t.amount)
  );
  const monthlySavings = exactDiff(monthlyIncome, monthlyExpenses);

  const monthKeys6 = recentMonthKeys(6);
  const sixMonthFlows = monthKeys6.map((mk) => {
    const rows = data.transactions.filter((t) => t.txnDate.startsWith(mk) && (t.status || 'ACTUAL') === 'ACTUAL');
    const income = exactSum(rows.filter((t) => t.txnType === 'INCOME').map((t) => t.amount));
    const expense = exactSum(rows.filter((t) => t.txnType === 'EXPENSE').map((t) => t.amount));
    return { monthKey: mk, label: monthKeyToLabel(mk).slice(0, 3), income, expense, savings: exactDiff(income, expense) };
  });

  const sipTrend = monthKeys6.map((mk) => {
    const rows = data.sipInstallments.filter((i) => i.monthKey === mk && i.status !== 'CANCELLED');
    return {
      monthKey: mk,
      label: monthKeyToLabel(mk).slice(0, 3),
      paid: exactSum(rows.filter((i) => i.status === 'PAID').map((i) => i.actualAmountPaid ?? i.amount)),
      scheduled: exactSum(rows.map((i) => i.amount)),
    };
  });

  const assetDistribution = [
    { name: 'Real Estate', value: totalPropertyValue, color: '#0B1F3A' },
    { name: 'Investments', value: totalNonSipValue, color: '#2563EB' },
    { name: 'SIPs', value: totalSipCurrentValue, color: '#4338CA' },
    { name: 'Fixed Deposits', value: totalFdValue, color: '#0D9488' },
    { name: 'Savings', value: savingsBalance, color: '#C9A227' },
    { name: 'Other Assets', value: totalOtherAssets, color: '#64748B' },
  ].filter((x) => x.value > 0);

  const invCatMap = new Map<string, number>();
  nonSipCombined.forEach((inv) => {
    const key = inv.category === 'OTHER' && inv.customCategory ? inv.customCategory : inv.category.replace(/_/g, ' ');
    invCatMap.set(key, exactSum([invCatMap.get(key) || 0, inv.currentValue]));
  });
  if (totalSipCurrentValue > 0) invCatMap.set('SIPs', exactSum([invCatMap.get('SIPs') || 0, totalSipCurrentValue]));
  const investmentAllocation = [...invCatMap.entries()]
    .sort((a, b) => b[1] - a[1])
    .map(([name, value], idx) => ({
      name,
      value,
      color: ['#2563EB', '#0B1F3A', '#0D9488', '#C9A227', '#4338CA', '#BE123C', '#64748B'][idx % 7],
    }));

  const netWorthSeries = [...data.snapshots]
    .sort((a, b) => a.monthKey.localeCompare(b.monthKey))
    .slice(-12)
    .map((s) => ({ label: monthKeyToLabel(s.monthKey), netWorth: s.netWorth, assets: s.totalAssets, liabilities: s.totalLiabilities }));

  const upcomingFdMaturities = activeFds
    .filter((f) => {
      const d = daysFromToday(f.maturityDate);
      return d !== null && d >= 0 && d <= 90;
    })
    .sort((a, b) => a.maturityDate.localeCompare(b.maturityDate));

  const overdueReminders = data.reminders.filter((r) => !r.completed && (daysFromToday(r.dueDate) ?? 1) < 0);

  const upcomingActivities: Array<{
    id: string;
    title: string;
    category: string;
    dueDate: string;
    amount?: number | null;
    isOverdue: boolean;
    targetTab: 'portfolio' | 'vault';
    targetSubTab?: string;
  }> = [];

  data.sipInstallments
    .filter((i) => (i.status === 'SCHEDULED' || i.status === 'DUE' || i.status === 'UPCOMING') && isValidIsoDate(i.dueDate))
    .filter((i) => {
      const d = daysFromToday(i.dueDate);
      return d !== null && d >= -30 && d <= 60;
    })
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
    .slice(0, 4)
    .forEach((i) =>
      upcomingActivities.push({
        id: `sip_${i.id}`,
        title: i.sipName || 'SIP Installment',
        category: 'SIP',
        dueDate: i.dueDate,
        amount: i.amount,
        isOverdue: (daysFromToday(i.dueDate) ?? 1) < 0,
        targetTab: 'portfolio',
        targetSubTab: 'sips',
      })
    );

  upcomingFdMaturities.slice(0, 3).forEach((f) =>
    upcomingActivities.push({
      id: `fd_${f.id}`,
      title: `FD Maturity • ${f.bankName}`,
      category: 'FD',
      dueDate: f.maturityDate,
      amount: f.confirmedMaturity ?? f.principal,
      isOverdue: false,
      targetTab: 'portfolio',
      targetSubTab: 'fds',
    })
  );

  activeLiabilities
    .filter((l) => isValidIsoDate(l.nextEmiDate))
    .sort((a, b) => (a.nextEmiDate || '').localeCompare(b.nextEmiDate || ''))
    .slice(0, 3)
    .forEach((l) =>
      upcomingActivities.push({
        id: `emi_${l.id}`,
        title: `EMI • ${l.name}`,
        category: 'EMI',
        dueDate: l.nextEmiDate || '',
        amount: l.emiAmount > 0 ? l.emiAmount : null,
        isOverdue: (daysFromToday(l.nextEmiDate) ?? 1) < 0,
        targetTab: 'portfolio',
        targetSubTab: 'loans',
      })
    );

  data.reminders
    .filter((r) => !r.completed && !r.sourceKey)
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
    .slice(0, 4)
    .forEach((r) =>
      upcomingActivities.push({
        id: `rem_${r.id}`,
        title: r.title,
        category: r.category,
        dueDate: r.dueDate,
        amount: r.amount,
        isOverdue: (daysFromToday(r.dueDate) ?? 1) < 0,
        targetTab: 'vault',
      })
    );

  upcomingActivities.sort((a, b) => (a.isOverdue === b.isOverdue ? a.dueDate.localeCompare(b.dueDate) : a.isOverdue ? -1 : 1));

  return {
    totalPropertyValue,
    totalPropertyNetEquity,
    totalFdValue,
    totalFdMaturityEst,
    totalNonSipValue,
    totalNonSipCost,
    sipSummaries,
    activeSipPlans,
    runningSipPlans,
    monthlySipCommitment,
    totalSipInvested,
    totalSipCurrentValue,
    totalSipProfitLoss,
    totalInvestmentValue,
    totalInvestmentCost,
    investmentProfitLoss,
    investmentReturnPct,
    savingsBalance,
    totalOtherAssets,
    totalAssets,
    totalLiabilities,
    netWorth,
    periodInfo,
    periodIncome,
    periodExpenses,
    periodSavings,
    monthlyIncome,
    monthlyExpenses,
    monthlySavings,
    sixMonthFlows,
    sipTrend,
    assetDistribution,
    investmentAllocation,
    netWorthSeries,
    upcomingFdMaturities,
    overdueReminders,
    upcomingActivities: upcomingActivities.slice(0, 8),
  };
}
