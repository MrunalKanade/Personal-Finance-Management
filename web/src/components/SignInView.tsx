import React from 'react';
import { Lock, ShieldCheck, TrendingUp, Wallet } from 'lucide-react';

export function SignInView({
  busy,
  error,
  onSignIn,
}: {
  busy: boolean;
  error: string | null;
  onSignIn: () => void;
}) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-navy-950 via-navy-900 to-navy-800 p-6 text-white">
      <div className="grid w-full max-w-4xl overflow-hidden rounded-3xl border border-white/10 bg-white/5 shadow-2xl backdrop-blur-md md:grid-cols-2">
        <div className="flex flex-col justify-between p-8 md:p-10">
          <div>
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-gold-400 to-gold-600 text-base font-extrabold text-navy-950 shadow-lg">
                WV
              </div>
              <div>
                <div className="text-xl font-bold tracking-tight">WealthVault</div>
                <div className="text-[11px] uppercase tracking-widest text-gold-400">Personal Wealth Web</div>
              </div>
            </div>
            <h1 className="mt-8 text-2xl font-bold leading-snug tracking-tight">
              Your complete personal wealth ledger across desktop &amp; mobile.
            </h1>
            <p className="mt-3 text-sm text-blue-100/80">
              Manage properties, fixed deposits, mutual funds, SIP schedules, savings, loans, cash flows, documents, and reminders—synced live with your WealthVault Android app.
            </p>
          </div>
          <div className="mt-8 space-y-3 text-xs text-blue-100/80">
            <div className="flex items-center gap-2.5">
              <TrendingUp className="h-4 w-4 text-gold-400" /> Real-time net worth, XIRR &amp; cash-flow analytics
            </div>
            <div className="flex items-center gap-2.5">
              <Wallet className="h-4 w-4 text-gold-400" /> Soft-delete Recycle Bin &amp; full SIP history tracking
            </div>
            <div className="flex items-center gap-2.5">
              <ShieldCheck className="h-4 w-4 text-gold-400" /> Owner-isolated Cloud Firestore &amp; TOTP 2FA lock
            </div>
          </div>
        </div>

        <div className="flex flex-col justify-center bg-white p-8 text-slate-900 md:p-10">
          <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-blue-50 text-navy-900">
            <Lock className="h-5 w-5" />
          </div>
          <h2 className="mt-5 text-xl font-bold">Sign in to WealthVault</h2>
          <p className="mt-1.5 text-sm text-slate-500">
            Use the same Google Account you use on Android to access your synchronized financial vault.
          </p>

          {error && (
            <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
              {error}
            </div>
          )}

          <button
            type="button"
            disabled={busy}
            onClick={onSignIn}
            className="mt-6 flex w-full items-center justify-center gap-3 rounded-xl bg-navy-900 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-navy-800 disabled:opacity-60"
          >
            <svg className="h-4 w-4" viewBox="0 0 24 24" aria-hidden="true">
              <path
                fill="#4285F4"
                d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92a5.06 5.06 0 0 1-2.2 3.32v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.1z"
              />
              <path
                fill="#34A853"
                d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
              />
              <path
                fill="#FBBC05"
                d="M5.84 14.09A6.97 6.97 0 0 1 5.47 12c0-.72.13-1.43.37-2.09V7.07H2.18A11.01 11.01 0 0 0 1 12c0 1.78.43 3.45 1.18 4.93l3.66-2.84z"
              />
              <path
                fill="#EA4335"
                d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
              />
            </svg>
            {busy ? 'Signing in...' : 'Continue with Google'}
          </button>

          <p className="mt-6 text-[11px] leading-relaxed text-slate-400">
            Passwords are never stored by WealthVault. Access is strictly restricted to your authenticated Google UID via Cloud Firestore security rules.
          </p>
        </div>
      </div>
    </div>
  );
}
