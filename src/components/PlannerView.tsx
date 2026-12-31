import React, { useMemo, useState } from 'react';
import {
  Bell,
  CalendarDays,
  Check,
  ChevronLeft,
  ChevronRight,
  Clock,
  Forward,
  Plus,
  Repeat,
  Trash2,
} from 'lucide-react';
import { Translations } from '../data/i18n';
import { addDaysIso, formatIsoDate, getTodayIso } from '../data/plannerSeed';
import {
  AppLanguage,
  GoalMilestoneNode,
  PlannerTask,
  PlannerViewMode,
  ReusableRoutine,
  UserPreferences,
} from '../types/mylife';
import { CarryForwardModal, TaskEditorModal } from './PlannerModals';

interface PlannerViewProps {
  t: Translations;
  language: AppLanguage;
  preferences: UserPreferences;
  tasks: PlannerTask[];
  routines: ReusableRoutine[];
  milestones: GoalMilestoneNode[];
  onAddTask: (task: Omit<PlannerTask, 'id'>) => void;
  onUpdateTask: (id: string, patch: Partial<PlannerTask>) => void;
  onToggleTask: (id: string) => void;
  onDeleteTask: (id: string) => void;
  onCarryForward: (ids: string[], targetDate: string) => void;
  onAddRoutine: (routine: Omit<ReusableRoutine, 'id'>) => void;
  onDeleteRoutine: (id: string) => void;
  onApplyRoutine: (routineId: string, targetDate: string) => number;
  onAddMilestone: (node: Omit<GoalMilestoneNode, 'id'>) => void;
  onCycleMilestoneStatus: (id: string) => void;
  onDeleteMilestone: (id: string) => void;
}

const WEEK_START_INDEX: Record<UserPreferences['weekStart'], number> = {
  Sunday: 0,
  Monday: 1,
  Saturday: 6,
};

function parseIso(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d);
}

function getWeekDates(anchorIso: string, weekStart: UserPreferences['weekStart']): string[] {
  const startDay = WEEK_START_INDEX[weekStart];
  const anchor = parseIso(anchorIso);
  const diff = (anchor.getDay() - startDay + 7) % 7;
  const start = new Date(anchor);
  start.setDate(anchor.getDate() - diff);
  return Array.from({ length: 7 }, (_, i) => {
    const dt = new Date(start);
    dt.setDate(start.getDate() + i);
    return formatIsoDate(dt);
  });
}

function getMonthGrid(anchorIso: string, weekStart: UserPreferences['weekStart']): Array<{ iso: string; inMonth: boolean }> {
  const startDay = WEEK_START_INDEX[weekStart];
  const anchor = parseIso(anchorIso);
  const firstOfMonth = new Date(anchor.getFullYear(), anchor.getMonth(), 1);
  const offset = (firstOfMonth.getDay() - startDay + 7) % 7;
  const gridStart = new Date(firstOfMonth);
  gridStart.setDate(firstOfMonth.getDate() - offset);

  return Array.from({ length: 42 }, (_, i) => {
    const dt = new Date(gridStart);
    dt.setDate(gridStart.getDate() + i);
    return {
      iso: formatIsoDate(dt),
      inMonth: dt.getMonth() === anchor.getMonth(),
    };
  });
}

function taskOccursOnDate(task: PlannerTask, dateIso: string): boolean {
  if (task.date === dateIso) return true;
  if (task.recurrence === 'none' || dateIso < task.date) return false;
  if (task.recurrence === 'daily') return true;
  const target = parseIso(dateIso);
  const base = parseIso(task.date);
  if (task.recurrence === 'weekly') return target.getDay() === base.getDay();
  if (task.recurrence === 'monthly') return target.getDate() === base.getDate();
  return false;
}

export const PlannerView: React.FC<PlannerViewProps> = ({
  t,
  language,
  preferences,
  tasks,
  routines,
  milestones,
  onAddTask,
  onUpdateTask,
  onToggleTask,
  onDeleteTask,
  onCarryForward,
  onAddRoutine,
  onDeleteRoutine,
  onApplyRoutine,
  onAddMilestone,
  onCycleMilestoneStatus,
  onDeleteMilestone,
}) => {
  const todayIso = getTodayIso();
  const [mode, setMode] = useState<PlannerViewMode>('daily');
  const [selectedDate, setSelectedDate] = useState<string>(todayIso);
  const [editorOpen, setEditorOpen] = useState(false);
  const [editingTask, setEditingTask] = useState<PlannerTask | null>(null);
  const [carryOpen, setCarryOpen] = useState(false);
  const [routineNotice, setRoutineNotice] = useState<string | null>(null);

  // New routine quick builder
  const [routineName, setRoutineName] = useState('');
  const [routineStepTitle, setRoutineStepTitle] = useState('');
  const [routineStepTime, setRoutineStepTime] = useState('07:30');

  // New milestone quick form
  const [msTitle, setMsTitle] = useState('');
  const [msLevel, setMsLevel] = useState<GoalMilestoneNode['level']>('monthly');
  const [msPeriod, setMsPeriod] = useState('Next month');

  const locale = language === 'bn' ? 'bn-BD' : language === 'ar' ? 'ar-EG' : 'en-US';

  const dayTasks = useMemo(() => {
    return tasks
      .filter((task) => taskOccursOnDate(task, selectedDate))
      .sort((a, b) => (a.dueTime ?? '99:99').localeCompare(b.dueTime ?? '99:99'));
  }, [tasks, selectedDate]);

  const carryCandidates = useMemo(() => {
    return tasks.filter(
      (task) => !task.done && task.recurrence === 'none' && task.date < selectedDate
    );
  }, [tasks, selectedDate]);

  const weekDates = useMemo(
    () => getWeekDates(selectedDate, preferences.weekStart),
    [selectedDate, preferences.weekStart]
  );

  const monthGrid = useMemo(
    () => getMonthGrid(selectedDate, preferences.weekStart),
    [selectedDate, preferences.weekStart]
  );

  const weekdayLabels = useMemo(() => {
    return weekDates.map((iso) =>
      new Intl.DateTimeFormat(locale, { weekday: 'short' }).format(parseIso(iso))
    );
  }, [weekDates, locale]);

  const openCount = dayTasks.filter((item) => !item.done).length;
  const doneCount = dayTasks.filter((item) => item.done).length;

  const handleSaveTask = (data: Omit<PlannerTask, 'id'>, editId?: string) => {
    if (editId) {
      onUpdateTask(editId, data);
    } else {
      onAddTask(data);
    }
  };

  const handleApplyRoutine = (routineId: string) => {
    const added = onApplyRoutine(routineId, selectedDate);
    setRoutineNotice(
      added > 0
        ? `${t.planner.routineApplied} ${selectedDate} (+${added})`
        : `Already applied to ${selectedDate}`
    );
    window.setTimeout(() => setRoutineNotice(null), 2400);
  };

  const handleCreateRoutine = (e: React.FormEvent) => {
    e.preventDefault();
    if (!routineName.trim() || !routineStepTitle.trim()) return;
    onAddRoutine({
      name: routineName.trim(),
      recurrence: 'daily',
      active: true,
      items: [
        {
          id: `ri_${Date.now()}`,
          title: routineStepTitle.trim(),
          startTime: routineStepTime,
          durationMinutes: 30,
          category: 'Routine',
        },
      ],
    });
    setRoutineName('');
    setRoutineStepTitle('');
  };

  const handleAddMilestone = (e: React.FormEvent) => {
    e.preventDefault();
    if (!msTitle.trim()) return;
    onAddMilestone({
      title: msTitle.trim(),
      level: msLevel,
      periodLabel: msPeriod.trim() || msLevel,
      category: 'Personal',
      status: 'planned',
    });
    setMsTitle('');
  };

  const formattedSelected = new Intl.DateTimeFormat(locale, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  }).format(parseIso(selectedDate));

  const currentYear = parseIso(selectedDate).getFullYear();

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 pb-5 border-b border-[var(--border-hairline)]">
        <div>
          <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 2 · Local Offline Planner</p>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
            {t.planner.title}
          </h1>
          <p className="text-sm text-[var(--text-secondary)] mt-1.5 max-w-2xl leading-relaxed">
            {t.planner.subtitle}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {carryCandidates.length > 0 && (
            <button
              type="button"
              onClick={() => setCarryOpen(true)}
              className="min-h-[42px] px-3.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-xs font-medium text-[var(--text-primary)] hover:bg-[var(--bg-subtle)] inline-flex items-center gap-2 whitespace-nowrap"
            >
              <Forward className="w-4 h-4 text-[var(--accent-primary)]" />
              <span>
                {t.planner.carryForwardBtn} ({carryCandidates.length})
              </span>
            </button>
          )}
          <button
            type="button"
            onClick={() => {
              setEditingTask(null);
              setEditorOpen(true);
            }}
            className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium inline-flex items-center gap-1.5 hover:opacity-92 whitespace-nowrap"
          >
            <Plus className="w-4 h-4" />
            <span>{t.planner.addItem}</span>
          </button>
        </div>
      </div>

      {/* Mode segmented tabs */}
      <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] overflow-x-auto">
        {(['daily', 'weekly', 'monthly', 'yearly', 'routines', 'milestones'] as const).map((tab) => (
          <button
            key={tab}
            type="button"
            onClick={() => setMode(tab)}
            className={`min-h-[36px] px-3.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
              mode === tab
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            {t.planner.tabs[tab]}
          </button>
        ))}
      </div>

      {/* Date navigation bar (shared for Daily / Weekly / Monthly / Yearly) */}
      {(mode === 'daily' || mode === 'weekly' || mode === 'monthly') && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] px-4 py-3">
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                setSelectedDate(
                  addDaysIso(selectedDate, mode === 'monthly' ? -30 : mode === 'weekly' ? -7 : -1)
                )
              }
              className="min-h-[38px] min-w-[38px] flex items-center justify-center rounded-xl border border-[var(--border-hairline)] text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
              aria-label="Previous"
            >
              <ChevronLeft className="w-4 h-4 rtl:rotate-180" />
            </button>
            <button
              type="button"
              onClick={() => setSelectedDate(todayIso)}
              className="min-h-[38px] px-3 rounded-xl bg-[var(--bg-subtle)] text-xs font-medium text-[var(--text-primary)] hover:bg-[var(--bg-accent-soft)] whitespace-nowrap"
            >
              {t.planner.todayBtn}
            </button>
            <button
              type="button"
              onClick={() =>
                setSelectedDate(
                  addDaysIso(selectedDate, mode === 'monthly' ? 30 : mode === 'weekly' ? 7 : 1)
                )
              }
              className="min-h-[38px] min-w-[38px] flex items-center justify-center rounded-xl border border-[var(--border-hairline)] text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
              aria-label="Next"
            >
              <ChevronRight className="w-4 h-4 rtl:rotate-180" />
            </button>
          </div>

          <div className="text-sm font-medium text-[var(--text-primary)] tabular-nums">
            {mode === 'monthly'
              ? new Intl.DateTimeFormat(locale, { month: 'long', year: 'numeric' }).format(
                  parseIso(selectedDate)
                )
              : formattedSelected}
          </div>

          <input
            type="date"
            value={selectedDate}
            onChange={(e) => e.target.value && setSelectedDate(e.target.value)}
            className="min-h-[38px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs text-[var(--text-primary)] tabular-nums"
            aria-label={t.planner.dateLabel}
          />
        </div>
      )}

      {/* DAILY VIEW */}
      {mode === 'daily' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <section className="lg:col-span-8 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6">
            <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.planner.timeBlocksTitle}
              </h2>
              <span className="text-xs text-[var(--text-muted)] tabular-nums">
                {openCount} {t.planner.openCount} · {doneCount} {t.planner.doneCount}
              </span>
            </div>

            {dayTasks.length === 0 ? (
              <div className="py-10 text-center space-y-3">
                <CalendarDays className="w-7 h-7 text-[var(--text-muted)] mx-auto" />
                <p className="text-sm text-[var(--text-secondary)]">{t.planner.emptyDay}</p>
                <button
                  type="button"
                  onClick={() => {
                    setEditingTask(null);
                    setEditorOpen(true);
                  }}
                  className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
                >
                  {t.planner.addItem}
                </button>
              </div>
            ) : (
              <ul className="divide-y divide-[var(--border-hairline)]">
                {dayTasks.map((task) => (
                  <li key={task.id} className="py-3.5 flex items-start gap-3">
                    <button
                      type="button"
                      onClick={() => onToggleTask(task.id)}
                      className={`mt-0.5 w-5 h-5 rounded-md border flex items-center justify-center shrink-0 transition-colors ${
                        task.done
                          ? 'bg-[var(--accent-primary)] border-[var(--accent-primary)] text-[var(--accent-on-primary)]'
                          : 'border-[var(--border-hairline)] bg-[var(--bg-canvas)]'
                      }`}
                      aria-label={task.title}
                    >
                      {task.done && <Check className="w-3.5 h-3.5" />}
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        setEditingTask(task);
                        setEditorOpen(true);
                      }}
                      className="flex-1 min-w-0 text-start group"
                    >
                      <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
                        <span
                          className={`text-sm font-medium group-hover:text-[var(--accent-primary)] transition-colors ${
                            task.done ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                          }`}
                        >
                          {task.title}
                        </span>
                      </div>
                      <div className="text-xs text-[var(--text-muted)] mt-1 tabular-nums flex flex-wrap items-center gap-x-2 gap-y-0.5">
                        {task.dueTime && (
                          <span className="inline-flex items-center gap-1 font-mono">
                            <Clock className="w-3 h-3" />
                            {task.dueTime}
                            {task.durationMinutes ? ` (${task.durationMinutes}m)` : ''}
                          </span>
                        )}
                        <span>· {t.planner.kinds[task.kind]}</span>
                        <span>· {task.category}</span>
                        <span>· {t.planner.priorities[task.priority]}</span>
                        {task.recurrence !== 'none' && (
                          <span className="inline-flex items-center gap-1">
                            · <Repeat className="w-3 h-3" /> {t.planner.recurrences[task.recurrence]}
                          </span>
                        )}
                        {task.exactAlarmRequested && (
                          <span className="inline-flex items-center gap-1 text-[var(--accent-primary)]">
                            · <Bell className="w-3 h-3" /> Exact alarm
                          </span>
                        )}
                        {task.carriedFromDate && (
                          <span>· Moved from {task.carriedFromDate}</span>
                        )}
                      </div>
                      {task.notes && (
                        <p className="text-xs text-[var(--text-secondary)] mt-1.5 leading-relaxed">
                          {task.notes}
                        </p>
                      )}
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>

          {/* Right rail: Quick apply routine + Android alarm policy */}
          <aside className="lg:col-span-4 space-y-4">
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                  {t.planner.tabs.routines}
                </h2>
                <button
                  type="button"
                  onClick={() => setMode('routines')}
                  className="text-xs text-[var(--accent-primary)] hover:underline"
                >
                  Manage
                </button>
              </div>
              {routineNotice && (
                <p className="text-xs text-[var(--accent-primary)] bg-[var(--bg-accent-soft)] rounded-lg px-3 py-2">
                  {routineNotice}
                </p>
              )}
              <ul className="space-y-2">
                {routines.map((rt) => (
                  <li
                    key={rt.id}
                    className="flex items-center justify-between gap-2 py-2 border-b border-[var(--border-hairline)] last:border-b-0"
                  >
                    <div className="min-w-0">
                      <div className="text-xs font-medium text-[var(--text-primary)] truncate">
                        {rt.name}
                      </div>
                      <div className="text-[11px] text-[var(--text-muted)] tabular-nums">
                        {rt.items.length} steps · {t.planner.recurrences[rt.recurrence]}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleApplyRoutine(rt.id)}
                      className="min-h-[32px] px-2.5 rounded-lg bg-[var(--bg-subtle)] hover:bg-[var(--bg-accent-soft)] text-[11px] font-medium text-[var(--text-primary)] whitespace-nowrap shrink-0"
                    >
                      {t.planner.applyRoutineBtn}
                    </button>
                  </li>
                ))}
              </ul>
            </section>

            <section className="rounded-2xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-4">
              <div className="flex items-center gap-2 text-xs font-medium text-[var(--accent-primary)]">
                <Bell className="w-4 h-4 shrink-0" />
                <span>Android Alarm &amp; Reminder Policy</span>
              </div>
              <p className="text-xs text-[var(--text-secondary)] mt-2 leading-relaxed">
                {t.planner.alarmNotice}
              </p>
            </section>
          </aside>
        </div>
      )}

      {/* WEEKLY VIEW */}
      {mode === 'weekly' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-7 gap-3">
          {weekDates.map((iso, idx) => {
            const list = tasks.filter((task) => taskOccursOnDate(task, iso));
            const isToday = iso === todayIso;
            const isSelected = iso === selectedDate;
            return (
              <button
                key={iso}
                type="button"
                onClick={() => {
                  setSelectedDate(iso);
                  setMode('daily');
                }}
                className={`text-start rounded-2xl border p-3.5 min-h-[140px] flex flex-col justify-between transition-colors ${
                  isSelected
                    ? 'bg-[var(--bg-accent-soft)] border-[var(--accent-primary)]'
                    : 'bg-[var(--bg-surface)] border-[var(--border-hairline)] hover:border-[var(--accent-primary)]'
                }`}
              >
                <div>
                  <div className="flex items-center justify-between gap-2 pb-2 border-b border-[var(--border-hairline)]">
                    <span className="text-xs font-medium text-[var(--text-secondary)]">
                      {weekdayLabels[idx]}
                    </span>
                    <span
                      className={`text-xs font-mono tabular-nums ${
                        isToday ? 'text-[var(--accent-primary)] font-semibold' : 'text-[var(--text-muted)]'
                      }`}
                    >
                      {iso.slice(8)}
                    </span>
                  </div>
                  <ul className="mt-2.5 space-y-1.5">
                    {list.slice(0, 3).map((item) => (
                      <li
                        key={item.id}
                        className={`text-[11px] leading-snug truncate ${
                          item.done ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                        }`}
                      >
                        {item.dueTime ? `${item.dueTime} ` : ''}
                        {item.title}
                      </li>
                    ))}
                  </ul>
                </div>
                <div className="text-[11px] text-[var(--text-muted)] tabular-nums pt-2">
                  {list.length} {list.length === 1 ? 'item' : 'items'}
                </div>
              </button>
            );
          })}
        </div>
      )}

      {/* MONTHLY VIEW */}
      {mode === 'monthly' && (
        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-4 sm:p-5 space-y-4">
          <div className="grid grid-cols-7 gap-1 text-center text-xs text-[var(--text-muted)]">
            {weekdayLabels.map((lbl) => (
              <div key={lbl} className="py-1 font-medium">
                {lbl}
              </div>
            ))}
          </div>
          <div className="grid grid-cols-7 gap-1">
            {monthGrid.map(({ iso, inMonth }) => {
              const count = tasks.filter((task) => taskOccursOnDate(task, iso)).length;
              const isToday = iso === todayIso;
              const isSelected = iso === selectedDate;
              return (
                <button
                  key={iso}
                  type="button"
                  onClick={() => {
                    setSelectedDate(iso);
                    setMode('daily');
                  }}
                  className={`min-h-[54px] sm:min-h-[68px] p-1.5 rounded-xl border flex flex-col items-start justify-between transition-colors ${
                    isSelected
                      ? 'bg-[var(--bg-accent-soft)] border-[var(--accent-primary)]'
                      : isToday
                      ? 'bg-[var(--bg-subtle)] border-[var(--accent-primary)]'
                      : 'border-[var(--border-hairline)] hover:bg-[var(--bg-subtle)]'
                  } ${inMonth ? '' : 'opacity-40'}`}
                >
                  <span className="text-xs font-mono tabular-nums text-[var(--text-primary)]">
                    {Number(iso.slice(8))}
                  </span>
                  {count > 0 && (
                    <span className="text-[10px] font-mono tabular-nums text-[var(--accent-primary)]">
                      {count}
                    </span>
                  )}
                </button>
              );
            })}
          </div>
        </section>
      )}

      {/* YEARLY VIEW */}
      {mode === 'yearly' && (
        <div className="space-y-4">
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3.5">
            {Array.from({ length: 12 }, (_, monthIdx) => {
              const prefix = `${currentYear}-${String(monthIdx + 1).padStart(2, '0')}`;
              const monthTasks = tasks.filter((item) => item.date.startsWith(prefix));
              const monthName = new Intl.DateTimeFormat(locale, { month: 'long' }).format(
                new Date(currentYear, monthIdx, 1)
              );
              return (
                <button
                  key={prefix}
                  type="button"
                  onClick={() => {
                    setSelectedDate(`${prefix}-01`);
                    setMode('monthly');
                  }}
                  className="text-start rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-4 hover:border-[var(--accent-primary)] transition-colors space-y-2"
                >
                  <div className="text-sm font-semibold text-[var(--text-primary)]">{monthName}</div>
                  <div className="text-xs text-[var(--text-muted)] tabular-nums">
                    {monthTasks.length} scheduled · {currentYear}
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* ROUTINES VIEW */}
      {mode === 'routines' && (
        <div className="space-y-5">
          {routineNotice && (
            <p className="text-xs text-[var(--accent-primary)] bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] rounded-xl px-4 py-2.5">
              {routineNotice}
            </p>
          )}

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {routines.map((rt) => (
              <section
                key={rt.id}
                className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 flex flex-col justify-between gap-4"
              >
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h2 className="text-sm font-semibold text-[var(--text-primary)]">{rt.name}</h2>
                      <p className="text-xs text-[var(--text-muted)] mt-0.5">
                        {t.planner.recurrences[rt.recurrence]} · {rt.items.length} steps
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => onDeleteRoutine(rt.id)}
                      className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600 hover:bg-[var(--bg-subtle)]"
                      aria-label="Delete routine"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                  <ul className="divide-y divide-[var(--border-hairline)] border-t border-[var(--border-hairline)]">
                    {rt.items.map((step) => (
                      <li key={step.id} className="py-2 flex items-center justify-between gap-2 text-xs">
                        <span className="text-[var(--text-primary)] truncate">{step.title}</span>
                        <span className="font-mono tabular-nums text-[var(--text-muted)] shrink-0">
                          {step.startTime}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>

                <button
                  type="button"
                  onClick={() => handleApplyRoutine(rt.id)}
                  className="w-full min-h-[40px] rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
                >
                  {t.planner.applyRoutineBtn} ({selectedDate})
                </button>
              </section>
            ))}
          </div>

          <form
            onSubmit={handleCreateRoutine}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3"
          >
            <h3 className="text-sm font-semibold text-[var(--text-primary)]">
              {t.planner.newRoutineBtn}
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
              <input
                type="text"
                value={routineName}
                onChange={(e) => setRoutineName(e.target.value)}
                placeholder={t.planner.routineNamePlaceholder}
                className="sm:col-span-2 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
              <input
                type="text"
                value={routineStepTitle}
                onChange={(e) => setRoutineStepTitle(e.target.value)}
                placeholder="First step title…"
                className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
              <div className="flex gap-2">
                <input
                  type="time"
                  value={routineStepTime}
                  onChange={(e) => setRoutineStepTime(e.target.value)}
                  className="flex-1 min-h-[42px] px-2.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] tabular-nums"
                />
                <button
                  type="submit"
                  className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium whitespace-nowrap"
                >
                  Save
                </button>
              </div>
            </div>
          </form>
        </div>
      )}

      {/* MILESTONES / ROADMAP HIERARCHY VIEW */}
      {mode === 'milestones' && (
        <div className="space-y-5">
          <div className="rounded-2xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-4 text-xs text-[var(--text-secondary)] leading-relaxed">
            {t.planner.milestoneHierarchyNote}
          </div>

          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] divide-y divide-[var(--border-hairline)]">
            {(['yearly', 'quarterly', 'monthly', 'weekly', 'daily'] as const).map((level, idx) => {
              const levelItems = milestones.filter((m) => m.level === level);
              if (levelItems.length === 0) return null;
              return (
                <div key={level} className="p-4 sm:p-5 space-y-2.5" style={{ paddingInlineStart: `${16 + idx * 12}px` }}>
                  <div className="text-xs font-medium text-[var(--accent-primary)]">
                    {t.planner.milestoneLevels[level]}
                  </div>
                  {levelItems.map((item) => (
                    <div key={item.id} className="flex items-center justify-between gap-3">
                      <button
                        type="button"
                        onClick={() => onCycleMilestoneStatus(item.id)}
                        className="text-start flex-1 min-w-0"
                      >
                        <div
                          className={`text-sm ${
                            item.status === 'done'
                              ? 'line-through text-[var(--text-muted)]'
                              : 'text-[var(--text-primary)]'
                          }`}
                        >
                          {item.title}
                        </div>
                        <div className="text-xs text-[var(--text-muted)]">
                          {item.periodLabel} · {item.category} · {item.status}
                        </div>
                      </button>
                      <button
                        type="button"
                        onClick={() => onDeleteMilestone(item.id)}
                        className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600 hover:bg-[var(--bg-subtle)]"
                        aria-label="Delete milestone"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ))}
                </div>
              );
            })}
          </section>

          <form
            onSubmit={handleAddMilestone}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 grid grid-cols-1 sm:grid-cols-4 gap-3"
          >
            <input
              type="text"
              value={msTitle}
              onChange={(e) => setMsTitle(e.target.value)}
              placeholder="New goal milestone…"
              className="sm:col-span-2 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <select
              value={msLevel}
              onChange={(e) => setMsLevel(e.target.value as GoalMilestoneNode['level'])}
              className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            >
              {(['yearly', 'quarterly', 'monthly', 'weekly', 'daily'] as const).map((lv) => (
                <option key={lv} value={lv}>
                  {t.planner.milestoneLevels[lv]}
                </option>
              ))}
            </select>
            <div className="flex gap-2">
              <input
                type="text"
                value={msPeriod}
                onChange={(e) => setMsPeriod(e.target.value)}
                placeholder="Period"
                className="flex-1 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
              <button
                type="submit"
                className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium whitespace-nowrap"
              >
                {t.planner.addMilestoneBtn}
              </button>
            </div>
          </form>
        </div>
      )}

      <TaskEditorModal
        open={editorOpen}
        initialTask={editingTask}
        defaultDate={selectedDate}
        t={t}
        onClose={() => setEditorOpen(false)}
        onSave={handleSaveTask}
        onDelete={onDeleteTask}
      />

      <CarryForwardModal
        open={carryOpen}
        candidates={carryCandidates}
        targetDate={selectedDate}
        t={t}
        onClose={() => setCarryOpen(false)}
        onConfirm={(ids) => onCarryForward(ids, selectedDate)}
      />
    </div>
  );
};
