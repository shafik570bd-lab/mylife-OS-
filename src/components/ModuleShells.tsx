import React, { useState } from 'react';
import {
  Heart,
  Utensils,
  Activity,
  Moon,
  Smile,
  Briefcase,
  Wallet,
  Target,
  Repeat,
  Compass,
  BookOpen,
  BarChart2,
  X,
  CalendarDays,
  GraduationCap,
} from 'lucide-react';
import { Translations } from '../data/i18n';
import { LIFE_SUBMODULES } from '../data/sampleData';
import { AiActionLogItem, AppLanguage, LifeSubmodule, LifeWorkspaceTab } from '../types/mylife';
import { AiActionWorkbench } from './QuickAiDrawer';

const ICON_MAP: Record<LifeSubmodule['iconName'], React.ComponentType<{ className?: string }>> = {
  heart: Heart,
  utensils: Utensils,
  activity: Activity,
  moon: Moon,
  smile: Smile,
  briefcase: Briefcase,
  wallet: Wallet,
  target: Target,
  repeat: Repeat,
  compass: Compass,
  bookOpen: BookOpen,
  barChart: BarChart2,
};

export const PlannerShell: React.FC<{ t: Translations }> = ({ t }) => {
  const scopes = [
    { name: 'Daily Planner', detail: 'Time blocking, task carry-forward, quick reorder' },
    { name: 'Weekly Planner', detail: 'Balanced study, tutoring, and wellness blocks' },
    { name: 'Monthly Calendar', detail: 'Deadlines, exams, appointments, bill dates' },
    { name: 'Yearly Overview', detail: 'Goals → quarterly milestones → monthly plans' },
    { name: 'Routines & Recurrence', detail: 'Reusable daily, weekly, monthly, custom rules' },
    { name: 'Reminders & Alarms', detail: 'Notification & exact-alarm Android permission handling' },
  ];

  return (
    <div className="space-y-6">
      <div className="pb-5 border-b border-[var(--border-hairline)]">
        <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 2 · Planned</p>
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
          {t.shells.plannerTitle}
        </h1>
        <p className="text-sm text-[var(--text-secondary)] mt-2 max-w-2xl leading-relaxed">
          {t.shells.plannerDesc}
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {scopes.map((item) => (
          <div
            key={item.name}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-2"
          >
            <CalendarDays className="w-5 h-5 text-[var(--accent-primary)]" />
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">{item.name}</h2>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed">{item.detail}</p>
          </div>
        ))}
      </div>
    </div>
  );
};

export const StudyShell: React.FC<{ t: Translations }> = ({ t }) => {
  const pillars = [
    { name: 'Courses & Semesters', detail: 'Subject-agnostic academic structure and milestones' },
    { name: 'Focus Timer & Pomodoro', detail: 'Calm session tracking linked to local study logs' },
    { name: 'Notes, Assignments & Exams', detail: 'Deadlines, revision queues, and course links' },
    { name: 'Flashcards & Active Recall', detail: 'Spaced repetition review cards without clutter' },
    { name: 'Reading & Papers', detail: 'Books, PDFs, and document-grounded source citations' },
    { name: 'Academic Progression', detail: 'Undergraduate → Master’s → Possible PhD roadmap' },
  ];

  return (
    <div className="space-y-6">
      <div className="pb-5 border-b border-[var(--border-hairline)]">
        <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 4 · Planned</p>
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
          {t.shells.studyTitle}
        </h1>
        <p className="text-sm text-[var(--text-secondary)] mt-2 max-w-2xl leading-relaxed">
          {t.shells.studyDesc}
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {pillars.map((item) => (
          <div
            key={item.name}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-2"
          >
            <GraduationCap className="w-5 h-5 text-[var(--accent-primary)]" />
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">{item.name}</h2>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed">{item.detail}</p>
          </div>
        ))}
      </div>
    </div>
  );
};

export const AssistantFullView: React.FC<{
  t: Translations;
  language: AppLanguage;
  requireApproval: boolean;
  actionLog: AiActionLogItem[];
  context: import('./QuickAiDrawer').AiCompactContext;
  onExecuteAction: (proposal: import('./QuickAiDrawer').AiActionProposal) => string;
  onAppendLog: (entry: Omit<AiActionLogItem, 'id' | 'timestamp'>) => void;
}> = ({ t, language, requireApproval, actionLog, context, onExecuteAction, onAppendLog }) => (
  <div className="space-y-6 max-w-3xl">
    <div className="pb-5 border-b border-[var(--border-hairline)]">
      <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 7 · Live Global AI</p>
      <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
        {t.shells.aiFullTitle}
      </h1>
      <p className="text-sm text-[var(--text-secondary)] mt-2 leading-relaxed">
        {t.shells.aiFullDesc}
      </p>
    </div>

    <AiActionWorkbench
      t={t}
      language={language}
      requireApproval={requireApproval}
      actionLog={actionLog}
      context={context}
      onExecuteAction={onExecuteAction}
      onAppendLog={onAppendLog}
    />
  </div>
);

const HEALTH_MODULE_MAP: Record<string, 'physical' | 'nutrition' | 'exercise' | 'sleep' | 'wellbeing'> = {
  health: 'physical',
  nutrition: 'nutrition',
  exercise: 'exercise',
  sleep: 'sleep',
  wellbeing: 'wellbeing',
};

const LIFE_MODULE_MAP: Record<string, LifeWorkspaceTab> = {
  tutoring: 'tutoring',
  finance: 'finance',
  goals: 'goals',
  habits: 'habits',
  prayer: 'prayer',
  journal: 'journal',
};

export const LifeModulesShell: React.FC<{
  t: Translations;
  language: AppLanguage;
  onOpenHealth: (tab: 'physical' | 'nutrition' | 'exercise' | 'sleep' | 'wellbeing') => void;
  onOpenLifeModule: (tab: LifeWorkspaceTab) => void;
  onOpenAnalytics: () => void;
}> = ({ t, language, onOpenHealth, onOpenLifeModule, onOpenAnalytics }) => {
  const [filter, setFilter] = useState<'all' | 'wellness' | 'work' | 'growth'>('all');
  const [selected, setSelected] = useState<LifeSubmodule | null>(null);

  const visible =
    filter === 'all' ? LIFE_SUBMODULES : LIFE_SUBMODULES.filter((m) => m.group === filter);

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 pb-5 border-b border-[var(--border-hairline)]">
        <div>
          <p className="text-xs text-[var(--accent-primary)] font-medium">Phases 3, 5 &amp; 6 · Live Hub</p>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
            {t.shells.lifeTitle}
          </h1>
          <p className="text-sm text-[var(--text-secondary)] mt-2 max-w-2xl leading-relaxed">
            {t.shells.lifeDesc}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] self-start">
          {([
            { id: 'all', label: t.shells.allFilter },
            { id: 'wellness', label: t.shells.wellnessFilter },
            { id: 'work', label: t.shells.workFilter },
            { id: 'growth', label: t.shells.growthFilter },
          ] as const).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setFilter(tab.id)}
              className={`min-h-[34px] px-3 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                filter === tab.id
                  ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {visible.map((module) => {
          const Icon = ICON_MAP[module.iconName];
          const healthTab = HEALTH_MODULE_MAP[module.id];
          const lifeTab = LIFE_MODULE_MAP[module.id];
          const isAnalytics = module.id === 'analytics';
          const isLive = Boolean(healthTab || lifeTab || isAnalytics);
          const badgeLabel = healthTab
            ? 'Live · Phase 3'
            : lifeTab
            ? 'Live · Phase 5'
            : isAnalytics
            ? 'Live · Phase 6'
            : module.phase;

          return (
            <button
              key={module.id}
              type="button"
              onClick={() => {
                if (healthTab) {
                  onOpenHealth(healthTab);
                } else if (lifeTab) {
                  onOpenLifeModule(lifeTab);
                } else if (isAnalytics) {
                  onOpenAnalytics();
                } else {
                  setSelected(module);
                }
              }}
              className="text-start rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 hover:border-[var(--accent-primary)] transition-colors flex flex-col justify-between gap-4"
            >
              <div className="space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <Icon className="w-5 h-5 text-[var(--accent-primary)]" />
                  <span
                    className={`text-xs ${
                      isLive ? 'text-[var(--accent-primary)] font-medium' : 'text-[var(--text-muted)]'
                    }`}
                  >
                    {badgeLabel}
                  </span>
                </div>
                <h2 className="text-[15px] font-semibold text-[var(--text-primary)]">
                  {module.title[language]}
                </h2>
                <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
                  {module.summary[language]}
                </p>
              </div>
            </button>
          );
        })}
      </div>

      {selected && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/45 backdrop-blur-xs p-0 sm:p-6"
          role="dialog"
          aria-modal="true"
          onClick={() => setSelected(null)}
        >
          <div
            className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-6 space-y-4 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-xs text-[var(--accent-primary)] font-medium">
                  {t.shells.scheduledIn} · {selected.phase}
                </p>
                <h3 className="text-lg font-semibold text-[var(--text-primary)] mt-1">
                  {selected.title[language]}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setSelected(null)}
                className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
                aria-label={t.shells.closeLabel}
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <p className="text-sm text-[var(--text-secondary)] leading-relaxed">
              {selected.summary[language]}
            </p>
            <ul className="space-y-2 border-t border-[var(--border-hairline)] pt-4">
              {selected.plannedItems[language].map((point) => (
                <li key={point} className="text-sm text-[var(--text-primary)]">
                  · {point}
                </li>
              ))}
            </ul>
            <button
              type="button"
              onClick={() => setSelected(null)}
              className="w-full min-h-[42px] rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium"
            >
              {t.shells.closeLabel}
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
