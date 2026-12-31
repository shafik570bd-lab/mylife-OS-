import React from 'react';
import {
  CalendarDays,
  Grid,
  Home,
  BookOpen,
  Settings,
  Sparkles,
  Sun,
  Moon,
} from 'lucide-react';
import { Translations } from '../data/i18n';
import { AppLanguage, AppThemeMode, MainTab } from '../types/mylife';

interface AppShellProps {
  activeTab: MainTab;
  onSelectTab: (tab: MainTab) => void;
  onOpenAiDrawer: () => void;
  t: Translations;
  language: AppLanguage;
  onChangeLanguage: (lang: AppLanguage) => void;
  themeMode: AppThemeMode;
  onToggleDark: () => void;
  children: React.ReactNode;
}

const PRIMARY_TABS: Array<{ id: MainTab; icon: React.ComponentType<{ className?: string }> }> = [
  { id: 'home', icon: Home },
  { id: 'planner', icon: CalendarDays },
  { id: 'assistant', icon: Sparkles },
  { id: 'study', icon: BookOpen },
  { id: 'life', icon: Grid },
];

export const AppShell: React.FC<AppShellProps> = ({
  activeTab,
  onSelectTab,
  onOpenAiDrawer,
  t,
  language,
  onChangeLanguage,
  themeMode,
  onToggleDark,
  children,
}) => {
  const isDarkActive =
    themeMode === 'dark' ||
    (themeMode === 'system' &&
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-color-scheme: dark)').matches);

  return (
    <div className="min-h-screen bg-[var(--bg-canvas)] text-[var(--text-primary)] flex flex-col lg:flex-row">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:flex-col lg:w-64 lg:shrink-0 border-e border-[var(--border-hairline)] bg-[var(--bg-surface)] sticky top-0 h-screen">
        <div className="px-6 pt-6 pb-5 border-b border-[var(--border-hairline)]">
          <button
            type="button"
            onClick={() => onSelectTab('home')}
            className="text-start flex items-center gap-3 focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--accent-primary)] rounded-lg"
          >
            <div className="w-9 h-9 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] flex items-center justify-center shrink-0">
              <svg viewBox="0 0 24 24" className="w-5 h-5" fill="none" stroke="currentColor" strokeWidth="1.8">
                <path d="M12 3C7.5 6 5 10 5 14a7 7 0 0 0 14 0c0-4-2.5-8-7-11Z" />
                <path d="M12 21V9" />
              </svg>
            </div>
            <div className="min-w-0">
              <div className="font-semibold text-[16px] tracking-tight leading-tight text-[var(--text-primary)] whitespace-nowrap">
                {t.appName}
              </div>
              <div className="text-[12px] text-[var(--text-muted)] truncate mt-0.5">
                {t.phaseBadge}
              </div>
            </div>
          </button>
        </div>

        <nav className="flex-1 px-3 py-5 space-y-1" aria-label="Main navigation">
          {PRIMARY_TABS.map(({ id, icon: Icon }) => {
            const active = activeTab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => onSelectTab(id)}
                className={`w-full min-h-[44px] flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors whitespace-nowrap ${
                  active
                    ? 'bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                    : 'text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)] hover:text-[var(--text-primary)]'
                }`}
              >
                <Icon className="w-[18px] h-[18px] shrink-0" />
                <span>{t.nav[id]}</span>
              </button>
            );
          })}

          <div className="pt-4 mt-4 border-t border-[var(--border-hairline)]">
            <button
              type="button"
              onClick={() => onSelectTab('settings')}
              className={`w-full min-h-[44px] flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors whitespace-nowrap ${
                activeTab === 'settings'
                  ? 'bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                  : 'text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Settings className="w-[18px] h-[18px] shrink-0" />
              <span>{t.nav.settings}</span>
            </button>
          </div>
        </nav>

        <div className="p-4 border-t border-[var(--border-hairline)] space-y-3">
          {/* Quick Language switcher */}
          <div className="grid grid-cols-3 gap-1 p-1 rounded-lg bg-[var(--bg-subtle)]">
            {([
              { id: 'en', label: 'EN' },
              { id: 'bn', label: 'বাং' },
              { id: 'ar', label: 'ع' },
            ] as const).map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => onChangeLanguage(item.id)}
                className={`min-h-[32px] rounded-md text-xs font-medium transition-colors whitespace-nowrap ${
                  language === item.id
                    ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                    : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {item.label}
              </button>
            ))}
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onToggleDark}
              className="flex-1 min-h-[40px] flex items-center justify-center gap-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-subtle)] transition-colors whitespace-nowrap"
              aria-label="Toggle color theme"
            >
              {isDarkActive ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
              <span>{isDarkActive ? t.settings.themeLight : t.settings.themeDark}</span>
            </button>
            <button
              type="button"
              onClick={onOpenAiDrawer}
              className="flex-1 min-h-[40px] flex items-center justify-center gap-1.5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium hover:opacity-92 transition-opacity whitespace-nowrap"
            >
              <Sparkles className="w-3.5 h-3.5" />
              <span>{t.openAiAssistant}</span>
            </button>
          </div>
        </div>
      </aside>

      {/* Mobile Compact Header (<=56px) */}
      <header className="lg:hidden sticky top-0 z-30 h-14 px-4 bg-[var(--bg-surface)]/92 backdrop-blur-md border-b border-[var(--border-hairline)] flex items-center justify-between gap-4">
        <button
          type="button"
          onClick={() => onSelectTab('home')}
          className="flex items-center gap-2.5 text-base font-semibold tracking-tight text-[var(--text-primary)] whitespace-nowrap shrink-0"
        >
          <span className="w-7 h-7 rounded-lg bg-[var(--accent-primary)] text-[var(--accent-on-primary)] flex items-center justify-center">
            <svg viewBox="0 0 24 24" className="w-4 h-4" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M12 3C7.5 6 5 10 5 14a7 7 0 0 0 14 0c0-4-2.5-8-7-11Z" />
            </svg>
          </span>
          <span>{t.appName}</span>
        </button>

        <div className="flex items-center gap-1 shrink-0">
          <button
            type="button"
            onClick={onToggleDark}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
            aria-label="Toggle theme"
          >
            {isDarkActive ? <Sun className="w-[18px] h-[18px]" /> : <Moon className="w-[18px] h-[18px]" />}
          </button>
          <button
            type="button"
            onClick={() => onSelectTab('settings')}
            className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors ${
              activeTab === 'settings'
                ? 'bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                : 'text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]'
            }`}
            aria-label={t.nav.settings}
          >
            <Settings className="w-[18px] h-[18px]" />
          </button>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="flex-1 min-w-0 pb-24 lg:pb-10">
        <div className="w-full max-w-6xl mx-auto px-4 sm:px-6 lg:px-10 py-6 lg:py-8">
          {children}
        </div>
      </main>

      {/* Persistent Mobile Floating AI Entry Point */}
      {activeTab !== 'assistant' && (
        <button
          type="button"
          onClick={onOpenAiDrawer}
          className="lg:hidden fixed bottom-[76px] end-4 z-30 h-12 px-4 rounded-2xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] shadow-md flex items-center gap-2 text-sm font-medium active:scale-[0.98] transition-transform"
          aria-label={t.openAiAssistant}
        >
          <Sparkles className="w-4 h-4 shrink-0" />
          <span className="whitespace-nowrap">{t.openAiAssistant}</span>
        </button>
      )}

      {/* Mobile Bottom 5-Tab Navigation Bar */}
      <nav
        className="lg:hidden fixed bottom-0 inset-x-0 z-40 h-16 safe-pb bg-[var(--bg-surface)]/95 backdrop-blur-md border-t border-[var(--border-hairline)] grid grid-cols-5 items-center"
        aria-label="Primary bottom navigation"
      >
        {PRIMARY_TABS.map(({ id, icon: Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => onSelectTab(id)}
              className={`h-full min-h-[44px] flex flex-col items-center justify-center gap-1 transition-colors ${
                active ? 'text-[var(--accent-primary)]' : 'text-[var(--text-muted)]'
              }`}
            >
              <Icon className="w-5 h-5" />
              <span className="text-[11px] font-medium leading-none whitespace-nowrap">
                {t.nav[id]}
              </span>
            </button>
          );
        })}
      </nav>
    </div>
  );
};
