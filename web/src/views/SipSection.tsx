import React, { useState } from 'react';
import {
  CheckCircle2,
  Edit3,
  Eye,
  History,
  PauseCircle,
  PlayCircle,
  Plus,
  Repeat,
  SlidersHorizontal,
  Trash2,
  TrendingUp,
  XCircle,
} from 'lucide-react';
import type { SipInstallment, SipPlan, WealthData } from '../types/wealth';
import { calculateSipSummary } from '../lib/calculators';
import { formatMoney, formatPercent, isoToDisplay, maskIdentifier, todayIso } from '../lib/formatters';
import {
  EmptyState,
  Field,
  Modal,
  SectionHeader,
  StatusPill,
  VaultCard,
  btnDanger,
  btnPrimary,
  btnSecondary,
  inputCls,
  type PillTone,
} from '../components/Ui';

const statusTone = (status: string): PillTone => {
  if (status === 'ACTIVE' || status === 'PAID') return 'green';
  if (status === 'PAUSED' || status === 'DUE' || status === 'MISSED') return 'amber';
  if (status === 'CANCELLED') return 'red';
  if (status === 'UPCOMING' || status === 'SCHEDULED') return 'blue';
  return 'neutral';
};

export function SipSection({
  data,
  fmt,
  dateFormat,
  onAddSip,
  onEditSip,
  onChangeStatus,
  onUpdateInstallment,
  onChangeAmount,
  onUpdateValuation,
  onDeleteSip,
}: {
  data: WealthData;
  fmt: { currency: 'INR' | 'USD' | 'EUR'; numberFormat: 'INDIAN' | 'INTL'; hide: boolean };
  dateFormat?: string;
  onAddSip: () => void;
  onEditSip: (plan: SipPlan) => void;
  onChangeStatus: (plan: SipPlan, newStatus: string, effectiveDate: string, reason: string) => Promise<void>;
  onUpdateInstallment: (
    inst: SipInstallment,
    status: SipInstallment['status'],
    paidDate: string,
    actualAmountPaid: number | null,
    txnRef: string,
    note: string
  ) => Promise<void>;
  onChangeAmount: (plan: SipPlan, newAmount: number, effectiveMonth: string, note: string) => Promise<void>;
  onUpdateValuation: (plan: SipPlan, currentValue: number) => Promise<void>;
  onDeleteSip: (plan: SipPlan, deleteHistory: boolean) => Promise<void>;
}) {
  const [filter, setFilter] = useState<'ALL' | 'ACTIVE' | 'PAUSED' | 'UPCOMING' | 'CANCELLED'>('ALL');
  const [selectedPlan, setSelectedPlan] = useState<SipPlan | null>(null);
  const [deletingPlan, setDeletingPlan] = useState<SipPlan | null>(null);
  const [deleteHistory, setDeleteHistory] = useState(false);
  const [confirmPurgeChecked, setConfirmPurgeChecked] = useState(false);
  const [statusDialog, setStatusDialog] = useState<{ plan: SipPlan; target: string } | null>(null);
  const [statusReason, setStatusReason] = useState('');
  const [amountPlan, setAmountPlan] = useState<SipPlan | null>(null);
  const [newAmount, setNewAmount] = useState('');
  const [effectiveMonth, setEffectiveMonth] = useState(todayIso().slice(0, 7));
  const [valPlan, setValPlan] = useState<SipPlan | null>(null);
  const [newVal, setNewVal] = useState('');
  const [payingInst, setPayingInst] = useState<SipInstallment | null>(null);
  const [payStatus, setPayStatus] = useState<SipInstallment['status']>('PAID');
  const [payDate, setPayDate] = useState(todayIso());
  const [payAmt, setPayAmt] = useState('');
  const [payRef, setPayRef] = useState('');
  const [payNote, setPayNote] = useState('');
  const [busy, setBusy] = useState(false);

  const plans = data.sipPlans.filter((p) => (filter === 'ALL' ? true : p.status === filter));
  const totalPaid = data.sipPlans
    .filter((p) => p.status !== 'CANCELLED')
    .reduce((acc, p) => acc + calculateSipSummary(p, data.sipInstallments).actualInvested, 0);
  const totalValue = data.sipPlans.filter((p) => p.status !== 'CANCELLED').reduce((acc, p) => acc + p.currentValue, 0);

  const relatedInstCount = deletingPlan ? data.sipInstallments.filter((i) => i.sipId === deletingPlan.id).length : 0;

  return (
    <div className="space-y-4">
      {/* Summary Header */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <VaultCard>
          <div className="text-xs text-slate-500">Total SIPs</div>
          <div className="mt-1 text-xl font-bold">{data.sipPlans.length}</div>
          <div className="text-[11px] text-slate-400">
            {data.sipPlans.filter((p) => p.status === 'ACTIVE').length} active • {data.sipPlans.filter((p) => p.status === 'PAUSED').length} paused
          </div>
        </VaultCard>
        <VaultCard>
          <div className="text-xs text-slate-500">Actual Confirmed Invested</div>
          <div className="mt-1 tabular-nums text-xl font-bold">{formatMoney(totalPaid, fmt)}</div>
          <div className="text-[11px] text-slate-400">Sum of PAID installments only</div>
        </VaultCard>
        <VaultCard>
          <div className="text-xs text-slate-500">Current Portfolio Value</div>
          <div className="mt-1 tabular-nums text-xl font-bold text-emerald-700 dark:text-emerald-400">{formatMoney(totalValue, fmt)}</div>
          <div className="text-[11px] text-slate-400">
            P/L {formatMoney(totalValue - totalPaid, { ...fmt, showSign: true })}
          </div>
        </VaultCard>
      </div>

      {/* Filters & Add */}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap gap-1.5">
          {(['ALL', 'ACTIVE', 'PAUSED', 'UPCOMING', 'CANCELLED'] as const).map((f) => (
            <button
              key={f}
              type="button"
              onClick={() => setFilter(f)}
              className={`rounded-full px-3 py-1 text-xs font-medium ${
                filter === f ? 'bg-navy-900 text-white dark:bg-blue-600' : 'bg-slate-100 text-slate-600 dark:bg-vault-elevatedDark dark:text-slate-300'
              }`}
            >
              {f}
            </button>
          ))}
        </div>
        <button type="button" onClick={onAddSip} className={btnPrimary}>
          <Plus className="h-4 w-4" /> Add SIP Plan
        </button>
      </div>

      {/* SIP List */}
      {plans.length === 0 ? (
        <EmptyState
          icon={<Repeat className="h-5 w-5" />}
          title="No SIP plans yet"
          description="Track weekly, monthly, or quarterly mutual fund SIPs with full installment schedules and status history."
          action={<button type="button" onClick={onAddSip} className={btnPrimary}><Plus className="h-4 w-4" /> Add First SIP</button>}
        />
      ) : (
        <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
          {plans.map((plan) => {
            const sum = calculateSipSummary(plan, data.sipInstallments);
            return (
              <VaultCard key={plan.id} className="space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="truncate text-sm font-bold text-slate-900 dark:text-white">{plan.name}</h3>
                      <StatusPill label={plan.status} tone={statusTone(plan.status)} />
                    </div>
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      {plan.fundName || plan.provider || 'Mutual Fund SIP'} • {plan.frequency}
                    </p>
                  </div>
                  <div className="text-right">
                    <div className="tabular-nums text-sm font-bold">{formatMoney(plan.monthlyAmount, fmt)}</div>
                    <div className="text-[11px] text-slate-400">per cycle</div>
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-2 rounded-xl bg-slate-50 p-2.5 text-center text-xs dark:bg-vault-elevatedDark/60">
                  <div>
                    <div className="text-[10px] text-slate-500">Invested</div>
                    <div className="tabular-nums font-semibold">{formatMoney(sum.actualInvested, { ...fmt, compact: true })}</div>
                  </div>
                  <div>
                    <div className="text-[10px] text-slate-500">Value</div>
                    <div className="tabular-nums font-semibold">{formatMoney(plan.currentValue, { ...fmt, compact: true })}</div>
                  </div>
                  <div>
                    <div className="text-[10px] text-slate-500">Return</div>
                    <div className={`tabular-nums font-semibold ${sum.profitLoss >= 0 ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
                      {formatPercent(sum.returnPct, true)}
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap items-center justify-between gap-1 text-[11px] text-slate-500">
                  <span>{sum.paidCount} paid • {sum.pendingCount} pending • {sum.missedCount} missed</span>
                  {sum.nextInstallmentDate && <span>Next: {isoToDisplay(sum.nextInstallmentDate, dateFormat)}</span>}
                </div>

                {/* Action strip */}
                <div className="flex flex-wrap gap-1.5 border-t border-slate-100 pt-2.5 dark:border-vault-borderDark">
                  <button type="button" onClick={() => setSelectedPlan(plan)} className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1.5 text-[11px] font-medium hover:bg-slate-200 dark:bg-vault-elevatedDark">
                    <Eye className="h-3 w-3" /> Details &amp; History
                  </button>
                  <button type="button" onClick={() => onEditSip(plan)} className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1.5 text-[11px] font-medium hover:bg-slate-200 dark:bg-vault-elevatedDark">
                    <Edit3 className="h-3 w-3" /> Edit
                  </button>
                  {plan.status === 'ACTIVE' && (
                    <button type="button" onClick={() => { setStatusReason(''); setStatusDialog({ plan, target: 'PAUSED' }); }} className="inline-flex items-center gap-1 rounded-lg bg-amber-50 px-2.5 py-1.5 text-[11px] font-medium text-amber-800 hover:bg-amber-100">
                      <PauseCircle className="h-3 w-3" /> Pause
                    </button>
                  )}
                  {plan.status === 'PAUSED' && (
                    <button type="button" onClick={() => { setStatusReason(''); setStatusDialog({ plan, target: 'ACTIVE' }); }} className="inline-flex items-center gap-1 rounded-lg bg-emerald-50 px-2.5 py-1.5 text-[11px] font-medium text-emerald-700 hover:bg-emerald-100">
                      <PlayCircle className="h-3 w-3" /> Resume
                    </button>
                  )}
                  {plan.status !== 'CANCELLED' && (
                    <button type="button" onClick={() => { setStatusReason(''); setStatusDialog({ plan, target: 'CANCELLED' }); }} className="inline-flex items-center gap-1 rounded-lg bg-rose-50 px-2.5 py-1.5 text-[11px] font-medium text-rose-700 hover:bg-rose-100">
                      <XCircle className="h-3 w-3" /> Cancel
                    </button>
                  )}
                  <button type="button" onClick={() => { setAmountPlan(plan); setNewAmount(String(plan.monthlyAmount)); }} className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1.5 text-[11px] font-medium hover:bg-slate-200 dark:bg-vault-elevatedDark">
                    <SlidersHorizontal className="h-3 w-3" /> Amount
                  </button>
                  <button type="button" onClick={() => { setValPlan(plan); setNewVal(String(plan.currentValue)); }} className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1.5 text-[11px] font-medium hover:bg-slate-200 dark:bg-vault-elevatedDark">
                    <TrendingUp className="h-3 w-3" /> Valuate
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setDeletingPlan(plan);
                      setDeleteHistory(false);
                      setConfirmPurgeChecked(false);
                    }}
                    className="inline-flex items-center gap-1 rounded-lg bg-rose-50 px-2.5 py-1.5 text-[11px] font-medium text-rose-700 hover:bg-rose-100"
                  >
                    <Trash2 className="h-3 w-3" /> Delete
                  </button>
                </div>
              </VaultCard>
            );
          })}
        </div>
      )}

      {/* SIP Details & Installment History Modal */}
      <Modal
        open={!!selectedPlan}
        title={selectedPlan?.name || 'SIP Details'}
        subtitle={selectedPlan ? `${selectedPlan.provider || 'SIP'} • Folio ${maskIdentifier(selectedPlan.folioNumber)} • ${selectedPlan.frequency}` : ''}
        onClose={() => setSelectedPlan(null)}
        maxWidth="max-w-3xl"
      >
        {selectedPlan && (() => {
          const sum = calculateSipSummary(selectedPlan, data.sipInstallments);
          const rows = data.sipInstallments
            .filter((i) => i.sipId === selectedPlan.id)
            .sort((a, b) => a.dueDate.localeCompare(b.dueDate));
          return (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-50 p-3 text-xs dark:bg-vault-elevatedDark">
                <div className="flex flex-wrap items-center gap-3">
                  <StatusPill label={selectedPlan.status} tone={statusTone(selectedPlan.status)} />
                  <span>XIRR: <strong>{sum.xirrPct != null ? formatPercent(sum.xirrPct, true) : 'N/A'}</strong></span>
                  <span>Nominee: <strong>{selectedPlan.nominee || '—'}</strong></span>
                </div>
                <div className="flex gap-2">
                  <button type="button" onClick={() => { const p = selectedPlan; setSelectedPlan(null); onEditSip(p); }} className={`${btnSecondary} px-3 py-1 text-xs`}>
                    <Edit3 className="h-3 w-3" /> Edit
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const p = selectedPlan;
                      setSelectedPlan(null);
                      setDeletingPlan(p);
                      setDeleteHistory(false);
                      setConfirmPurgeChecked(false);
                    }}
                    className={`${btnDanger} px-3 py-1 text-xs`}
                  >
                    <Trash2 className="h-3 w-3" /> Delete SIP
                  </button>
                </div>
              </div>

              <SectionHeader title={`Installment Schedule (${rows.length})`} subtitle="Click Update to record payment, mark missed, or skip" />
              <div className="max-h-80 overflow-y-auto rounded-xl border border-slate-200 dark:border-vault-borderDark">
                <table className="w-full text-left text-xs">
                  <thead className="sticky top-0 bg-slate-100 text-slate-600 dark:bg-vault-elevatedDark dark:text-slate-300">
                    <tr>
                      <th className="px-3 py-2">#</th>
                      <th className="px-3 py-2">Due Date</th>
                      <th className="px-3 py-2">Amount</th>
                      <th className="px-3 py-2">Status</th>
                      <th className="px-3 py-2">Paid / Ref</th>
                      <th className="px-3 py-2 text-right">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-vault-borderDark">
                    {rows.map((inst) => (
                      <tr key={inst.id}>
                        <td className="px-3 py-2">{inst.installmentNumber || '—'}</td>
                        <td className="px-3 py-2">{isoToDisplay(inst.dueDate, dateFormat)}</td>
                        <td className="px-3 py-2 tabular-nums font-medium">{formatMoney(inst.actualAmountPaid ?? inst.amount, fmt)}</td>
                        <td className="px-3 py-2"><StatusPill label={inst.status} tone={statusTone(inst.status)} /></td>
                        <td className="px-3 py-2 text-slate-500">
                          {inst.paidDate ? isoToDisplay(inst.paidDate, dateFormat) : '—'}
                          {inst.txnRef ? ` • ${inst.txnRef}` : ''}
                        </td>
                        <td className="px-3 py-2 text-right">
                          <button
                            type="button"
                            onClick={() => {
                              setPayingInst(inst);
                              setPayStatus(inst.status === 'PAID' ? 'PAID' : 'PAID');
                              setPayDate(inst.paidDate || todayIso());
                              setPayAmt(String(inst.actualAmountPaid ?? inst.amount));
                              setPayRef(inst.txnRef || '');
                              setPayNote(inst.note || '');
                            }}
                            className="font-medium text-blue-600 hover:underline dark:text-blue-400"
                          >
                            Update
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {data.sipStatusHistory.some((h) => h.sipId === selectedPlan.id) && (
                <div>
                  <div className="mb-2 flex items-center gap-1.5 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    <History className="h-3.5 w-3.5" /> Status History
                  </div>
                  <div className="space-y-1 text-xs text-slate-500">
                    {data.sipStatusHistory
                      .filter((h) => h.sipId === selectedPlan.id)
                      .map((h) => (
                        <div key={h.id}>
                          • {isoToDisplay(h.effectiveDate, dateFormat)}: {h.previousStatus} → <strong>{h.newStatus}</strong>
                          {h.reason ? ` (${h.reason})` : ''}
                        </div>
                      ))}
                  </div>
                </div>
              )}
            </div>
          );
        })()}
      </Modal>

      {/* Delete SIP Confirmation Dialog with History Options */}
      <Modal
        open={!!deletingPlan}
        title="Delete SIP Plan?"
        subtitle="Review the plan details and choose how to handle installment history."
        onClose={() => setDeletingPlan(null)}
        maxWidth="max-w-md"
      >
        {deletingPlan && (
          <div className="space-y-4">
            <div className="rounded-xl bg-slate-50 p-3 text-xs dark:bg-vault-elevatedDark">
              <div className="font-bold text-slate-900 dark:text-white">{deletingPlan.name}</div>
              <div className="text-slate-500">
                {deletingPlan.provider || 'SIP'} • {formatMoney(deletingPlan.monthlyAmount, fmt)} ({deletingPlan.frequency}) • Status: {deletingPlan.status}
              </div>
              <div className="mt-1 text-slate-500">{relatedInstCount} associated installment record(s)</div>
            </div>

            <div className="space-y-2 text-xs">
              <label className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-slate-200 p-3 dark:border-vault-borderDark">
                <input
                  type="radio"
                  checked={!deleteHistory}
                  onChange={() => { setDeleteHistory(false); setConfirmPurgeChecked(false); }}
                  className="mt-0.5"
                />
                <div>
                  <div className="font-semibold text-slate-900 dark:text-white">Move plan to Recycle Bin &amp; keep history (Recommended)</div>
                  <div className="text-slate-500">Preserves paid installment records for audit and reporting. You can restore the plan later.</div>
                </div>
              </label>

              <label className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50/50 p-3 dark:border-rose-900/50 dark:bg-rose-950/20">
                <input
                  type="radio"
                  checked={deleteHistory}
                  onChange={() => setDeleteHistory(true)}
                  className="mt-0.5"
                />
                <div>
                  <div className="font-semibold text-rose-800 dark:text-rose-300">Move plan to Recycle Bin &amp; permanently delete all history</div>
                  <div className="text-rose-700/80 dark:text-rose-300/80">Permanently removes all installments, amount changes, and status logs for this SIP.</div>
                </div>
              </label>

              {deleteHistory && (
                <label className="flex items-center gap-2 px-1 text-xs font-medium text-rose-700 dark:text-rose-300">
                  <input type="checkbox" checked={confirmPurgeChecked} onChange={(e) => setConfirmPurgeChecked(e.target.checked)} />
                  I understand this history deletion is permanent and cannot be restored.
                </label>
              )}
            </div>

            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setDeletingPlan(null)} className={btnSecondary}>Cancel</button>
              <button
                type="button"
                disabled={busy || (deleteHistory && !confirmPurgeChecked)}
                onClick={async () => {
                  setBusy(true);
                  try {
                    await onDeleteSip(deletingPlan, deleteHistory);
                    setDeletingPlan(null);
                  } finally {
                    setBusy(false);
                  }
                }}
                className={btnDanger}
              >
                {busy ? 'Deleting...' : 'Confirm Delete'}
              </button>
            </div>
          </div>
        )}
      </Modal>

      {/* Status Change Dialog */}
      <Modal open={!!statusDialog} title={`Change SIP Status → ${statusDialog?.target}`} onClose={() => setStatusDialog(null)} maxWidth="max-w-sm">
        {statusDialog && (
          <div className="space-y-3">
            <p className="text-xs text-slate-600 dark:text-slate-300">
              Update <strong>{statusDialog.plan.name}</strong> from {statusDialog.plan.status} to <strong>{statusDialog.target}</strong>. This is logged in immutable status history.
            </p>
            <Field label="Reason / Note (optional)">
              <input className={inputCls} value={statusReason} onChange={(e) => setStatusReason(e.target.value)} />
            </Field>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setStatusDialog(null)} className={btnSecondary}>Cancel</button>
              <button
                type="button"
                disabled={busy}
                onClick={async () => {
                  setBusy(true);
                  try {
                    await onChangeStatus(statusDialog.plan, statusDialog.target, todayIso(), statusReason);
                    setStatusDialog(null);
                  } finally {
                    setBusy(false);
                  }
                }}
                className={btnPrimary}
              >
                Confirm
              </button>
            </div>
          </div>
        )}
      </Modal>

      {/* Change Amount Modal */}
      <Modal open={!!amountPlan} title="Change SIP Amount" onClose={() => setAmountPlan(null)} maxWidth="max-w-sm">
        {amountPlan && (
          <div className="space-y-3">
            <Field label="New Cycle Amount"><input type="number" min="1" className={inputCls} value={newAmount} onChange={(e) => setNewAmount(e.target.value)} /></Field>
            <Field label="Effective Month (YYYY-MM)"><input type="month" className={inputCls} value={effectiveMonth} onChange={(e) => setEffectiveMonth(e.target.value)} /></Field>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setAmountPlan(null)} className={btnSecondary}>Cancel</button>
              <button
                type="button"
                disabled={busy || Number(newAmount) <= 0}
                onClick={async () => {
                  setBusy(true);
                  try {
                    await onChangeAmount(amountPlan, Number(newAmount), effectiveMonth, 'Updated via web');
                    setAmountPlan(null);
                  } finally {
                    setBusy(false);
                  }
                }}
                className={btnPrimary}
              >
                Save Amount
              </button>
            </div>
          </div>
        )}
      </Modal>

      {/* Valuation Modal */}
      <Modal open={!!valPlan} title="Update SIP Valuation" onClose={() => setValPlan(null)} maxWidth="max-w-sm">
        {valPlan && (
          <div className="space-y-3">
            <Field label="Current Market Value"><input type="number" min="0" step="0.01" className={inputCls} value={newVal} onChange={(e) => setNewVal(e.target.value)} /></Field>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setValPlan(null)} className={btnSecondary}>Cancel</button>
              <button
                type="button"
                disabled={busy}
                onClick={async () => {
                  setBusy(true);
                  try {
                    await onUpdateValuation(valPlan, Math.max(0, Number(newVal) || 0));
                    setValPlan(null);
                  } finally {
                    setBusy(false);
                  }
                }}
                className={btnPrimary}
              >
                Update Value
              </button>
            </div>
          </div>
        )}
      </Modal>

      {/* Installment Update Modal */}
      <Modal open={!!payingInst} title="Update Installment" subtitle={payingInst ? `Due ${isoToDisplay(payingInst.dueDate, dateFormat)}` : ''} onClose={() => setPayingInst(null)} maxWidth="max-w-sm">
        {payingInst && (
          <div className="space-y-3">
            <Field label="Status">
              <select className={inputCls} value={payStatus} onChange={(e) => setPayStatus(e.target.value as SipInstallment['status'])}>
                {['PAID', 'DUE', 'SCHEDULED', 'MISSED', 'SKIPPED'].map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </Field>
            {payStatus === 'PAID' && (
              <>
                <Field label="Paid Date"><input type="date" className={inputCls} value={payDate} onChange={(e) => setPayDate(e.target.value)} /></Field>
                <Field label="Actual Amount Paid"><input type="number" min="0" step="0.01" className={inputCls} value={payAmt} onChange={(e) => setPayAmt(e.target.value)} /></Field>
                <Field label="UTR / Reference No."><input className={inputCls} value={payRef} onChange={(e) => setPayRef(e.target.value)} /></Field>
              </>
            )}
            <Field label="Note"><input className={inputCls} value={payNote} onChange={(e) => setPayNote(e.target.value)} /></Field>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setPayingInst(null)} className={btnSecondary}>Cancel</button>
              <button
                type="button"
                disabled={busy}
                onClick={async () => {
                  setBusy(true);
                  try {
                    await onUpdateInstallment(payingInst, payStatus, payDate, payStatus === 'PAID' ? Number(payAmt) || payingInst.amount : null, payRef, payNote);
                    setPayingInst(null);
                  } finally {
                    setBusy(false);
                  }
                }}
                className={btnPrimary}
              >
                <CheckCircle2 className="h-4 w-4" /> Save
              </button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
