import React, { useState } from 'react';
import {
  ArrowLeftRight,
  Bell,
  Briefcase,
  Eye,
  EyeOff,
  LayoutDashboard,
  Menu,
  Search,
  Settings,
  ShieldCheck,
  X,
} from 'lucide-react';
import type { NavTab } from '../types/wealth';

const NAV_ITEMS: Array<{ id: NavTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
  { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { id: 'portfolio', label: 'Portfolio', icon: Briefcase },
  { id: 'cashflow', label: 'Cash Flow', icon: ArrowLeftRight },
  { id: 'vault', label: 'Vault & Tools', icon: ShieldCheck },
  { id: 'settings', label: 'Settings', icon: Settings },
];

export function Layout({
  activeTab,
  onSelectTab,
  compact,
  hideBalances,
  onToggleHideBalances,
  overdueCount,
  onOpenSearch,
  displayName,
  email,
  avatarDataUrl,
  children,
}: {
  activeTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  compact: boolean;
  hideBalances: boolean;
  onToggleHideBalances: () => void;
  overdueCount: number;
  onOpenSearch: () => void;
  displayName: string;
  email: string;
  avatarDataUrl?: string | null;
  children: React.ReactNode;
}) {
  const [drawerOpen, setDrawerOpen] = useState(false);

  const initials = (displayName || 'WV')
    .split(' ')
    .map((w) => w[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const renderSidebar = (mobile = false) => (
    <aside
      className={`no-print flex h-full flex-col bg-navy-900 text-slate-200 ${
        mobile ? 'w-72' : compact ? 'w-20' : 'w-64'
      } transition-all duration-200`}
    >
      <div className="flex h-16 items-center justify-between border-b border-white/10 px-4">
        <div className="flex items-center gap-2.5 overflow-hidden">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-gold-400 to-gold-600 text-sm font-bold text-navy-950 shadow">
            WV
          </div>
          {(!compact || mobile) && (
            <div className="truncate">
              <div className="text-sm font-bold tracking-tight text-white">WealthVault</div>
              <div className="text-[10px] uppercase tracking-widest text-gold-400">Personal Wealth</div>
            </div>
          )}
        </div>
        {mobile && (
          <button
            type="button"
            onClick={() => setDrawerOpen(false)}
            className="rounded-lg p-1.5 text-slate-300 hover:bg-white/10"
            aria-label="Close menu"
          >
            <X className="h-5 w-5" />
          </button>
        )}
      </div>

      <nav className="flex-1 space-y-1 p-3">
        {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => {
                onSelectTab(id);
                setDrawerOpen(false);
              }}
              title={label}
              className={`flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                active
                  ? 'bg-white/15 text-white shadow-sm ring-1 ring-white/15'
                  : 'text-slate-300 hover:bg-white/5 hover:text-white'
              } ${compact && !mobile ? 'justify-center' : ''}`}
            >
              <Icon className={`h-4.5 w-4.5 shrink-0 ${active ? 'text-gold-400' : ''}`} />
              {(!compact || mobile) && <span>{label}</span>}
            </button>
          );
        })}
      </nav>

      <button
        type="button"
        onClick={() => {
          onSelectTab('settings');
          setDrawerOpen(false);
        }}
        className="flex items-center gap-3 border-t border-white/10 p-4 text-left transition hover:bg-white/5"
      >
        {avatarDataUrl ? (
          <img src={avatarDataUrl} alt={displayName} className="h-9 w-9 shrink-0 rounded-full object-cover" />
        ) : (
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-navy-700 text-xs font-semibold text-gold-400">
            {initials}
          </div>
        )}
        {(!compact || mobile) && (
          <div className="min-w-0 flex-1">
            <div className="truncate text-xs font-semibold text-white">{displayName}</div>
            <div className="truncate text-[11px] text-slate-400">{email}</div>
          </div>
        )}
      </button>
    </aside>
  );

  return (
    <div className="flex h-screen overflow-hidden bg-vault-canvas dark:bg-vault-canvasDark">
      {/* Desktop sidebar */}
      <div className="hidden lg:flex">{renderSidebar(false)}</div>

      {/* Mobile drawer */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-950/60" onClick={() => setDrawerOpen(false)} />
          <div className="relative z-10 h-full">{renderSidebar(true)}</div>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col overflow-hidden">
        {/* Top bar */}
        <header className="no-print flex h-16 shrink-0 items-center justify-between gap-3 border-b border-vault-border bg-white px-4 dark:border-vault-borderDark dark:bg-vault-cardDark lg:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setDrawerOpen(true)}
              aria-label="Open menu"
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-700 hover:bg-slate-50 dark:border-vault-borderDark dark:text-slate-200 dark:hover:bg-vault-elevatedDark lg:hidden"
            >
              <Menu className="h-4.5 w-4.5" />
            </button>
            <h1 className="text-base font-bold capitalize text-slate-900 dark:text-white">
              {NAV_ITEMS.find((i) => i.id === activeTab)?.label || 'WealthVault'}
            </h1>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onOpenSearch}
              className="inline-flex h-9 items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 text-xs font-medium text-slate-600 transition hover:border-blue-400 hover:text-slate-900 dark:border-vault-borderDark dark:bg-vault-elevatedDark dark:text-slate-300"
            >
              <Search className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Search records...</span>
              <kbd className="hidden rounded bg-white px-1.5 py-0.5 text-[10px] text-slate-400 shadow-sm dark:bg-vault-cardDark md:inline">
                Ctrl+K
              </kbd>
            </button>

            <button
              type="button"
              onClick={onToggleHideBalances}
              title={hideBalances ? 'Show balances' : 'Hide balances'}
              aria-label={hideBalances ? 'Show balances' : 'Hide balances'}
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 transition hover:bg-slate-50 dark:border-vault-borderDark dark:text-slate-300 dark:hover:bg-vault-elevatedDark"
            >
              {hideBalances ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>

            <button
              type="button"
              onClick={() => onSelectTab('vault')}
              title="Reminders & Alerts"
              aria-label="Reminders & Alerts"
              className="relative flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 transition hover:bg-slate-50 dark:border-vault-borderDark dark:text-slate-300 dark:hover:bg-vault-elevatedDark"
            >
              <Bell className="h-4 w-4" />
              {overdueCount > 0 && (
                <span className="absolute -right-1 -top-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-rose-600 px-1 text-[10px] font-bold text-white">
                  {overdueCount > 9 ? '9+' : overdueCount}
                </span>
              )}
            </button>

            <button
              type="button"
              onClick={() => onSelectTab('settings')}
              title="Settings"
              aria-label="Settings"
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 transition hover:bg-slate-50 dark:border-vault-borderDark dark:text-slate-300 dark:hover:bg-vault-elevatedDark"
            >
              <Settings className="h-4 w-4" />
            </button>
          </div>
        </header>

        <main className="flex-1 overflow-y-auto p-4 lg:p-6">
          <div className="mx-auto max-w-7xl">{children}</div>
        </main>
      </div>
    </div>
  );
}
