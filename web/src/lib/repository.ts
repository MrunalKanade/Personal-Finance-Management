import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  onSnapshot,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from './firebase';
import { generateSipSchedule, roundMoney } from './calculators';
import { currentMonthKey, todayIso } from './formatters';
import {
  RECOVERABLE_COLLECTIONS,
  type AuditLog,
  type CashTransaction,
  type DocumentRecord,
  type FamilyMember,
  type FixedDeposit,
  type InvestmentRecord,
  type LiabilityRecord,
  type LoginSessionRecord,
  type NetWorthSnapshot,
  type OtherAssetRecord,
  type PropertyRecord,
  type RecycleBinItem,
  type ReminderRecord,
  type SipAmountChange,
  type SipInstallment,
  type SipPlan,
  type SipStatusChange,
  type UserProfile,
  type ValuationHistory,
  type WealthData,
} from '../types/wealth';

const userDoc = (uid: string) => doc(db, 'users', uid);
const userCol = (uid: string, name: string) => collection(db, 'users', uid, name);

function stripUndefined<T extends Record<string, unknown>>(obj: T): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined && k !== 'id') out[k] = v;
  }
  return out;
}

export function getOrCreateWebDeviceId(): string {
  const key = 'wv_web_device_id';
  let id = localStorage.getItem(key);
  if (!id || !/^web_[a-f0-9]{16}$/.test(id)) {
    const bytes = new Uint8Array(8);
    crypto.getRandomValues(bytes);
    id = `web_${Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')}`;
    localStorage.setItem(key, id);
  }
  return id;
}

export function detectBrowserLabel(): string {
  const ua = navigator.userAgent;
  const browser = ua.includes('Edg/')
    ? 'Edge'
    : ua.includes('Chrome/')
      ? 'Chrome'
      : ua.includes('Firefox/')
        ? 'Firefox'
        : ua.includes('Safari/')
          ? 'Safari'
          : 'Browser';
  const os = ua.includes('Windows')
    ? 'Windows'
    : ua.includes('Mac OS')
      ? 'macOS'
      : ua.includes('Linux')
        ? 'Linux'
        : ua.includes('Android')
          ? 'Android'
          : 'Web';
  return `${browser} on ${os}`;
}

export async function ensureUserProfile(
  uid: string,
  displayName: string,
  email: string
): Promise<void> {
  const ref = userDoc(uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    await setDoc(ref, {
      userId: uid,
      displayName: (displayName || 'WealthVault Owner').slice(0, 100),
      email: (email || '').slice(0, 200),
      baseCurrency: 'INR',
      numberFormat: 'INDIAN',
      dateFormat: 'DD/MM/YYYY',
      financialYearStart: 'APRIL',
      defaultDashboardPeriod: 'THIS_MONTH',
      themeMode: 'SYSTEM',
      sidebarCompact: false,
      dashShowCharts: true,
      dashShowQuickActions: true,
      dashShowRecentActivity: true,
      notifSip: true,
      notifFd: true,
      notifEmi: true,
      notifBills: true,
      notifTax: true,
      notifInvestments: true,
      notifSecurity: true,
      totpEnabled: false,
      totpRecoveryHashes: [],
      totpLastUsedStep: 0,
      totpFailedAttempts: 0,
      totpLockoutUntilMs: 0,
      savingsBalance: 0,
      hideBalances: false,
      aiConsentAccepted: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export function subscribeWealthData(
  uid: string,
  onUpdate: (patch: Partial<WealthData>) => void,
  onError: (err: Error) => void
): () => void {
  const unsubs: Unsubscribe[] = [];

  unsubs.push(
    onSnapshot(
      userDoc(uid),
      (snap) => {
        onUpdate({ profile: snap.exists() ? (snap.data() as UserProfile) : null });
      },
      onError
    )
  );

  const sub = <T extends { id: string }>(colName: string, key: keyof WealthData) => {
    unsubs.push(
      onSnapshot(
        userCol(uid, colName),
        (snap) => {
          const items = snap.docs.map((d) => ({ ...(d.data() as object), id: d.id }) as T);
          onUpdate({ [key]: items } as Partial<WealthData>);
        },
        onError
      )
    );
  };

  sub<PropertyRecord>('properties', 'properties');
  sub<ValuationHistory>('valuationHistory', 'valuationHistory');
  sub<FixedDeposit>('fixedDeposits', 'fixedDeposits');
  sub<InvestmentRecord>('investments', 'investments');
  sub<SipPlan>('sipPlans', 'sipPlans');
  sub<SipInstallment>('sipInstallments', 'sipInstallments');
  sub<SipAmountChange>('sipAmountChanges', 'sipAmountChanges');
  sub<SipStatusChange>('sipStatusHistory', 'sipStatusHistory');
  sub<RecycleBinItem>('recycleBin', 'recycleBin');
  sub<OtherAssetRecord>('otherAssets', 'otherAssets');
  sub<CashTransaction>('transactions', 'transactions');
  sub<LiabilityRecord>('liabilities', 'liabilities');
  sub<DocumentRecord>('documents', 'documents');
  sub<ReminderRecord>('reminders', 'reminders');
  sub<NetWorthSnapshot>('netWorthSnapshots', 'snapshots');
  sub<AuditLog>('auditLogs', 'auditLogs');
  sub<FamilyMember>('familyMembers', 'familyMembers');
  sub<LoginSessionRecord>('loginSessions', 'loginSessions');

  return () => unsubs.forEach((u) => u());
}

export async function logAudit(uid: string, action: string, entityType: string, entitySummary: string) {
  const ref = doc(userCol(uid, 'auditLogs'));
  await setDoc(ref, {
    userId: uid,
    action: action.slice(0, 40),
    entityType: entityType.slice(0, 40),
    entitySummary: entitySummary.slice(0, 240),
    createdAt: serverTimestamp(),
  });
}

export async function recordLoginSession(uid: string, deviceId: string) {
  const ref = doc(userCol(uid, 'loginSessions'), deviceId);
  const snap = await getDoc(ref);
  if (snap.exists()) {
    await updateDoc(ref, {
      deviceName: detectBrowserLabel(),
      platform: 'Web',
      appVersion: '1.0',
      lastActiveIso: todayIso(),
      status: 'ACTIVE',
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(ref, {
      userId: uid,
      deviceId,
      deviceName: detectBrowserLabel(),
      platform: 'Web',
      appVersion: '1.0',
      lastActiveIso: todayIso(),
      status: 'ACTIVE',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function revokeSession(uid: string, sessionId: string) {
  await updateDoc(doc(userCol(uid, 'loginSessions'), sessionId), {
    status: 'REVOKED',
    updatedAt: serverTimestamp(),
  });
  await logAudit(uid, 'SESSION_REVOKED', 'SECURITY', `Revoked app session ${sessionId}`);
}

export async function revokeOtherSessions(uid: string, currentDeviceId: string, sessions: LoginSessionRecord[]) {
  const batch = writeBatch(db);
  let count = 0;
  for (const s of sessions) {
    if (s.id !== currentDeviceId && s.status === 'ACTIVE') {
      batch.update(doc(userCol(uid, 'loginSessions'), s.id), { status: 'REVOKED', updatedAt: serverTimestamp() });
      count++;
    }
  }
  if (count > 0) {
    await batch.commit();
    await logAudit(uid, 'SESSIONS_REVOKED', 'SECURITY', `Revoked ${count} other app session(s)`);
  }
  return count;
}

export async function updateProfile(uid: string, patch: Partial<UserProfile>, summary?: string) {
  const cleaned = stripUndefined(patch as Record<string, unknown>);
  // Web avatars stay in browser localStorage because firestore.rules requires content:// URIs for photoLocalUri
  delete cleaned.photoLocalUri;
  await updateDoc(userDoc(uid), { ...cleaned, updatedAt: serverTimestamp() });
  if (summary) await logAudit(uid, 'UPDATE', 'SETTINGS', summary);
}

// Generic create/update/soft-delete helpers that respect firestore.rules exactly
export async function saveRecord<T extends Record<string, unknown>>(
  uid: string,
  colName: string,
  record: T,
  existingId: string | undefined,
  entityType: string,
  summary: string
): Promise<string> {
  const cleaned = stripUndefined(record);
  if (existingId) {
    await updateDoc(doc(userCol(uid, colName), existingId), {
      ...cleaned,
      updatedAt: serverTimestamp(),
    });
    await logAudit(uid, 'UPDATE', entityType, summary);
    return existingId;
  } else {
    const ref = doc(userCol(uid, colName));
    await setDoc(ref, {
      ...cleaned,
      userId: uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await logAudit(uid, 'CREATE', entityType, summary);
    return ref.id;
  }
}

export async function softDeleteRecord(
  uid: string,
  colName: string,
  record: { id: string } & Record<string, unknown>,
  entityType: string,
  title: string,
  summary: string
) {
  if (!RECOVERABLE_COLLECTIONS.has(colName)) {
    throw new Error(`Collection ${colName} is not recoverable.`);
  }
  const copy: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(record)) {
    if (k === 'id' || k === 'createdAt' || k === 'updatedAt') continue;
    if (v !== undefined) copy[k] = v;
  }
  const batch = writeBatch(db);
  batch.set(doc(userCol(uid, 'recycleBin')), {
    userId: uid,
    entityType,
    originalCollection: colName,
    originalId: record.id,
    title: title.slice(0, 140),
    summary: summary.slice(0, 240),
    payloadJson: JSON.stringify(copy),
    deletedAt: todayIso(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.delete(doc(userCol(uid, colName), record.id));
  await batch.commit();
  await logAudit(uid, 'DELETE', entityType, `Moved to Recycle Bin: ${title}`);
}

export async function restoreFromRecycleBin(uid: string, item: RecycleBinItem) {
  if (!RECOVERABLE_COLLECTIONS.has(item.originalCollection)) {
    throw new Error('Unsupported collection for restore.');
  }
  const payload = JSON.parse(item.payloadJson) as Record<string, unknown>;
  delete payload.id;
  const batch = writeBatch(db);
  batch.set(doc(userCol(uid, item.originalCollection), item.originalId), {
    ...payload,
    userId: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.delete(doc(userCol(uid, 'recycleBin'), item.id));
  await batch.commit();
  await logAudit(uid, 'RESTORE', item.entityType, `Restored ${item.title}`);
}

export async function deleteRecycleBinItemForever(uid: string, item: RecycleBinItem) {
  await deleteDoc(doc(userCol(uid, 'recycleBin'), item.id));
  await logAudit(uid, 'PURGE', item.entityType, `Permanently deleted ${item.title}`);
}

// --- SIP Specific Operations ---
export async function saveSipPlanWithSchedule(
  uid: string,
  planInput: Omit<SipPlan, 'id' | 'userId'>,
  existingId?: string,
  existingInstallments: SipInstallment[] = [],
  amountChanges: SipAmountChange[] = []
) {
  const ref = existingId ? doc(userCol(uid, 'sipPlans'), existingId) : doc(userCol(uid, 'sipPlans'));
  const sipId = ref.id;
  const cleaned = stripUndefined(planInput as Record<string, unknown>);
  if (existingId) {
    await updateDoc(ref, { ...cleaned, updatedAt: serverTimestamp() });
    await logAudit(uid, 'UPDATE', 'SIP', `Updated SIP: ${planInput.name}`);
  } else {
    await setDoc(ref, {
      ...cleaned,
      userId: uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await logAudit(uid, 'CREATE', 'SIP', `Created SIP: ${planInput.name}`);
  }

  // Generate deterministic schedule without overwriting already-existing installments
  const specs = generateSipSchedule({ ...planInput, userId: uid }, sipId, amountChanges);
  const existingIds = new Set(existingInstallments.filter((i) => i.sipId === sipId).map((i) => i.id));
  const batch = writeBatch(db);
  let created = 0;
  for (const spec of specs) {
    if (!existingIds.has(spec.docId)) {
      batch.set(doc(userCol(uid, 'sipInstallments'), spec.docId), {
        userId: uid,
        sipId,
        sipName: planInput.name.slice(0, 140),
        monthKey: spec.monthKey,
        dueDate: spec.dueDate,
        amount: spec.amount,
        status: spec.status,
        installmentNumber: spec.installmentNumber,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      created++;
    }
  }
  if (created > 0) await batch.commit();
}

export async function updateSipStatus(
  uid: string,
  plan: SipPlan,
  newStatus: SipPlan['status'],
  effectiveDate: string,
  reason: string
) {
  const batch = writeBatch(db);
  const patch: Record<string, unknown> = { status: newStatus, updatedAt: serverTimestamp() };
  if (newStatus === 'CANCELLED') {
    patch.cancelDate = effectiveDate;
    patch.cancelReason = reason.slice(0, 400);
  }
  batch.update(doc(userCol(uid, 'sipPlans'), plan.id), patch);
  batch.set(doc(userCol(uid, 'sipStatusHistory')), {
    userId: uid,
    sipId: plan.id,
    previousStatus: plan.status,
    newStatus,
    effectiveDate,
    reason: reason.slice(0, 400),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
  await logAudit(uid, 'SIP_STATUS', 'SIP', `${plan.name}: ${plan.status} → ${newStatus}`);
}

export async function updateSipInstallment(
  uid: string,
  inst: SipInstallment,
  status: SipInstallment['status'],
  paidDate: string,
  actualAmountPaid: number | null,
  txnRef: string,
  note: string
) {
  await updateDoc(doc(userCol(uid, 'sipInstallments'), inst.id), {
    status,
    paidDate: status === 'PAID' ? paidDate || todayIso() : inst.paidDate || '',
    actualAmountPaid: status === 'PAID' ? roundMoney(actualAmountPaid ?? inst.amount) : null,
    txnRef: txnRef.slice(0, 120),
    note: note.slice(0, 400),
    updatedAt: serverTimestamp(),
  });
  await logAudit(uid, 'SIP_INSTALLMENT', 'SIP', `${inst.sipName || 'SIP'} (${inst.dueDate}) → ${status}`);
}

export async function changeSipAmount(
  uid: string,
  plan: SipPlan,
  newAmount: number,
  effectiveMonth: string,
  note: string,
  installments: SipInstallment[]
) {
  const batch = writeBatch(db);
  batch.update(doc(userCol(uid, 'sipPlans'), plan.id), {
    monthlyAmount: roundMoney(newAmount),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(userCol(uid, 'sipAmountChanges')), {
    userId: uid,
    sipId: plan.id,
    previousAmount: plan.monthlyAmount,
    newAmount: roundMoney(newAmount),
    effectiveMonth,
    note: note.slice(0, 400),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  // Update future unpaid installments from effectiveMonth onwards
  for (const inst of installments) {
    if (
      inst.sipId === plan.id &&
      inst.monthKey >= effectiveMonth &&
      (inst.status === 'SCHEDULED' || inst.status === 'UPCOMING' || inst.status === 'DUE')
    ) {
      batch.update(doc(userCol(uid, 'sipInstallments'), inst.id), {
        amount: roundMoney(newAmount),
        updatedAt: serverTimestamp(),
      });
    }
  }
  await batch.commit();
  await logAudit(uid, 'SIP_AMOUNT', 'SIP', `${plan.name}: amount changed to ${newAmount}`);
}

export async function deleteSipPlan(
  uid: string,
  plan: SipPlan,
  deleteHistory: boolean,
  data: WealthData
) {
  const copy: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(plan)) {
    if (k === 'id' || k === 'createdAt' || k === 'updatedAt') continue;
    if (v !== undefined) copy[k] = v;
  }

  const batch = writeBatch(db);
  batch.set(doc(userCol(uid, 'recycleBin')), {
    userId: uid,
    entityType: 'SIP',
    originalCollection: 'sipPlans',
    originalId: plan.id,
    title: plan.name.slice(0, 140),
    summary: `${plan.provider || 'SIP'} • ${plan.frequency} • ${deleteHistory ? 'History purged' : 'History kept'}`.slice(0, 240),
    payloadJson: JSON.stringify(copy),
    deletedAt: todayIso(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.delete(doc(userCol(uid, 'sipPlans'), plan.id));

  if (deleteHistory) {
    data.sipInstallments.filter((i) => i.sipId === plan.id).forEach((i) => batch.delete(doc(userCol(uid, 'sipInstallments'), i.id)));
    data.sipAmountChanges.filter((c) => c.sipId === plan.id).forEach((c) => batch.delete(doc(userCol(uid, 'sipAmountChanges'), c.id)));
    data.sipStatusHistory.filter((h) => h.sipId === plan.id).forEach((h) => batch.delete(doc(userCol(uid, 'sipStatusHistory'), h.id)));
  }

  await batch.commit();
  await logAudit(
    uid,
    'DELETE',
    'SIP',
    `Deleted SIP ${plan.name} (${deleteHistory ? 'including history' : 'kept paid history'})`
  );
}

export async function saveNetWorthSnapshot(uid: string, metrics: {
  totalAssets: number;
  totalLiabilities: number;
  netWorth: number;
  totalPropertyValue: number;
  totalFdValue: number;
  totalInvestmentValue: number;
  savingsBalance: number;
  totalOtherAssets: number;
}) {
  const mk = currentMonthKey();
  const ref = doc(userCol(uid, 'netWorthSnapshots'), mk);
  const snap = await getDoc(ref);
  const payload = {
    userId: uid,
    monthKey: mk,
    totalAssets: metrics.totalAssets,
    totalLiabilities: metrics.totalLiabilities,
    netWorth: metrics.netWorth,
    propertyTotal: metrics.totalPropertyValue,
    fdTotal: metrics.totalFdValue,
    investmentTotal: metrics.totalInvestmentValue,
    savingsTotal: metrics.savingsBalance,
    otherAssetsTotal: metrics.totalOtherAssets,
    updatedAt: serverTimestamp(),
  };
  if (snap.exists()) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
  }
}

export function buildExportBackupJson(data: WealthData): string {
  // Never export plaintext TOTP secrets or recovery hashes in JSON backups
  const safeProfile = data.profile
    ? { ...data.profile, totpRecoveryHashes: undefined }
    : null;
  return JSON.stringify(
    {
      exportedAt: new Date().toISOString(),
      app: 'WealthVault Web',
      profile: safeProfile,
      properties: data.properties,
      valuationHistory: data.valuationHistory,
      fixedDeposits: data.fixedDeposits,
      investments: data.investments,
      sipPlans: data.sipPlans,
      sipInstallments: data.sipInstallments,
      sipAmountChanges: data.sipAmountChanges,
      sipStatusHistory: data.sipStatusHistory,
      otherAssets: data.otherAssets,
      transactions: data.transactions,
      liabilities: data.liabilities,
      documents: data.documents,
      reminders: data.reminders,
      snapshots: data.snapshots,
      familyMembers: data.familyMembers,
    },
    null,
    2
  );
}

export async function deleteAllUserData(uid: string) {
  const collections = [
    'loginSessions',
    'properties',
    'valuationHistory',
    'fixedDeposits',
    'fdRenewals',
    'investments',
    'investmentTxns',
    'sipPlans',
    'sipInstallments',
    'sipAmountChanges',
    'sipStatusHistory',
    'recycleBin',
    'otherAssets',
    'transactions',
    'liabilities',
    'loanRepayments',
    'documents',
    'reminders',
    'netWorthSnapshots',
    'auditLogs',
    'familyMembers',
  ];
  for (const name of collections) {
    const snap = await getDocs(userCol(uid, name));
    const batch = writeBatch(db);
    let count = 0;
    for (const d of snap.docs) {
      batch.delete(d.ref);
      count++;
      if (count >= 400) break;
    }
    if (count > 0) await batch.commit();
  }
  await deleteDoc(userDoc(uid));
}
