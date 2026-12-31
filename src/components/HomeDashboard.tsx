import React, { useState } from 'react';
import {
  Check,
  Clock,
  SlidersHorizontal,
  Sparkles,
  Trash2,
  AlertCircle,
  BookOpen,
  Utensils,
  Activity,
  Moon,
  Wallet,
  Compass,
} from 'lucide-react';
import { Translations } from '../data/i18n';
import {
  HERO_IMAGE_PATH,
} from '../data/sampleData';
import { formatMinutesToHours } from '../data/healthSeed';
import { formatCurrency } from '../data/lifeSeed';
import { getTodayIso } from '../data/plannerSeed';
import {
  AcademicItem,
  AppLanguage,
  DashboardSectionConfig,
  DashboardSectionKey,
  ExerciseEntry,
  FinanceTransaction,
  HealthSubTab,
  LifeWorkspaceTab,
  MealEntry,
  PlannerTask,
  PrayerCheckIn,
  PreviewDataState,
  QuickCaptureRecord,
  SleepRecord,
  StudySession,
  UserPreferences,
  WaterLogEntry,
  WellbeingCheckIn,
} from '../types/mylife';

interface HomeDashboardProps {
  t: Translations;
  language: AppLanguage;
  preferences: UserPreferences;
  sections: DashboardSectionConfig[];
  dataState: PreviewDataState;
  onChangeDataState: (state: PreviewDataState) => void;
  plannerTasks: PlannerTask[];
  onToggleTask: (id: string) => void;
  onOpenPlanner: () => void;
  onOpenHealth: (tab: HealthSubTab) => void;
  onOpenLifeModule: (tab: LifeWorkspaceTab) => void;
  onOpenStudy: () => void;
  studySessions: StudySession[];
  academicItems: AcademicItem[];
  meals: MealEntry[];
  waterLogs: WaterLogEntry[];
  exercises: ExerciseEntry[];
  sleepRecords: SleepRecord[];
  wellbeingCheckIns: WellbeingCheckIn[];
  transactions: FinanceTransaction[];
  prayerCheckIns: PrayerCheckIn[];
  onTogglePrayer: (key: PrayerCheckIn['key']) => void;
  quickCaptures: QuickCaptureRecord[];
  onAddCapture: (content: string, category: QuickCaptureRecord['category']) => void;
  onRemoveCapture: (id: string) => void;
  onOpenCustomize: () => void;
  onOpenAi: () => void;
}

export const HomeDashboard: React.FC<HomeDashboardProps> = ({
  t,
  language,
  preferences,
  sections,
  dataState,
  onChangeDataState,
  plannerTasks,
  onToggleTask,
  onOpenPlanner,
  onOpenHealth,
  onOpenLifeModule,
  onOpenStudy,
  studySessions,
  academicItems,
  meals,
  waterLogs,
  exercises,
  sleepRecords,
  wellbeingCheckIns,
  transactions,
  prayerCheckIns,
  onTogglePrayer,
  quickCaptures,
  onAddCapture,
  onRemoveCapture,
  onOpenCustomize,
  onOpenAi,
}) => {
  const [captureText, setCaptureText] = useState('');
  const [captureCategory, setCaptureCategory] =
    useState<QuickCaptureRecord['category']>('note');
  const [justSaved, setJustSaved] = useState(false);
  const [heroImgError, setHeroImgError] = useState(false);

  const formattedDate = new Intl.DateTimeFormat(
    language === 'bn' ? 'bn-BD' : language === 'ar' ? 'ar-EG' : 'en-US',
    { weekday: 'long', month: 'long', day: 'numeric', year: 'numeric' }
  ).format(new Date());

  const todayIso = getTodayIso();
  const currentMonth = todayIso.slice(0, 7);
  const todayItems = plannerTasks
    .filter((item) => item.date === todayIso || item.recurrence === 'daily')
    .sort((a, b) => (a.dueTime ?? '99:99').localeCompare(b.dueTime ?? '99:99'));
  const upcomingReminders = plannerTasks
    .filter((item) => item.kind === 'reminder' && !item.done)
    .sort((a, b) => `${a.date} ${a.dueTime ?? '99:99'}`.localeCompare(`${b.date} ${b.dueTime ?? '99:99'}`));

  const todayStudyMin = studySessions
    .filter((s) => s.date === todayIso)
    .reduce((sum, s) => sum + s.durationMinutes, 0);
  const nextAcademicItem = [...academicItems]
    .filter((i) => !i.completed)
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate))[0];

  const todayMealsCount = meals.filter((m) => m.date === todayIso).length;
  const todayWaterLiters = (
    waterLogs.filter((w) => w.date === todayIso).reduce((sum, w) => sum + w.amountMl, 0) / 1000
  ).toFixed(2);
  const latestExercise = exercises[0];
  const latestSleep = [...sleepRecords].sort((a, b) => b.date.localeCompare(a.date))[0];
  const latestWellbeing = wellbeingCheckIns[0];

  const monthIncome = transactions
    .filter((tx) => tx.date.startsWith(currentMonth) && tx.kind === 'income')
    .reduce((sum, tx) => sum + tx.amount, 0);
  const monthExpense = transactions
    .filter((tx) => tx.date.startsWith(currentMonth) && tx.kind === 'expense')
    .reduce((sum, tx) => sum + tx.amount, 0);

  const openTaskCount = todayItems.filter((task) => !task.done).length;
  const checkedPrayerCount = prayerCheckIns.filter((item) => item.checked).length;

  const handleCaptureSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!captureText.trim()) return;
    onAddCapture(captureText, captureCategory);
    setCaptureText('');
    setJustSaved(true);
    window.setTimeout(() => setJustSaved(false), 1800);
  };

  const renderSection = (key: DashboardSectionKey) => {
    switch (key) {
      case 'overview':
        return (
          <section
            key={key}
            className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch"
          >
            {/* Primary greeting banner */}
            <div className="lg:col-span-8 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] overflow-hidden grid grid-cols-1 md:grid-cols-12">
              <div className="md:col-span-7 p-6 sm:p-7 flex flex-col justify-between gap-6">
                <div>
                  <p className="text-xs text-[var(--text-muted)] tabular-nums">
                    {formattedDate} · {t.sampleDataTag}
                  </p>
                  <h1 className="text-3xl sm:text-[34px] font-semibold tracking-tight text-[var(--text-primary)] mt-2 leading-tight">
                    {t.greetingMorning}
                  </h1>
                  <p className="text-sm sm:text-[15px] text-[var(--text-secondary)] mt-2.5 leading-relaxed max-w-md">
                    {t.greetingSubtitle}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-3">
                  <button
                    type="button"
                    onClick={onOpenAi}
                    className="min-h-[42px] px-4 py-2 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium inline-flex items-center gap-2 hover:opacity-92 transition-opacity whitespace-nowrap"
                  >
                    <Sparkles className="w-4 h-4" />
                    <span>{t.openAiAssistant}</span>
                  </button>
                  <button
                    type="button"
                    onClick={onOpenCustomize}
                    className="min-h-[42px] px-4 py-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-subtle)] text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap"
                  >
                    <SlidersHorizontal className="w-4 h-4" />
                    <span>{t.customizeDashboard}</span>
                  </button>
                </div>
              </div>

              <div className="md:col-span-5 relative min-h-[170px] bg-[var(--bg-subtle)]">
                {!heroImgError ? (
                  <img
                    src={HERO_IMAGE_PATH}
                    alt="Minimalist morning desk with linen notebook and sage ceramic mug"
                    referrerPolicy="no-referrer"
                    onError={() => setHeroImgError(true)}
                    className="w-full h-full object-cover"
                  />
                ) : (
                  <div className="w-full h-full bg-[var(--bg-accent-soft)] flex items-center justify-center p-6 text-center text-xs text-[var(--text-muted)]">
                    Calm Sage &amp; Teal
                  </div>
                )}
              </div>
            </div>

            {/* Quiet daily metrics panel (no misleading overall score!) */}
            <div className="lg:col-span-4 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-6 flex flex-col justify-between">
              <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                  {t.sections.overview}
                </h2>
                <span className="text-xs text-[var(--text-muted)]">{t.sampleDataTag}</span>
              </div>
              <div className="grid grid-cols-2 gap-y-5 gap-x-4 pt-4">
                <div>
                  <div className="text-xs text-[var(--text-muted)]">{t.sections.tasks}</div>
                  <div className="text-2xl font-semibold tabular-nums mt-1 text-[var(--text-primary)]">
                    {openTaskCount}
                  </div>
                  <div className="text-xs text-[var(--text-muted)] mt-0.5">
                    {t.tasksRemainingSuffix}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">{t.sections.study}</div>
                  <div className="text-2xl font-semibold tabular-nums mt-1 text-[var(--text-primary)]">
                    2h 15m
                  </div>
                  <div className="text-xs text-[var(--text-muted)] mt-0.5">
                    {t.studySnapshot.todayLabel}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">{t.sections.prayer}</div>
                  <div className="text-2xl font-semibold tabular-nums mt-1 text-[var(--text-primary)]">
                    {checkedPrayerCount}/5
                  </div>
                  <div className="text-xs text-[var(--text-muted)] mt-0.5">check-in</div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">{t.sections.sleepWellbeing}</div>
                  <div className="text-2xl font-semibold tabular-nums mt-1 text-[var(--text-primary)]">
                    7h 20m
                  </div>
                  <div className="text-xs text-[var(--text-muted)] mt-0.5">
                    {t.sleepSnapshot.window}
                  </div>
                </div>
              </div>
            </div>
          </section>
        );

      case 'quickCapture':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.sections.quickCapture}
              </h2>
              <span className="text-xs text-[var(--text-muted)]">
                {justSaved ? t.quickCaptureSaved : t.capturesTitle}
              </span>
            </div>

            <form onSubmit={handleCaptureSubmit} className="space-y-3">
              <div className="flex flex-wrap items-center gap-1.5">
                {(['note', 'meal', 'task', 'prayer', 'expense'] as const).map((cat) => (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => setCaptureCategory(cat)}
                    className={`min-h-[34px] px-3 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                      captureCategory === cat
                        ? 'bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                        : 'bg-[var(--bg-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    {t.quickCaptureCategories[cat]}
                  </button>
                ))}
              </div>
              <div className="flex flex-col sm:flex-row gap-2.5">
                <input
                  type="text"
                  value={captureText}
                  onChange={(e) => setCaptureText(e.target.value)}
                  placeholder={t.quickCapturePlaceholder}
                  className="flex-1 min-h-[44px] px-3.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-[var(--accent-primary)]"
                />
                <button
                  type="submit"
                  className="min-h-[44px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium hover:opacity-92 transition-opacity whitespace-nowrap shrink-0"
                >
                  {t.quickCaptureSave}
                </button>
              </div>
            </form>

            {quickCaptures.length > 0 ? (
              <ul className="mt-4 divide-y divide-[var(--border-hairline)] border-t border-[var(--border-hairline)]">
                {quickCaptures.slice(0, 5).map((item) => (
                  <li key={item.id} className="py-2.5 flex items-center justify-between gap-3">
                    <div className="min-w-0">
                      <p className="text-sm text-[var(--text-primary)] truncate">{item.content}</p>
                      <p className="text-xs text-[var(--text-muted)] tabular-nums">
                        {t.quickCaptureCategories[item.category]} · {item.createdAt}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => onRemoveCapture(item.id)}
                      className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600 hover:bg-[var(--bg-subtle)] transition-colors"
                      aria-label="Remove local capture"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-3 text-xs text-[var(--text-muted)]">{t.noCapturesYet}</p>
            )}
          </section>
        );

      case 'tasks':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.sections.tasks}
              </h2>
              <button
                type="button"
                onClick={onOpenPlanner}
                className="text-xs text-[var(--accent-primary)] hover:underline tabular-nums"
              >
                {openTaskCount} {t.tasksRemainingSuffix} · {t.nav.planner}
              </button>
            </div>
            {todayItems.length === 0 ? (
              <p className="text-xs text-[var(--text-muted)] py-6">{t.planner.emptyDay}</p>
            ) : (
              <ul className="divide-y divide-[var(--border-hairline)]">
                {todayItems.map((task) => (
                  <li key={task.id}>
                    <button
                      type="button"
                      onClick={() => onToggleTask(task.id)}
                      className="w-full min-h-[56px] py-3 flex items-start gap-3 text-start hover:bg-[var(--bg-canvas)] transition-colors rounded-lg px-1"
                    >
                      <span
                        className={`mt-0.5 w-5 h-5 rounded-md border flex items-center justify-center shrink-0 transition-colors ${
                          task.done
                            ? 'bg-[var(--accent-primary)] border-[var(--accent-primary)] text-[var(--accent-on-primary)]'
                            : 'border-[var(--border-hairline)] bg-[var(--bg-surface)]'
                        }`}
                      >
                        {task.done && <Check className="w-3.5 h-3.5" />}
                      </span>
                      <span className="min-w-0 flex-1">
                        <span
                          className={`block text-sm leading-snug ${
                            task.done
                              ? 'line-through text-[var(--text-muted)]'
                              : 'text-[var(--text-primary)]'
                          }`}
                        >
                          {task.title}
                        </span>
                        <span className="block text-xs text-[var(--text-muted)] mt-0.5 tabular-nums">
                          {task.category}
                          {task.dueTime ? ` · ${task.dueTime}` : ''}
                          {task.carriedFromDate ? ' · carried' : ''}
                        </span>
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>
        );

      case 'schedule':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.sections.schedule}
              </h2>
              <button
                type="button"
                onClick={onOpenPlanner}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                {t.nav.planner}
              </button>
            </div>
            {todayItems.filter((item) => item.dueTime).length === 0 ? (
              <p className="text-xs text-[var(--text-muted)] py-6">{t.planner.emptyDay}</p>
            ) : (
              <ul className="divide-y divide-[var(--border-hairline)]">
                {todayItems
                  .filter((item) => item.dueTime)
                  .map((item) => (
                    <li
                      key={item.id}
                      className="py-3 flex flex-col sm:flex-row sm:items-center gap-1 sm:gap-5"
                    >
                      <span className="text-xs font-mono tabular-nums text-[var(--text-muted)] sm:w-28 shrink-0">
                        {item.dueTime}
                        {item.durationMinutes ? ` · ${item.durationMinutes}m` : ''}
                      </span>
                      <div className="min-w-0">
                        <div className="text-sm text-[var(--text-primary)] font-medium">
                          {item.title}
                        </div>
                        <div className="text-xs text-[var(--text-muted)] mt-0.5">
                          {item.category} · {t.planner.kinds[item.kind]}
                        </div>
                      </div>
                    </li>
                  ))}
              </ul>
            )}
          </section>
        );

      case 'reminders':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.sections.reminders}
              </h2>
              <button
                type="button"
                onClick={onOpenPlanner}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                {t.nav.planner}
              </button>
            </div>
            {upcomingReminders.length === 0 ? (
              <p className="text-xs text-[var(--text-muted)] py-6">No upcoming reminders.</p>
            ) : (
              <ul className="divide-y divide-[var(--border-hairline)]">
                {upcomingReminders.slice(0, 5).map((r) => (
                  <li key={r.id} className="py-3 flex items-center justify-between gap-4">
                    <div className="min-w-0">
                      <div className="text-sm text-[var(--text-primary)] truncate">{r.title}</div>
                      <div className="text-xs text-[var(--text-muted)]">
                        {r.category} · {r.date}
                      </div>
                    </div>
                    <div className="text-xs font-mono tabular-nums text-[var(--text-secondary)] shrink-0 inline-flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5 text-[var(--text-muted)]" />
                      {r.dueTime ?? '—'}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </section>
        );

      case 'study':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 mb-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <BookOpen className="w-4 h-4 text-[var(--accent-primary)]" />
                {t.sections.study}
              </h2>
              <button
                type="button"
                onClick={onOpenStudy}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                Open
              </button>
            </div>
            <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)]">
              {formatMinutesToHours(todayStudyMin)}
            </div>
            <p className="text-sm text-[var(--text-secondary)] mt-1 truncate">
              {nextAcademicItem ? nextAcademicItem.title : 'No open assignments'}
            </p>
            <p className="text-xs text-[var(--text-muted)] mt-3 tabular-nums">
              {nextAcademicItem ? `Due ${nextAcademicItem.dueDate}` : 'Study workspace live'}
            </p>
          </section>
        );

      case 'nutrition':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 mb-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Utensils className="w-4 h-4 text-[var(--accent-primary)]" />
                {t.sections.nutrition}
              </h2>
              <button
                type="button"
                onClick={() => onOpenHealth('nutrition')}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                Open
              </button>
            </div>
            <p className="text-sm font-medium text-[var(--text-primary)] tabular-nums">
              {todayMealsCount} meals logged today
            </p>
            <p className="text-sm text-[var(--text-secondary)] mt-1 tabular-nums">
              {todayWaterLiters} L water recorded
            </p>
            <p className="text-xs text-[var(--text-muted)] mt-3">{t.nutritionSnapshot.note}</p>
          </section>
        );

      case 'exercise':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 mb-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Activity className="w-4 h-4 text-[var(--accent-primary)]" />
                {t.sections.exercise}
              </h2>
              <button
                type="button"
                onClick={() => onOpenHealth('exercise')}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                Open
              </button>
            </div>
            <p className="text-sm font-medium text-[var(--text-primary)] capitalize">
              {latestExercise ? (latestExercise.customName ?? latestExercise.type.replace('_', ' ')) : 'No activity yet'}
            </p>
            <p className="text-sm text-[var(--text-secondary)] mt-1 tabular-nums">
              {latestExercise ? `${latestExercise.durationMinutes} min · ${latestExercise.intensity}` : 'Log movement anytime'}
            </p>
            <p className="text-xs text-[var(--text-muted)] mt-3 tabular-nums">
              {exercises.length} sessions recorded
            </p>
          </section>
        );

      case 'sleepWellbeing':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 mb-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Moon className="w-4 h-4 text-[var(--accent-primary)]" />
                {t.sections.sleepWellbeing}
              </h2>
              <button
                type="button"
                onClick={() => onOpenHealth('sleep')}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                Open
              </button>
            </div>
            <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)]">
              {latestSleep ? formatMinutesToHours(latestSleep.durationMinutes) : '—'}
            </div>
            <p className="text-xs text-[var(--text-muted)] font-mono tabular-nums mt-1">
              {latestSleep ? `${latestSleep.bedtime} – ${latestSleep.wakeTime}` : 'No sleep logged'}
            </p>
            <p className="text-xs text-[var(--text-secondary)] mt-3">
              {latestWellbeing ? `${latestWellbeing.emotionalState}` : 'Optional check-in'}
            </p>
          </section>
        );

      case 'prayer':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Compass className="w-4 h-4 text-[var(--accent-primary)]" />
                {t.sections.prayer}
              </h2>
              <button
                type="button"
                onClick={() => onOpenLifeModule('prayer')}
                className="text-xs text-[var(--accent-primary)] hover:underline tabular-nums"
              >
                {checkedPrayerCount}/5 · Open
              </button>
            </div>

            <div className="grid grid-cols-5 gap-2 mt-4">
              {prayerCheckIns.map((p) => (
                <button
                  key={p.key}
                  type="button"
                  onClick={() => onTogglePrayer(p.key)}
                  className={`min-h-[68px] rounded-xl border p-2 flex flex-col items-center justify-center gap-1 transition-colors ${
                    p.checked
                      ? 'bg-[var(--bg-accent-soft)] border-[var(--accent-primary)] text-[var(--accent-primary)]'
                      : 'bg-[var(--bg-canvas)] border-[var(--border-hairline)] text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]'
                  }`}
                >
                  <span className="text-xs font-medium">{t.prayerLabels[p.key]}</span>
                  <span className="text-[11px] font-mono tabular-nums opacity-80">{p.time}</span>
                </button>
              ))}
            </div>

            <p className="text-xs text-[var(--text-muted)] mt-3">{t.prayerFooterNote}</p>
          </section>
        );

      case 'finance':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 mb-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Wallet className="w-4 h-4 text-[var(--accent-primary)]" />
                {t.sections.finance}
              </h2>
              <button
                type="button"
                onClick={() => onOpenLifeModule('finance')}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                {preferences.currency} · Open
              </button>
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div>
                <div className="text-xs text-[var(--text-muted)]">{t.financeSnapshot.incomeLabel}</div>
                <div className="text-xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                  {formatCurrency(monthIncome, preferences.currency)}
                </div>
              </div>
              <div>
                <div className="text-xs text-[var(--text-muted)]">{t.financeSnapshot.expenseLabel}</div>
                <div className="text-xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                  {formatCurrency(monthExpense, preferences.currency)}
                </div>
              </div>
            </div>
            <p className="text-xs text-[var(--text-muted)] mt-3">{t.financeSnapshot.note}</p>
          </section>
        );

      case 'insight':
        return (
          <section
            key={key}
            className="rounded-2xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-5 sm:p-6"
          >
            <div className="flex items-center justify-between gap-2 mb-2">
              <h2 className="text-sm font-semibold text-[var(--accent-primary)] inline-flex items-center gap-2">
                <Sparkles className="w-4 h-4" />
                {t.sections.insight}
              </h2>
              <span className="text-xs text-[var(--text-secondary)]">Phase 7</span>
            </div>
            <p className="text-sm sm:text-[15px] text-[var(--text-primary)] leading-relaxed max-w-3xl">
              {t.insightText}
            </p>
            <p className="text-xs text-[var(--text-secondary)] mt-2.5">{t.insightCaveat}</p>
          </section>
        );
    }
  };

  // Compact layout pairing: render snapshot cards in a balanced grid
  const visibleSections = sections.filter((s) => s.visible);
  const fullWidthKeys = new Set<DashboardSectionKey>(['overview', 'quickCapture', 'insight']);
  const halfWidthKeys = new Set<DashboardSectionKey>([
    'tasks',
    'schedule',
    'prayer',
    'reminders',
  ]);

  return (
    <div className="space-y-6">
      {/* Quiet Preview Bar + View State Switcher (for QA inspecting Sample/Empty/Loading/Error) */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-[var(--border-hairline)]">
        <p className="text-xs text-[var(--text-secondary)] leading-relaxed max-w-2xl">
          {dataState === 'sample' && t.previewNotice}
          {dataState === 'empty' && t.previewEmptyNotice}
          {dataState === 'loading' && t.previewLoadingNotice}
          {dataState === 'error' && t.previewErrorNotice}
        </p>

        <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] shrink-0 self-start sm:self-auto">
          {(['sample', 'empty', 'loading', 'error'] as const).map((mode) => (
            <button
              key={mode}
              type="button"
              onClick={() => onChangeDataState(mode)}
              className={`min-h-[30px] px-2.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                dataState === mode
                  ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              {t.dataStateOptions[mode]}
            </button>
          ))}
        </div>
      </div>

      {/* Loading State */}
      {dataState === 'loading' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5" aria-busy="true">
          <div className="lg:col-span-8 h-56 rounded-2xl bg-[var(--bg-subtle)] animate-pulse" />
          <div className="lg:col-span-4 h-56 rounded-2xl bg-[var(--bg-subtle)] animate-pulse" />
          <div className="lg:col-span-6 h-48 rounded-2xl bg-[var(--bg-subtle)] animate-pulse" />
          <div className="lg:col-span-6 h-48 rounded-2xl bg-[var(--bg-subtle)] animate-pulse" />
        </div>
      )}

      {/* Error State */}
      {dataState === 'error' && (
        <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-8 text-center space-y-4">
          <AlertCircle className="w-8 h-8 text-amber-600 mx-auto" />
          <div className="space-y-1">
            <h2 className="text-base font-semibold text-[var(--text-primary)]">
              {t.previewErrorNotice}
            </h2>
            <p className="text-sm text-[var(--text-secondary)]">
              Local storage remains intact. This preview lets you verify Phase 1 error recovery.
            </p>
          </div>
          <button
            type="button"
            onClick={() => onChangeDataState('sample')}
            className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium"
          >
            {t.retryAction}
          </button>
        </div>
      )}

      {/* Empty State */}
      {dataState === 'empty' && (
        <div className="space-y-5">
          <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-8 text-center space-y-3">
            <h2 className="text-lg font-semibold text-[var(--text-primary)]">
              {t.previewEmptyNotice}
            </h2>
            <p className="text-sm text-[var(--text-secondary)]">{t.emptyTaskText}</p>
            <button
              type="button"
              onClick={() => onChangeDataState('sample')}
              className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium"
            >
              {t.loadSampleAction}
            </button>
          </div>
          {renderSection('quickCapture')}
        </div>
      )}

      {/* Populated Sample State */}
      {dataState === 'sample' && (
        <div className="grid grid-cols-1 md:grid-cols-12 gap-5">
          {visibleSections.map((sec) => {
            const spanClass = fullWidthKeys.has(sec.key)
              ? 'md:col-span-12'
              : halfWidthKeys.has(sec.key)
              ? 'md:col-span-6'
              : 'md:col-span-6 lg:col-span-3';
            return (
              <div key={sec.key} className={spanClass}>
                {renderSection(sec.key)}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
