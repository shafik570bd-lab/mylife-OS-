import React, { useMemo, useState } from 'react';
import {
  Activity,
  ArrowLeft,
  BookOpen,
  Briefcase,
  CalendarDays,
  Compass,
  Download,
  Info,
  Moon,
  Repeat,
  Smile,
  Target,
  Utensils,
  Wallet,
} from 'lucide-react';
import {
  AnalyticsInput,
  AnalyticsTimeframe,
  TimelineDomain,
  buildAnalyticsReport,
} from '../data/analyticsEngine';
import { formatMinutesToHours } from '../data/healthSeed';
import { formatCurrency } from '../data/lifeSeed';
import { UserPreferences } from '../types/mylife';

interface AnalyticsWorkspaceViewProps {
  onBackToLife: () => void;
  currency: UserPreferences['currency'];
  data: AnalyticsInput;
}

const TIMEFRAME_OPTIONS: Array<{ id: AnalyticsTimeframe; label: string }> = [
  { id: '7d', label: '7 days' },
  { id: '30d', label: '30 days' },
  { id: '365d', label: '12 months' },
];

const TIMELINE_FILTERS: Array<{ id: TimelineDomain; label: string }> = [
  { id: 'all', label: 'All' },
  { id: 'study', label: 'Study' },
  { id: 'health', label: 'Health' },
  { id: 'finance', label: 'Work & Finance' },
  { id: 'planner', label: 'Planner' },
  { id: 'growth', label: 'Journal' },
];

export const AnalyticsWorkspaceView: React.FC<AnalyticsWorkspaceViewProps> = ({
  onBackToLife,
  currency,
  data,
}) => {
  const [timeframe, setTimeframe] = useState<AnalyticsTimeframe>('30d');
  const [timelineFilter, setTimelineFilter] = useState<TimelineDomain>('all');

  const report = useMemo(() => buildAnalyticsReport(data, timeframe), [data, timeframe]);

  const filteredTimeline = useMemo(() => {
    const base =
      timelineFilter === 'all'
        ? report.timeline
        : report.timeline.filter((item) => item.domain === timelineFilter);
    return base.slice(0, 20);
  }, [report.timeline, timelineFilter]);

  const handleExportJson = () => {
    const payload = {
      exportedAt: new Date().toISOString(),
      currency,
      note: 'MyLife OS local analytics summary. No combined life-success score is computed.',
      report,
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `mylife-os-analytics-${timeframe}-${report.endDate}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const maxStudyBucket = Math.max(30, ...report.study.trendBuckets.map((b) => b.value));
  const maxSleepHours = Math.max(9, ...report.sleep.trendBuckets.map((b) => b.value));
  const maxFinanceBar = Math.max(
    1,
    ...report.finance.trendIncomeExpense.flatMap((m) => [m.income, m.expense])
  );
  const maxExpenseCat = Math.max(1, ...report.finance.expenseByCategory.map((c) => c.amount));
  const maxPlannerCat = Math.max(1, ...report.planner.categories.map((c) => c.count));

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pb-5 border-b border-[var(--border-hairline)]">
        <div className="space-y-2">
          <button
            type="button"
            onClick={onBackToLife}
            className="inline-flex items-center gap-1.5 text-xs text-[var(--text-secondary)] hover:text-[var(--accent-primary)] transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Back to Life Hub</span>
          </button>
          <div>
            <p className="text-xs text-[var(--accent-primary)] font-medium">
              Phase 6 · Progress Analytics · {report.startDate} – {report.endDate}
            </p>
            <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
              Progress Analytics
            </h1>
            <p className="text-sm text-[var(--text-secondary)] mt-1.5 max-w-2xl leading-relaxed">
              Independent reviews across each domain from your local logs. No combined life score is
              shown, and unlogged days are never counted as failure.
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 self-start lg:self-auto">
          <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)]">
            {TIMEFRAME_OPTIONS.map((opt) => (
              <button
                key={opt.id}
                type="button"
                onClick={() => setTimeframe(opt.id)}
                className={`min-h-[34px] px-3 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                  timeframe === opt.id
                    ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                    : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
          <button
            type="button"
            onClick={handleExportJson}
            className="min-h-[40px] px-3.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--accent-primary)] inline-flex items-center gap-1.5 transition-colors whitespace-nowrap"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Export JSON</span>
          </button>
        </div>
      </div>

      {/* Descriptive Observations (Caveated, Non-Causal) */}
      <section className="rounded-2xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-5 space-y-2.5">
        <div className="flex items-center gap-2 text-sm font-semibold text-[var(--accent-primary)]">
          <Info className="w-4 h-4 shrink-0" />
          <span>Descriptive Observations</span>
        </div>
        <ul className="space-y-1.5">
          {report.observations.map((obs) => (
            <li key={obs} className="text-sm text-[var(--text-primary)] leading-relaxed">
              · {obs}
            </li>
          ))}
        </ul>
        <p className="text-xs text-[var(--text-secondary)] pt-1">
          Computed strictly on-device from recorded entries. Observations describe patterns in
          logged records — not proven causation or medical advice.
        </p>
      </section>

      {/* Primary Charts Grid: Study & Sleep */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        {/* Study Trend */}
        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <BookOpen className="w-4 h-4 text-[var(--accent-primary)]" />
                Study &amp; Academic
              </h2>
              <p className="text-xs text-[var(--text-muted)] mt-0.5 tabular-nums">
                {report.study.sessionCount} sessions · {report.study.openAcademicItems} open items ·{' '}
                {report.study.readingFinished}/{report.study.readingTotal} finished reads
              </p>
            </div>
            <div className="text-end">
              <div className="text-xl font-semibold tabular-nums text-[var(--text-primary)]">
                {formatMinutesToHours(report.study.totalMinutes)}
              </div>
              <div className="text-xs text-[var(--text-muted)]">logged total</div>
            </div>
          </div>

          <div className="pt-2">
            <svg
              viewBox={`0 0 ${Math.max(1, report.study.trendBuckets.length) * 44} 120`}
              className="w-full h-32"
              role="img"
              aria-label="Study minutes trend chart"
            >
              {report.study.trendBuckets.map((bucket, idx) => {
                const barHeight = bucket.hasData
                  ? Math.max(8, (bucket.value / maxStudyBucket) * 86)
                  : 4;
                const x = idx * 44 + 8;
                const y = 96 - barHeight;
                return (
                  <g key={`${bucket.label}-${idx}`}>
                    <rect
                      x={x}
                      y={y}
                      width="28"
                      height={barHeight}
                      rx="6"
                      fill={bucket.hasData ? 'var(--accent-primary)' : 'var(--bg-subtle)'}
                      opacity={bucket.hasData ? 0.9 : 0.7}
                    />
                    {bucket.hasData && (
                      <text
                        x={x + 14}
                        y={y - 4}
                        textAnchor="middle"
                        fontSize="9"
                        fill="var(--text-secondary)"
                      >
                        {bucket.value}m
                      </text>
                    )}
                    <text
                      x={x + 14}
                      y="112"
                      textAnchor="middle"
                      fontSize="9"
                      fill="var(--text-muted)"
                    >
                      {bucket.label}
                    </text>
                  </g>
                );
              })}
            </svg>
          </div>

          <div className="grid grid-cols-3 gap-3 pt-3 border-t border-[var(--border-hairline)] text-xs">
            <div>
              <div className="text-[var(--text-muted)]">Focus</div>
              <div className="font-semibold tabular-nums text-[var(--text-primary)] mt-0.5">
                {formatMinutesToHours(report.study.byMode.focus)}
              </div>
            </div>
            <div>
              <div className="text-[var(--text-muted)]">Pomodoro</div>
              <div className="font-semibold tabular-nums text-[var(--text-primary)] mt-0.5">
                {formatMinutesToHours(report.study.byMode.pomodoro)}
              </div>
            </div>
            <div>
              <div className="text-[var(--text-muted)]">Revision</div>
              <div className="font-semibold tabular-nums text-[var(--text-primary)] mt-0.5">
                {formatMinutesToHours(report.study.byMode.revision)}
              </div>
            </div>
          </div>
        </section>

        {/* Sleep Duration Trend */}
        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Moon className="w-4 h-4 text-[var(--accent-primary)]" />
                Sleep &amp; Recovery
              </h2>
              <p className="text-xs text-[var(--text-muted)] mt-0.5 tabular-nums">
                {report.sleep.nightsLogged} nights logged · {report.sleep.restDays} rest days ·{' '}
                {report.sleep.avgQuality !== null
                  ? `${report.sleep.avgQuality}/5 avg quality`
                  : 'Quality not logged'}
              </p>
            </div>
            <div className="text-end">
              <div className="text-xl font-semibold tabular-nums text-[var(--text-primary)]">
                {report.sleep.avgDurationMinutes !== null
                  ? formatMinutesToHours(report.sleep.avgDurationMinutes)
                  : '—'}
              </div>
              <div className="text-xs text-[var(--text-muted)]">avg of logged nights</div>
            </div>
          </div>

          {report.sleep.trendBuckets.length === 0 ? (
            <div className="h-32 flex items-center justify-center rounded-xl bg-[var(--bg-canvas)] text-xs text-[var(--text-muted)]">
              No sleep logs in this window.
            </div>
          ) : (
            <svg
              viewBox={`0 0 ${Math.max(1, report.sleep.trendBuckets.length) * 44} 120`}
              className="w-full h-32"
              role="img"
              aria-label="Sleep duration bar chart"
            >
              {/* Neutral 7h visual reference guide */}
              <line
                x1="0"
                y1={96 - (7 / maxSleepHours) * 86}
                x2={Math.max(1, report.sleep.trendBuckets.length) * 44}
                y2={96 - (7 / maxSleepHours) * 86}
                stroke="var(--border-hairline)"
                strokeDasharray="4 4"
              />
              {report.sleep.trendBuckets.map((bucket, idx) => {
                const barHeight = Math.max(8, (bucket.value / maxSleepHours) * 86);
                const x = idx * 44 + 8;
                const y = 96 - barHeight;
                return (
                  <g key={`${bucket.label}-${idx}`}>
                    <rect
                      x={x}
                      y={y}
                      width="28"
                      height={barHeight}
                      rx="6"
                      fill="var(--accent-secondary, #258E80)"
                      opacity={0.85}
                    />
                    <text
                      x={x + 14}
                      y={y - 4}
                      textAnchor="middle"
                      fontSize="9"
                      fill="var(--text-secondary)"
                    >
                      {bucket.value}h
                    </text>
                    <text
                      x={x + 14}
                      y="112"
                      textAnchor="middle"
                      fontSize="9"
                      fill="var(--text-muted)"
                    >
                      {bucket.label}
                    </text>
                  </g>
                );
              })}
            </svg>
          )}

          <p className="text-xs text-[var(--text-muted)] pt-3 border-t border-[var(--border-hairline)]">
            Dashed line marks 7h as a neutral visual guide. Unlogged nights are excluded from the
            average.
          </p>
        </section>
      </div>

      {/* Finance & Tutoring */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <section className="lg:col-span-8 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Wallet className="w-4 h-4 text-[var(--accent-primary)]" />
                Personal Finance ({currency})
              </h2>
              <p className="text-xs text-[var(--text-muted)] mt-0.5 tabular-nums">
                {report.finance.transactionCount} manual entries · Net{' '}
                {formatCurrency(report.finance.net, currency)}
              </p>
            </div>
            <div className="flex items-center gap-5 tabular-nums">
              <div>
                <div className="text-[11px] text-[var(--text-muted)]">Income</div>
                <div className="text-sm font-semibold text-[var(--accent-primary)]">
                  {formatCurrency(report.finance.income, currency)}
                </div>
              </div>
              <div>
                <div className="text-[11px] text-[var(--text-muted)]">Expense</div>
                <div className="text-sm font-semibold text-[var(--text-primary)]">
                  {formatCurrency(report.finance.expense, currency)}
                </div>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-5 pt-2">
            {/* Monthly Income vs Expense SVG */}
            <div className="space-y-2">
              <div className="text-xs font-medium text-[var(--text-secondary)]">
                Monthly Income vs Expense
              </div>
              <svg
                viewBox={`0 0 ${Math.max(1, report.finance.trendIncomeExpense.length) * 72} 118`}
                className="w-full h-32"
                role="img"
                aria-label="Monthly income versus expense bar chart"
              >
                {report.finance.trendIncomeExpense.map((m, idx) => {
                  const incH = m.income > 0 ? Math.max(6, (m.income / maxFinanceBar) * 82) : 2;
                  const expH = m.expense > 0 ? Math.max(6, (m.expense / maxFinanceBar) * 82) : 2;
                  const baseX = idx * 72 + 12;
                  return (
                    <g key={m.label}>
                      <rect
                        x={baseX}
                        y={92 - incH}
                        width="20"
                        height={incH}
                        rx="4"
                        fill="var(--accent-primary)"
                        opacity={m.income > 0 ? 0.92 : 0.2}
                      />
                      <rect
                        x={baseX + 24}
                        y={92 - expH}
                        width="20"
                        height={expH}
                        rx="4"
                        fill="#A8C9B7"
                        opacity={m.expense > 0 ? 0.95 : 0.25}
                      />
                      <text
                        x={baseX + 22}
                        y="110"
                        textAnchor="middle"
                        fontSize="10"
                        fill="var(--text-muted)"
                      >
                        {m.label}
                      </text>
                    </g>
                  );
                })}
              </svg>
              <div className="flex items-center gap-4 text-[11px] text-[var(--text-muted)]">
                <span className="inline-flex items-center gap-1.5">
                  <span className="w-2.5 h-2.5 rounded-xs bg-[var(--accent-primary)] inline-block" />
                  Income
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <span className="w-2.5 h-2.5 rounded-xs bg-[#A8C9B7] inline-block" />
                  Expense
                </span>
              </div>
            </div>

            {/* Expense Breakdown */}
            <div className="space-y-2.5">
              <div className="text-xs font-medium text-[var(--text-secondary)]">
                Expenses by Category
              </div>
              {report.finance.expenseByCategory.length === 0 ? (
                <p className="text-xs text-[var(--text-muted)] py-4">
                  No expenses logged in this range.
                </p>
              ) : (
                <div className="space-y-2.5">
                  {report.finance.expenseByCategory.slice(0, 5).map((cat) => (
                    <div key={cat.category} className="space-y-1">
                      <div className="flex items-center justify-between text-xs tabular-nums">
                        <span className="text-[var(--text-primary)]">{cat.category}</span>
                        <span className="text-[var(--text-secondary)]">
                          {formatCurrency(cat.amount, currency)}
                        </span>
                      </div>
                      <div className="h-2 rounded-full bg-[var(--bg-subtle)] overflow-hidden">
                        <div
                          className="h-full rounded-full bg-[var(--accent-primary)]"
                          style={{ width: `${Math.round((cat.amount / maxExpenseCat) * 100)}%` }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              )}

              <div className="pt-2 border-t border-[var(--border-hairline)] text-xs text-[var(--text-muted)] tabular-nums">
                Savings reserve: {formatCurrency(report.finance.savingsSaved, currency)} /{' '}
                {formatCurrency(report.finance.savingsTarget, currency)}
              </div>
            </div>
          </div>
        </section>

        {/* Tutoring & Planner */}
        <section className="lg:col-span-4 space-y-5">
          <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
              <Briefcase className="w-4 h-4 text-[var(--accent-primary)]" />
              Tutoring &amp; Work
            </h2>
            <div className="grid grid-cols-2 gap-3 pt-1 tabular-nums">
              <div>
                <div className="text-xs text-[var(--text-muted)]">Lessons</div>
                <div className="text-xl font-semibold text-[var(--text-primary)]">
                  {report.tutoring.lessonCount}
                </div>
                <div className="text-[11px] text-[var(--text-muted)]">
                  {report.tutoring.attendedCount} attended
                </div>
              </div>
              <div>
                <div className="text-xs text-[var(--text-muted)]">Paid</div>
                <div className="text-xl font-semibold text-[var(--accent-primary)]">
                  {formatCurrency(report.tutoring.paidTotal, currency)}
                </div>
                <div className="text-[11px] text-[var(--text-muted)]">
                  {formatCurrency(report.tutoring.pendingTotal, currency)} pending
                </div>
              </div>
            </div>
          </div>

          <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
              <CalendarDays className="w-4 h-4 text-[var(--accent-primary)]" />
              Planner Tasks
            </h2>
            <p className="text-xs text-[var(--text-muted)] tabular-nums">
              {report.planner.completedInRange} done · {report.planner.openInRange} open in window
            </p>
            <div className="space-y-2 pt-1">
              {report.planner.categories.slice(0, 4).map((cat) => (
                <div key={cat.name} className="space-y-1">
                  <div className="flex justify-between text-xs tabular-nums">
                    <span className="text-[var(--text-primary)]">{cat.name}</span>
                    <span className="text-[var(--text-muted)]">{cat.count}</span>
                  </div>
                  <div className="h-1.5 rounded-full bg-[var(--bg-subtle)] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[var(--accent-primary)] opacity-80"
                      style={{ width: `${Math.round((cat.count / maxPlannerCat) * 100)}%` }}
                    />
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>
      </div>

      {/* Health & Wellness Independent Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
            <Activity className="w-4 h-4 text-[var(--accent-primary)]" />
            Exercise
          </h2>
          <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)]">
            {formatMinutesToHours(report.exercise.totalMinutes)}
          </div>
          <p className="text-xs text-[var(--text-muted)] tabular-nums">
            {report.exercise.sessionCount} sessions
            {report.exercise.totalDistanceKm > 0 ? ` · ${report.exercise.totalDistanceKm} km` : ''}
          </p>
          <ul className="space-y-1 pt-2 border-t border-[var(--border-hairline)] text-xs">
            {report.exercise.byType.slice(0, 4).map((ex) => (
              <li key={ex.type} className="flex justify-between capitalize tabular-nums">
                <span className="text-[var(--text-secondary)]">{ex.type}</span>
                <span className="text-[var(--text-primary)]">{ex.minutes}m</span>
              </li>
            ))}
            {report.exercise.byType.length === 0 && (
              <li className="text-[var(--text-muted)]">Not logged in this window.</li>
            )}
          </ul>
        </section>

        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
            <Utensils className="w-4 h-4 text-[var(--accent-primary)]" />
            Nutrition &amp; Water
          </h2>
          <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)]">
            {report.nutrition.mealsLogged} meals
          </div>
          <p className="text-xs text-[var(--text-muted)] tabular-nums">
            {report.nutrition.avgDailyWaterMl !== null
              ? `${(report.nutrition.avgDailyWaterMl / 1000).toFixed(2)} L avg across ${
                  report.nutrition.daysWithWaterLogged
                } logged day${report.nutrition.daysWithWaterLogged === 1 ? '' : 's'}`
              : 'Water not logged in window'}
          </p>
          <div className="grid grid-cols-2 gap-2 pt-2 border-t border-[var(--border-hairline)] text-xs tabular-nums">
            <div className="text-[var(--text-secondary)]">
              Breakfast: <span className="text-[var(--text-primary)]">{report.nutrition.slotCounts.breakfast}</span>
            </div>
            <div className="text-[var(--text-secondary)]">
              Lunch: <span className="text-[var(--text-primary)]">{report.nutrition.slotCounts.lunch}</span>
            </div>
            <div className="text-[var(--text-secondary)]">
              Dinner: <span className="text-[var(--text-primary)]">{report.nutrition.slotCounts.dinner}</span>
            </div>
            <div className="text-[var(--text-secondary)]">
              Snacks: <span className="text-[var(--text-primary)]">{report.nutrition.slotCounts.snack}</span>
            </div>
          </div>
        </section>

        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
            <Smile className="w-4 h-4 text-[var(--accent-primary)]" />
            Mental Wellbeing
          </h2>
          <p className="text-xs text-[var(--text-muted)] tabular-nums">
            {report.wellbeing.checkInCount} optional check-ins · Non-diagnostic
          </p>
          {report.wellbeing.checkInCount === 0 ? (
            <p className="text-xs text-[var(--text-muted)] py-4">Not logged in this window.</p>
          ) : (
            <div className="grid grid-cols-2 gap-3 pt-1 tabular-nums text-xs">
              <div>
                <div className="text-[var(--text-muted)]">Mood</div>
                <div className="text-base font-semibold text-[var(--text-primary)]">
                  {report.wellbeing.avgMood}/5
                </div>
              </div>
              <div>
                <div className="text-[var(--text-muted)]">Energy</div>
                <div className="text-base font-semibold text-[var(--text-primary)]">
                  {report.wellbeing.avgEnergy}/5
                </div>
              </div>
              <div>
                <div className="text-[var(--text-muted)]">Stress</div>
                <div className="text-base font-semibold text-[var(--text-primary)]">
                  {report.wellbeing.avgStress}/5
                </div>
              </div>
              <div>
                <div className="text-[var(--text-muted)]">Motivation</div>
                <div className="text-base font-semibold text-[var(--text-primary)]">
                  {report.wellbeing.avgMotivation}/5
                </div>
              </div>
            </div>
          )}
          {report.wellbeing.recentStates.length > 0 && (
            <p className="text-xs text-[var(--text-secondary)] pt-2 border-t border-[var(--border-hairline)]">
              Recent notes: {report.wellbeing.recentStates.join(' · ')}
            </p>
          )}
        </section>
      </div>

      {/* Habits, Goals, Prayer & Journal */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
            <Repeat className="w-4 h-4 text-[var(--accent-primary)]" />
            Habits (Gentle Log)
          </h2>
          <ul className="space-y-2.5 text-xs">
            {report.habits.map((h) => (
              <li key={h.id} className="flex items-center justify-between gap-2">
                <div className="min-w-0">
                  <p className="text-[var(--text-primary)] truncate">{h.name}</p>
                  <p className="text-[var(--text-muted)]">{h.schedule}</p>
                </div>
                <span className="font-semibold tabular-nums text-[var(--accent-primary)] shrink-0">
                  {h.completionsInRange} logged
                </span>
              </li>
            ))}
            {report.habits.length === 0 && (
              <li className="text-[var(--text-muted)]">No habits configured yet.</li>
            )}
          </ul>
          <p className="text-[11px] text-[var(--text-muted)] pt-2 border-t border-[var(--border-hairline)]">
            Shows recorded check-ins only — no streak penalties.
          </p>
        </section>

        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
            <Target className="w-4 h-4 text-[var(--accent-primary)]" />
            Life Goals
          </h2>
          <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)]">
            {report.goals.avgProgressPct !== null ? `${report.goals.avgProgressPct}%` : '—'}
          </div>
          <p className="text-xs text-[var(--text-muted)] tabular-nums">
            Average self-set progress across {report.goals.total} goals
          </p>
          <div className="grid grid-cols-3 gap-2 pt-2 border-t border-[var(--border-hairline)] text-xs tabular-nums">
            {report.goals.byHorizon.map((h) => (
              <div key={h.horizon}>
                <div className="text-[var(--text-muted)] capitalize">{h.horizon}</div>
                <div className="font-semibold text-[var(--text-primary)]">{h.count}</div>
              </div>
            ))}
          </div>
        </section>

        <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
            <Compass className="w-4 h-4 text-[var(--accent-primary)]" />
            Prayer &amp; Journal
          </h2>
          <div className="text-sm text-[var(--text-primary)] tabular-nums">
            Today’s private prayer check-in:{' '}
            <span className="font-semibold">
              {report.prayerTodaySummary.checkedCount}/{report.prayerTodaySummary.total}
            </span>
          </div>
          <p className="text-[11px] text-[var(--text-muted)]">
            No faith score or judgment is calculated.
          </p>
          <div className="pt-2 border-t border-[var(--border-hairline)] space-y-1.5 text-xs tabular-nums">
            <div className="text-[var(--text-secondary)]">
              Journal reflections in window:{' '}
              <span className="font-semibold text-[var(--text-primary)]">
                {report.journal.entryCount}
              </span>
            </div>
            <div className="text-[var(--text-muted)]">
              Daily {report.journal.byKind.daily} · Weekly {report.journal.byKind.weekly} · Monthly{' '}
              {report.journal.byKind.monthly} · Yearly {report.journal.byKind.yearly}
            </div>
          </div>
        </section>
      </div>

      {/* Unified Personal Timeline */}
      <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-[var(--border-hairline)]">
          <div>
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">
              Unified Personal Timeline
            </h2>
            <p className="text-xs text-[var(--text-muted)] mt-0.5 tabular-nums">
              {report.timeline.length} recorded events across modules in this window
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)]">
            {TIMELINE_FILTERS.map((f) => (
              <button
                key={f.id}
                type="button"
                onClick={() => setTimelineFilter(f.id)}
                className={`min-h-[30px] px-2.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                  timelineFilter === f.id
                    ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                    : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>

        {filteredTimeline.length === 0 ? (
          <p className="text-xs text-[var(--text-muted)] py-6 text-center">
            No matching timeline events recorded in this timeframe.
          </p>
        ) : (
          <ul className="divide-y divide-[var(--border-hairline)]">
            {filteredTimeline.map((item) => (
              <li
                key={item.id}
                className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-1 sm:gap-4"
              >
                <div className="min-w-0">
                  <p className="text-sm text-[var(--text-primary)] truncate">{item.title}</p>
                  <p className="text-xs text-[var(--text-muted)] capitalize">
                    {item.domain} · {item.detail}
                  </p>
                </div>
                <span className="text-xs font-mono tabular-nums text-[var(--text-muted)] shrink-0">
                  {item.date}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
};
