export type MainTab = 'home' | 'planner' | 'assistant' | 'study' | 'life' | 'settings';

export type AppLanguage = 'en' | 'bn' | 'ar';
export type AppThemeMode = 'system' | 'light' | 'dark';
export type PreviewDataState = 'sample' | 'empty' | 'loading' | 'error';

export type DashboardSectionKey =
  | 'overview'
  | 'quickCapture'
  | 'tasks'
  | 'schedule'
  | 'reminders'
  | 'study'
  | 'nutrition'
  | 'exercise'
  | 'sleepWellbeing'
  | 'prayer'
  | 'finance'
  | 'insight';

export interface DashboardSectionConfig {
  key: DashboardSectionKey;
  visible: boolean;
}

export interface PreviewTask {
  id: string;
  title: Record<AppLanguage, string>;
  meta: Record<AppLanguage, string>;
  priority: 'high' | 'medium' | 'calm';
  done: boolean;
}

export interface PreviewScheduleItem {
  id: string;
  time: string;
  title: Record<AppLanguage, string>;
  context: Record<AppLanguage, string>;
}

export interface PreviewReminder {
  id: string;
  time: string;
  label: Record<AppLanguage, string>;
  category: Record<AppLanguage, string>;
}

export interface QuickCaptureRecord {
  id: string;
  content: string;
  category: 'note' | 'meal' | 'task' | 'prayer' | 'expense';
  createdAt: string;
}

export interface PrayerCheckIn {
  key: 'fajr' | 'dhuhr' | 'asr' | 'maghrib' | 'isha';
  time: string;
  checked: boolean;
}

export interface AiActionLogItem {
  id: string;
  prompt: string;
  intent: string;
  proposedAction: string;
  approvalPolicy: 'low_risk' | 'confirm' | 'strong_confirm';
  status: 'approved_preview' | 'cancelled' | 'pending';
  timestamp: string;
}

export interface LifeSubmodule {
  id: string;
  phase: string;
  group: 'wellness' | 'work' | 'growth';
  iconName:
    | 'heart'
    | 'utensils'
    | 'activity'
    | 'moon'
    | 'smile'
    | 'briefcase'
    | 'wallet'
    | 'target'
    | 'repeat'
    | 'compass'
    | 'bookOpen'
    | 'barChart';
  title: Record<AppLanguage, string>;
  summary: Record<AppLanguage, string>;
  plannedItems: Record<AppLanguage, string[]>;
}

export interface UserPreferences {
  themeMode: AppThemeMode;
  language: AppLanguage;
  currency: 'BDT' | 'USD' | 'EUR' | 'SAR';
  weekStart: 'Saturday' | 'Sunday' | 'Monday';
  timeFormat: '12h' | '24h';
  aiRequireApproval: boolean;
  appLockPreview: boolean;
}

// Phase 2 — Planner & Routine Engine
export type PlannerViewMode = 'daily' | 'weekly' | 'monthly' | 'yearly' | 'routines' | 'milestones';
export type TaskPriority = 'high' | 'medium' | 'calm';
export type RecurrenceRule = 'none' | 'daily' | 'weekly' | 'monthly' | 'custom';

export interface PlannerTask {
  id: string;
  title: string;
  date: string; // YYYY-MM-DD
  dueTime?: string; // HH:mm
  durationMinutes?: number;
  category: string;
  priority: TaskPriority;
  done: boolean;
  kind: 'task' | 'appointment' | 'reminder';
  recurrence: RecurrenceRule;
  customDays?: number[]; // 0=Sun..6=Sat
  notes?: string;
  routineId?: string;
  carriedFromDate?: string;
  exactAlarmRequested?: boolean;
}

export interface ReusableRoutineItem {
  id: string;
  title: string;
  startTime: string; // HH:mm
  durationMinutes: number;
  category: string;
}

export interface ReusableRoutine {
  id: string;
  name: string;
  recurrence: Exclude<RecurrenceRule, 'none'>;
  customDays?: number[]; // 0=Sun..6=Sat
  active: boolean;
  items: ReusableRoutineItem[];
}

export interface GoalMilestoneNode {
  id: string;
  level: 'yearly' | 'quarterly' | 'monthly' | 'weekly' | 'daily';
  title: string;
  periodLabel: string;
  parentId?: string;
  category: string;
  status: 'planned' | 'active' | 'done';
}

// Phase 3 — Health & Wellness System
export type HealthSubTab = 'nutrition' | 'exercise' | 'physical' | 'wellbeing' | 'sleep';
export type MealSlot = 'breakfast' | 'lunch' | 'dinner' | 'snack';

export interface MealEntry {
  id: string;
  date: string; // YYYY-MM-DD
  time: string; // HH:mm
  slot: MealSlot;
  description: string;
  portion?: string;
  optionalCalories?: number;
  optionalProteinG?: number;
  nutritionIsEstimate?: boolean;
  notes?: string;
  photoDataUrl?: string;
}

export interface WaterLogEntry {
  id: string;
  date: string; // YYYY-MM-DD
  time: string; // HH:mm
  amountMl: number;
}

export type ExerciseType =
  | 'walking'
  | 'running'
  | 'gym'
  | 'home_workout'
  | 'stretching'
  | 'cycling'
  | 'sports'
  | 'custom';

export interface ExerciseEntry {
  id: string;
  date: string; // YYYY-MM-DD
  type: ExerciseType;
  customName?: string;
  durationMinutes: number;
  distanceKm?: number;
  intensity: 'light' | 'moderate' | 'vigorous';
  notes?: string;
}

export type PhysicalRecordKind =
  | 'condition'
  | 'illness'
  | 'symptom'
  | 'medication'
  | 'appointment'
  | 'weight';

export interface PhysicalHealthRecord {
  id: string;
  kind: PhysicalRecordKind;
  title: string;
  startDate: string; // YYYY-MM-DD
  endDate?: string;
  selfReportedSeverity?: 1 | 2 | 3 | 4 | 5;
  weightKg?: number;
  observations?: string;
  recoveryNotes?: string;
}

export interface WellbeingCheckIn {
  id: string;
  date: string; // YYYY-MM-DD
  mood: 1 | 2 | 3 | 4 | 5;
  stress: 1 | 2 | 3 | 4 | 5;
  motivation: 1 | 2 | 3 | 4 | 5;
  energy: 1 | 2 | 3 | 4 | 5;
  emotionalState: string;
  reflection?: string;
}

export interface SleepRecord {
  id: string;
  date: string; // YYYY-MM-DD (wake date)
  bedtime: string; // HH:mm
  wakeTime: string; // HH:mm
  durationMinutes: number;
  quality: 1 | 2 | 3 | 4 | 5;
  daytimeTiredness: 1 | 2 | 3 | 4 | 5;
  isRestDay: boolean;
  notes?: string;
}

// Phase 4 — Study & Academic Workspace
export type StudySubTab =
  | 'overview'
  | 'courses'
  | 'timer'
  | 'assignments'
  | 'flashcards'
  | 'reading'
  | 'research';

export interface StudyCourse {
  id: string;
  code: string;
  title: string;
  semester: string;
  instructor?: string;
}

export interface StudySession {
  id: string;
  date: string; // YYYY-MM-DD
  courseId?: string;
  topic: string;
  durationMinutes: number;
  mode: 'focus' | 'pomodoro' | 'revision';
}

export interface StudyNote {
  id: string;
  courseId?: string;
  title: string;
  content: string;
  updatedAt: string; // YYYY-MM-DD
}

export interface AcademicItem {
  id: string;
  courseId?: string;
  kind: 'assignment' | 'exam' | 'revision';
  title: string;
  dueDate: string; // YYYY-MM-DD
  completed: boolean;
  notes?: string;
}

export interface FlashcardItem {
  id: string;
  courseId?: string;
  front: string;
  back: string;
  intervalDays: number;
  easeFactor: number;
  nextReviewDate: string; // YYYY-MM-DD
  reviewCount: number;
}

export interface ReadingItem {
  id: string;
  title: string;
  author?: string;
  kind: 'book' | 'paper' | 'article';
  status: 'to_read' | 'reading' | 'finished';
  currentPage: number;
  totalPages: number;
  notes?: string;
}

export interface ResearchStage {
  id: string;
  level: 'undergraduate' | 'masters' | 'phd';
  title: string;
  targetPeriod: string;
  milestoneSummary: string;
  status: 'planned' | 'active' | 'completed';
}

// Phase 5 — Life Modules
export type LifeWorkspaceTab =
  | 'tutoring'
  | 'finance'
  | 'goals'
  | 'habits'
  | 'prayer'
  | 'journal';

export interface TutoringStudent {
  id: string;
  label: string; // Minimal identifier (e.g., first name / initials)
  subject: string;
  scheduleNote: string;
  ratePerLesson: number;
  homeworkNote?: string;
  progressNote?: string;
}

export interface TutoringLesson {
  id: string;
  studentId: string;
  date: string; // YYYY-MM-DD
  attended: boolean;
  paid: boolean;
  amount: number;
  prepNote?: string;
}

export interface FinanceTransaction {
  id: string;
  date: string; // YYYY-MM-DD
  kind: 'income' | 'expense';
  category: string;
  description: string;
  amount: number;
  source?: string;
}

export interface SavingsGoal {
  id: string;
  title: string;
  targetAmount: number;
  savedAmount: number;
}

export interface ShoppingItem {
  id: string;
  label: string;
  estimatedCost?: number;
  checked: boolean;
}

export interface LifeGoal {
  id: string;
  horizon: 'short' | 'medium' | 'long';
  category: 'academic' | 'personal' | 'financial' | 'lifestyle';
  title: string;
  progressPct: number;
}

export interface HabitItem {
  id: string;
  name: string;
  schedule: string;
  completedDates: string[]; // YYYY-MM-DD
}

export interface PrayerSettings {
  calculationMethod: 'MWL' | 'ISNA' | 'UmmAlQura' | 'Karachi' | 'Egyptian';
  adhanReminderEnabled: boolean;
  ramadanFastingToday: boolean;
  quranPagesRead: number;
  quranDailyGoal: number;
}

export interface JournalEntry {
  id: string;
  date: string; // YYYY-MM-DD
  kind: 'daily' | 'weekly' | 'monthly' | 'yearly';
  moodTag?: string;
  title: string;
  body: string;
}




