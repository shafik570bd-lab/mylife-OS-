import React, { useState, useEffect } from 'react';
import { X, Bell, Trash2 } from 'lucide-react';
import { Translations } from '../data/i18n';
import { PlannerTask, RecurrenceRule, TaskPriority } from '../types/mylife';

const CATEGORIES = ['Study', 'Tutoring', 'Health', 'Exercise', 'Finance', 'Prayer', 'Personal'];

interface TaskEditorModalProps {
  open: boolean;
  initialTask: PlannerTask | null;
  defaultDate: string;
  t: Translations;
  onClose: () => void;
  onSave: (data: Omit<PlannerTask, 'id'>, editId?: string) => void;
  onDelete?: (id: string) => void;
}

export const TaskEditorModal: React.FC<TaskEditorModalProps> = ({
  open,
  initialTask,
  defaultDate,
  t,
  onClose,
  onSave,
  onDelete,
}) => {
  const [title, setTitle] = useState('');
  const [date, setDate] = useState(defaultDate);
  const [dueTime, setDueTime] = useState('09:00');
  const [durationMinutes, setDurationMinutes] = useState(45);
  const [category, setCategory] = useState('Study');
  const [priority, setPriority] = useState<TaskPriority>('medium');
  const [kind, setKind] = useState<PlannerTask['kind']>('task');
  const [recurrence, setRecurrence] = useState<RecurrenceRule>('none');
  const [notes, setNotes] = useState('');
  const [exactAlarmRequested, setExactAlarmRequested] = useState(false);

  useEffect(() => {
    if (!open) return;
    if (initialTask) {
      setTitle(initialTask.title);
      setDate(initialTask.date);
      setDueTime(initialTask.dueTime ?? '');
      setDurationMinutes(initialTask.durationMinutes ?? 45);
      setCategory(initialTask.category);
      setPriority(initialTask.priority);
      setKind(initialTask.kind);
      setRecurrence(initialTask.recurrence);
      setNotes(initialTask.notes ?? '');
      setExactAlarmRequested(Boolean(initialTask.exactAlarmRequested));
    } else {
      setTitle('');
      setDate(defaultDate);
      setDueTime('10:00');
      setDurationMinutes(45);
      setCategory('Study');
      setPriority('medium');
      setKind('task');
      setRecurrence('none');
      setNotes('');
      setExactAlarmRequested(false);
    }
  }, [open, initialTask, defaultDate]);

  if (!open) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = title.trim();
    if (!trimmed) return;
    onSave(
      {
        title: trimmed,
        date,
        dueTime: dueTime || undefined,
        durationMinutes: durationMinutes > 0 ? durationMinutes : undefined,
        category,
        priority,
        done: initialTask?.done ?? false,
        kind,
        recurrence,
        notes: notes.trim() || undefined,
        exactAlarmRequested: kind === 'reminder' ? exactAlarmRequested : false,
        routineId: initialTask?.routineId,
        carriedFromDate: initialTask?.carriedFromDate,
      },
      initialTask?.id
    );
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/45 backdrop-blur-xs p-0 sm:p-6"
      role="dialog"
      aria-modal="true"
      onClick={onClose}
    >
      <div
        className="w-full sm:max-w-lg max-h-[90vh] overflow-y-auto rounded-t-3xl sm:rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-3 pb-4 border-b border-[var(--border-hairline)]">
          <h2 className="text-lg font-semibold text-[var(--text-primary)]">
            {initialTask ? t.planner.editItem : t.planner.addItem}
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
            aria-label={t.planner.cancel}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4 pt-4">
          <input
            type="text"
            required
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder={t.planner.titlePlaceholder}
            className="w-full min-h-[44px] px-3.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-[var(--accent-primary)]"
          />

          <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[var(--bg-subtle)]">
            {(['task', 'appointment', 'reminder'] as const).map((k) => (
              <button
                key={k}
                type="button"
                onClick={() => setKind(k)}
                className={`min-h-[36px] rounded-lg text-xs font-medium transition-colors ${
                  kind === k
                    ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                    : 'text-[var(--text-secondary)]'
                }`}
              >
                {t.planner.kinds[k]}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <label className="space-y-1 text-xs text-[var(--text-secondary)]">
              <span>{t.planner.dateLabel}</span>
              <input
                type="date"
                value={date}
                onChange={(e) => setDate(e.target.value)}
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] tabular-nums"
              />
            </label>
            <label className="space-y-1 text-xs text-[var(--text-secondary)]">
              <span>{t.planner.timeLabel}</span>
              <input
                type="time"
                value={dueTime}
                onChange={(e) => setDueTime(e.target.value)}
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] tabular-nums"
              />
            </label>
            <label className="space-y-1 text-xs text-[var(--text-secondary)]">
              <span>{t.planner.durationLabel}</span>
              <input
                type="number"
                min={5}
                max={480}
                step={5}
                value={durationMinutes}
                onChange={(e) => setDurationMinutes(Number(e.target.value))}
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] tabular-nums"
              />
            </label>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <label className="space-y-1 text-xs text-[var(--text-secondary)]">
              <span>{t.planner.categoryLabel}</span>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              >
                {CATEGORIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </label>

            <label className="space-y-1 text-xs text-[var(--text-secondary)]">
              <span>{t.planner.priorityLabel}</span>
              <select
                value={priority}
                onChange={(e) => setPriority(e.target.value as TaskPriority)}
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              >
                <option value="high">{t.planner.priorities.high}</option>
                <option value="medium">{t.planner.priorities.medium}</option>
                <option value="calm">{t.planner.priorities.calm}</option>
              </select>
            </label>

            <label className="space-y-1 text-xs text-[var(--text-secondary)]">
              <span>{t.planner.recurrenceLabel}</span>
              <select
                value={recurrence}
                onChange={(e) => setRecurrence(e.target.value as RecurrenceRule)}
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              >
                <option value="none">{t.planner.recurrences.none}</option>
                <option value="daily">{t.planner.recurrences.daily}</option>
                <option value="weekly">{t.planner.recurrences.weekly}</option>
                <option value="monthly">{t.planner.recurrences.monthly}</option>
                <option value="custom">{t.planner.recurrences.custom}</option>
              </select>
            </label>
          </div>

          {kind === 'reminder' && (
            <div className="rounded-xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-3.5 space-y-2">
              <label className="flex items-center gap-2.5 text-xs font-medium text-[var(--text-primary)] cursor-pointer">
                <input
                  type="checkbox"
                  checked={exactAlarmRequested}
                  onChange={(e) => setExactAlarmRequested(e.target.checked)}
                  className="w-4 h-4 accent-[var(--accent-primary)]"
                />
                <Bell className="w-3.5 h-3.5 text-[var(--accent-primary)]" />
                <span>{t.planner.exactAlarmLabel}</span>
              </label>
              <p className="text-[11px] text-[var(--text-secondary)] leading-relaxed">
                {t.planner.alarmNotice}
              </p>
            </div>
          )}

          <textarea
            rows={2}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder={t.planner.notesPlaceholder}
            className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-[var(--accent-primary)]"
          />

          <div className="flex items-center justify-between gap-3 pt-2 border-t border-[var(--border-hairline)]">
            {initialTask && onDelete ? (
              <button
                type="button"
                onClick={() => {
                  onDelete(initialTask.id);
                  onClose();
                }}
                className="min-h-[42px] px-3.5 rounded-xl text-xs font-medium text-red-600 hover:bg-red-500/10 inline-flex items-center gap-1.5"
              >
                <Trash2 className="w-4 h-4" />
                <span>{t.planner.deleteItem}</span>
              </button>
            ) : (
              <div />
            )}

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onClose}
                className="min-h-[42px] px-4 rounded-xl border border-[var(--border-hairline)] text-xs font-medium text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
              >
                {t.planner.cancel}
              </button>
              <button
                type="submit"
                className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium hover:opacity-92"
              >
                {t.planner.saveItem}
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
};

interface CarryForwardModalProps {
  open: boolean;
  candidates: PlannerTask[];
  targetDate: string;
  t: Translations;
  onClose: () => void;
  onConfirm: (selectedIds: string[]) => void;
}

export const CarryForwardModal: React.FC<CarryForwardModalProps> = ({
  open,
  candidates,
  targetDate,
  t,
  onClose,
  onConfirm,
}) => {
  const [selected, setSelected] = useState<string[]>([]);

  useEffect(() => {
    if (open) {
      setSelected(candidates.map((c) => c.id));
    }
  }, [open, candidates]);

  if (!open) return null;

  const toggle = (id: string) => {
    setSelected((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/45 backdrop-blur-xs p-0 sm:p-6"
      role="dialog"
      aria-modal="true"
      onClick={onClose}
    >
      <div
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6 space-y-4 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="text-base font-semibold text-[var(--text-primary)]">
              {t.planner.carryForwardTitle}
            </h2>
            <p className="text-xs text-[var(--text-secondary)] mt-1">
              {t.planner.carryForwardDesc} ({targetDate})
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {candidates.length === 0 ? (
          <p className="text-sm text-[var(--text-muted)] py-4">{t.planner.carryForwardEmpty}</p>
        ) : (
          <ul className="divide-y divide-[var(--border-hairline)] border-y border-[var(--border-hairline)] max-h-60 overflow-y-auto">
            {candidates.map((task) => (
              <li key={task.id}>
                <label className="py-3 flex items-start gap-3 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={selected.includes(task.id)}
                    onChange={() => toggle(task.id)}
                    className="mt-0.5 w-4 h-4 accent-[var(--accent-primary)] shrink-0"
                  />
                  <span className="min-w-0">
                    <span className="block text-sm text-[var(--text-primary)]">{task.title}</span>
                    <span className="block text-xs text-[var(--text-muted)] tabular-nums">
                      {task.date} · {task.category}
                    </span>
                  </span>
                </label>
              </li>
            ))}
          </ul>
        )}

        <div className="flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[40px] px-4 rounded-xl border border-[var(--border-hairline)] text-xs font-medium text-[var(--text-secondary)]"
          >
            {t.planner.cancel}
          </button>
          <button
            type="button"
            disabled={selected.length === 0}
            onClick={() => {
              onConfirm(selected);
              onClose();
            }}
            className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium disabled:opacity-40"
          >
            {t.planner.carryForwardConfirm} ({selected.length})
          </button>
        </div>
      </div>
    </div>
  );
};
