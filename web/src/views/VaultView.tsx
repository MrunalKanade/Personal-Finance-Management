import React, { useState } from 'react';
import {
  Bell,
  CheckCircle2,
  Download,
  Edit3,
  FileText,
  Plus,
  Printer,
  RotateCcw,
  Shield,
  Trash2,
  Users,
} from 'lucide-react';
import type {
  DocumentRecord,
  FamilyMember,
  RecycleBinItem,
  ReminderRecord,
  WealthData,
} from '../types/wealth';
import { deriveMetrics } from '../lib/calculators';
import { addDaysToIso, csvEscape, formatBytes, formatMoney, isoToDisplay, maskIdentifier, todayIso } from '../lib/formatters';
import { EmptyState, SectionHeader, StatusPill, VaultCard, btnDanger, btnPrimary, btnSecondary } from '../components/Ui';

type VaultSubTab = 'reminders' | 'documents' | 'reports' | 'family' | 'bin';

export function VaultView({
  data,
  fmt,
  dateFormat,
  onAddReminder,
  onEditReminder,
  onToggleReminder,
  onSnoozeReminder,
  onDeleteReminder,
  onAddDocument,
  onDeleteDocument,
  onAddFamily,
  onDeleteFamily,
  onRestoreBinItem,
  onPurgeBinItem,
  onOpenSettings,
}: {
  data: WealthData;
  fmt: { currency: 'INR' | 'USD' | 'EUR'; numberFormat: 'INDIAN' | 'INTL'; hide: boolean };
  dateFormat?: string;
  onAddReminder: () => void;
  onEditReminder: (r: ReminderRecord) => void;
  onToggleReminder: (r: ReminderRecord) => Promise<void>;
  onSnoozeReminder: (r: ReminderRecord, newDate: string) => Promise<void>;
  onDeleteReminder: (r: ReminderRecord) => void;
  onAddDocument: () => void;
  onDeleteDocument: (d: DocumentRecord) => void;
  onAddFamily: () => void;
  onDeleteFamily: (f: FamilyMember) => void;
  onRestoreBinItem: (item: RecycleBinItem) => Promise<void>;
  onPurgeBinItem: (item: RecycleBinItem) => Promise<void>;
  onOpenSettings: () => void;
}) {
  const [sub, setSub] = useState<VaultSubTab>('reminders');
  const m = deriveMetrics(data, 'THIS_FY');

  const downloadCsv = () => {
    const lines: string[] = [];
    lines.push(['Section', 'Name / Title', 'Category / Status', 'Amount / Principal', 'Current / Maturity', 'Date / Ref'].map(csvEscape).join(','));
    data.properties.forEach((p) =>
      lines.push(['Property', p.name, p.propertyType, p.purchasePrice, p.currentValue, p.city].map(csvEscape).join(','))
    );
    data.fixedDeposits.forEach((f) =>
      lines.push(['Fixed Deposit', f.bankName, f.status, f.principal, f.confirmedMaturity ?? '', f.maturityDate].map(csvEscape).join(','))
    );
    data.investments.forEach((i) =>
      lines.push(['Investment', i.name, i.category, i.investedAmount, i.currentValue, i.provider].map(csvEscape).join(','))
    );
    data.sipPlans.forEach((s) =>
      lines.push(['SIP', s.name, s.status, s.monthlyAmount, s.currentValue, maskIdentifier(s.folioNumber)].map(csvEscape).join(','))
    );
    data.liabilities.forEach((l) =>
      lines.push(['Liability', l.name, l.status, l.originalAmount, l.outstandingAmount, l.lender].map(csvEscape).join(','))
    );
    data.otherAssets.forEach((o) =>
      lines.push(['Other Asset', o.name, o.category, o.purchaseValue, o.currentValue, o.purchaseDate || ''].map(csvEscape).join(','))
    );
    data.transactions.forEach((t) =>
      lines.push([t.txnType, t.description || t.category, t.category, t.amount, t.status || 'ACTUAL', t.txnDate].map(csvEscape).join(','))
    );
    const bom = '\uFEFF';
    const blob = new Blob([bom + lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `wealthvault_report_${todayIso()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-5">
      <div className="no-print flex flex-wrap gap-2">
        {(
          [
            { id: 'reminders', label: `Reminders (${data.reminders.filter((r) => !r.completed).length})` },
            { id: 'documents', label: `Documents (${data.documents.length})` },
            { id: 'reports', label: 'Reports & Export' },
            { id: 'family', label: 'Security & Family' },
            { id: 'bin', label: `Recycle Bin (${data.recycleBin.length})` },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setSub(t.id)}
            className={`rounded-xl px-3.5 py-2 text-xs font-semibold ${
              sub === t.id
                ? 'bg-navy-900 text-white dark:bg-blue-600'
                : 'border border-vault-border bg-white text-slate-600 dark:border-vault-borderDark dark:bg-vault-cardDark dark:text-slate-300'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {sub === 'reminders' && (
        <div className="space-y-4">
          <SectionHeader
            title="Financial Reminders"
            subtitle="Snoozing a reminder changes the due date only and never marks a payment paid"
            action={<button type="button" onClick={onAddReminder} className={btnPrimary}><Plus className="h-4 w-4" /> Add Reminder</button>}
          />
          {data.reminders.length === 0 ? (
            <EmptyState icon={<Bell className="h-5 w-5" />} title="No reminders scheduled" description="Track tax deadlines, insurance renewals, property tax, utility bills & credit cards." />
          ) : (
            <div className="space-y-2.5">
              {data.reminders.slice().sort((a, b) => Number(a.completed) - Number(b.completed) || a.dueDate.localeCompare(b.dueDate)).map((r) => (
                <VaultCard key={r.id} className="flex flex-wrap items-center justify-between gap-3 py-3.5">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className={`font-semibold ${r.completed ? 'line-through text-slate-400' : 'text-slate-900 dark:text-white'}`}>{r.title}</span>
                      <StatusPill label={r.completed ? 'DONE' : r.category} tone={r.completed ? 'green' : 'amber'} />
                    </div>
                    <div className="text-xs text-slate-500">
                      Due {isoToDisplay(r.dueDate, dateFormat)} {r.amount != null ? `• ${formatMoney(r.amount, fmt)}` : ''}
                    </div>
                  </div>
                  <div className="flex flex-wrap items-center gap-1.5">
                    {!r.completed && (
                      <>
                        <button type="button" onClick={() => onSnoozeReminder(r, addDaysToIso(r.dueDate, 1))} className="rounded-lg bg-slate-100 px-2 py-1 text-[11px] font-medium hover:bg-slate-200 dark:bg-vault-elevatedDark">+1d</button>
                        <button type="button" onClick={() => onSnoozeReminder(r, addDaysToIso(r.dueDate, 7))} className="rounded-lg bg-slate-100 px-2 py-1 text-[11px] font-medium hover:bg-slate-200 dark:bg-vault-elevatedDark">+7d</button>
                      </>
                    )}
                    <button type="button" onClick={() => onToggleReminder(r)} className="rounded-lg p-1.5 text-emerald-700 hover:bg-emerald-50" title="Toggle complete"><CheckCircle2 className="h-4 w-4" /></button>
                    <button type="button" onClick={() => onEditReminder(r)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100" title="Edit"><Edit3 className="h-4 w-4" /></button>
                    <button type="button" onClick={() => onDeleteReminder(r)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50" title="Delete"><Trash2 className="h-4 w-4" /></button>
                  </div>
                </VaultCard>
              ))}
            </div>
          )}
        </div>
      )}

      {sub === 'documents' && (
        <div className="space-y-4">
          <SectionHeader
            title="Document Vault"
            subtitle="Metadata syncs with Cloud Firestore; actual files stay securely on your devices"
            action={<button type="button" onClick={onAddDocument} className={btnPrimary}><Plus className="h-4 w-4" /> Add Metadata</button>}
          />
          {data.documents.length === 0 ? (
            <EmptyState icon={<FileText className="h-5 w-5" />} title="No document metadata" description="Catalog deeds, FD receipts, insurance policies, and tax receipts." />
          ) : (
            <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
              {data.documents.map((d) => (
                <VaultCard key={d.id} className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <h4 className="truncate font-semibold">{d.title}</h4>
                      <StatusPill label={d.category} tone="navy" />
                    </div>
                    <div className="truncate text-xs text-slate-500">{d.fileName} • {formatBytes(d.fileSizeBytes)}</div>
                    <div className="text-[11px] text-slate-400">Added {isoToDisplay(d.uploadDate, dateFormat)}{d.linkedName ? ` • Linked: ${d.linkedName}` : ''}</div>
                  </div>
                  <button type="button" onClick={() => onDeleteDocument(d)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                </VaultCard>
              ))}
            </div>
          )}
        </div>
      )}

      {sub === 'reports' && (
        <VaultCard className="space-y-4">
          <SectionHeader
            title="Financial Summary Report"
            subtitle={`Snapshot generated ${isoToDisplay(todayIso(), dateFormat)}`}
            action={
              <div className="no-print flex gap-2">
                <button type="button" onClick={downloadCsv} className={btnSecondary}><Download className="h-4 w-4" /> Export CSV</button>
                <button type="button" onClick={() => window.print()} className={btnPrimary}><Printer className="h-4 w-4" /> Print / PDF</button>
              </div>
            }
          />
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <div className="rounded-xl bg-slate-50 p-3 dark:bg-vault-elevatedDark"><div className="text-[11px] text-slate-500">Net Worth</div><div className="tabular-nums font-bold">{formatMoney(m.netWorth, fmt)}</div></div>
            <div className="rounded-xl bg-slate-50 p-3 dark:bg-vault-elevatedDark"><div className="text-[11px] text-slate-500">Total Assets</div><div className="tabular-nums font-bold">{formatMoney(m.totalAssets, fmt)}</div></div>
            <div className="rounded-xl bg-slate-50 p-3 dark:bg-vault-elevatedDark"><div className="text-[11px] text-slate-500">Liabilities</div><div className="tabular-nums font-bold text-rose-700 dark:text-rose-400">{formatMoney(m.totalLiabilities, fmt)}</div></div>
            <div className="rounded-xl bg-slate-50 p-3 dark:bg-vault-elevatedDark"><div className="text-[11px] text-slate-500">SIP Invested</div><div className="tabular-nums font-bold">{formatMoney(m.totalSipInvested, fmt)}</div></div>
          </div>
          <div className="text-xs text-slate-500">
            CSV export uses UTF-8 BOM for clean Excel opening with currency symbols and masks sensitive SIP folio identifiers.
          </div>
        </VaultCard>
      )}

      {sub === 'family' && (
        <div className="space-y-4">
          <VaultCard className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-50 text-navy-900 dark:bg-navy-800 dark:text-gold-400">
                <Shield className="h-5 w-5" />
              </div>
              <div>
                <div className="font-semibold">Security, 2FA &amp; Account Preferences</div>
                <div className="text-xs text-slate-500">Manage TOTP two-factor lock, active sessions, backups &amp; theme.</div>
              </div>
            </div>
            <button type="button" onClick={onOpenSettings} className={btnPrimary}>Open Full Settings &amp; 2FA</button>
          </VaultCard>

          <SectionHeader
            title={`Family Contacts (${data.familyMembers.length})`}
            subtitle="Planning contacts & nominee directory (no cross-account read access is granted)"
            action={<button type="button" onClick={onAddFamily} className={btnSecondary}><Plus className="h-4 w-4" /> Add Contact</button>}
          />
          {data.familyMembers.length === 0 ? (
            <EmptyState icon={<Users className="h-5 w-5" />} title="No family contacts" description="Store family contact details and intended visibility preferences." />
          ) : (
            <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
              {data.familyMembers.map((f) => (
                <VaultCard key={f.id} className="flex items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-semibold">{f.name}</span>
                      <StatusPill label={f.relationship} tone="navy" />
                    </div>
                    <div className="text-xs text-slate-500">{f.email}</div>
                  </div>
                  <button type="button" onClick={() => onDeleteFamily(f)} className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-4 w-4" /></button>
                </VaultCard>
              ))}
            </div>
          )}
        </div>
      )}

      {sub === 'bin' && (
        <div className="space-y-4">
          <SectionHeader title={`Recycle Bin (${data.recycleBin.length})`} subtitle="Soft-deleted items can be restored or permanently purged" />
          {data.recycleBin.length === 0 ? (
            <EmptyState icon={<Trash2 className="h-5 w-5" />} title="Recycle Bin is empty" description="Deleted records appear here safely before permanent removal." />
          ) : (
            <div className="space-y-2.5">
              {data.recycleBin.map((item) => (
                <VaultCard key={item.id} className="flex flex-wrap items-center justify-between gap-3 py-3.5">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-semibold">{item.title}</span>
                      <StatusPill label={item.entityType} tone="amber" />
                    </div>
                    <div className="text-xs text-slate-500">{item.summary} • Deleted {isoToDisplay(item.deletedAt, dateFormat)}</div>
                  </div>
                  <div className="flex gap-2">
                    <button type="button" onClick={() => onRestoreBinItem(item)} className={`${btnSecondary} px-3 py-1.5 text-xs`}>
                      <RotateCcw className="h-3.5 w-3.5" /> Restore
                    </button>
                    <button type="button" onClick={() => onPurgeBinItem(item)} className={`${btnDanger} px-3 py-1.5 text-xs`}>
                      Delete Forever
                    </button>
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
