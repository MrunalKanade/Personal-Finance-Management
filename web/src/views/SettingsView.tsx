import React, { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import {
  Check,
  Copy,
  Download,
  ExternalLink,
  LogOut,
  ShieldCheck,
  Trash2,
} from 'lucide-react';
import {
  WealthConstants,
  type DashboardPeriod,
  type UserProfile,
  type WealthData,
} from '../types/wealth';
import {
  buildOtpAuthUri,
  clearLocalTotpSecret,
  findMatchingRecoveryHash,
  formatSecretForDisplay,
  generateRecoveryCodes,
  generateSecretBase32,
  getLocalTotpSecret,
  hashRecoveryCode,
  saveLocalTotpSecret,
  verifyTotpCode,
} from '../lib/totp';
import { buildExportBackupJson } from '../lib/repository';
import { isoToDisplay, todayIso } from '../lib/formatters';
import { Field, Modal, SectionHeader, StatusPill, VaultCard, btnDanger, btnPrimary, btnSecondary, inputCls } from '../components/Ui';

type SettingsCat = 'profile' | 'account' | 'security' | 'appearance' | 'financial' | 'notifications' | 'data';

export function SettingsView({
  uid,
  data,
  currentDeviceId,
  authEmail,
  onUpdateProfile,
  onRevokeSession,
  onRevokeOthers,
  onSignOut,
  onDeleteAllData,
  onAvatarChange,
  avatarDataUrl,
  onToast,
}: {
  uid: string;
  data: WealthData;
  currentDeviceId: string;
  authEmail: string;
  onUpdateProfile: (patch: Partial<UserProfile>, summary?: string) => Promise<void>;
  onRevokeSession: (sessionId: string) => Promise<void>;
  onRevokeOthers: () => Promise<void>;
  onSignOut: () => void;
  onDeleteAllData: () => Promise<void>;
  onAvatarChange: (dataUrl: string | null) => void;
  avatarDataUrl?: string | null;
  onToast: (msg: string) => void;
}) {
  const profile = data.profile;
  const [cat, setCat] = useState<SettingsCat>('profile');
  const [displayName, setDisplayName] = useState(profile?.displayName || '');
  const [phoneNumber, setPhoneNumber] = useState(profile?.phoneNumber || '');
  const [dateOfBirth, setDateOfBirth] = useState(profile?.dateOfBirth || '');
  const [address, setAddress] = useState(profile?.address || '');
  const [country, setCountry] = useState(profile?.country || 'India');

  // TOTP enrollment / management state
  const [showTotpModal, setShowTotpModal] = useState(false);
  const [enrollSecret, setEnrollSecret] = useState('');
  const [qrUrl, setQrUrl] = useState('');
  const [totpCode, setTotpCode] = useState('');
  const [recoveryPlain, setRecoveryPlain] = useState<string[]>([]);
  const [savedChecked, setSavedChecked] = useState(false);
  const [totpErr, setTotpErr] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);
  const [deleteConfirm, setDeleteConfirm] = useState(false);
  const [deletePhrase, setDeletePhrase] = useState('');

  useEffect(() => {
    if (!showTotpModal || profile?.totpEnabled || !enrollSecret) return;
    const uri = buildOtpAuthUri(authEmail || profile?.email || 'owner', enrollSecret);
    QRCode.toDataURL(uri, { width: 200, margin: 1 })
      .then(setQrUrl)
      .catch(() => setQrUrl(''));
  }, [showTotpModal, enrollSecret, authEmail, profile?.email, profile?.totpEnabled]);

  const openTotpSetup = () => {
    setTotpErr(null);
    setTotpCode('');
    setRecoveryPlain([]);
    setSavedChecked(false);
    if (!profile?.totpEnabled) {
      setEnrollSecret(generateSecretBase32());
    }
    setShowTotpModal(true);
  };

  const handleEnableTotp = async () => {
    setTotpErr(null);
    const res = await verifyTotpCode(enrollSecret, totpCode, 0);
    if (!res.valid) {
      setTotpErr('Enter a valid 6-digit code from your authenticator app to confirm setup.');
      return;
    }
    const codes = generateRecoveryCodes(8);
    const hashes = await Promise.all(codes.map(hashRecoveryCode));
    saveLocalTotpSecret(uid, enrollSecret);
    await onUpdateProfile(
      {
        totpEnabled: true,
        totpRecoveryHashes: hashes,
        totpLastUsedStep: res.matchedStep || 0,
        totpFailedAttempts: 0,
        totpLockoutUntilMs: 0,
        totpEnrolledAt: todayIso(),
      },
      'Enabled TOTP two-factor lock'
    );
    setRecoveryPlain(codes);
    setTotpCode('');
  };

  const handleDisableTotp = async () => {
    setTotpErr(null);
    const localSecret = getLocalTotpSecret(uid);
    let ok = false;
    if (localSecret) {
      const check = await verifyTotpCode(localSecret, totpCode, profile?.totpLastUsedStep || 0);
      ok = check.valid;
    }
    if (!ok) {
      const matched = await findMatchingRecoveryHash(totpCode, profile?.totpRecoveryHashes || []);
      ok = !!matched;
    }
    if (!ok) {
      setTotpErr('Enter a valid authenticator code or recovery code to disable 2FA.');
      return;
    }
    clearLocalTotpSecret(uid);
    await onUpdateProfile(
      {
        totpEnabled: false,
        totpRecoveryHashes: [],
        totpLastUsedStep: 0,
        totpFailedAttempts: 0,
        totpLockoutUntilMs: 0,
        totpEnrolledAt: '',
      },
      'Disabled TOTP two-factor lock'
    );
    setShowTotpModal(false);
    onToast('Two-factor authentication disabled.');
  };

  const handleExportJson = () => {
    const json = buildExportBackupJson(data);
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `wealthvault_backup_${todayIso()}.json`;
    a.click();
    URL.revokeObjectURL(url);
    onToast('JSON backup downloaded (TOTP secrets excluded).');
  };

  const cats: Array<{ id: SettingsCat; label: string }> = [
    { id: 'profile', label: 'Profile' },
    { id: 'account', label: 'Account' },
    { id: 'security', label: 'Security & 2FA' },
    { id: 'appearance', label: 'Appearance' },
    { id: 'financial', label: 'Financial' },
    { id: 'notifications', label: 'Notifications' },
    { id: 'data', label: 'Data & Privacy' },
  ];

  const Toggle = ({
    label,
    sub,
    checked,
    onChange,
  }: {
    label: string;
    sub: string;
    checked: boolean;
    onChange: (val: boolean) => void;
  }) => (
    <label className="flex cursor-pointer items-center justify-between gap-4 border-b border-slate-100 py-2.5 last:border-0 dark:border-vault-borderDark">
      <div>
        <div className="text-sm font-medium text-slate-900 dark:text-white">{label}</div>
        <div className="text-xs text-slate-500">{sub}</div>
      </div>
      <input
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="h-4 w-4 accent-navy-900 dark:accent-blue-500"
      />
    </label>
  );

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap gap-2">
        {cats.map((c) => (
          <button
            key={c.id}
            type="button"
            onClick={() => setCat(c.id)}
            className={`rounded-xl px-3.5 py-2 text-xs font-semibold ${
              cat === c.id
                ? 'bg-navy-900 text-white dark:bg-blue-600'
                : 'border border-vault-border bg-white text-slate-600 dark:border-vault-borderDark dark:bg-vault-cardDark dark:text-slate-300'
            }`}
          >
            {c.label}
          </button>
        ))}
      </div>

      {cat === 'profile' && (
        <VaultCard className="max-w-2xl space-y-4">
          <SectionHeader title="Profile" subtitle="Personal details synced with your WealthVault account" />
          <div className="flex items-center gap-4">
            <div className="h-16 w-16 overflow-hidden rounded-full bg-navy-900 text-lg font-bold text-gold-400 flex items-center justify-center">
              {avatarDataUrl ? <img src={avatarDataUrl} alt="" className="h-full w-full object-cover" /> : (profile?.displayName || 'WV').slice(0, 2).toUpperCase()}
            </div>
            <div className="space-y-1">
              <div className="text-xs text-slate-500">{authEmail}</div>
              <div className="flex gap-2">
                <label className={`${btnSecondary} cursor-pointer px-3 py-1.5 text-xs`}>
                  Upload Local Photo
                  <input
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (!f || f.size > 2_000_000) {
                        onToast('Choose an image under 2 MB.');
                        return;
                      }
                      const reader = new FileReader();
                      reader.onload = () => onAvatarChange(String(reader.result));
                      reader.readAsDataURL(f);
                    }}
                  />
                </label>
                {avatarDataUrl && (
                  <button type="button" onClick={() => onAvatarChange(null)} className="text-xs text-rose-600 hover:underline">
                    Remove
                  </button>
                )}
              </div>
              <p className="text-[11px] text-slate-400">Stored locally in this browser.</p>
            </div>
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Field label="Display Name"><input className={inputCls} value={displayName} onChange={(e) => setDisplayName(e.target.value)} /></Field>
            <Field label="Phone Number"><input className={inputCls} value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} /></Field>
            <Field label="Date of Birth"><input type="date" className={inputCls} value={dateOfBirth} onChange={(e) => setDateOfBirth(e.target.value)} /></Field>
            <Field label="Country"><input className={inputCls} value={country} onChange={(e) => setCountry(e.target.value)} /></Field>
            <div className="sm:col-span-2"><Field label="Address"><input className={inputCls} value={address} onChange={(e) => setAddress(e.target.value)} /></Field></div>
          </div>
          <button
            type="button"
            onClick={() =>
              onUpdateProfile({ displayName: displayName.trim() || 'WealthVault Owner', phoneNumber, dateOfBirth, country, address }, 'Updated profile details')
            }
            className={btnPrimary}
          >
            Save Profile
          </button>
        </VaultCard>
      )}

      {cat === 'account' && (
        <div className="space-y-4">
          <VaultCard className="space-y-3">
            <SectionHeader title="Account & Device Sessions" subtitle={`Current Browser ID: ${currentDeviceId}`} />
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={onRevokeOthers} className={btnSecondary}>Revoke Other App Sessions</button>
              <button type="button" onClick={onSignOut} className={btnDanger}><LogOut className="h-4 w-4" /> Sign Out</button>
            </div>
          </VaultCard>
          <div className="space-y-2">
            {data.loginSessions.slice().sort((a, b) => b.lastActiveIso.localeCompare(a.lastActiveIso)).map((s) => {
              const isCurrent = s.id === currentDeviceId || s.deviceId === currentDeviceId;
              return (
                <VaultCard key={s.id} className="flex items-center justify-between py-3">
                  <div>
                    <div className="flex items-center gap-2 text-sm font-semibold">
                      {s.deviceName}
                      {isCurrent && <StatusPill label="THIS BROWSER" tone="navy" />}
                    </div>
                    <div className="text-xs text-slate-500">{s.platform} • Last active {isoToDisplay(s.lastActiveIso, profile?.dateFormat)}</div>
                  </div>
                  {s.status === 'ACTIVE' && !isCurrent ? (
                    <button type="button" onClick={() => onRevokeSession(s.id)} className="text-xs font-semibold text-rose-600 hover:underline">Revoke</button>
                  ) : (
                    <StatusPill label={s.status} tone={s.status === 'ACTIVE' ? 'green' : 'red'} />
                  )}
                </VaultCard>
              );
            })}
          </div>
        </div>
      )}

      {cat === 'security' && (
        <VaultCard className="max-w-2xl space-y-4">
          <SectionHeader title="Security & Two-Factor Authentication" subtitle="App-level TOTP lock & Google Account security" />
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 p-4 dark:border-vault-borderDark">
            <div className="flex items-start gap-3">
              <ShieldCheck className={`mt-0.5 h-5 w-5 ${profile?.totpEnabled ? 'text-emerald-600' : 'text-slate-400'}`} />
              <div>
                <div className="text-sm font-semibold">Two-Factor Authentication (TOTP)</div>
                <div className="text-xs text-slate-500">
                  {profile?.totpEnabled
                    ? `Enabled • ${(profile.totpRecoveryHashes || []).length} recovery codes remaining`
                    : 'Use Google Authenticator, Microsoft Authenticator, or Authy.'}
                </div>
                <div className="mt-1 text-[11px] text-amber-700 dark:text-amber-400">
                  Note: App-level lock only; secrets stay in this browser and are excluded from Firestore.
                </div>
              </div>
            </div>
            <button type="button" onClick={openTotpSetup} className={btnPrimary}>
              {profile?.totpEnabled ? 'Manage 2FA' : 'Enable 2FA'}
            </button>
          </div>
          <div className="border-t border-slate-100 pt-3 dark:border-vault-borderDark">
            <div className="text-sm font-semibold">Password &amp; Remote Google Revocation</div>
            <p className="mt-1 text-xs text-slate-500">
              WealthVault uses Google Sign-In so passwords are never stored here. Use Google Account Security to change passwords or revoke devices.
            </p>
            <a
              href="https://myaccount.google.com/security"
              target="_blank"
              rel="noreferrer"
              className={`${btnSecondary} mt-3 inline-flex`}
            >
              Open Google Account Security <ExternalLink className="h-3.5 w-3.5" />
            </a>
          </div>
        </VaultCard>
      )}

      {cat === 'appearance' && (
        <VaultCard className="max-w-2xl space-y-3">
          <SectionHeader title="Appearance" subtitle="Theme and Dashboard visibility preferences" />
          <Field label="Theme Mode">
            <select
              className={inputCls}
              value={profile?.themeMode || 'SYSTEM'}
              onChange={(e) => onUpdateProfile({ themeMode: e.target.value as UserProfile['themeMode'] }, `Theme set to ${e.target.value}`)}
            >
              <option value="SYSTEM">Follow System</option>
              <option value="LIGHT">Light</option>
              <option value="DARK">Dark</option>
            </select>
          </Field>
          <Toggle label="Compact Sidebar" sub="Slimmer icon sidebar on desktop" checked={!!profile?.sidebarCompact} onChange={(v) => onUpdateProfile({ sidebarCompact: v })} />
          <Toggle label="Hide Balances by Default" sub="Mask currency amounts" checked={!!profile?.hideBalances} onChange={(v) => onUpdateProfile({ hideBalances: v })} />
          <Toggle label="Show Quick Actions" sub="Display creation shortcuts on Dashboard" checked={profile?.dashShowQuickActions !== false} onChange={(v) => onUpdateProfile({ dashShowQuickActions: v })} />
          <Toggle label="Show Charts & Analytics" sub="Display trend and allocation charts" checked={profile?.dashShowCharts !== false} onChange={(v) => onUpdateProfile({ dashShowCharts: v })} />
          <Toggle label="Show Recent Activity" sub="Display latest transactions & audit logs" checked={profile?.dashShowRecentActivity !== false} onChange={(v) => onUpdateProfile({ dashShowRecentActivity: v })} />
        </VaultCard>
      )}

      {cat === 'financial' && (
        <VaultCard className="max-w-2xl grid grid-cols-1 gap-3 sm:grid-cols-2">
          <Field label="Base Currency">
            <select className={inputCls} value={profile?.baseCurrency || 'INR'} onChange={(e) => onUpdateProfile({ baseCurrency: e.target.value as UserProfile['baseCurrency'] }, 'Currency updated')}>
              <option value="INR">INR (₹)</option>
              <option value="USD">USD ($)</option>
              <option value="EUR">EUR (€)</option>
            </select>
          </Field>
          <Field label="Number Format">
            <select className={inputCls} value={profile?.numberFormat || 'INDIAN'} onChange={(e) => onUpdateProfile({ numberFormat: e.target.value as UserProfile['numberFormat'] }, 'Number format updated')}>
              <option value="INDIAN">Indian (12,34,567)</option>
              <option value="INTL">International (1,234,567)</option>
            </select>
          </Field>
          <Field label="Date Format">
            <select className={inputCls} value={profile?.dateFormat || 'DD/MM/YYYY'} onChange={(e) => onUpdateProfile({ dateFormat: e.target.value as UserProfile['dateFormat'] }, 'Date format updated')}>
              {WealthConstants.dateFormats.map((f) => <option key={f} value={f}>{f}</option>)}
            </select>
          </Field>
          <Field label="Financial Year Start">
            <select className={inputCls} value={profile?.financialYearStart || 'APRIL'} onChange={(e) => onUpdateProfile({ financialYearStart: e.target.value as UserProfile['financialYearStart'] }, 'Financial year updated')}>
              <option value="APRIL">April – March (India FY)</option>
              <option value="JANUARY">January – December</option>
            </select>
          </Field>
          <Field label="Default Dashboard Period">
            <select className={inputCls} value={profile?.defaultDashboardPeriod || 'THIS_MONTH'} onChange={(e) => onUpdateProfile({ defaultDashboardPeriod: e.target.value as DashboardPeriod }, 'Default period updated')}>
              <option value="THIS_MONTH">This Month</option>
              <option value="LAST_MONTH">Last Month</option>
              <option value="LAST_3_MONTHS">Last 3 Months</option>
              <option value="THIS_FY">This Financial Year</option>
              <option value="LAST_FY">Last Financial Year</option>
            </select>
          </Field>
        </VaultCard>
      )}

      {cat === 'notifications' && (
        <VaultCard className="max-w-2xl">
          <SectionHeader title="Alert Preferences" subtitle="Choose which alerts are highlighted in your vault" />
          <div className="mt-2">
            <Toggle label="SIP Installments" sub="Upcoming & overdue SIP cycles" checked={profile?.notifSip !== false} onChange={(v) => onUpdateProfile({ notifSip: v })} />
            <Toggle label="FD Maturities" sub="Deposits maturing within 90 days" checked={profile?.notifFd !== false} onChange={(v) => onUpdateProfile({ notifFd: v })} />
            <Toggle label="Loan EMIs" sub="Upcoming EMI schedules" checked={profile?.notifEmi !== false} onChange={(v) => onUpdateProfile({ notifEmi: v })} />
            <Toggle label="Bills & Utilities" sub="Recurring utility payments" checked={profile?.notifBills !== false} onChange={(v) => onUpdateProfile({ notifBills: v })} />
            <Toggle label="Tax Deadlines" sub="Income & advance tax alerts" checked={profile?.notifTax !== false} onChange={(v) => onUpdateProfile({ notifTax: v })} />
            <Toggle label="Investment Reviews" sub="Portfolio valuation reminders" checked={profile?.notifInvestments !== false} onChange={(v) => onUpdateProfile({ notifInvestments: v })} />
            <Toggle label="Security Alerts" sub="2FA & session revocation events" checked={profile?.notifSecurity !== false} onChange={(v) => onUpdateProfile({ notifSecurity: v })} />
          </div>
        </VaultCard>
      )}

      {cat === 'data' && (
        <VaultCard className="max-w-2xl space-y-4">
          <SectionHeader title="Data & Privacy" subtitle="Backups & permanent deletion" />
          <button type="button" onClick={handleExportJson} className={btnPrimary}>
            <Download className="h-4 w-4" /> Export Full JSON Backup
          </button>
          <p className="text-xs text-slate-500">
            All financial data lives strictly under your authenticated Google UID in Cloud Firestore. TOTP secrets and recovery hashes are excluded from JSON exports.
          </p>
          <div className="border-t border-rose-200 pt-4 dark:border-rose-900/50">
            <div className="text-sm font-semibold text-rose-700 dark:text-rose-400">Danger Zone</div>
            <button type="button" onClick={() => { setDeletePhrase(''); setDeleteConfirm(true); }} className={`${btnDanger} mt-2`}>
              <Trash2 className="h-4 w-4" /> Delete All Data &amp; Account
            </button>
          </div>
        </VaultCard>
      )}

      {/* TOTP Enrollment / Management Modal */}
      <Modal
        open={showTotpModal}
        title={profile?.totpEnabled ? 'Manage Two-Factor Authentication' : 'Set Up Two-Factor Authentication'}
        onClose={() => setShowTotpModal(false)}
        maxWidth="max-w-md"
      >
        {recoveryPlain.length > 0 ? (
          <div className="space-y-4">
            <p className="text-xs text-slate-600 dark:text-slate-300">
              Save these <strong>8 single-use recovery codes</strong> somewhere safe. They will not be shown again.
            </p>
            <div className="grid grid-cols-2 gap-2 rounded-xl bg-slate-50 p-3 font-mono text-xs dark:bg-vault-elevatedDark">
              {recoveryPlain.map((c) => <div key={c}>{c}</div>)}
            </div>
            <label className="flex items-center gap-2 text-xs">
              <input type="checkbox" checked={savedChecked} onChange={(e) => setSavedChecked(e.target.checked)} />
              I have saved these recovery codes safely.
            </label>
            <button type="button" disabled={!savedChecked} onClick={() => setShowTotpModal(false)} className={`${btnPrimary} w-full`}>
              Done
            </button>
          </div>
        ) : profile?.totpEnabled ? (
          <div className="space-y-4">
            <p className="text-xs text-slate-600 dark:text-slate-300">
              Enter your current 6-digit authenticator code (or a recovery code) to disable 2FA.
            </p>
            {totpErr && <div className="rounded-lg bg-rose-50 p-2 text-xs text-rose-700">{totpErr}</div>}
            <input className={`${inputCls} text-center font-mono tracking-widest`} value={totpCode} onChange={(e) => setTotpCode(e.target.value)} placeholder="123456 or XXXX-XXXX" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowTotpModal(false)} className={btnSecondary}>Cancel</button>
              <button type="button" onClick={handleDisableTotp} className={btnDanger}>Disable 2FA</button>
            </div>
          </div>
        ) : (
          <div className="space-y-4 text-center">
            {qrUrl && <img src={qrUrl} alt="TOTP QR code" className="mx-auto rounded-xl border p-2 bg-white" />}
            <div className="flex items-center justify-center gap-2 rounded-xl bg-slate-50 p-2 font-mono text-xs dark:bg-vault-elevatedDark">
              <span>{formatSecretForDisplay(enrollSecret)}</span>
              <button
                type="button"
                onClick={() => {
                  navigator.clipboard?.writeText(enrollSecret);
                  setCopied(true);
                  setTimeout(() => setCopied(false), 1500);
                }}
                className="rounded p-1 hover:bg-slate-200 dark:hover:bg-slate-700"
              >
                {copied ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
              </button>
            </div>
            {totpErr && <div className="rounded-lg bg-rose-50 p-2 text-xs text-rose-700">{totpErr}</div>}
            <input className={`${inputCls} text-center font-mono tracking-widest`} value={totpCode} onChange={(e) => setTotpCode(e.target.value)} placeholder="Enter 6-digit code" />
            <button type="button" onClick={handleEnableTotp} className={`${btnPrimary} w-full`}>Verify &amp; Enable 2FA</button>
          </div>
        )}
      </Modal>

      {/* Delete All Data Modal */}
      <Modal open={deleteConfirm} title="Delete All WealthVault Data?" onClose={() => setDeleteConfirm(false)} maxWidth="max-w-sm">
        <div className="space-y-3">
          <p className="text-xs text-rose-700 dark:text-rose-300">
            This permanently erases your Firestore profile and all financial records across Android and Web. Type <strong>DELETE</strong> to confirm.
          </p>
          <input className={inputCls} value={deletePhrase} onChange={(e) => setDeletePhrase(e.target.value)} placeholder="DELETE" />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setDeleteConfirm(false)} className={btnSecondary}>Cancel</button>
            <button
              type="button"
              disabled={deletePhrase !== 'DELETE'}
              onClick={async () => {
                await onDeleteAllData();
                setDeleteConfirm(false);
              }}
              className={btnDanger}
            >
              Delete Forever
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
