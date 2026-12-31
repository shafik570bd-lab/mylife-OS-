import { addDaysIso, getTodayIso } from './plannerSeed';
import {
  FinanceTransaction,
  HabitItem,
  JournalEntry,
  LifeGoal,
  PrayerSettings,
  SavingsGoal,
  ShoppingItem,
  TutoringLesson,
  TutoringStudent,
} from '../types/mylife';

export function formatCurrency(amount: number, currency: 'BDT' | 'USD' | 'EUR' | 'SAR'): string {
  const symbol = currency === 'BDT' ? '৳' : currency === 'USD' ? '$' : currency === 'EUR' ? '€' : 'SAR ';
  return `${symbol}${amount.toLocaleString()}`;
}

export function createSeedStudents(): TutoringStudent[] {
  return [
    {
      id: 'st_1',
      label: 'Student A',
      subject: 'Calculus Basics',
      scheduleNote: 'Sun, Tue · 17:00',
      ratePerLesson: 800,
      homeworkNote: 'Derivative chain rule worksheet',
      progressNote: 'Steady grasp of limits; reviewing graphs next.',
    },
    {
      id: 'st_2',
      label: 'Student B',
      subject: 'Algebra Foundations',
      scheduleNote: 'Thu · 18:30',
      ratePerLesson: 700,
      homeworkNote: 'Quadratic factoring exercises',
    },
  ];
}

export function createSeedLessons(): TutoringLesson[] {
  const today = getTodayIso();
  return [
    { id: 'ls_1', studentId: 'st_1', date: addDaysIso(today, -2), attended: true, paid: true, amount: 800, prepNote: 'Limits intro' },
    { id: 'ls_2', studentId: 'st_2', date: addDaysIso(today, -5), attended: true, paid: false, amount: 700, prepNote: 'Linear equations' },
  ];
}

export function createSeedTransactions(): FinanceTransaction[] {
  const today = getTodayIso();
  return [
    { id: 'tx_1', date: today, kind: 'income', category: 'Tutoring', description: 'Tutoring payment (Student A)', amount: 3200, source: 'Tutoring' },
    { id: 'tx_2', date: addDaysIso(today, -3), kind: 'income', category: 'Other', description: 'Monthly allowance / stipend', amount: 12000, source: 'Personal' },
    { id: 'tx_3', date: addDaysIso(today, -1), kind: 'expense', category: 'Food', description: 'Weekly groceries', amount: 1850 },
    { id: 'tx_4', date: addDaysIso(today, -2), kind: 'expense', category: 'Study', description: 'Printed research readings', amount: 420 },
  ];
}

export function createSeedSavingsGoals(): SavingsGoal[] {
  return [
    { id: 'sg_1', title: 'Emergency Reserve', targetAmount: 25000, savedAmount: 11200 },
    { id: 'sg_2', title: 'Academic Books & Exam Fees', targetAmount: 8000, savedAmount: 3500 },
  ];
}

export function createSeedShopping(): ShoppingItem[] {
  return [
    { id: 'sh_1', label: 'Oats & seasonal fruit', estimatedCost: 450, checked: false },
    { id: 'sh_2', label: 'A4 notebook for research notes', estimatedCost: 180, checked: true },
  ];
}

export function createSeedLifeGoals(): LifeGoal[] {
  return [
    { id: 'lg_1', horizon: 'long', category: 'academic', title: 'Build strong portfolio for Master’s admission', progressPct: 35 },
    { id: 'lg_2', horizon: 'medium', category: 'financial', title: 'Maintain consistent monthly savings buffer', progressPct: 45 },
    { id: 'lg_3', horizon: 'short', category: 'lifestyle', title: 'Walk outdoors 4 days a week', progressPct: 60 },
  ];
}

export function createSeedHabits(): HabitItem[] {
  const today = getTodayIso();
  return [
    { id: 'hb_1', name: 'Morning hydration before tea', schedule: 'Daily', completedDates: [today, addDaysIso(today, -1)] },
    { id: 'hb_2', name: 'Read 10 pages before sleep', schedule: 'Daily', completedDates: [addDaysIso(today, -1)] },
    { id: 'hb_3', name: 'Weekly desk & note tidy-up', schedule: 'Weekly', completedDates: [] },
  ];
}

export const DEFAULT_PRAYER_SETTINGS: PrayerSettings = {
  calculationMethod: 'MWL',
  adhanReminderEnabled: false,
  ramadanFastingToday: false,
  quranPagesRead: 2,
  quranDailyGoal: 4,
};

export function createSeedJournalEntries(): JournalEntry[] {
  const today = getTodayIso();
  return [
    {
      id: 'jr_1',
      date: today,
      kind: 'daily',
      moodTag: 'Steady',
      title: 'A quieter pace worked better today',
      body: 'Starting with one focused reading block kept the rest of the day calm and manageable.',
    },
  ];
}
