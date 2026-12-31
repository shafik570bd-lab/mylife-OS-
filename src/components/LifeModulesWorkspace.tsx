import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  BookMarked,
  Briefcase,
  Check,
  Compass,
  Plus,
  Repeat,
  Target,
  Trash2,
  Wallet,
} from 'lucide-react';
import { formatCurrency } from '../data/lifeSeed';
import { getTodayIso } from '../data/plannerSeed';
import {
  FinanceTransaction,
  HabitItem,
  JournalEntry,
  LifeGoal,
  LifeWorkspaceTab,
  PrayerCheckIn,
  PrayerSettings,
  SavingsGoal,
  ShoppingItem,
  TutoringLesson,
  TutoringStudent,
  UserPreferences,
} from '../types/mylife';

interface LifeModulesWorkspaceProps {
  initialTab: LifeWorkspaceTab;
  onBackToLife: () => void;
  currency: UserPreferences['currency'];
  students: TutoringStudent[];
  onAddStudent: (s: Omit<TutoringStudent, 'id'>) => void;
  onDeleteStudent: (id: string) => void;
  lessons: TutoringLesson[];
  onAddLesson: (l: Omit<TutoringLesson, 'id'>) => void;
  onToggleLessonPaid: (id: string) => void;
  transactions: FinanceTransaction[];
  onAddTransaction: (tx: Omit<FinanceTransaction, 'id'>) => void;
  onDeleteTransaction: (id: string) => void;
  savingsGoals: SavingsGoal[];
  onContributeSavings: (id: string, delta: number) => void;
  shoppingItems: ShoppingItem[];
  onAddShoppingItem: (label: string, cost?: number) => void;
  onToggleShoppingItem: (id: string) => void;
  onDeleteShoppingItem: (id: string) => void;
  lifeGoals: LifeGoal[];
  onAddLifeGoal: (g: Omit<LifeGoal, 'id'>) => void;
  onUpdateLifeGoalProgress: (id: string, pct: number) => void;
  onDeleteLifeGoal: (id: string) => void;
  habits: HabitItem[];
  onAddHabit: (name: string, schedule: string) => void;
  onToggleHabitForDate: (id: string, dateIso: string) => void;
  onDeleteHabit: (id: string) => void;
  prayerCheckIns: PrayerCheckIn[];
  onTogglePrayer: (key: PrayerCheckIn['key']) => void;
  prayerSettings: PrayerSettings;
  onUpdatePrayerSettings: (patch: Partial<PrayerSettings>) => void;
  journalEntries: JournalEntry[];
  onAddJournalEntry: (j: Omit<JournalEntry, 'id'>) => void;
  onDeleteJournalEntry: (id: string) => void;
}

const PRAYER_NAMES: Record<PrayerCheckIn['key'], string> = {
  fajr: 'Fajr',
  dhuhr: 'Dhuhr',
  asr: 'Asr',
  maghrib: 'Maghrib',
  isha: 'Isha',
};

export const LifeModulesWorkspace: React.FC<LifeModulesWorkspaceProps> = ({
  initialTab,
  onBackToLife,
  currency,
  students,
  onAddStudent,
  onDeleteStudent,
  lessons,
  onAddLesson,
  onToggleLessonPaid,
  transactions,
  onAddTransaction,
  onDeleteTransaction,
  savingsGoals,
  onContributeSavings,
  shoppingItems,
  onAddShoppingItem,
  onToggleShoppingItem,
  onDeleteShoppingItem,
  lifeGoals,
  onAddLifeGoal,
  onUpdateLifeGoalProgress,
  onDeleteLifeGoal,
  habits,
  onAddHabit,
  onToggleHabitForDate,
  onDeleteHabit,
  prayerCheckIns,
  onTogglePrayer,
  prayerSettings,
  onUpdatePrayerSettings,
  journalEntries,
  onAddJournalEntry,
  onDeleteJournalEntry,
}) => {
  const today = getTodayIso();
  const [tab, setTab] = useState<LifeWorkspaceTab>(initialTab);

  // Tutoring forms
  const [stLabel, setStLabel] = useState('');
  const [stSubject, setStSubject] = useState('');
  const [stSchedule, setStSchedule] = useState('');
  const [stRate, setStRate] = useState(800);

  // Finance forms + explicit delete confirmation
  const [txKind, setTxKind] = useState<'income' | 'expense'>('expense');
  const [txCategory, setTxCategory] = useState('Food');
  const [txDesc, setTxDesc] = useState('');
  const [txAmount, setTxAmount] = useState('');
  const [confirmDeleteTxId, setConfirmDeleteTxId] = useState<string | null>(null);
  const [shopLabel, setShopLabel] = useState('');
  const [shopCost, setShopCost] = useState('');

  // Goals & Habits
  const [goalTitle, setGoalTitle] = useState('');
  const [goalHorizon, setGoalHorizon] = useState<LifeGoal['horizon']>('medium');
  const [goalCategory, setGoalCategory] = useState<LifeGoal['category']>('personal');
  const [habitName, setHabitName] = useState('');
  const [habitSched, setHabitSched] = useState('Daily');

  // Journal
  const [jrKind, setJrKind] = useState<JournalEntry['kind']>('daily');
  const [jrTitle, setJrTitle] = useState('');
  const [jrMood, setJrMood] = useState('');
  const [jrBody, setJrBody] = useState('');

  const monthPrefix = today.slice(0, 7);
  const monthIncome = useMemo(
    () => transactions.filter((t) => t.kind === 'income' && t.date.startsWith(monthPrefix)).reduce((s, t) => s + t.amount, 0),
    [transactions, monthPrefix]
  );
  const monthExpense = useMemo(
    () => transactions.filter((t) => t.kind === 'expense' && t.date.startsWith(monthPrefix)).reduce((s, t) => s + t.amount, 0),
    [transactions, monthPrefix]
  );

  const subTabs: Array<{ id: LifeWorkspaceTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'tutoring', label: 'Tutoring', icon: Briefcase },
    { id: 'finance', label: 'Finance', icon: Wallet },
    { id: 'goals', label: 'Goals', icon: Target },
    { id: 'habits', label: 'Habits', icon: Repeat },
    { id: 'prayer', label: 'Prayer', icon: Compass },
    { id: 'journal', label: 'Journal', icon: BookMarked },
  ];

  return (
    <div className="space-y-6">
      <div className="pb-5 border-b border-[var(--border-hairline)] space-y-3">
        <button
          type="button"
          onClick={onBackToLife}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--accent-primary)] hover:underline"
        >
          <ArrowLeft className="w-3.5 h-3.5 rtl:rotate-180" />
          <span>Back to Life Modules</span>
        </button>
        <div>
          <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 5 · Private &amp; Offline-First</p>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
            Life Workspace
          </h1>
        </div>
      </div>

      <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] overflow-x-auto">
        {subTabs.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`min-h-[38px] px-3.5 rounded-lg text-xs font-medium inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 ${
              tab === id
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Icon className="w-3.5 h-3.5" />
            <span>{label}</span>
          </button>
        ))}
      </div>

      {/* TUTORING */}
      {tab === 'tutoring' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <div className="lg:col-span-6 space-y-4">
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">Students (Minimal Info)</h2>
                <span className="text-xs text-[var(--text-muted)]">{students.length} total</span>
              </div>
              <ul className="divide-y divide-[var(--border-hairline)]">
                {students.map((st) => (
                  <li key={st.id} className="py-3 flex items-start justify-between gap-3">
                    <div>
                      <div className="text-sm font-medium text-[var(--text-primary)]">{st.label} · {st.subject}</div>
                      <div className="text-xs text-[var(--text-muted)] tabular-nums">
                        {st.scheduleNote} · {formatCurrency(st.ratePerLesson, currency)} / lesson
                      </div>
                      {st.homeworkNote && <p className="text-xs text-[var(--text-secondary)] mt-1">Homework: {st.homeworkNote}</p>}
                    </div>
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() =>
                          onAddLesson({ studentId: st.id, date: today, attended: true, paid: false, amount: st.ratePerLesson })
                        }
                        className="min-h-[32px] px-2.5 rounded-lg bg-[var(--bg-subtle)] text-[11px] font-medium text-[var(--text-primary)]"
                      >
                        + Lesson
                      </button>
                      <button
                        type="button"
                        onClick={() => onDeleteStudent(st.id)}
                        className="min-h-[32px] min-w-[32px] flex items-center justify-center text-[var(--text-muted)] hover:text-red-600"
                        aria-label="Delete student"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </li>
                ))}
              </ul>
            </section>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!stLabel.trim() || !stSubject.trim()) return;
                onAddStudent({
                  label: stLabel.trim(),
                  subject: stSubject.trim(),
                  scheduleNote: stSchedule.trim() || 'Flexible',
                  ratePerLesson: Math.max(0, stRate),
                });
                setStLabel('');
                setStSubject('');
                setStSchedule('');
              }}
              className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3"
            >
              <h3 className="text-xs font-semibold text-[var(--text-primary)]">Add Student Record</h3>
              <div className="grid grid-cols-2 gap-2.5">
                <input value={stLabel} onChange={(e) => setStLabel(e.target.value)} placeholder="Initials / first name" className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
                <input value={stSubject} onChange={(e) => setStSubject(e.target.value)} placeholder="Subject" className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
                <input value={stSchedule} onChange={(e) => setStSchedule(e.target.value)} placeholder="Schedule note" className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
                <input type="number" min={0} value={stRate} onChange={(e) => setStRate(Number(e.target.value))} placeholder="Rate" className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]" />
              </div>
              <button type="submit" className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium">
                Save student
              </button>
            </form>
          </div>

          <section className="lg:col-span-6 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3 self-start">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Recent Lessons &amp; Payments</h2>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {lessons.map((l) => {
                const st = students.find((s) => s.id === l.studentId);
                return (
                  <li key={l.id} className="py-3 flex items-center justify-between gap-3">
                    <div>
                      <div className="text-sm font-medium text-[var(--text-primary)]">
                        {st?.label ?? 'Student'} · {l.date}
                      </div>
                      <div className="text-xs text-[var(--text-muted)] tabular-nums">
                        {l.attended ? 'Attended' : 'Missed'} · {formatCurrency(l.amount, currency)}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        if (!l.paid) {
                          onAddTransaction({
                            date: today,
                            kind: 'income',
                            category: 'Tutoring',
                            description: `Tutoring lesson (${st?.label ?? 'Student'})`,
                            amount: l.amount,
                            source: 'Tutoring',
                          });
                        }
                        onToggleLessonPaid(l.id);
                      }}
                      className={`min-h-[34px] px-3 rounded-lg text-xs font-medium ${
                        l.paid
                          ? 'bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                          : 'border border-[var(--border-hairline)] text-[var(--text-secondary)]'
                      }`}
                    >
                      {l.paid ? 'Paid' : 'Mark paid'}
                    </button>
                  </li>
                );
              })}
            </ul>
          </section>
        </div>
      )}

      {/* FINANCE */}
      {tab === 'finance' && (
        <div className="space-y-5">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Month income</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                {formatCurrency(monthIncome, currency)}
              </div>
            </div>
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Month expense</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                {formatCurrency(monthExpense, currency)}
              </div>
            </div>
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Net balance</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--accent-primary)] mt-1">
                {formatCurrency(monthIncome - monthExpense, currency)}
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <div className="lg:col-span-7 space-y-4">
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  const amt = Number(txAmount);
                  if (!txDesc.trim() || !amt || amt <= 0) return;
                  onAddTransaction({ date: today, kind: txKind, category: txCategory, description: txDesc.trim(), amount: amt });
                  setTxDesc('');
                  setTxAmount('');
                }}
                className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3"
              >
                <div className="flex items-center justify-between">
                  <h2 className="text-sm font-semibold text-[var(--text-primary)]">Add Transaction (Offline Manual)</h2>
                  <div className="flex gap-1 p-1 rounded-lg bg-[var(--bg-subtle)]">
                    {(['income', 'expense'] as const).map((k) => (
                      <button
                        key={k}
                        type="button"
                        onClick={() => setTxKind(k)}
                        className={`min-h-[28px] px-2.5 rounded-md text-xs capitalize ${
                          txKind === k ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs' : 'text-[var(--text-secondary)]'
                        }`}
                      >
                        {k}
                      </button>
                    ))}
                  </div>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                  <input value={txDesc} onChange={(e) => setTxDesc(e.target.value)} placeholder="Description" className="sm:col-span-2 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
                  <input type="number" min={1} value={txAmount} onChange={(e) => setTxAmount(e.target.value)} placeholder={`Amount (${currency})`} className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]" />
                </div>
                <div className="flex items-center justify-between gap-2">
                  <input value={txCategory} onChange={(e) => setTxCategory(e.target.value)} placeholder="Category" className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
                  <button type="submit" className="min-h-[40px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium">
                    Save entry
                  </button>
                </div>
              </form>

              <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
                <h3 className="text-sm font-semibold text-[var(--text-primary)] pb-3 border-b border-[var(--border-hairline)]">
                  Ledger ({transactions.length})
                </h3>
                <ul className="divide-y divide-[var(--border-hairline)]">
                  {transactions.map((tx) => (
                    <li key={tx.id} className="py-3 flex items-center justify-between gap-3">
                      <div className="min-w-0">
                        <div className="text-sm text-[var(--text-primary)] font-medium truncate">{tx.description}</div>
                        <div className="text-xs text-[var(--text-muted)] tabular-nums">
                          {tx.date} · {tx.category} · {tx.kind}
                        </div>
                      </div>
                      <div className="flex items-center gap-2 shrink-0">
                        <span className={`text-sm font-mono tabular-nums ${tx.kind === 'income' ? 'text-[var(--accent-primary)]' : 'text-[var(--text-primary)]'}`}>
                          {tx.kind === 'income' ? '+' : '−'}{formatCurrency(tx.amount, currency)}
                        </span>
                        {confirmDeleteTxId === tx.id ? (
                          <button
                            type="button"
                            onClick={() => {
                              onDeleteTransaction(tx.id);
                              setConfirmDeleteTxId(null);
                            }}
                            className="min-h-[30px] px-2 rounded-lg bg-red-600 text-white text-[11px] font-medium"
                          >
                            Confirm delete
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteTxId(tx.id)}
                            className="text-[var(--text-muted)] hover:text-red-600"
                            aria-label="Delete transaction"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        )}
                      </div>
                    </li>
                  ))}
                </ul>
              </section>
            </div>

            <div className="lg:col-span-5 space-y-4">
              <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">Savings Goals</h2>
                {savingsGoals.map((g) => {
                  const pct = Math.min(100, Math.round((g.savedAmount / Math.max(1, g.targetAmount)) * 100));
                  return (
                    <div key={g.id} className="space-y-1.5 pt-2">
                      <div className="flex justify-between text-xs">
                        <span className="font-medium text-[var(--text-primary)]">{g.title}</span>
                        <span className="tabular-nums text-[var(--text-muted)]">
                          {formatCurrency(g.savedAmount, currency)} / {formatCurrency(g.targetAmount, currency)}
                        </span>
                      </div>
                      <div className="h-2 rounded-full bg-[var(--bg-subtle)] overflow-hidden">
                        <div className="h-full bg-[var(--accent-primary)]" style={{ width: `${pct}%` }} />
                      </div>
                      <button
                        type="button"
                        onClick={() => onContributeSavings(g.id, 500)}
                        className="text-[11px] text-[var(--accent-primary)] hover:underline tabular-nums"
                      >
                        + Add {formatCurrency(500, currency)}
                      </button>
                    </div>
                  );
                })}
              </section>

              <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">Shopping List</h2>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    if (!shopLabel.trim()) return;
                    onAddShoppingItem(shopLabel.trim(), shopCost ? Number(shopCost) : undefined);
                    setShopLabel('');
                    setShopCost('');
                  }}
                  className="flex gap-2"
                >
                  <input value={shopLabel} onChange={(e) => setShopLabel(e.target.value)} placeholder="Item…" className="flex-1 min-h-[38px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs text-[var(--text-primary)]" />
                  <input type="number" min={0} value={shopCost} onChange={(e) => setShopCost(e.target.value)} placeholder="Est." className="w-20 min-h-[38px] px-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs tabular-nums text-[var(--text-primary)]" />
                  <button type="submit" aria-label="Add shopping item" className="min-h-[38px] min-w-[38px] px-3 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] flex items-center justify-center">
                    <Plus className="w-4 h-4" />
                  </button>
                </form>
                <ul className="divide-y divide-[var(--border-hairline)]">
                  {shoppingItems.map((i) => (
                    <li key={i.id} className="py-2 flex items-center justify-between gap-2 text-xs">
                      <button type="button" onClick={() => onToggleShoppingItem(i.id)} className="flex items-center gap-2 text-start">
                        <Check className={`w-3.5 h-3.5 ${i.checked ? 'text-[var(--accent-primary)]' : 'text-[var(--border-hairline)]'}`} />
                        <span className={i.checked ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'}>
                          {i.label} {i.estimatedCost ? `(${formatCurrency(i.estimatedCost, currency)})` : ''}
                        </span>
                      </button>
                      <button type="button" aria-label="Delete shopping item" onClick={() => onDeleteShoppingItem(i.id)} className="min-h-[32px] min-w-[32px] flex items-center justify-center text-[var(--text-muted)] hover:text-red-600">
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </li>
                  ))}
                </ul>
              </section>
            </div>
          </div>
        </div>
      )}

      {/* GOALS */}
      {tab === 'goals' && (
        <div className="space-y-5">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!goalTitle.trim()) return;
              onAddLifeGoal({ title: goalTitle.trim(), horizon: goalHorizon, category: goalCategory, progressPct: 0 });
              setGoalTitle('');
            }}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 grid grid-cols-1 sm:grid-cols-4 gap-3"
          >
            <input value={goalTitle} onChange={(e) => setGoalTitle(e.target.value)} placeholder="Personal, academic, or financial goal…" className="sm:col-span-2 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
            <select value={goalHorizon} onChange={(e) => setGoalHorizon(e.target.value as LifeGoal['horizon'])} className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]">
              <option value="short">Short-term</option>
              <option value="medium">Medium-term</option>
              <option value="long">Long-term</option>
            </select>
            <div className="flex gap-2">
              <select value={goalCategory} onChange={(e) => setGoalCategory(e.target.value as LifeGoal['category'])} className="flex-1 min-h-[42px] px-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs text-[var(--text-primary)]">
                <option value="academic">Academic</option>
                <option value="personal">Personal</option>
                <option value="financial">Financial</option>
                <option value="lifestyle">Lifestyle</option>
              </select>
              <button type="submit" className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium">Add</button>
            </div>
          </form>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {lifeGoals.map((g) => (
              <section key={g.id} className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <div className="text-sm font-semibold text-[var(--text-primary)]">{g.title}</div>
                    <div className="text-xs text-[var(--text-muted)] capitalize">{g.horizon}-term · {g.category}</div>
                  </div>
                  <button type="button" aria-label="Delete goal" onClick={() => onDeleteLifeGoal(g.id)} className="min-h-[32px] min-w-[32px] flex items-center justify-center text-[var(--text-muted)] hover:text-red-600">
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
                <label className="block space-y-1">
                  <div className="text-xs text-[var(--text-secondary)] tabular-nums">Progress: {g.progressPct}%</div>
                  <input type="range" min={0} max={100} value={g.progressPct} onChange={(e) => onUpdateLifeGoalProgress(g.id, Number(e.target.value))} className="w-full accent-[var(--accent-primary)]" />
                </label>
              </section>
            ))}
          </div>
        </div>
      )}

      {/* HABITS */}
      {tab === 'habits' && (
        <div className="space-y-5">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!habitName.trim()) return;
              onAddHabit(habitName.trim(), habitSched);
              setHabitName('');
            }}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 flex flex-col sm:flex-row gap-3"
          >
            <input value={habitName} onChange={(e) => setHabitName(e.target.value)} placeholder="New custom habit…" className="flex-1 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
            <input value={habitSched} onChange={(e) => setHabitSched(e.target.value)} placeholder="Schedule (e.g. Daily)" className="sm:w-36 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
            <button type="submit" className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium">Add habit</button>
          </form>

          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-2">
            <p className="text-xs text-[var(--text-muted)] pb-2">Flexible tracking — missed days are never treated as failures.</p>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {habits.map((h) => {
                const doneToday = h.completedDates.includes(today);
                return (
                  <li key={h.id} className="py-3 flex items-center justify-between gap-3">
                    <button type="button" onClick={() => onToggleHabitForDate(h.id, today)} className="flex items-center gap-3 text-start flex-1 min-w-0">
                      <span className={`w-5 h-5 rounded-md border flex items-center justify-center shrink-0 ${doneToday ? 'bg-[var(--accent-primary)] border-[var(--accent-primary)] text-[var(--accent-on-primary)]' : 'border-[var(--border-hairline)]'}`}>
                        {doneToday && <Check className="w-3.5 h-3.5" />}
                      </span>
                      <div>
                        <div className="text-sm font-medium text-[var(--text-primary)]">{h.name}</div>
                        <div className="text-xs text-[var(--text-muted)] tabular-nums">{h.schedule} · {h.completedDates.length} logged days</div>
                      </div>
                    </button>
                    <button type="button" aria-label="Delete habit" onClick={() => onDeleteHabit(h.id)} className="min-h-[32px] min-w-[32px] flex items-center justify-center text-[var(--text-muted)] hover:text-red-600">
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </li>
                );
              })}
            </ul>
          </section>
        </div>
      )}

      {/* PRAYER & ISLAMIC LIFESTYLE */}
      {tab === 'prayer' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <section className="lg:col-span-7 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Five Daily Check-Ins</h2>
              <span className="text-xs text-[var(--text-muted)]">Private · No score</span>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-5 gap-2.5">
              {prayerCheckIns.map((p) => (
                <button
                  key={p.key}
                  type="button"
                  onClick={() => onTogglePrayer(p.key)}
                  className={`min-h-[72px] rounded-xl border p-2.5 flex flex-col items-center justify-center gap-1 transition-colors ${
                    p.checked
                      ? 'bg-[var(--bg-accent-soft)] border-[var(--accent-primary)] text-[var(--accent-primary)]'
                      : 'bg-[var(--bg-canvas)] border-[var(--border-hairline)] text-[var(--text-secondary)]'
                  }`}
                >
                  <span className="text-xs font-medium">{PRAYER_NAMES[p.key]}</span>
                  <span className="text-[11px] font-mono tabular-nums opacity-80">{p.time}</span>
                </button>
              ))}
            </div>
            <p className="text-xs text-[var(--text-muted)] leading-relaxed">
              Personal prayer check-ins stay private on your device. No faith score, judgement, or shaming language is used.
            </p>
          </section>

          <section className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Preferences &amp; Goals</h2>
            <label className="block space-y-1 text-xs text-[var(--text-secondary)]">
              <span>Calculation method</span>
              <select
                value={prayerSettings.calculationMethod}
                onChange={(e) => onUpdatePrayerSettings({ calculationMethod: e.target.value as PrayerSettings['calculationMethod'] })}
                className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              >
                <option value="MWL">Muslim World League (MWL)</option>
                <option value="ISNA">ISNA</option>
                <option value="UmmAlQura">Umm al-Qura</option>
                <option value="Karachi">University of Islamic Sciences, Karachi</option>
                <option value="Egyptian">Egyptian General Authority</option>
              </select>
            </label>
            <label className="flex items-center justify-between text-xs text-[var(--text-primary)] cursor-pointer">
              <span>Optional Adhan reminder</span>
              <input type="checkbox" checked={prayerSettings.adhanReminderEnabled} onChange={(e) => onUpdatePrayerSettings({ adhanReminderEnabled: e.target.checked })} className="w-4 h-4 accent-[var(--accent-primary)]" />
            </label>
            <label className="flex items-center justify-between text-xs text-[var(--text-primary)] cursor-pointer">
              <span>Optional fasting check-in today</span>
              <input type="checkbox" checked={prayerSettings.ramadanFastingToday} onChange={(e) => onUpdatePrayerSettings({ ramadanFastingToday: e.target.checked })} className="w-4 h-4 accent-[var(--accent-primary)]" />
            </label>
            <div className="pt-2 border-t border-[var(--border-hairline)] space-y-2">
              <div className="flex justify-between text-xs text-[var(--text-secondary)] tabular-nums">
                <span>Quran reading goal</span>
                <span>{prayerSettings.quranPagesRead} / {prayerSettings.quranDailyGoal} pages</span>
              </div>
              <div className="flex gap-2">
                <button type="button" onClick={() => onUpdatePrayerSettings({ quranPagesRead: prayerSettings.quranPagesRead + 1 })} className="min-h-[34px] px-3 rounded-lg bg-[var(--bg-accent-soft)] text-[var(--accent-primary)] text-xs font-medium">
                  +1 page
                </button>
                <button type="button" onClick={() => onUpdatePrayerSettings({ quranPagesRead: 0 })} className="min-h-[34px] px-3 rounded-lg border border-[var(--border-hairline)] text-xs text-[var(--text-secondary)]">
                  Reset today
                </button>
              </div>
            </div>
          </section>
        </div>
      )}

      {/* JOURNAL */}
      {tab === 'journal' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!jrTitle.trim() || !jrBody.trim()) return;
              onAddJournalEntry({ date: today, kind: jrKind, moodTag: jrMood.trim() || undefined, title: jrTitle.trim(), body: jrBody.trim() });
              setJrTitle('');
              setJrMood('');
              setJrBody('');
            }}
            className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3 self-start"
          >
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Private Reflection</h2>
            <div className="grid grid-cols-2 gap-2.5">
              <select value={jrKind} onChange={(e) => setJrKind(e.target.value as JournalEntry['kind'])} className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]">
                <option value="daily">Daily</option>
                <option value="weekly">Weekly review</option>
                <option value="monthly">Monthly review</option>
                <option value="yearly">Yearly review</option>
              </select>
              <input value={jrMood} onChange={(e) => setJrMood(e.target.value)} placeholder="Mood tag (opt)" className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
            </div>
            <input value={jrTitle} onChange={(e) => setJrTitle(e.target.value)} placeholder="Title" className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
            <textarea rows={4} value={jrBody} onChange={(e) => setJrBody(e.target.value)} placeholder="Write privately…" className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]" />
            <button type="submit" className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium">
              Save entry
            </button>
          </form>

          <section className="lg:col-span-7 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <h2 className="text-sm font-semibold text-[var(--text-primary)] pb-3 border-b border-[var(--border-hairline)]">
              Journal Entries ({journalEntries.length})
            </h2>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {journalEntries.map((j) => (
                <li key={j.id} className="py-3 flex items-start justify-between gap-3">
                  <div>
                    <div className="text-sm font-medium text-[var(--text-primary)]">{j.title}</div>
                    <div className="text-xs text-[var(--text-muted)] tabular-nums capitalize mt-0.5">
                      {j.date} · {j.kind}{j.moodTag ? ` · ${j.moodTag}` : ''}
                    </div>
                    <p className="text-xs text-[var(--text-secondary)] mt-1.5 leading-relaxed">{j.body}</p>
                  </div>
                  <button type="button" onClick={() => onDeleteJournalEntry(j.id)} className="text-[var(--text-muted)] hover:text-red-600" aria-label="Delete entry">
                    <Trash2 className="w-4 h-4" />
                  </button>
                </li>
              ))}
            </ul>
          </section>
        </div>
      )}
    </div>
  );
};
