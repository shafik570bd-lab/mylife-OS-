import { useEffect, useState } from 'react';
import {
  createSeedExercises,
  createSeedMeals,
  createSeedPhysicalRecords,
  createSeedSleep,
  createSeedWater,
  createSeedWellbeing,
} from '../data/healthSeed';
import {
  createSeedMilestones,
  createSeedPlannerTasks,
  createSeedRoutines,
} from '../data/plannerSeed';
import {
  createSeedAcademicItems,
  createSeedCourses,
  createSeedFlashcards,
  createSeedReadingItems,
  createSeedResearchStages,
  createSeedStudyNotes,
  createSeedStudySessions,
  scheduleNextFlashcardReview,
} from '../data/studySeed';
import {
  createSeedHabits,
  createSeedJournalEntries,
  createSeedLessons,
  createSeedLifeGoals,
  createSeedSavingsGoals,
  createSeedShopping,
  createSeedStudents,
  createSeedTransactions,
  DEFAULT_PRAYER_SETTINGS,
} from '../data/lifeSeed';
import {
  DEFAULT_SECTIONS,
  SAMPLE_PRAYERS,
  SAMPLE_TASKS,
} from '../data/sampleData';
import {
  AcademicItem,
  AiActionLogItem,
  DashboardSectionConfig,
  DashboardSectionKey,
  ExerciseEntry,
  FinanceTransaction,
  FlashcardItem,
  GoalMilestoneNode,
  HabitItem,
  JournalEntry,
  LifeGoal,
  MealEntry,
  PhysicalHealthRecord,
  PlannerTask,
  PrayerCheckIn,
  PrayerSettings,
  PreviewDataState,
  PreviewTask,
  QuickCaptureRecord,
  ReadingItem,
  ResearchStage,
  ReusableRoutine,
  SavingsGoal,
  ShoppingItem,
  SleepRecord,
  StudyCourse,
  StudyNote,
  StudySession,
  TutoringLesson,
  TutoringStudent,
  UserPreferences,
  WaterLogEntry,
  WellbeingCheckIn,
} from '../types/mylife';

const STORAGE_KEYS = {
  prefs: 'mylife_os_prefs_v1',
  sections: 'mylife_os_sections_v1',
  captures: 'mylife_os_captures_v1',
  aiLog: 'mylife_os_ai_log_v1',
  plannerTasks: 'mylife_os_planner_tasks_v2',
  routines: 'mylife_os_routines_v2',
  milestones: 'mylife_os_milestones_v2',
  meals: 'mylife_os_meals_v3',
  water: 'mylife_os_water_v3',
  exercises: 'mylife_os_exercises_v3',
  physical: 'mylife_os_physical_v3',
  wellbeing: 'mylife_os_wellbeing_v3',
  sleep: 'mylife_os_sleep_v3',
  courses: 'mylife_os_courses_v4',
  studySessions: 'mylife_os_study_sessions_v4',
  studyNotes: 'mylife_os_study_notes_v4',
  academicItems: 'mylife_os_academic_items_v4',
  flashcards: 'mylife_os_flashcards_v4',
  readingItems: 'mylife_os_reading_items_v4',
  researchStages: 'mylife_os_research_stages_v4',
  students: 'mylife_os_students_v5',
  lessons: 'mylife_os_lessons_v5',
  transactions: 'mylife_os_transactions_v5',
  savingsGoals: 'mylife_os_savings_v5',
  shopping: 'mylife_os_shopping_v5',
  lifeGoals: 'mylife_os_life_goals_v5',
  habits: 'mylife_os_habits_v5',
  prayerCheckIns: 'mylife_os_prayer_checks_v5',
  prayerSettings: 'mylife_os_prayer_settings_v5',
  journal: 'mylife_os_journal_v5',
};

const DEFAULT_PREFS: UserPreferences = {
  themeMode: 'light',
  language: 'en',
  currency: 'BDT',
  weekStart: 'Saturday',
  timeFormat: '12h',
  aiRequireApproval: true,
  appLockPreview: false,
};

function safeRead<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

export function useMyLifeStore() {
  const [preferences, setPreferences] = useState<UserPreferences>(() =>
    safeRead<UserPreferences>(STORAGE_KEYS.prefs, DEFAULT_PREFS)
  );
  const [sections, setSections] = useState<DashboardSectionConfig[]>(() => {
    const stored = safeRead<DashboardSectionConfig[]>(STORAGE_KEYS.sections, DEFAULT_SECTIONS);
    const seen = new Set(stored.map((s) => s.key));
    const missing = DEFAULT_SECTIONS.filter((s) => !seen.has(s.key));
    return [...stored, ...missing];
  });
  const [quickCaptures, setQuickCaptures] = useState<QuickCaptureRecord[]>(() =>
    safeRead<QuickCaptureRecord[]>(STORAGE_KEYS.captures, [])
  );
  const [aiActionLog, setAiActionLog] = useState<AiActionLogItem[]>(() =>
    safeRead<AiActionLogItem[]>(STORAGE_KEYS.aiLog, [])
  );

  // Phase 2 — Persistent Planner & Routine state
  const [plannerTasks, setPlannerTasks] = useState<PlannerTask[]>(() =>
    safeRead<PlannerTask[]>(STORAGE_KEYS.plannerTasks, createSeedPlannerTasks())
  );
  const [routines, setRoutines] = useState<ReusableRoutine[]>(() =>
    safeRead<ReusableRoutine[]>(STORAGE_KEYS.routines, createSeedRoutines())
  );
  const [milestones, setMilestones] = useState<GoalMilestoneNode[]>(() =>
    safeRead<GoalMilestoneNode[]>(STORAGE_KEYS.milestones, createSeedMilestones())
  );

  // Phase 3 — Persistent Health & Wellness state
  const [meals, setMeals] = useState<MealEntry[]>(() =>
    safeRead<MealEntry[]>(STORAGE_KEYS.meals, createSeedMeals())
  );
  const [waterLogs, setWaterLogs] = useState<WaterLogEntry[]>(() =>
    safeRead<WaterLogEntry[]>(STORAGE_KEYS.water, createSeedWater())
  );
  const [exercises, setExercises] = useState<ExerciseEntry[]>(() =>
    safeRead<ExerciseEntry[]>(STORAGE_KEYS.exercises, createSeedExercises())
  );
  const [physicalRecords, setPhysicalRecords] = useState<PhysicalHealthRecord[]>(() =>
    safeRead<PhysicalHealthRecord[]>(STORAGE_KEYS.physical, createSeedPhysicalRecords())
  );
  const [wellbeingCheckIns, setWellbeingCheckIns] = useState<WellbeingCheckIn[]>(() =>
    safeRead<WellbeingCheckIn[]>(STORAGE_KEYS.wellbeing, createSeedWellbeing())
  );
  const [sleepRecords, setSleepRecords] = useState<SleepRecord[]>(() =>
    safeRead<SleepRecord[]>(STORAGE_KEYS.sleep, createSeedSleep())
  );

  // Phase 4 — Persistent Study & Academic state
  const [courses, setCourses] = useState<StudyCourse[]>(() =>
    safeRead<StudyCourse[]>(STORAGE_KEYS.courses, createSeedCourses())
  );
  const [studySessions, setStudySessions] = useState<StudySession[]>(() =>
    safeRead<StudySession[]>(STORAGE_KEYS.studySessions, createSeedStudySessions())
  );
  const [studyNotes, setStudyNotes] = useState<StudyNote[]>(() =>
    safeRead<StudyNote[]>(STORAGE_KEYS.studyNotes, createSeedStudyNotes())
  );
  const [academicItems, setAcademicItems] = useState<AcademicItem[]>(() =>
    safeRead<AcademicItem[]>(STORAGE_KEYS.academicItems, createSeedAcademicItems())
  );
  const [flashcards, setFlashcards] = useState<FlashcardItem[]>(() =>
    safeRead<FlashcardItem[]>(STORAGE_KEYS.flashcards, createSeedFlashcards())
  );
  const [readingItems, setReadingItems] = useState<ReadingItem[]>(() =>
    safeRead<ReadingItem[]>(STORAGE_KEYS.readingItems, createSeedReadingItems())
  );
  const [researchStages, setResearchStages] = useState<ResearchStage[]>(() =>
    safeRead<ResearchStage[]>(STORAGE_KEYS.researchStages, createSeedResearchStages())
  );

  // Phase 5 — Persistent Life Modules state
  const [students, setStudents] = useState<TutoringStudent[]>(() =>
    safeRead<TutoringStudent[]>(STORAGE_KEYS.students, createSeedStudents())
  );
  const [lessons, setLessons] = useState<TutoringLesson[]>(() =>
    safeRead<TutoringLesson[]>(STORAGE_KEYS.lessons, createSeedLessons())
  );
  const [transactions, setTransactions] = useState<FinanceTransaction[]>(() =>
    safeRead<FinanceTransaction[]>(STORAGE_KEYS.transactions, createSeedTransactions())
  );
  const [savingsGoals, setSavingsGoals] = useState<SavingsGoal[]>(() =>
    safeRead<SavingsGoal[]>(STORAGE_KEYS.savingsGoals, createSeedSavingsGoals())
  );
  const [shoppingItems, setShoppingItems] = useState<ShoppingItem[]>(() =>
    safeRead<ShoppingItem[]>(STORAGE_KEYS.shopping, createSeedShopping())
  );
  const [lifeGoals, setLifeGoals] = useState<LifeGoal[]>(() =>
    safeRead<LifeGoal[]>(STORAGE_KEYS.lifeGoals, createSeedLifeGoals())
  );
  const [habits, setHabits] = useState<HabitItem[]>(() =>
    safeRead<HabitItem[]>(STORAGE_KEYS.habits, createSeedHabits())
  );
  const [prayerSettings, setPrayerSettings] = useState<PrayerSettings>(() =>
    safeRead<PrayerSettings>(STORAGE_KEYS.prayerSettings, DEFAULT_PRAYER_SETTINGS)
  );
  const [journalEntries, setJournalEntries] = useState<JournalEntry[]>(() =>
    safeRead<JournalEntry[]>(STORAGE_KEYS.journal, createSeedJournalEntries())
  );

  // Preview state
  const [dataState, setDataState] = useState<PreviewDataState>('sample');
  const [previewTasks, setPreviewTasks] = useState<PreviewTask[]>(SAMPLE_TASKS);
  const [prayerCheckIns, setPrayerCheckIns] = useState<PrayerCheckIn[]>(() =>
    safeRead<PrayerCheckIn[]>(STORAGE_KEYS.prayerCheckIns, SAMPLE_PRAYERS)
  );

  // Sync theme (.dark) and language/direction (RTL for Arabic)
  useEffect(() => {
    const root = document.documentElement;
    const prefersDark = window.matchMedia?.('(prefers-color-scheme: dark)').matches;
    const isDark =
      preferences.themeMode === 'dark' ||
      (preferences.themeMode === 'system' && prefersDark);
    root.classList.toggle('dark', isDark);
    root.lang = preferences.language;
    root.dir = preferences.language === 'ar' ? 'rtl' : 'ltr';
    localStorage.setItem(STORAGE_KEYS.prefs, JSON.stringify(preferences));
  }, [preferences]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.sections, JSON.stringify(sections));
  }, [sections]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.captures, JSON.stringify(quickCaptures));
  }, [quickCaptures]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.aiLog, JSON.stringify(aiActionLog));
  }, [aiActionLog]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.plannerTasks, JSON.stringify(plannerTasks));
  }, [plannerTasks]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.routines, JSON.stringify(routines));
  }, [routines]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.milestones, JSON.stringify(milestones));
  }, [milestones]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.meals, JSON.stringify(meals));
  }, [meals]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.water, JSON.stringify(waterLogs));
  }, [waterLogs]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.exercises, JSON.stringify(exercises));
  }, [exercises]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.physical, JSON.stringify(physicalRecords));
  }, [physicalRecords]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.wellbeing, JSON.stringify(wellbeingCheckIns));
  }, [wellbeingCheckIns]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.sleep, JSON.stringify(sleepRecords));
  }, [sleepRecords]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.courses, JSON.stringify(courses));
  }, [courses]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.studySessions, JSON.stringify(studySessions));
  }, [studySessions]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.studyNotes, JSON.stringify(studyNotes));
  }, [studyNotes]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.academicItems, JSON.stringify(academicItems));
  }, [academicItems]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.flashcards, JSON.stringify(flashcards));
  }, [flashcards]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.readingItems, JSON.stringify(readingItems));
  }, [readingItems]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.researchStages, JSON.stringify(researchStages));
  }, [researchStages]);

  useEffect(() => { localStorage.setItem(STORAGE_KEYS.students, JSON.stringify(students)); }, [students]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.lessons, JSON.stringify(lessons)); }, [lessons]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.transactions, JSON.stringify(transactions)); }, [transactions]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.savingsGoals, JSON.stringify(savingsGoals)); }, [savingsGoals]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.shopping, JSON.stringify(shoppingItems)); }, [shoppingItems]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.lifeGoals, JSON.stringify(lifeGoals)); }, [lifeGoals]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.habits, JSON.stringify(habits)); }, [habits]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.prayerCheckIns, JSON.stringify(prayerCheckIns)); }, [prayerCheckIns]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.prayerSettings, JSON.stringify(prayerSettings)); }, [prayerSettings]);
  useEffect(() => { localStorage.setItem(STORAGE_KEYS.journal, JSON.stringify(journalEntries)); }, [journalEntries]);

  const updatePreferences = (patch: Partial<UserPreferences>) => {
    setPreferences((prev) => ({ ...prev, ...patch }));
  };

  const toggleSectionVisibility = (key: DashboardSectionKey) => {
    setSections((prev) =>
      prev.map((item) => (item.key === key ? { ...item, visible: !item.visible } : item))
    );
  };

  const moveSection = (key: DashboardSectionKey, direction: 'up' | 'down') => {
    setSections((prev) => {
      const idx = prev.findIndex((item) => item.key === key);
      if (idx === -1) return prev;
      const targetIdx = direction === 'up' ? idx - 1 : idx + 1;
      if (targetIdx < 0 || targetIdx >= prev.length) return prev;
      const next = [...prev];
      [next[idx], next[targetIdx]] = [next[targetIdx], next[idx]];
      return next;
    });
  };

  const resetSectionLayout = () => {
    setSections(DEFAULT_SECTIONS);
  };

  const addQuickCapture = (
    content: string,
    category: QuickCaptureRecord['category']
  ) => {
    const trimmed = content.trim();
    if (!trimmed) return;
    const record: QuickCaptureRecord = {
      id: `qc_${Date.now()}`,
      content: trimmed,
      category,
      createdAt: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    };
    setQuickCaptures((prev) => [record, ...prev]);
    if (dataState === 'empty') {
      setDataState('sample');
    }
  };

  const removeQuickCapture = (id: string) => {
    setQuickCaptures((prev) => prev.filter((item) => item.id !== id));
  };

  const togglePreviewTask = (id: string) => {
    setPreviewTasks((prev) =>
      prev.map((task) => (task.id === id ? { ...task, done: !task.done } : task))
    );
  };

  const togglePrayerCheckIn = (key: PrayerCheckIn['key']) => {
    setPrayerCheckIns((prev) =>
      prev.map((item) => (item.key === key ? { ...item, checked: !item.checked } : item))
    );
  };

  const appendAiLog = (entry: Omit<AiActionLogItem, 'id' | 'timestamp'>) => {
    const record: AiActionLogItem = {
      ...entry,
      id: `ai_${Date.now()}`,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    };
    setAiActionLog((prev) => [record, ...prev].slice(0, 20));
  };

  // Phase 2 Planner actions
  const addPlannerTask = (task: Omit<PlannerTask, 'id'>) => {
    const created: PlannerTask = {
      ...task,
      id: `pt_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
    };
    setPlannerTasks((prev) => [created, ...prev]);
  };

  const updatePlannerTask = (id: string, patch: Partial<PlannerTask>) => {
    setPlannerTasks((prev) => prev.map((t) => (t.id === id ? { ...t, ...patch } : t)));
  };

  const togglePlannerTask = (id: string) => {
    setPlannerTasks((prev) => prev.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
  };

  const deletePlannerTask = (id: string) => {
    setPlannerTasks((prev) => prev.filter((t) => t.id !== id));
  };

  const carryForwardTasks = (ids: string[], targetDate: string) => {
    const idSet = new Set(ids);
    setPlannerTasks((prev) =>
      prev.map((t) =>
        idSet.has(t.id)
          ? { ...t, carriedFromDate: t.date, date: targetDate }
          : t
      )
    );
  };

  const addRoutine = (routine: Omit<ReusableRoutine, 'id'>) => {
    const created: ReusableRoutine = {
      ...routine,
      id: `rt_${Date.now()}`,
    };
    setRoutines((prev) => [created, ...prev]);
  };

  const deleteRoutine = (id: string) => {
    setRoutines((prev) => prev.filter((r) => r.id !== id));
  };

  const applyRoutineToDate = (routineId: string, targetDate: string): number => {
    const routine = routines.find((r) => r.id === routineId);
    if (!routine) return 0;
    const existingKeys = new Set(
      plannerTasks
        .filter((t) => t.date === targetDate && t.routineId === routineId)
        .map((t) => t.title)
    );
    const toAdd: PlannerTask[] = routine.items
      .filter((step) => !existingKeys.has(step.title))
      .map((step, idx) => ({
        id: `pt_rt_${Date.now()}_${idx}`,
        title: step.title,
        date: targetDate,
        dueTime: step.startTime,
        durationMinutes: step.durationMinutes,
        category: step.category,
        priority: 'medium',
        done: false,
        kind: 'task',
        recurrence: 'none',
        routineId,
        notes: `Applied from routine: ${routine.name}`,
      }));
    if (toAdd.length > 0) {
      setPlannerTasks((prev) => [...toAdd, ...prev]);
    }
    return toAdd.length;
  };

  const addMilestone = (node: Omit<GoalMilestoneNode, 'id'>) => {
    const created: GoalMilestoneNode = { ...node, id: `gm_${Date.now()}` };
    setMilestones((prev) => [...prev, created]);
  };

  const cycleMilestoneStatus = (id: string) => {
    const order: GoalMilestoneNode['status'][] = ['planned', 'active', 'done'];
    setMilestones((prev) =>
      prev.map((m) =>
        m.id === id
          ? { ...m, status: order[(order.indexOf(m.status) + 1) % order.length] }
          : m
      )
    );
  };

  const deleteMilestone = (id: string) => {
    setMilestones((prev) => prev.filter((m) => m.id !== id));
  };

  // Phase 3 Health & Wellness actions
  const addMeal = (entry: Omit<MealEntry, 'id'>) => {
    setMeals((prev) => [{ ...entry, id: `ml_${Date.now()}` }, ...prev]);
  };
  const deleteMeal = (id: string) => {
    setMeals((prev) => prev.filter((m) => m.id !== id));
  };

  const addWaterLog = (date: string, amountMl: number) => {
    const time = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
    setWaterLogs((prev) => [{ id: `wt_${Date.now()}`, date, time, amountMl }, ...prev]);
  };
  const deleteWaterLog = (id: string) => {
    setWaterLogs((prev) => prev.filter((w) => w.id !== id));
  };

  const addExercise = (entry: Omit<ExerciseEntry, 'id'>) => {
    setExercises((prev) => [{ ...entry, id: `ex_${Date.now()}` }, ...prev]);
  };
  const deleteExercise = (id: string) => {
    setExercises((prev) => prev.filter((e) => e.id !== id));
  };

  const addPhysicalRecord = (entry: Omit<PhysicalHealthRecord, 'id'>) => {
    setPhysicalRecords((prev) => [{ ...entry, id: `ph_${Date.now()}` }, ...prev]);
  };
  const deletePhysicalRecord = (id: string) => {
    setPhysicalRecords((prev) => prev.filter((p) => p.id !== id));
  };

  const addWellbeingCheckIn = (entry: Omit<WellbeingCheckIn, 'id'>) => {
    setWellbeingCheckIns((prev) => [{ ...entry, id: `wb_${Date.now()}` }, ...prev]);
  };
  const deleteWellbeingCheckIn = (id: string) => {
    setWellbeingCheckIns((prev) => prev.filter((w) => w.id !== id));
  };

  const addSleepRecord = (entry: Omit<SleepRecord, 'id'>) => {
    setSleepRecords((prev) => [{ ...entry, id: `sl_${Date.now()}` }, ...prev]);
  };
  const deleteSleepRecord = (id: string) => {
    setSleepRecords((prev) => prev.filter((s) => s.id !== id));
  };

  // Phase 4 Study actions
  const addCourse = (course: Omit<StudyCourse, 'id'>) => {
    setCourses((prev) => [...prev, { ...course, id: `c_${Date.now()}` }]);
  };
  const deleteCourse = (id: string) => {
    setCourses((prev) => prev.filter((c) => c.id !== id));
  };

  const addStudySession = (session: Omit<StudySession, 'id'>) => {
    setStudySessions((prev) => [{ ...session, id: `ss_${Date.now()}` }, ...prev]);
  };
  const deleteStudySession = (id: string) => {
    setStudySessions((prev) => prev.filter((s) => s.id !== id));
  };

  const addStudyNote = (note: Omit<StudyNote, 'id'>) => {
    setStudyNotes((prev) => [{ ...note, id: `sn_${Date.now()}` }, ...prev]);
  };
  const deleteStudyNote = (id: string) => {
    setStudyNotes((prev) => prev.filter((n) => n.id !== id));
  };

  const addAcademicItem = (item: Omit<AcademicItem, 'id'>) => {
    setAcademicItems((prev) => [{ ...item, id: `ac_${Date.now()}` }, ...prev]);
  };
  const toggleAcademicItem = (id: string) => {
    setAcademicItems((prev) =>
      prev.map((item) => (item.id === id ? { ...item, completed: !item.completed } : item))
    );
  };
  const deleteAcademicItem = (id: string) => {
    setAcademicItems((prev) => prev.filter((item) => item.id !== id));
  };

  const addFlashcard = (card: Pick<FlashcardItem, 'front' | 'back' | 'courseId'>, todayIso: string) => {
    setFlashcards((prev) => [
      {
        id: `fc_${Date.now()}`,
        ...card,
        intervalDays: 1,
        easeFactor: 2.3,
        nextReviewDate: todayIso,
        reviewCount: 0,
      },
      ...prev,
    ]);
  };
  const reviewFlashcard = (id: string, rating: 'again' | 'good' | 'easy', todayIso: string) => {
    setFlashcards((prev) =>
      prev.map((card) =>
        card.id === id ? { ...card, ...scheduleNextFlashcardReview(card, rating, todayIso) } : card
      )
    );
  };
  const deleteFlashcard = (id: string) => {
    setFlashcards((prev) => prev.filter((c) => c.id !== id));
  };

  const addReadingItem = (item: Omit<ReadingItem, 'id'>) => {
    setReadingItems((prev) => [{ ...item, id: `rd_${Date.now()}` }, ...prev]);
  };
  const updateReadingProgress = (id: string, currentPage: number) => {
    setReadingItems((prev) =>
      prev.map((item) => {
        if (item.id !== id) return item;
        const clamped = Math.max(0, Math.min(item.totalPages, currentPage));
        const status: ReadingItem['status'] =
          clamped >= item.totalPages ? 'finished' : clamped > 0 ? 'reading' : 'to_read';
        return { ...item, currentPage: clamped, status };
      })
    );
  };
  const deleteReadingItem = (id: string) => {
    setReadingItems((prev) => prev.filter((r) => r.id !== id));
  };

  const cycleResearchStageStatus = (id: string) => {
    const order: ResearchStage['status'][] = ['planned', 'active', 'completed'];
    setResearchStages((prev) =>
      prev.map((st) =>
        st.id === id ? { ...st, status: order[(order.indexOf(st.status) + 1) % order.length] } : st
      )
    );
  };

  // Phase 5 Life Modules actions
  const addStudent = (student: Omit<TutoringStudent, 'id'>) => {
    setStudents((prev) => [...prev, { ...student, id: `st_${Date.now()}` }]);
  };
  const deleteStudent = (id: string) => {
    setStudents((prev) => prev.filter((s) => s.id !== id));
  };
  const addLesson = (lesson: Omit<TutoringLesson, 'id'>) => {
    setLessons((prev) => [{ ...lesson, id: `ls_${Date.now()}` }, ...prev]);
  };
  const toggleLessonPaid = (id: string) => {
    setLessons((prev) => prev.map((l) => (l.id === id ? { ...l, paid: !l.paid } : l)));
  };

  const addTransaction = (tx: Omit<FinanceTransaction, 'id'>) => {
    setTransactions((prev) => [{ ...tx, id: `tx_${Date.now()}` }, ...prev]);
  };
  const deleteTransaction = (id: string) => {
    setTransactions((prev) => prev.filter((t) => t.id !== id));
  };
  const contributeSavingsGoal = (id: string, delta: number) => {
    setSavingsGoals((prev) =>
      prev.map((g) => (g.id === id ? { ...g, savedAmount: Math.max(0, g.savedAmount + delta) } : g))
    );
  };
  const addShoppingItem = (label: string, estimatedCost?: number) => {
    setShoppingItems((prev) => [{ id: `sh_${Date.now()}`, label, estimatedCost, checked: false }, ...prev]);
  };
  const toggleShoppingItem = (id: string) => {
    setShoppingItems((prev) => prev.map((i) => (i.id === id ? { ...i, checked: !i.checked } : i)));
  };
  const deleteShoppingItem = (id: string) => {
    setShoppingItems((prev) => prev.filter((i) => i.id !== id));
  };

  const addLifeGoal = (goal: Omit<LifeGoal, 'id'>) => {
    setLifeGoals((prev) => [{ ...goal, id: `lg_${Date.now()}` }, ...prev]);
  };
  const updateLifeGoalProgress = (id: string, progressPct: number) => {
    setLifeGoals((prev) =>
      prev.map((g) => (g.id === id ? { ...g, progressPct: Math.max(0, Math.min(100, progressPct)) } : g))
    );
  };
  const deleteLifeGoal = (id: string) => {
    setLifeGoals((prev) => prev.filter((g) => g.id !== id));
  };

  const addHabit = (name: string, schedule: string) => {
    setHabits((prev) => [{ id: `hb_${Date.now()}`, name, schedule, completedDates: [] }, ...prev]);
  };
  const toggleHabitForDate = (id: string, dateIso: string) => {
    setHabits((prev) =>
      prev.map((h) => {
        if (h.id !== id) return h;
        const exists = h.completedDates.includes(dateIso);
        return {
          ...h,
          completedDates: exists
            ? h.completedDates.filter((d) => d !== dateIso)
            : [...h.completedDates, dateIso],
        };
      })
    );
  };
  const deleteHabit = (id: string) => {
    setHabits((prev) => prev.filter((h) => h.id !== id));
  };

  const updatePrayerSettings = (patch: Partial<PrayerSettings>) => {
    setPrayerSettings((prev) => ({ ...prev, ...patch }));
  };

  const addJournalEntry = (entry: Omit<JournalEntry, 'id'>) => {
    setJournalEntries((prev) => [{ ...entry, id: `jr_${Date.now()}` }, ...prev]);
  };
  const deleteJournalEntry = (id: string) => {
    setJournalEntries((prev) => prev.filter((j) => j.id !== id));
  };

  return {
    preferences,
    updatePreferences,
    sections,
    toggleSectionVisibility,
    moveSection,
    resetSectionLayout,
    quickCaptures,
    addQuickCapture,
    removeQuickCapture,
    dataState,
    setDataState,
    previewTasks,
    togglePreviewTask,
    prayerCheckIns,
    togglePrayerCheckIn,
    aiActionLog,
    appendAiLog,
    plannerTasks,
    addPlannerTask,
    updatePlannerTask,
    togglePlannerTask,
    deletePlannerTask,
    carryForwardTasks,
    routines,
    addRoutine,
    deleteRoutine,
    applyRoutineToDate,
    milestones,
    addMilestone,
    cycleMilestoneStatus,
    deleteMilestone,
    meals,
    addMeal,
    deleteMeal,
    waterLogs,
    addWaterLog,
    deleteWaterLog,
    exercises,
    addExercise,
    deleteExercise,
    physicalRecords,
    addPhysicalRecord,
    deletePhysicalRecord,
    wellbeingCheckIns,
    addWellbeingCheckIn,
    deleteWellbeingCheckIn,
    sleepRecords,
    addSleepRecord,
    deleteSleepRecord,
    courses,
    addCourse,
    deleteCourse,
    studySessions,
    addStudySession,
    deleteStudySession,
    studyNotes,
    addStudyNote,
    deleteStudyNote,
    academicItems,
    addAcademicItem,
    toggleAcademicItem,
    deleteAcademicItem,
    flashcards,
    addFlashcard,
    reviewFlashcard,
    deleteFlashcard,
    readingItems,
    addReadingItem,
    updateReadingProgress,
    deleteReadingItem,
    researchStages,
    cycleResearchStageStatus,
    // Phase 5 Life Modules
    students,
    addStudent,
    deleteStudent,
    lessons,
    addLesson,
    toggleLessonPaid,
    transactions,
    addTransaction,
    deleteTransaction,
    savingsGoals,
    contributeSavingsGoal,
    shoppingItems,
    addShoppingItem,
    toggleShoppingItem,
    deleteShoppingItem,
    lifeGoals,
    addLifeGoal,
    updateLifeGoalProgress,
    deleteLifeGoal,
    habits,
    addHabit,
    toggleHabitForDate,
    deleteHabit,
    prayerSettings,
    updatePrayerSettings,
    journalEntries,
    addJournalEntry,
    deleteJournalEntry,
    // Phase 8 Settings & Security helpers
    clearAiActionLog: () => {
      setAiActionLog([]);
      try {
        localStorage.removeItem(STORAGE_KEYS.aiLog);
      } catch {
        // Ignore storage error
      }
    },
    exportAllBackupData: () => {
      const data: Record<string, unknown> = {};
      for (const storageKey of Object.values(STORAGE_KEYS)) {
        try {
          const raw = localStorage.getItem(storageKey);
          if (raw !== null) {
            data[storageKey] = JSON.parse(raw);
          }
        } catch {
          // Skip malformed entries
        }
      }
      return {
        app: 'MyLife OS',
        schemaVersion: 5,
        exportedAt: new Date().toISOString(),
        data,
      };
    },
    importValidatedBackupData: (rawJson: string): { ok: boolean; message: string; restoredKeys: number } => {
      if (rawJson.length > 5_000_000) {
        return { ok: false, message: 'Backup file exceeds 5 MB safety limit.', restoredKeys: 0 };
      }
      let parsed: unknown;
      try {
        parsed = JSON.parse(rawJson);
      } catch {
        return { ok: false, message: 'File is not valid JSON.', restoredKeys: 0 };
      }
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
        return { ok: false, message: 'Invalid backup format.', restoredKeys: 0 };
      }
      const envelope = parsed as Record<string, unknown>;
      if (envelope.app !== 'MyLife OS') {
        return { ok: false, message: 'This file is not a MyLife OS backup archive.', restoredKeys: 0 };
      }
      if (!envelope.data || typeof envelope.data !== 'object' || Array.isArray(envelope.data)) {
        return { ok: false, message: 'Backup archive is missing its data section.', restoredKeys: 0 };
      }

      const allowedKeys = new Set(Object.values(STORAGE_KEYS));
      let restoredKeys = 0;
      for (const [k, v] of Object.entries(envelope.data as Record<string, unknown>)) {
        if (!allowedKeys.has(k)) continue;
        try {
          localStorage.setItem(k, JSON.stringify(v));
          restoredKeys += 1;
        } catch {
          return { ok: false, message: 'Browser storage quota exceeded during restore.', restoredKeys };
        }
      }
      if (restoredKeys === 0) {
        return { ok: false, message: 'No recognized MyLife OS records were found in this backup.', restoredKeys: 0 };
      }
      return { ok: true, message: `Restored ${restoredKeys} local record groups.`, restoredKeys };
    },
    resetAllLocalData: () => {
      for (const storageKey of Object.values(STORAGE_KEYS)) {
        try {
          localStorage.removeItem(storageKey);
        } catch {
          // Ignore removal errors
        }
      }
      try {
        localStorage.removeItem('mylife_os_lock_meta_v8');
      } catch {
        // Ignore removal errors
      }
    },
    storageKeyCount: Object.keys(STORAGE_KEYS).length,
  };
}
