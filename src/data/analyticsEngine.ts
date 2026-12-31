import { addDaysIso, getTodayIso } from './plannerSeed';
import {
  AcademicItem,
  ExerciseEntry,
  FinanceTransaction,
  HabitItem,
  JournalEntry,
  LifeGoal,
  MealEntry,
  PlannerTask,
  PrayerCheckIn,
  ReadingItem,
  SavingsGoal,
  SleepRecord,
  StudySession,
  TutoringLesson,
  WaterLogEntry,
  WellbeingCheckIn,
} from '../types/mylife';

export type AnalyticsTimeframe = '7d' | '30d' | '365d';
export type TimelineDomain = 'all' | 'study' | 'health' | 'finance' | 'growth' | 'planner';

export interface AnalyticsInput {
  plannerTasks: PlannerTask[];
  studySessions: StudySession[];
  academicItems: AcademicItem[];
  readingItems: ReadingItem[];
  meals: MealEntry[];
  waterLogs: WaterLogEntry[];
  exercises: ExerciseEntry[];
  sleepRecords: SleepRecord[];
  wellbeingCheckIns: WellbeingCheckIn[];
  transactions: FinanceTransaction[];
  savingsGoals: SavingsGoal[];
  lessons: TutoringLesson[];
  lifeGoals: LifeGoal[];
  habits: HabitItem[];
  prayerCheckIns: PrayerCheckIn[];
  journalEntries: JournalEntry[];
}

export interface TimelineEvent {
  id: string;
  date: string;
  domain: Exclude<TimelineDomain, 'all'>;
  title: string;
  detail: string;
}

export interface ChartBucket {
  label: string;
  value: number;
  hasData: boolean;
}

export interface AnalyticsReport {
  timeframe: AnalyticsTimeframe;
  startDate: string;
  endDate: string;
  planner: {
    totalInRange: number;
    completedInRange: number;
    openInRange: number;
    categories: Array<{ name: string; count: number }>;
  };
  study: {
    sessionCount: number;
    totalMinutes: number;
    byMode: Record<'focus' | 'pomodoro' | 'revision', number>;
    openAcademicItems: number;
    completedAcademicItems: number;
    readingFinished: number;
    readingTotal: number;
    trendBuckets: ChartBucket[];
  };
  sleep: {
    nightsLogged: number;
    avgDurationMinutes: number | null;
    avgQuality: number | null;
    restDays: number;
    trendBuckets: ChartBucket[];
  };
  exercise: {
    sessionCount: number;
    totalMinutes: number;
    totalDistanceKm: number;
    byType: Array<{ type: string; minutes: number; count: number }>;
  };
  nutrition: {
    mealsLogged: number;
    daysWithWaterLogged: number;
    avgDailyWaterMl: number | null;
    totalWaterMl: number;
    slotCounts: Record<'breakfast' | 'lunch' | 'dinner' | 'snack', number>;
  };
  wellbeing: {
    checkInCount: number;
    avgMood: number | null;
    avgStress: number | null;
    avgEnergy: number | null;
    avgMotivation: number | null;
    recentStates: string[];
  };
  finance: {
    transactionCount: number;
    income: number;
    expense: number;
    net: number;
    expenseByCategory: Array<{ category: string; amount: number }>;
    savingsSaved: number;
    savingsTarget: number;
    trendIncomeExpense: Array<{ label: string; income: number; expense: number }>;
  };
  tutoring: {
    lessonCount: number;
    attendedCount: number;
    paidTotal: number;
    pendingTotal: number;
  };
  habits: Array<{
    id: string;
    name: string;
    schedule: string;
    completionsInRange: number;
  }>;
  goals: {
    total: number;
    avgProgressPct: number | null;
    byHorizon: Array<{ horizon: 'short' | 'medium' | 'long'; count: number }>;
  };
  journal: {
    entryCount: number;
    byKind: Record<'daily' | 'weekly' | 'monthly' | 'yearly', number>;
  };
  prayerTodaySummary: {
    checkedCount: number;
    total: number;
  };
  observations: string[];
  timeline: TimelineEvent[];
}

export function getRangeStartIso(endDateIso: string, timeframe: AnalyticsTimeframe): string {
  const daysBack = timeframe === '7d' ? 6 : timeframe === '30d' ? 29 : 364;
  return addDaysIso(endDateIso, -daysBack);
}

function inRange(dateIso: string, startIso: string, endIso: string): boolean {
  return dateIso >= startIso && dateIso <= endIso;
}

function avgOrNull(values: number[]): number | null {
  if (values.length === 0) return null;
  const sum = values.reduce((acc, v) => acc + v, 0);
  return sum / values.length;
}

function monthShortLabel(yearMonth: string): string {
  const [y, m] = yearMonth.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, 1);
  return dt.toLocaleString('en-US', { month: 'short' });
}

function dayShortLabel(isoDate: string): string {
  const [y, m, d] = isoDate.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  return `${dt.getMonth() + 1}/${dt.getDate()}`;
}

function buildRecentMonths(endIso: string, count: number): string[] {
  const [y, m] = endIso.slice(0, 7).split('-').map(Number);
  const result: string[] = [];
  for (let i = count - 1; i >= 0; i--) {
    const dt = new Date(y, (m || 1) - 1 - i, 1);
    const yy = dt.getFullYear();
    const mm = String(dt.getMonth() + 1).padStart(2, '0');
    result.push(`${yy}-${mm}`);
  }
  return result;
}

/**
 * Computes independent, domain-by-domain analytics strictly from existing local records.
 * Never produces a combined "overall life score" and treats missing days as unlogged rather than zero.
 */
export function buildAnalyticsReport(
  data: AnalyticsInput,
  timeframe: AnalyticsTimeframe,
  endDateIso: string = getTodayIso()
): AnalyticsReport {
  const startDate = getRangeStartIso(endDateIso, timeframe);

  // Planner
  const tasksInRange = data.plannerTasks.filter((t) => inRange(t.date, startDate, endDateIso));
  const plannerCatMap = new Map<string, number>();
  for (const task of tasksInRange) {
    plannerCatMap.set(task.category, (plannerCatMap.get(task.category) ?? 0) + 1);
  }
  const completedTasksInRange = tasksInRange.filter((t) => t.done).length;

  // Study
  const sessionsInRange = data.studySessions.filter((s) => inRange(s.date, startDate, endDateIso));
  const studyByMode: Record<'focus' | 'pomodoro' | 'revision', number> = {
    focus: 0,
    pomodoro: 0,
    revision: 0,
  };
  for (const s of sessionsInRange) {
    studyByMode[s.mode] += s.durationMinutes;
  }

  let studyTrendBuckets: ChartBucket[] = [];
  if (timeframe === '7d') {
    for (let i = 6; i >= 0; i--) {
      const day = addDaysIso(endDateIso, -i);
      const daySessions = sessionsInRange.filter((s) => s.date === day);
      studyTrendBuckets.push({
        label: dayShortLabel(day),
        value: daySessions.reduce((sum, s) => sum + s.durationMinutes, 0),
        hasData: daySessions.length > 0,
      });
    }
  } else if (timeframe === '30d') {
    // 5 rolling 6-day buckets for clean visual density
    for (let b = 4; b >= 0; b--) {
      const bucketEnd = addDaysIso(endDateIso, -b * 6);
      const bucketStart = addDaysIso(bucketEnd, -5);
      const matched = sessionsInRange.filter((s) => inRange(s.date, bucketStart, bucketEnd));
      studyTrendBuckets.push({
        label: dayShortLabel(bucketEnd),
        value: matched.reduce((sum, s) => sum + s.durationMinutes, 0),
        hasData: matched.length > 0,
      });
    }
  } else {
    const months = buildRecentMonths(endDateIso, 12);
    studyTrendBuckets = months.map((ym) => {
      const matched = sessionsInRange.filter((s) => s.date.startsWith(ym));
      return {
        label: monthShortLabel(ym),
        value: matched.reduce((sum, s) => sum + s.durationMinutes, 0),
        hasData: matched.length > 0,
      };
    });
  }

  // Sleep (missing nights excluded from average!)
  const sleepInRange = data.sleepRecords
    .filter((r) => inRange(r.date, startDate, endDateIso))
    .sort((a, b) => a.date.localeCompare(b.date));

  const avgSleepDuration = avgOrNull(sleepInRange.map((r) => r.durationMinutes));
  const avgSleepQuality = avgOrNull(sleepInRange.map((r) => r.quality));
  const sleepTrendBuckets: ChartBucket[] = sleepInRange.slice(-12).map((r) => ({
    label: dayShortLabel(r.date),
    value: Number((r.durationMinutes / 60).toFixed(1)),
    hasData: true,
  }));

  // Exercise
  const exerciseInRange = data.exercises.filter((e) => inRange(e.date, startDate, endDateIso));
  const exerciseTypeMap = new Map<string, { minutes: number; count: number }>();
  for (const ex of exerciseInRange) {
    const label = ex.customName?.trim() || ex.type.replace('_', ' ');
    const prev = exerciseTypeMap.get(label) ?? { minutes: 0, count: 0 };
    exerciseTypeMap.set(label, { minutes: prev.minutes + ex.durationMinutes, count: prev.count + 1 });
  }

  // Nutrition & Water
  const mealsInRange = data.meals.filter((m) => inRange(m.date, startDate, endDateIso));
  const slotCounts: Record<'breakfast' | 'lunch' | 'dinner' | 'snack', number> = {
    breakfast: 0,
    lunch: 0,
    dinner: 0,
    snack: 0,
  };
  for (const meal of mealsInRange) {
    slotCounts[meal.slot] += 1;
  }

  const waterInRange = data.waterLogs.filter((w) => inRange(w.date, startDate, endDateIso));
  const waterByDay = new Map<string, number>();
  for (const w of waterInRange) {
    waterByDay.set(w.date, (waterByDay.get(w.date) ?? 0) + w.amountMl);
  }
  const totalWaterMl = waterInRange.reduce((sum, w) => sum + w.amountMl, 0);
  const avgDailyWaterMl = avgOrNull(Array.from(waterByDay.values()));

  // Wellbeing
  const wellbeingInRange = data.wellbeingCheckIns
    .filter((w) => inRange(w.date, startDate, endDateIso))
    .sort((a, b) => b.date.localeCompare(a.date));

  // Finance
  const txInRange = data.transactions.filter((tx) => inRange(tx.date, startDate, endDateIso));
  const income = txInRange.filter((t) => t.kind === 'income').reduce((s, t) => s + t.amount, 0);
  const expense = txInRange.filter((t) => t.kind === 'expense').reduce((s, t) => s + t.amount, 0);
  const expCatMap = new Map<string, number>();
  for (const tx of txInRange) {
    if (tx.kind === 'expense') {
      expCatMap.set(tx.category, (expCatMap.get(tx.category) ?? 0) + tx.amount);
    }
  }
  const recentMonthsCount = timeframe === '365d' ? 6 : 3;
  const financeMonths = buildRecentMonths(endDateIso, recentMonthsCount);
  const trendIncomeExpense = financeMonths.map((ym) => {
    const matched = data.transactions.filter((tx) => tx.date.startsWith(ym));
    return {
      label: monthShortLabel(ym),
      income: matched.filter((t) => t.kind === 'income').reduce((s, t) => s + t.amount, 0),
      expense: matched.filter((t) => t.kind === 'expense').reduce((s, t) => s + t.amount, 0),
    };
  });

  // Tutoring
  const lessonsInRange = data.lessons.filter((l) => inRange(l.date, startDate, endDateIso));
  const paidTotal = lessonsInRange.filter((l) => l.paid).reduce((s, l) => s + l.amount, 0);
  const pendingTotal = lessonsInRange.filter((l) => !l.paid).reduce((s, l) => s + l.amount, 0);

  // Habits (gentle completion count only)
  const habitsSummary = data.habits.map((h) => ({
    id: h.id,
    name: h.name,
    schedule: h.schedule,
    completionsInRange: h.completedDates.filter((d) => inRange(d, startDate, endDateIso)).length,
  }));

  // Goals
  const horizonCountMap: Record<'short' | 'medium' | 'long', number> = {
    short: 0,
    medium: 0,
    long: 0,
  };
  for (const g of data.lifeGoals) {
    horizonCountMap[g.horizon] += 1;
  }

  // Journal
  const journalInRange = data.journalEntries.filter((j) => inRange(j.date, startDate, endDateIso));
  const journalByKind: Record<'daily' | 'weekly' | 'monthly' | 'yearly', number> = {
    daily: 0,
    weekly: 0,
    monthly: 0,
    yearly: 0,
  };
  for (const j of journalInRange) {
    journalByKind[j.kind] += 1;
  }

  // Descriptive observations (cautious, non-causal, only from logged data)
  const observations: string[] = [];
  if (sleepInRange.length >= 2 && sessionsInRange.length >= 2) {
    const restNights = sleepInRange.filter((r) => r.durationMinutes >= 420);
    const shortNights = sleepInRange.filter((r) => r.durationMinutes < 420);
    if (restNights.length > 0 && shortNights.length > 0) {
      const restDates = new Set(restNights.map((r) => r.date));
      const shortDates = new Set(shortNights.map((r) => r.date));
      const studyAfterRest = avgOrNull(
        sessionsInRange.filter((s) => restDates.has(s.date)).map((s) => s.durationMinutes)
      );
      const studyAfterShort = avgOrNull(
        sessionsInRange.filter((s) => shortDates.has(s.date)).map((s) => s.durationMinutes)
      );
      if (studyAfterRest !== null && studyAfterShort !== null) {
        observations.push(
          `On logged days with ≥7h sleep, average study session length was ${Math.round(
            studyAfterRest
          )} min vs ${Math.round(studyAfterShort)} min on shorter logged nights.`
        );
      }
    }
  }
  const topExp = Array.from(expCatMap.entries()).sort((a, b) => b[1] - a[1])[0];
  if (topExp && expense > 0) {
    const share = Math.round((topExp[1] / expense) * 100);
    observations.push(
      `Your largest recorded expense category in this window is ${topExp[0]} (${share}% of logged expenses).`
    );
  }
  if (exerciseInRange.length > 0 && wellbeingInRange.length > 0) {
    observations.push(
      `${exerciseInRange.length} movement session${
        exerciseInRange.length === 1 ? '' : 's'
      } and ${wellbeingInRange.length} wellbeing check-in${
        wellbeingInRange.length === 1 ? '' : 's'
      } were logged in this window.`
    );
  }
  if (observations.length === 0) {
    observations.push(
      'Log entries across a few more days to see descriptive summaries here. Missing days are never counted as failures.'
    );
  }

  // Unified chronological personal timeline
  const timeline: TimelineEvent[] = [
    ...sessionsInRange.map((s) => ({
      id: `tl_study_${s.id}`,
      date: s.date,
      domain: 'study' as const,
      title: s.topic,
      detail: `${s.durationMinutes} min · ${s.mode}`,
    })),
    ...sleepInRange.map((r) => ({
      id: `tl_sleep_${r.id}`,
      date: r.date,
      domain: 'health' as const,
      title: 'Sleep record',
      detail: `${Math.floor(r.durationMinutes / 60)}h ${r.durationMinutes % 60}m · quality ${r.quality}/5`,
    })),
    ...exerciseInRange.map((e) => ({
      id: `tl_ex_${e.id}`,
      date: e.date,
      domain: 'health' as const,
      title: e.customName?.trim() || e.type.replace('_', ' '),
      detail: `${e.durationMinutes} min · ${e.intensity}`,
    })),
    ...mealsInRange.map((m) => ({
      id: `tl_meal_${m.id}`,
      date: m.date,
      domain: 'health' as const,
      title: m.description,
      detail: `${m.slot} · ${m.time}`,
    })),
    ...txInRange.map((tx) => ({
      id: `tl_tx_${tx.id}`,
      date: tx.date,
      domain: 'finance' as const,
      title: tx.description,
      detail: `${tx.kind === 'income' ? '+' : '-'}${tx.amount.toLocaleString()} · ${tx.category}`,
    })),
    ...lessonsInRange.map((l) => ({
      id: `tl_ls_${l.id}`,
      date: l.date,
      domain: 'finance' as const,
      title: `Tutoring lesson (${l.paid ? 'paid' : 'pending'})`,
      detail: `${l.attended ? 'Attended' : 'Missed'} · ${l.amount.toLocaleString()}`,
    })),
    ...journalInRange.map((j) => ({
      id: `tl_jr_${j.id}`,
      date: j.date,
      domain: 'growth' as const,
      title: j.title,
      detail: `${j.kind} reflection${j.moodTag ? ` · ${j.moodTag}` : ''}`,
    })),
    ...tasksInRange
      .filter((t) => t.done)
      .map((t) => ({
        id: `tl_tk_${t.id}`,
        date: t.date,
        domain: 'planner' as const,
        title: t.title,
        detail: `Completed · ${t.category}`,
      })),
  ].sort((a, b) => b.date.localeCompare(a.date));

  return {
    timeframe,
    startDate,
    endDate: endDateIso,
    planner: {
      totalInRange: tasksInRange.length,
      completedInRange: completedTasksInRange,
      openInRange: tasksInRange.length - completedTasksInRange,
      categories: Array.from(plannerCatMap.entries())
        .map(([name, count]) => ({ name, count }))
        .sort((a, b) => b.count - a.count),
    },
    study: {
      sessionCount: sessionsInRange.length,
      totalMinutes: sessionsInRange.reduce((s, x) => s + x.durationMinutes, 0),
      byMode: studyByMode,
      openAcademicItems: data.academicItems.filter((i) => !i.completed).length,
      completedAcademicItems: data.academicItems.filter((i) => i.completed).length,
      readingFinished: data.readingItems.filter((r) => r.status === 'finished').length,
      readingTotal: data.readingItems.length,
      trendBuckets: studyTrendBuckets,
    },
    sleep: {
      nightsLogged: sleepInRange.length,
      avgDurationMinutes: avgSleepDuration !== null ? Math.round(avgSleepDuration) : null,
      avgQuality: avgSleepQuality !== null ? Number(avgSleepQuality.toFixed(1)) : null,
      restDays: sleepInRange.filter((r) => r.isRestDay).length,
      trendBuckets: sleepTrendBuckets,
    },
    exercise: {
      sessionCount: exerciseInRange.length,
      totalMinutes: exerciseInRange.reduce((s, e) => s + e.durationMinutes, 0),
      totalDistanceKm: Number(
        exerciseInRange.reduce((s, e) => s + (e.distanceKm ?? 0), 0).toFixed(1)
      ),
      byType: Array.from(exerciseTypeMap.entries())
        .map(([type, info]) => ({ type, ...info }))
        .sort((a, b) => b.minutes - a.minutes),
    },
    nutrition: {
      mealsLogged: mealsInRange.length,
      daysWithWaterLogged: waterByDay.size,
      avgDailyWaterMl: avgDailyWaterMl !== null ? Math.round(avgDailyWaterMl) : null,
      totalWaterMl,
      slotCounts,
    },
    wellbeing: {
      checkInCount: wellbeingInRange.length,
      avgMood:
        wellbeingInRange.length > 0
          ? Number((avgOrNull(wellbeingInRange.map((w) => w.mood)) ?? 0).toFixed(1))
          : null,
      avgStress:
        wellbeingInRange.length > 0
          ? Number((avgOrNull(wellbeingInRange.map((w) => w.stress)) ?? 0).toFixed(1))
          : null,
      avgEnergy:
        wellbeingInRange.length > 0
          ? Number((avgOrNull(wellbeingInRange.map((w) => w.energy)) ?? 0).toFixed(1))
          : null,
      avgMotivation:
        wellbeingInRange.length > 0
          ? Number((avgOrNull(wellbeingInRange.map((w) => w.motivation)) ?? 0).toFixed(1))
          : null,
      recentStates: wellbeingInRange.slice(0, 4).map((w) => w.emotionalState),
    },
    finance: {
      transactionCount: txInRange.length,
      income,
      expense,
      net: income - expense,
      expenseByCategory: Array.from(expCatMap.entries())
        .map(([category, amount]) => ({ category, amount }))
        .sort((a, b) => b.amount - a.amount),
      savingsSaved: data.savingsGoals.reduce((s, g) => s + g.savedAmount, 0),
      savingsTarget: data.savingsGoals.reduce((s, g) => s + g.targetAmount, 0),
      trendIncomeExpense,
    },
    tutoring: {
      lessonCount: lessonsInRange.length,
      attendedCount: lessonsInRange.filter((l) => l.attended).length,
      paidTotal,
      pendingTotal,
    },
    habits: habitsSummary,
    goals: {
      total: data.lifeGoals.length,
      avgProgressPct:
        data.lifeGoals.length > 0
          ? Math.round(avgOrNull(data.lifeGoals.map((g) => g.progressPct)) ?? 0)
          : null,
      byHorizon: [
        { horizon: 'short', count: horizonCountMap.short },
        { horizon: 'medium', count: horizonCountMap.medium },
        { horizon: 'long', count: horizonCountMap.long },
      ],
    },
    journal: {
      entryCount: journalInRange.length,
      byKind: journalByKind,
    },
    prayerTodaySummary: {
      checkedCount: data.prayerCheckIns.filter((p) => p.checked).length,
      total: data.prayerCheckIns.length,
    },
    observations,
    timeline,
  };
}
