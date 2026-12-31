import React, { useState } from 'react';
import {
  Building2,
  CreditCard,
  Edit3,
  Landmark,
  Package,
  PiggyBank,
  Plus,
  Trash2,
  TrendingUp,
} from 'lucide-react';
import type {
  CashTransaction,
  FixedDeposit,
  InvestmentRecord,
  LiabilityRecord,
  OtherAssetRecord,
  PortfolioSubTab,
  PropertyRecord,
  SipInstallment,
  SipPlan,
  WealthData,
} from '../types/wealth';
import { calculateFdEstimate, calculatePropertyEquity } from '../lib/calculators';
import { formatMoney, formatPercent, isoToDisplay, labelize } from '../lib/formatters';
import {
  EmptyState,
  SectionHeader,
  StatusPill,
  VaultCard,
  btnPrimary,
  btnSecondary,
  inputCls,
} from '../components/Ui';
import { SipSection } from './SipSection';

const SUB_TABS: Array<{ id: PortfolioSubTab; label: string }> = [
  { id: 'income', label: 'Income' },
  { id: 'expenses', label: 'Expenses' },
  { id: 'properties', label: 'Properties' },
  { id: 'fds', label: 'Fixed Deposits' },
  { id: 'investments', label: 'Investments' },
  { id: 'sips', label: 'SIPs' },
  { id: 'savings', label: 'Savings' },
  { id: 'loans', label: 'Loans' },
  { id: 'other', label: 'Other Assets' },
];

export function PortfolioView({
  data,
  subTab,
  onSelectSubTab,
  fmt,
  dateFormat,
  onAddTxn,
  onEditTxn,
  onDeleteTxn,
  onAddProperty,
  onEditProperty,
  onDeleteProperty,
  onAddFd,
  onEditFd,
  onDeleteFd,
  onAddInvestment,
  onEditInvestment,
  onDeleteInvestment,
  onAddOther,
  onEditOther,
  onDeleteOther,
  onAddLoan,
  onEditLoan,
  onDeleteLoan,
  onUpdateSavings,
  onAddSip,
  onEditSip,
  onChangeSipStatus,
  onUpdateSipInstallment,
  onChangeSipAmount,
  onUpdateSipValuation,
  onDeleteSip,
}: {
  data: WealthData;
  subTab: PortfolioSubTab;
  onSelectSubTab: (s: PortfolioSubTab) => void;
  fmt: { currency: 'INR' | 'USD' | 'EUR'; numberFormat: 'INDIAN' | 'INTL'; hide: boolean };
  dateFormat?: string;
  onAddTxn: (type: 'INCOME' | 'EXPENSE') => void;
  onEditTxn: (t: CashTransaction) => void;
  onDeleteTxn: (t: CashTransaction) => void;
  onAddProperty: () => void;
  onEditProperty: (p: PropertyRecord) => void;
  onDeleteProperty: (p: PropertyRecord) => void;
  onAddFd: () => void;
  onEditFd: (f: FixedDeposit) => void;
  onDeleteFd: (f: FixedDeposit) => void;
  onAddInvestment: () => void;
  onEditInvestment: (i: InvestmentRecord) => void;
  onDeleteInvestment: (i: InvestmentRecord) => void;
  onAddOther: () => void;
  onEditOther: (o: OtherAssetRecord) => void;
  onDeleteOther: (o: OtherAssetRecord) => void;
  onAddLoan: () => void;
  onEditLoan: (l: LiabilityRecord) => void;
  onDeleteLoan: (l: LiabilityRecord) => void;
  onUpdateSavings: (balance: number) => Promise<void>;
  onAddSip: () => void;
  onEditSip: (p: SipPlan) => void;
  onChangeSipStatus: (plan: SipPlan, newStatus: string, effectiveDate: string, reason: string) => Promise<void>;
  onUpdateSipInstallment: (
    inst: SipInstallment,
    status: SipInstallment['status'],
    paidDate: string,
    actualAmountPaid: number | null,
    txnRef: string,
    note: string
  ) => Promise<void>;
  onChangeSipAmount: (plan: SipPlan, newAmount: number, effectiveMonth: string, note: string) => Promise<void>;
  onUpdateSipValuation: (plan: SipPlan, currentValue: number) => Promise<void>;
  onDeleteSip: (plan: SipPlan, deleteHistory: boolean) => Promise<void>;
}) {
  const [savingsDraft, setSavingsDraft] = useState(String(data.profile?.savingsBalance ?? 0));
  const [savingBalance, setSavingBalance] = useState(false);

  const renderTxnSection = (kind: 'INCOME' | 'EXPENSE') => {
    const rows = data.transactions
      .filter((t) => t.txnType === kind)
      .sort((a, b) => b.txnDate.localeCompare(a.txnDate));
    const total = rows.filter((t) => (t.status || 'ACTUAL') === 'ACTUAL').reduce((s, t) => s + t.amount, 0);
    return (
      <div className="space-y-4">
        <VaultCard className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <div className="text-xs text-slate-500">Total Confirmed {kind === 'INCOME' ? 'Income' : 'Expenses'}</div>
            <div className={`mt-1 tabular-nums text-2xl font-bold ${kind === 'INCOME' ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
              {formatMoney(total, fmt)}
            </div>
          </div>
          <button type="button" onClick={() => onAddTxn(kind)} className={btnPrimary}>
            <Plus className="h-4 w-4" /> Add {kind === 'INCOME' ? 'Income' : 'Expense'}
          </button>
        </VaultCard>
        {rows.length === 0 ? (
          <EmptyState
            icon={<TrendingUp className="h-5 w-5" />}
            title={`No ${kind.toLowerCase()} records yet`}
            description="Add records here and Dashboard analytics update automatically."
          />
        ) : (
          <div className="space-y-2">
            {rows.map((t) => (
              <VaultCard key={t.id} className="flex flex-wrap items-center justify-between gap-3 py-3.5">
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-slate-900 dark:text-white">{t.description || t.category}</span>
                    <StatusPill label={t.status || 'ACTUAL'} tone={t.status === 'EXPECTED' ? 'amber' : 'blue'} />
                  </div>
                  <div className="text-xs text-slate-500">{t.category} • {t.paymentMethod} • {isoToDisplay(t.txnDate, dateFormat)}</div>
                </div>
                <div className="flex items-center gap-2">
                  <span className={`tabular-nums text-sm font-bold ${kind === 'INCOME' ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
                    {kind === 'INCOME' ? '+' : '-'}{formatMoney(t.amount, fmt)}
                  </span>
                  <button type="button" onClick={() => onEditTxn(t)} className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 dark:hover:bg-vault-elevatedDark" title="Edit"><Edit3 className="h-4 w-4" /></button>
                  <button type="button" onClick={() => onDeleteTxn(t)} className="rounded-lg p-2 text-rose-600 hover:bg-rose-50" title="Delete"><Trash2 className="h-4 w-4" /></button>
                </div>
              </VaultCard>
            ))}
          </div>
        )}
      </div>
    );
  };

  return (
    <div className="space-y-5">
      {/* Sub-navigation strip */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {SUB_TABS.map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => onSelectSubTab(t.id)}
            className={`shrink-0 rounded-xl px-3.5 py-2 text-xs font-semibold transition ${
              subTab === t.id
                ? 'bg-navy-900 text-white shadow-sm dark:bg-blue-600'
                : 'border border-vault-border bg-white text-slate-600 hover:bg-slate-50 dark:border-vault-borderDark dark:bg-vault-cardDark dark:text-slate-300'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {subTab === 'income' && renderTxnSection('INCOME')}
      {subTab === 'expenses' && renderTxnSection('EXPENSE')}

      {subTab === 'properties' && (
        <div className="space-y-4">
          <SectionHeader
            title={`Properties (${data.properties.length})`}
            subtitle="Tracks acquisition costs, ownership share, loan, net equity & rental yield"
            action={<button type="button" onClick={onAddProperty} className={btnPrimary}><Plus className="h-4 w-4" /> Add Property</button>}
          />
          {data.properties.length === 0 ? (
            <EmptyState icon={<Building2 className="h-5 w-5" />} title="No properties added" description="Add real estate holdings to track net equity and appreciation." />
          ) : (
            <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
              {data.properties.map((p) => {
                const eq = calculatePropertyEquity(p);
                return (
                  <VaultCard key={p.id} className="space-y-3">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="font-bold text-slate-900 dark:text-white">{p.name}</h3>
                          <StatusPill label={labelize(p.propertyType)} tone="navy" />
                        </div>
                        <p className="text-xs text-slate-500">{p.city} • {p.ownershipPct}% owned • {p.area} {p.areaUnit}</p>
                      </div>
                      <div className="flex gap-1">
                        <button type="button" onClick={() => onEditProperty(p)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"><Edit3 className="h-4 w-4" /></button>
                        <button type="button" onClick={() => onDeleteProperty(p)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                      </div>
                    </div>
                    <div className="grid grid-cols-3 gap-2 rounded-xl bg-slate-50 p-2.5 text-center text-xs dark:bg-vault-elevatedDark/60">
                      <div><div className="text-[10px] text-slate-500">Owned Value</div><div className="tabular-nums font-bold">{formatMoney(eq.ownedCurrentValue, { ...fmt, compact: true })}</div></div>
                      <div><div className="text-[10px] text-slate-500">Net Equity</div><div className="tabular-nums font-bold text-emerald-700 dark:text-emerald-400">{formatMoney(eq.netEquity, { ...fmt, compact: true })}</div></div>
                      <div><div className="text-[10px] text-slate-500">Yield</div><div className="tabular-nums font-bold">{formatPercent(eq.netAnnualYield)}</div></div>
                    </div>
                    <div className="flex justify-between text-[11px] text-slate-500">
                      <span>Acq. Cost: {formatMoney(eq.totalAcquisitionCost, { ...fmt, compact: true })}</span>
                      <span>Gain: {formatPercent(eq.appreciationPct, true)}</span>
                    </div>
                  </VaultCard>
                );
              })}
            </div>
          )}
        </div>
      )}

      {subTab === 'fds' && (
        <div className="space-y-4">
          <SectionHeader
            title={`Fixed Deposits (${data.fixedDeposits.length})`}
            subtitle="Tracks principal, compounding, estimated vs bank-confirmed maturity"
            action={<button type="button" onClick={onAddFd} className={btnPrimary}><Plus className="h-4 w-4" /> Add FD</button>}
          />
          {data.fixedDeposits.length === 0 ? (
            <EmptyState icon={<Landmark className="h-5 w-5" />} title="No fixed deposits added" description="Track bank FDs and get 90-day maturity alerts automatically." />
          ) : (
            <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
              {data.fixedDeposits.map((f) => {
                const est = calculateFdEstimate(f);
                return (
                  <VaultCard key={f.id} className="space-y-2.5">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="font-bold">{f.bankName}</h3>
                          <StatusPill label={f.status} tone={f.status === 'ACTIVE' ? 'green' : 'neutral'} />
                        </div>
                        <p className="text-xs text-slate-500">Ref: {f.referenceNo} • {f.interestRate}% • {labelize(f.fdType)}</p>
                      </div>
                      <div className="flex gap-1">
                        <button type="button" onClick={() => onEditFd(f)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"><Edit3 className="h-4 w-4" /></button>
                        <button type="button" onClick={() => onDeleteFd(f)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                      </div>
                    </div>
                    <div className="grid grid-cols-2 gap-2 rounded-xl bg-slate-50 p-2.5 text-xs dark:bg-vault-elevatedDark/60">
                      <div><span className="text-slate-500">Principal:</span> <strong className="tabular-nums">{formatMoney(f.principal, fmt)}</strong></div>
                      <div><span className="text-slate-500">{est.isConfirmed ? 'Confirmed:' : 'Est. Maturity:'}</span> <strong className="tabular-nums">{formatMoney(est.maturityAmount, fmt)}</strong></div>
                    </div>
                    <div className="flex justify-between text-[11px] text-slate-500">
                      <span>Matures {isoToDisplay(f.maturityDate, dateFormat)}</span>
                      <span>{est.daysRemaining != null && est.daysRemaining >= 0 ? `${est.daysRemaining} days left` : 'Matured'}</span>
                    </div>
                  </VaultCard>
                );
              })}
            </div>
          )}
        </div>
      )}

      {subTab === 'investments' && (
        <div className="space-y-4">
          <SectionHeader
            title={`Investments (${data.investments.length})`}
            subtitle="Mutual funds, stocks, PPF, EPF, bonds, gold & other holdings"
            action={<button type="button" onClick={onAddInvestment} className={btnPrimary}><Plus className="h-4 w-4" /> Add Investment</button>}
          />
          {data.investments.length === 0 ? (
            <EmptyState icon={<TrendingUp className="h-5 w-5" />} title="No investments added" description="Track stocks, mutual funds, PPF, EPF, gold, and bonds." />
          ) : (
            <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
              {data.investments.map((i) => {
                const pnl = i.currentValue - i.investedAmount;
                const pct = i.investedAmount > 0 ? (pnl / i.investedAmount) * 100 : 0;
                return (
                  <VaultCard key={i.id} className="space-y-2.5">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="font-bold">{i.name}</h3>
                          <StatusPill label={labelize(i.category)} tone="blue" />
                        </div>
                        <p className="text-xs text-slate-500">{i.provider}{i.tickerSymbol ? ` • ${i.tickerSymbol}` : ''}</p>
                      </div>
                      <div className="flex gap-1">
                        <button type="button" onClick={() => onEditInvestment(i)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"><Edit3 className="h-4 w-4" /></button>
                        <button type="button" onClick={() => onDeleteInvestment(i)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                      </div>
                    </div>
                    <div className="grid grid-cols-3 gap-2 rounded-xl bg-slate-50 p-2.5 text-center text-xs dark:bg-vault-elevatedDark/60">
                      <div><div className="text-[10px] text-slate-500">Invested</div><div className="tabular-nums font-semibold">{formatMoney(i.investedAmount, { ...fmt, compact: true })}</div></div>
                      <div><div className="text-[10px] text-slate-500">Current</div><div className="tabular-nums font-semibold">{formatMoney(i.currentValue, { ...fmt, compact: true })}</div></div>
                      <div><div className="text-[10px] text-slate-500">P/L</div><div className={`tabular-nums font-semibold ${pnl >= 0 ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>{formatPercent(pct, true)}</div></div>
                    </div>
                  </VaultCard>
                );
              })}
            </div>
          )}
        </div>
      )}

      {subTab === 'sips' && (
        <SipSection
          data={data}
          fmt={fmt}
          dateFormat={dateFormat}
          onAddSip={onAddSip}
          onEditSip={onEditSip}
          onChangeStatus={onChangeSipStatus}
          onUpdateInstallment={onUpdateSipInstallment}
          onChangeAmount={onChangeSipAmount}
          onUpdateValuation={onUpdateSipValuation}
          onDeleteSip={onDeleteSip}
        />
      )}

      {subTab === 'savings' && (
        <VaultCard className="max-w-lg space-y-4">
          <SectionHeader title="Savings & Liquid Cash" subtitle="Included in Total Assets & Net Worth" />
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-amber-50 text-gold-600 dark:bg-amber-950/40 dark:text-gold-400">
              <PiggyBank className="h-6 w-6" />
            </div>
            <div>
              <div className="text-xs text-slate-500">Current Savings Balance</div>
              <div className="tabular-nums text-2xl font-bold">{formatMoney(data.profile?.savingsBalance || 0, fmt)}</div>
            </div>
          </div>
          <div className="flex gap-2">
            <input
              type="number"
              min="0"
              step="0.01"
              value={savingsDraft}
              onChange={(e) => setSavingsDraft(e.target.value)}
              className={inputCls}
            />
            <button
              type="button"
              disabled={savingBalance}
              onClick={async () => {
                setSavingBalance(true);
                try {
                  await onUpdateSavings(Math.max(0, Number(savingsDraft) || 0));
                } finally {
                  setSavingBalance(false);
                }
              }}
              className={btnPrimary}
            >
              Update
            </button>
          </div>
        </VaultCard>
      )}

      {subTab === 'loans' && (
        <div className="space-y-4">
          <SectionHeader
            title={`Loans & Liabilities (${data.liabilities.length})`}
            subtitle="Active outstanding balances are subtracted from Net Worth"
            action={<button type="button" onClick={onAddLoan} className={btnPrimary}><Plus className="h-4 w-4" /> Add Loan</button>}
          />
          {data.liabilities.length === 0 ? (
            <EmptyState icon={<CreditCard className="h-5 w-5" />} title="No loans tracked" description="Add home, vehicle, education, or personal loans to track EMIs and net worth." />
          ) : (
            <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
              {data.liabilities.map((l) => (
                <VaultCard key={l.id} className="space-y-2.5">
                  <div className="flex items-start justify-between">
                    <div>
                      <div className="flex items-center gap-2">
                        <h3 className="font-bold">{l.name}</h3>
                        <StatusPill label={l.status} tone={l.status === 'ACTIVE' ? 'red' : 'neutral'} />
                      </div>
                      <p className="text-xs text-slate-500">{l.lender} • {l.interestRate}% p.a.</p>
                    </div>
                    <div className="flex gap-1">
                      <button type="button" onClick={() => onEditLoan(l)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"><Edit3 className="h-4 w-4" /></button>
                      <button type="button" onClick={() => onDeleteLoan(l)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                    </div>
                  </div>
                  <div className="grid grid-cols-2 gap-2 rounded-xl bg-slate-50 p-2.5 text-xs dark:bg-vault-elevatedDark/60">
                    <div><span className="text-slate-500">Outstanding:</span> <strong className="tabular-nums text-rose-700 dark:text-rose-400">{formatMoney(l.outstandingAmount, fmt)}</strong></div>
                    <div><span className="text-slate-500">EMI:</span> <strong className="tabular-nums">{formatMoney(l.emiAmount, fmt)}</strong></div>
                  </div>
                  {l.nextEmiDate && <div className="text-[11px] text-slate-500">Next EMI: {isoToDisplay(l.nextEmiDate, dateFormat)}</div>}
                </VaultCard>
              ))}
            </div>
          )}
        </div>
      )}

      {subTab === 'other' && (
        <div className="space-y-4">
          <SectionHeader
            title={`Other Assets (${data.otherAssets.length})`}
            subtitle="Vehicles, jewelry, collectibles, receivables & business equity"
            action={<button type="button" onClick={onAddOther} className={btnPrimary}><Plus className="h-4 w-4" /> Add Asset</button>}
          />
          {data.otherAssets.length === 0 ? (
            <EmptyState icon={<Package className="h-5 w-5" />} title="No other assets yet" description="Track vehicles, gold jewelry, business stakes, or receivables." />
          ) : (
            <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
              {data.otherAssets.map((a) => (
                <VaultCard key={a.id} className="flex items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="font-bold">{a.name}</h3>
                      <StatusPill label={labelize(a.category)} tone="gold" />
                    </div>
                    <div className="text-xs text-slate-500">Cost: {formatMoney(a.purchaseValue, fmt)}</div>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="tabular-nums text-sm font-bold">{formatMoney(a.currentValue, fmt)}</span>
                    <button type="button" onClick={() => onEditOther(a)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"><Edit3 className="h-4 w-4" /></button>
                    <button type="button" onClick={() => onDeleteOther(a)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                  </div>
                </VaultCard>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
