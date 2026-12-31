import React, { useState } from 'react';
import { KeyRound, ShieldCheck } from 'lucide-react';
import type { UserProfile } from '../types/wealth';
import {
  computeLockoutUntilMs,
  findMatchingRecoveryHash,
  getLocalTotpSecret,
  verifyTotpCode,
} from '../lib/totp';
import { btnPrimary, btnSecondary, inputCls } from './Ui';

export function TotpVerifyView({
  uid,
  profile,
  onVerified,
  onRecordMetadata,
  onSignOut,
}: {
  uid: string;
  profile: UserProfile;
  onVerified: () => void;
  onRecordMetadata: (patch: Partial<UserProfile>, summary?: string) => Promise<void>;
  onSignOut: () => void;
}) {
  const [useRecovery, setUseRecovery] = useState(false);
  const [code, setCode] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const localSecret = getLocalTotpSecret(uid);
  const lockoutMs = profile.totpLockoutUntilMs || 0;
  const isLocked = lockoutMs > Date.now();
  const waitSec = isLocked ? Math.ceil((lockoutMs - Date.now()) / 1000) : 0;

  const handleVerify = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (isLocked) {
      setError(`Too many attempts. Try again in ${waitSec}s.`);
      return;
    }
    setBusy(true);
    try {
      if (useRecovery || !localSecret) {
        const matched = await findMatchingRecoveryHash(code, profile.totpRecoveryHashes || []);
        if (!matched) {
          const fails = (profile.totpFailedAttempts || 0) + 1;
          await onRecordMetadata({
            totpFailedAttempts: fails,
            totpLockoutUntilMs: computeLockoutUntilMs(fails),
          });
          setError('Invalid recovery code.');
          return;
        }
        const remaining = (profile.totpRecoveryHashes || []).filter((h) => h !== matched);
        await onRecordMetadata(
          { totpRecoveryHashes: remaining, totpFailedAttempts: 0, totpLockoutUntilMs: 0 },
          `Unlocked with recovery code (${remaining.length} left)`
        );
        onVerified();
      } else {
        const res = await verifyTotpCode(localSecret, code, profile.totpLastUsedStep || 0);
        if (!res.valid) {
          const fails = (profile.totpFailedAttempts || 0) + 1;
          await onRecordMetadata({
            totpFailedAttempts: fails,
            totpLockoutUntilMs: computeLockoutUntilMs(fails),
          });
          setError(res.replayed ? 'This code was already used. Wait for the next 30-second code.' : 'Invalid 6-digit code.');
          return;
        }
        await onRecordMetadata({
          totpLastUsedStep: res.matchedStep || 0,
          totpFailedAttempts: 0,
          totpLockoutUntilMs: 0,
        });
        onVerified();
      }
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-navy-950 via-navy-900 to-navy-800 p-6">
      <div className="w-full max-w-md rounded-3xl border border-white/10 bg-white p-8 shadow-2xl dark:bg-vault-cardDark">
        <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-blue-50 text-navy-900 dark:bg-navy-800 dark:text-gold-400">
          {useRecovery || !localSecret ? <KeyRound className="h-5 w-5" /> : <ShieldCheck className="h-5 w-5" />}
        </div>
        <h1 className="mt-4 text-xl font-bold text-slate-900 dark:text-white">Two-Factor Verification</h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          {useRecovery || !localSecret
            ? 'Enter one of your single-use 8-character recovery codes.'
            : 'Enter the 6-digit code from your authenticator app.'}
        </p>

        {!localSecret && (
          <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
            2FA was enrolled on another device (such as your Android phone). Because secrets are never uploaded to the cloud, unlock this browser with a single-use recovery code.
          </div>
        )}

        {error && (
          <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">{error}</div>
        )}

        <form onSubmit={handleVerify} className="mt-5 space-y-4">
          <input
            type="text"
            value={code}
            onChange={(e) => setCode(e.target.value)}
            placeholder={useRecovery || !localSecret ? 'XXXX-XXXX' : '123456'}
            autoFocus
            className={`${inputCls} text-center font-mono text-lg tracking-widest`}
          />
          <button type="submit" disabled={busy || !code.trim() || isLocked} className={`${btnPrimary} w-full py-2.5`}>
            {busy ? 'Verifying...' : isLocked ? `Locked (${waitSec}s)` : 'Verify & Unlock'}
          </button>
        </form>

        <div className="mt-4 flex items-center justify-between text-xs">
          {localSecret && (
            <button
              type="button"
              onClick={() => {
                setUseRecovery(!useRecovery);
                setCode('');
                setError(null);
              }}
              className="font-medium text-blue-600 hover:underline dark:text-blue-400"
            >
              {useRecovery ? 'Use authenticator code' : 'Use a recovery code'}
            </button>
          )}
          <button type="button" onClick={onSignOut} className={`${btnSecondary} px-3 py-1.5 text-xs`}>
            Sign Out
          </button>
        </div>
      </div>
    </div>
  );
}
