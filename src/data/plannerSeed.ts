import { GoalMilestoneNode, PlannerTask, ReusableRoutine } from '../types/mylife';

export function formatIsoDate(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function addDaysIso(isoDate: string, days: number): string {
  const [y, m, d] = isoDate.split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  dt.setDate(dt.getDate() + days);
  return formatIsoDate(dt);
}

export function getTodayIso(): string {
  return formatIsoDate(new Date());
}

export function createSeedPlannerTasks(): PlannerTask[] {
  const today = getTodayIso();
  const yesterday = addDaysIso(today, -1);
  const tomorrow = addDaysIso(today, 1);
  const nextWeek = addDaysIso(today, 4);

  return [
    {
      id: 'pt_y1',
      title: 'Organize research paper PDFs into topic folders',
      date: yesterday,
      dueTime: '19:00',
      durationMinutes: 45,
      category: 'Study',
      priority: 'medium',
      done: false,
      kind: 'task',
      recurrence: 'none',
      notes: 'Unfinished from yesterday — ready for optional carry-forward.',
    },
    {
      id: 'pt_1',
      title: 'Deep Reading — Research Methods Chapter 4',
      date: today,
      dueTime: '09:00',
      durationMinutes: 90,
      category: 'Study',
      priority: 'high',
      done: false,
      kind: 'task',
      recurrence: 'none',
      notes: 'Summarize core sampling concepts and mark open questions.',
    },
    {
      id: 'pt_2',
      title: 'Refill water bottle & stretch break',
      date: today,
      dueTime: '12:30',
      durationMinutes: 15,
      category: 'Health',
      priority: 'calm',
      done: true,
      kind: 'reminder',
      recurrence: 'daily',
      exactAlarmRequested: false,
    },
    {
      id: 'pt_3',
      title: 'Student Session — Calculus Basics',
      date: today,
      dueTime: '17:00',
      durationMinutes: 75,
      category: 'Tutoring',
      priority: 'high',
      done: false,
      kind: 'appointment',
      recurrence: 'weekly',
      notes: 'Bring worked examples for derivative chain rule.',
    },
    {
      id: 'pt_4',
      title: '30-minute calm evening walk',
      date: today,
      dueTime: '19:30',
      durationMinutes: 30,
      category: 'Exercise',
      priority: 'calm',
      done: false,
      kind: 'task',
      recurrence: 'daily',
    },
    {
      id: 'pt_5',
      title: 'Prepare algebra worksheet for next lesson',
      date: tomorrow,
      dueTime: '10:00',
      durationMinutes: 45,
      category: 'Tutoring',
      priority: 'medium',
      done: false,
      kind: 'task',
      recurrence: 'none',
    },
    {
      id: 'pt_6',
      title: 'Monthly expense & savings review',
      date: tomorrow,
      dueTime: '20:30',
      durationMinutes: 30,
      category: 'Finance',
      priority: 'medium',
      done: false,
      kind: 'reminder',
      recurrence: 'monthly',
      exactAlarmRequested: true,
    },
    {
      id: 'pt_7',
      title: 'Advisor check-in on dissertation outline',
      date: nextWeek,
      dueTime: '11:00',
      durationMinutes: 45,
      category: 'Study',
      priority: 'high',
      done: false,
      kind: 'appointment',
      recurrence: 'none',
    },
  ];
}

export function createSeedRoutines(): ReusableRoutine[] {
  return [
    {
      id: 'rt_morning',
      name: 'Calm Morning Start',
      recurrence: 'daily',
      active: true,
      items: [
        { id: 'ri_1', title: 'Hydrate & morning light', startTime: '06:30', durationMinutes: 15, category: 'Health' },
        { id: 'ri_2', title: 'Review top 3 priorities', startTime: '07:00', durationMinutes: 15, category: 'Planner' },
        { id: 'ri_3', title: 'Focused study block', startTime: '08:00', durationMinutes: 90, category: 'Study' },
      ],
    },
    {
      id: 'rt_evening',
      name: 'Evening Wind-Down',
      recurrence: 'daily',
      active: true,
      items: [
        { id: 'ri_4', title: 'Light walk or stretching', startTime: '19:30', durationMinutes: 30, category: 'Exercise' },
        { id: 'ri_5', title: 'Daily journal & tomorrow check', startTime: '21:30', durationMinutes: 20, category: 'Journal' },
        { id: 'ri_6', title: 'Screen-free sleep prep', startTime: '22:15', durationMinutes: 30, category: 'Sleep' },
      ],
    },
    {
      id: 'rt_tutoring',
      name: 'Tutoring Day Prep',
      recurrence: 'custom',
      customDays: [0, 2, 4], // Sun, Tue, Thu
      active: true,
      items: [
        { id: 'ri_7', title: 'Review student progress notes', startTime: '16:15', durationMinutes: 20, category: 'Tutoring' },
        { id: 'ri_8', title: 'Prepare practice problems', startTime: '16:35', durationMinutes: 25, category: 'Tutoring' },
      ],
    },
  ];
}

export function createSeedMilestones(): GoalMilestoneNode[] {
  return [
    {
      id: 'gm_y1',
      level: 'yearly',
      title: 'Complete current academic term with strong research foundation',
      periodLabel: '2026',
      category: 'Study',
      status: 'active',
    },
    {
      id: 'gm_q1',
      level: 'quarterly',
      title: 'Finish Research Methods literature review draft',
      periodLabel: 'Q1',
      parentId: 'gm_y1',
      category: 'Study',
      status: 'active',
    },
    {
      id: 'gm_m1',
      level: 'monthly',
      title: 'Annotate 6 core papers & summarize notes',
      periodLabel: 'This month',
      parentId: 'gm_q1',
      category: 'Study',
      status: 'active',
    },
    {
      id: 'gm_w1',
      level: 'weekly',
      title: 'Complete Chapters 4–5 study notes & flashcards',
      periodLabel: 'This week',
      parentId: 'gm_m1',
      category: 'Study',
      status: 'active',
    },
    {
      id: 'gm_d1',
      level: 'daily',
      title: '90-minute focused reading session before noon',
      periodLabel: 'Today',
      parentId: 'gm_w1',
      category: 'Study',
      status: 'planned',
    },
  ];
}
