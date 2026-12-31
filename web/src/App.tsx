import React, { useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, signInWithPopup, signOut, type User } from 'firebase/auth';
import { auth, googleProvider } from './lib/firebase';
import {
  changeSipAmount,
  deleteAllUserData,
  deleteRecycleBinItemForever,
  deleteSipPlan,
  ensureUserProfile,
  getOrCreateWebDeviceId,
  recordLoginSession,
  restoreFromRecycleBin,
  revokeOtherSessions,
  revokeSession,
  saveNetWorthSnapshot,
  saveRecord,
  saveSipPlanWithSchedule,
  softDeleteRecord,
  subscribeWealthData,
  updateProfile,
  updateSipInstallment,
  updateSipStatus,
} from './lib/repository';
import { deriveMetrics } from './lib/calculators';
import { clearLocalTotpSecret } from './lib/totp';
import { daysFromToday } from './lib/formatters';
import {
  EMPTY_WEALTH_DATA,
  type CashTransaction,
  type DashboardPeriod,
  type FixedDeposit,
  type InvestmentRecord,
  type LiabilityRecord,
  type NavTab,
  type OtherAssetRecord,
  type PortfolioSubTab,
  type PropertyRecord,
  type ReminderRecord,
  type SipPlan,
  type WealthData,
} from './types/wealth';
import { Layout } from './components/Layout';
import { SignInView } from './components/SignInView';
import { TotpVerifyView } from './components/TotpVerifyView';
import { GlobalSearchModal } from './components/GlobalSearchModal';
import { DashboardView } from './views/DashboardView';
import { PortfolioView } from './views/PortfolioView';
import { CashFlowView } from './views/CashFlowView';
import { VaultView } from './views/VaultView';
import { SettingsView } from './views/SettingsView';
import {
  DocumentModal,
  FamilyMemberModal,
  FixedDepositModal,
  InvestmentModal,
  LiabilityModal,
  OtherAssetModal,
  PropertyModal,
  ReminderModal,
  SipModal,
  TransactionModal,
} from './views/RecordModals';

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [authBusy, setAuthBusy] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const [data, setData] = useState<WealthData>(EMPTY_WEALTH_DATA);
  const [totpVerifiedUid, setTotpVerifiedUid] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<NavTab>('dashboard');
  const [portfolioSubTab, setPortfolioSubTab] = useState<PortfolioSubTab>('properties');
  const [period, setPeriod] = useState<DashboardPeriod>('THIS_MONTH');
  const [customStart, setCustomStart] = useState('');
  const [customEnd, setCustomEnd] = useState('');
  const [searchOpen, setSearchOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [avatarDataUrl, setAvatarDataUrl] = useState<string | null>(null);

  const deviceId = useMemo(() => getOrCreateWebDeviceId(), []);
  const snapSavedRef = useRef<string>('');

  // Modal state
  const [propModal, setPropModal] = useState<{ open: boolean; item?: PropertyRecord | null }>({ open: false });
  const [fdModal, setFdModal] = useState<{ open: boolean; item?: FixedDeposit | null }>({ open: false });
  const [invModal, setInvModal] = useState<{ open: boolean; item?: InvestmentRecord | null }>({ open: false });
  const [sipModal, setSipModal] = useState<{ open: boolean; item?: SipPlan | null }>({ open: false });
  const [loanModal, setLoanModal] = useState<{ open: boolean; item?: LiabilityRecord | null }>({ open: false });
  const [otherModal, setOtherModal] = useState<{ open: boolean; item?: OtherAssetRecord | null }>({ open: false });
  const [txnModal, setTxnModal] = useState<{ open: boolean; type: 'INCOME' | 'EXPENSE' | 'TRANSFER'; item?: CashTransaction | null }>({
    open: false,
    type: 'EXPENSE',
  });
  const [remModal, setRemModal] = useState<{ open: boolean; item?: ReminderRecord | null }>({ open: false });
  const [docModal, setDocModal] = useState(false);
  const [famModal, setFamModal] = useState(false);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast((cur) => (cur === msg ? null : cur)), 3200);
  };

  // Auth listener
  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (u) => {
      setUser(u);
      setAuthReady(true);
      if (!u) {
        setData(EMPTY_WEALTH_DATA);
        setTotpVerifiedUid(null);
        setAvatarDataUrl(null);
        return;
      }
      setAvatarDataUrl(localStorage.getItem(`wv_avatar_${u.uid}`));
      try {
        await ensureUserProfile(u.uid, u.displayName || 'WealthVault Owner', u.email || '');
        await recordLoginSession(u.uid, deviceId);
      } catch (e) {
        showToast(`Sync setup note: ${(e as Error).message}`);
      }
    });
    return unsub;
  }, [deviceId]);

  // Firestore real-time subscription
  useEffect(() => {
    if (!user) return;
    const unsub = subscribeWealthData(
      user.uid,
      (patch) => {
        setData((prev) => ({ ...prev, ...patch }));
      },
      (err) => showToast(`Firestore error: ${err.message}`)
    );
    return unsub;
  }, [user]);

  // Apply default dashboard period from profile once loaded
  useEffect(() => {
    if (data.profile?.defaultDashboardPeriod && data.profile.defaultDashboardPeriod !== 'CUSTOM') {
      setPeriod(data.profile.defaultDashboardPeriod);
    }
  }, [data.profile?.defaultDashboardPeriod]);

  // Apply live theme mode
  useEffect(() => {
    const mode = data.profile?.themeMode || 'SYSTEM';
    const root = document.documentElement;
    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
    if (mode === 'DARK' || (mode === 'SYSTEM' && prefersDark)) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [data.profile?.themeMode]);

  // Save monthly Net Worth Snapshot once when profile & assets load
  useEffect(() => {
    if (!user || !data.profile) return;
    const m = deriveMetrics(data, period, customStart, customEnd);
    const sig = `${user.uid}_${Math.round(m.netWorth)}_${Math.round(m.totalAssets)}_${Math.round(m.totalLiabilities)}`;
    if (sig === snapSavedRef.current) return;
    snapSavedRef.current = sig;
    saveNetWorthSnapshot(user.uid, m).catch(() => {});
  }, [user, data, period, customStart, customEnd]);

  // Ctrl+K global search
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setSearchOpen((v) => !v);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  const handleSignIn = async () => {
    setAuthBusy(true);
    setAuthError(null);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (e) {
      const msg = (e as Error).message || 'Sign-in cancelled or failed.';
      setAuthError(
        msg.includes('unauthorized-domain')
          ? 'Add this domain under Firebase Console → Authentication → Settings → Authorized domains.'
          : msg
      );
    } finally {
      setAuthBusy(false);
    }
  };

  const handleSignOut = async () => {
    await signOut(auth);
    setTotpVerifiedUid(null);
  };

  const navigate = (tab: NavTab, sub?: PortfolioSubTab) => {
    setActiveTab(tab);
    if (sub) setPortfolioSubTab(sub);
  };

  const fmt = {
    currency: (data.profile?.baseCurrency || 'INR') as 'INR' | 'USD' | 'EUR',
    numberFormat: (data.profile?.numberFormat || 'INDIAN') as 'INDIAN' | 'INTL',
    hide: !!data.profile?.hideBalances,
  };

  if (!authReady) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-navy-950 text-sm text-blue-100">
        Loading WealthVault...
      </div>
    );
  }

  if (!user) {
    return <SignInView busy={authBusy} error={authError} onSignIn={handleSignIn} />;
  }

  if (data.profile?.totpEnabled && totpVerifiedUid !== user.uid) {
    return (
      <TotpVerifyView
        uid={user.uid}
        profile={data.profile}
        onVerified={() => setTotpVerifiedUid(user.uid)}
        onRecordMetadata={async (patch, summary) => {
          await updateProfile(user.uid, patch, summary);
        }}
        onSignOut={handleSignOut}
      />
    );
  }

  const overdueCount = data.reminders.filter((r) => !r.completed && (daysFromToday(r.dueDate) ?? 1) < 0).length;

  return (
    <>
      <Layout
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        compact={!!data.profile?.sidebarCompact}
        hideBalances={fmt.hide}
        onToggleHideBalances={() => updateProfile(user.uid, { hideBalances: !fmt.hide })}
        overdueCount={overdueCount}
        onOpenSearch={() => setSearchOpen(true)}
        displayName={data.profile?.displayName || user.displayName || 'Owner'}
        email={user.email || ''}
        avatarDataUrl={avatarDataUrl}
      >
        {activeTab === 'dashboard' && (
          <DashboardView
            data={data}
            period={period}
            customStart={customStart}
            customEnd={customEnd}
            onChangePeriod={(p, s, e) => {
              setPeriod(p);
              if (s !== undefined) setCustomStart(s);
              if (e !== undefined) setCustomEnd(e);
            }}
            fmt={fmt}
            avatarDataUrl={avatarDataUrl}
            onNavigate={navigate}
            onOpenQuickAction={(type) => {
              if (type === 'income') setTxnModal({ open: true, type: 'INCOME', item: null });
              else if (type === 'expense') setTxnModal({ open: true, type: 'EXPENSE', item: null });
              else if (type === 'sip') setSipModal({ open: true, item: null });
              else if (type === 'fd') setFdModal({ open: true, item: null });
              else if (type === 'investment') setInvModal({ open: true, item: null });
              else if (type === 'property') setPropModal({ open: true, item: null });
              else if (type === 'loan') setLoanModal({ open: true, item: null });
            }}
          />
        )}

        {activeTab === 'portfolio' && (
          <PortfolioView
            data={data}
            subTab={portfolioSubTab}
            onSelectSubTab={setPortfolioSubTab}
            fmt={fmt}
            dateFormat={data.profile?.dateFormat}
            onAddTxn={(t) => setTxnModal({ open: true, type: t, item: null })}
            onEditTxn={(t) => setTxnModal({ open: true, type: t.txnType, item: t })}
            onDeleteTxn={async (t) => {
              await softDeleteRecord(user.uid, 'transactions', t as unknown as { id: string } & Record<string, unknown>, t.txnType, t.description || t.category, `${t.txnType} • ${t.txnDate}`);
              showToast('Moved transaction to Recycle Bin.');
            }}
            onAddProperty={() => setPropModal({ open: true, item: null })}
            onEditProperty={(p) => setPropModal({ open: true, item: p })}
            onDeleteProperty={async (p) => {
              await softDeleteRecord(user.uid, 'properties', p as unknown as { id: string } & Record<string, unknown>, 'PROPERTY', p.name, p.city);
              showToast('Moved property to Recycle Bin.');
            }}
            onAddFd={() => setFdModal({ open: true, item: null })}
            onEditFd={(f) => setFdModal({ open: true, item: f })}
            onDeleteFd={async (f) => {
              await softDeleteRecord(user.uid, 'fixedDeposits', f as unknown as { id: string } & Record<string, unknown>, 'FD', f.bankName, f.referenceNo);
              showToast('Moved FD to Recycle Bin.');
            }}
            onAddInvestment={() => setInvModal({ open: true, item: null })}
            onEditInvestment={(i) => setInvModal({ open: true, item: i })}
            onDeleteInvestment={async (i) => {
              await softDeleteRecord(user.uid, 'investments', i as unknown as { id: string } & Record<string, unknown>, 'INVESTMENT', i.name, i.provider);
              showToast('Moved investment to Recycle Bin.');
            }}
            onAddOther={() => setOtherModal({ open: true, item: null })}
            onEditOther={(o) => setOtherModal({ open: true, item: o })}
            onDeleteOther={async (o) => {
              await softDeleteRecord(user.uid, 'otherAssets', o as unknown as { id: string } & Record<string, unknown>, 'OTHER_ASSET', o.name, o.category);
              showToast('Moved asset to Recycle Bin.');
            }}
            onAddLoan={() => setLoanModal({ open: true, item: null })}
            onEditLoan={(l) => setLoanModal({ open: true, item: l })}
            onDeleteLoan={async (l) => {
              await softDeleteRecord(user.uid, 'liabilities', l as unknown as { id: string } & Record<string, unknown>, 'LIABILITY', l.name, l.lender);
              showToast('Moved loan to Recycle Bin.');
            }}
            onUpdateSavings={async (balance) => {
              await updateProfile(user.uid, { savingsBalance: balance }, 'Updated savings balance');
              showToast('Savings balance updated.');
            }}
            onAddSip={() => setSipModal({ open: true, item: null })}
            onEditSip={(p) => setSipModal({ open: true, item: p })}
            onChangeSipStatus={async (plan, target, effDate, reason) => {
              await updateSipStatus(user.uid, plan, target, effDate, reason);
              showToast(`${plan.name} marked ${target}.`);
            }}
            onUpdateSipInstallment={async (inst, status, paidDate, actualAmountPaid, txnRef, note) => {
              await updateSipInstallment(user.uid, inst, status, paidDate, actualAmountPaid, txnRef, note);
              showToast('Installment updated.');
            }}
            onChangeSipAmount={async (plan, newAmount, effMonth, note) => {
              await changeSipAmount(user.uid, plan, newAmount, effMonth, note, data.sipInstallments);
              showToast('SIP amount updated.');
            }}
            onUpdateSipValuation={async (plan, val) => {
              await saveRecord(user.uid, 'sipPlans', { ...plan, currentValue: val }, plan.id, 'SIP', `Updated valuation: ${plan.name}`);
              showToast('SIP valuation updated.');
            }}
            onDeleteSip={async (plan, deleteHistory) => {
              await deleteSipPlan(user.uid, plan, deleteHistory, data);
              showToast(deleteHistory ? 'SIP moved to Recycle Bin & history purged.' : 'SIP moved to Recycle Bin (history kept).');
            }}
          />
        )}

        {activeTab === 'cashflow' && (
          <CashFlowView
            data={data}
            fmt={fmt}
            dateFormat={data.profile?.dateFormat}
            onAddTxn={(t) => setTxnModal({ open: true, type: t, item: null })}
            onEditTxn={(t) => setTxnModal({ open: true, type: t.txnType, item: t })}
            onDeleteTxn={async (t) => {
              await softDeleteRecord(user.uid, 'transactions', t as unknown as { id: string } & Record<string, unknown>, t.txnType, t.description || t.category, t.txnDate);
              showToast('Moved transaction to Recycle Bin.');
            }}
          />
        )}

        {activeTab === 'vault' && (
          <VaultView
            data={data}
            fmt={fmt}
            dateFormat={data.profile?.dateFormat}
            onAddReminder={() => setRemModal({ open: true, item: null })}
            onEditReminder={(r) => setRemModal({ open: true, item: r })}
            onToggleReminder={async (r) => {
              await saveRecord(user.uid, 'reminders', { ...r, completed: !r.completed }, r.id, 'REMINDER', `Toggled ${r.title}`);
            }}
            onSnoozeReminder={async (r, newDate) => {
              await saveRecord(user.uid, 'reminders', { ...r, dueDate: newDate }, r.id, 'REMINDER', `Snoozed ${r.title} to ${newDate}`);
              showToast('Reminder snoozed (not marked paid).');
            }}
            onDeleteReminder={async (r) => {
              await softDeleteRecord(user.uid, 'reminders', r as unknown as { id: string } & Record<string, unknown>, 'REMINDER', r.title, r.dueDate);
              showToast('Moved reminder to Recycle Bin.');
            }}
            onAddDocument={() => setDocModal(true)}
            onDeleteDocument={async (d) => {
              await softDeleteRecord(user.uid, 'documents', d as unknown as { id: string } & Record<string, unknown>, 'DOCUMENT', d.title, d.fileName);
              showToast('Moved document metadata to Recycle Bin.');
            }}
            onAddFamily={() => setFamModal(true)}
            onDeleteFamily={async (f) => {
              await softDeleteRecord(user.uid, 'familyMembers', f as unknown as { id: string } & Record<string, unknown>, 'FAMILY', f.name, f.relationship);
              showToast('Moved contact to Recycle Bin.');
            }}
            onRestoreBinItem={async (item) => {
              await restoreFromRecycleBin(user.uid, item);
              showToast(`Restored ${item.title}.`);
            }}
            onPurgeBinItem={async (item) => {
              await deleteRecycleBinItemForever(user.uid, item);
              showToast(`Permanently deleted ${item.title}.`);
            }}
            onOpenSettings={() => setActiveTab('settings')}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsView
            uid={user.uid}
            data={data}
            currentDeviceId={deviceId}
            authEmail={user.email || ''}
            onUpdateProfile={async (patch, summary) => {
              await updateProfile(user.uid, patch, summary);
              if (summary) showToast(summary);
            }}
            onRevokeSession={async (sid) => {
              await revokeSession(user.uid, sid);
              showToast('Session revoked.');
            }}
            onRevokeOthers={async () => {
              const count = await revokeOtherSessions(user.uid, deviceId, data.loginSessions);
              showToast(count ? `Revoked ${count} other session(s).` : 'No other active sessions.');
            }}
            onSignOut={handleSignOut}
            onDeleteAllData={async () => {
              await deleteAllUserData(user.uid);
              clearLocalTotpSecret(user.uid);
              await handleSignOut();
            }}
            avatarDataUrl={avatarDataUrl}
            onAvatarChange={(url) => {
              if (url) localStorage.setItem(`wv_avatar_${user.uid}`, url);
              else localStorage.removeItem(`wv_avatar_${user.uid}`);
              setAvatarDataUrl(url);
            }}
            onToast={showToast}
          />
        )}
      </Layout>

      {/* Modals */}
      <GlobalSearchModal open={searchOpen} onClose={() => setSearchOpen(false)} data={data} fmt={fmt} onNavigate={navigate} />

      {propModal.open && (
        <PropertyModal
          open
          initial={propModal.item}
          onClose={() => setPropModal({ open: false })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'properties', rec as Record<string, unknown>, id, 'PROPERTY', `${id ? 'Updated' : 'Added'} property: ${rec.name}`);
            showToast('Property saved.');
          }}
        />
      )}
      {fdModal.open && (
        <FixedDepositModal
          open
          initial={fdModal.item}
          onClose={() => setFdModal({ open: false })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'fixedDeposits', rec as Record<string, unknown>, id, 'FD', `${id ? 'Updated' : 'Added'} FD: ${rec.bankName}`);
            showToast('Fixed deposit saved.');
          }}
        />
      )}
      {invModal.open && (
        <InvestmentModal
          open
          initial={invModal.item}
          onClose={() => setInvModal({ open: false })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'investments', rec as Record<string, unknown>, id, 'INVESTMENT', `${id ? 'Updated' : 'Added'} investment: ${rec.name}`);
            showToast('Investment saved.');
          }}
        />
      )}
      {sipModal.open && (
        <SipModal
          open
          initial={sipModal.item}
          onClose={() => setSipModal({ open: false })}
          onSave={async (rec, id) => {
            await saveSipPlanWithSchedule(user.uid, rec, id, data.sipInstallments, data.sipAmountChanges.filter((c) => c.sipId === id));
            showToast('SIP plan saved.');
          }}
        />
      )}
      {loanModal.open && (
        <LiabilityModal
          open
          initial={loanModal.item}
          onClose={() => setLoanModal({ open: false })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'liabilities', rec as Record<string, unknown>, id, 'LIABILITY', `${id ? 'Updated' : 'Added'} loan: ${rec.name}`);
            showToast('Loan saved.');
          }}
        />
      )}
      {otherModal.open && (
        <OtherAssetModal
          open
          initial={otherModal.item}
          onClose={() => setOtherModal({ open: false })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'otherAssets', rec as Record<string, unknown>, id, 'OTHER_ASSET', `${id ? 'Updated' : 'Added'} asset: ${rec.name}`);
            showToast('Asset saved.');
          }}
        />
      )}
      {txnModal.open && (
        <TransactionModal
          open
          defaultType={txnModal.type}
          initial={txnModal.item}
          onClose={() => setTxnModal({ open: false, type: 'EXPENSE' })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'transactions', rec as Record<string, unknown>, id, rec.txnType, `${id ? 'Updated' : 'Added'} ${rec.txnType}: ${rec.description || rec.category}`);
            showToast('Transaction saved.');
          }}
        />
      )}
      {remModal.open && (
        <ReminderModal
          open
          initial={remModal.item}
          onClose={() => setRemModal({ open: false })}
          onSave={async (rec, id) => {
            await saveRecord(user.uid, 'reminders', rec as Record<string, unknown>, id, 'REMINDER', `${id ? 'Updated' : 'Added'} reminder: ${rec.title}`);
            showToast('Reminder saved.');
          }}
        />
      )}
      {docModal && (
        <DocumentModal
          open
          onClose={() => setDocModal(false)}
          onSave={async (rec) => {
            await saveRecord(user.uid, 'documents', rec as Record<string, unknown>, undefined, 'DOCUMENT', `Added document metadata: ${rec.title}`);
            showToast('Document metadata saved.');
          }}
        />
      )}
      {famModal && (
        <FamilyMemberModal
          open
          onClose={() => setFamModal(false)}
          onSave={async (rec) => {
            await saveRecord(user.uid, 'familyMembers', rec as Record<string, unknown>, undefined, 'FAMILY', `Added contact: ${rec.name}`);
            showToast('Family contact saved.');
          }}
        />
      )}

      {/* Toast */}
      {toast && (
        <div className="no-print fixed bottom-5 right-5 z-50 rounded-xl bg-navy-900 px-4 py-2.5 text-xs font-medium text-white shadow-lg dark:bg-blue-600">
          {toast}
        </div>
      )}
    </>
  );
}
