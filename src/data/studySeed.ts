import { addDaysIso, getTodayIso } from './plannerSeed';
import {
  AcademicItem,
  FlashcardItem,
  ReadingItem,
  ResearchStage,
  StudyCourse,
  StudyNote,
  StudySession,
} from '../types/mylife';

/**
 * Simple SM-2 inspired interval scheduler for spaced repetition.
 * Rating: 'again' resets to 1 day; 'good' advances interval; 'easy' adds bonus factor.
 */
export function scheduleNextFlashcardReview(
  card: FlashcardItem,
  rating: 'again' | 'good' | 'easy',
  todayIso: string
): Pick<FlashcardItem, 'intervalDays' | 'easeFactor' | 'nextReviewDate' | 'reviewCount'> {
  if (rating === 'again') {
    return {
      intervalDays: 1,
      easeFactor: Math.max(1.3, Number((card.easeFactor - 0.2).toFixed(2))),
      nextReviewDate: addDaysIso(todayIso, 1),
      reviewCount: card.reviewCount + 1,
    };
  }
  const base = card.intervalDays === 0 ? 1 : card.intervalDays;
  const nextInterval =
    rating === 'good'
      ? Math.max(1, Math.round(base * card.easeFactor))
      : Math.max(3, Math.round(base * card.easeFactor * 1.3));
  const nextEase =
    rating === 'easy'
      ? Number((card.easeFactor + 0.1).toFixed(2))
      : card.easeFactor;
  return {
    intervalDays: nextInterval,
    easeFactor: nextEase,
    nextReviewDate: addDaysIso(todayIso, nextInterval),
    reviewCount: card.reviewCount + 1,
  };
}

export function createSeedCourses(): StudyCourse[] {
  return [
    { id: 'c_1', code: 'COURSE 101', title: 'Research Methods & Inquiry', semester: 'Current Term' },
    { id: 'c_2', code: 'COURSE 204', title: 'Applied Statistics', semester: 'Current Term' },
    { id: 'c_3', code: 'COURSE 310', title: 'Academic Writing & Literature', semester: 'Current Term' },
  ];
}

export function createSeedStudySessions(): StudySession[] {
  const today = getTodayIso();
  return [
    {
      id: 'ss_1',
      date: today,
      courseId: 'c_1',
      topic: 'Chapter 4 reading & annotation',
      durationMinutes: 50,
      mode: 'pomodoro',
    },
    {
      id: 'ss_2',
      date: today,
      courseId: 'c_2',
      topic: 'Sampling distribution practice problems',
      durationMinutes: 40,
      mode: 'focus',
    },
    {
      id: 'ss_3',
      date: addDaysIso(today, -1),
      courseId: 'c_3',
      topic: 'Literature matrix outline',
      durationMinutes: 45,
      mode: 'revision',
    },
  ];
}

export function createSeedStudyNotes(): StudyNote[] {
  const today = getTodayIso();
  return [
    {
      id: 'sn_1',
      courseId: 'c_1',
      title: 'Sampling Bias Checklist',
      content: 'Distinguish selection bias from non-response bias. Document inclusion criteria before collecting data.',
      updatedAt: today,
    },
  ];
}

export function createSeedAcademicItems(): AcademicItem[] {
  const today = getTodayIso();
  return [
    {
      id: 'ac_1',
      courseId: 'c_1',
      kind: 'assignment',
      title: 'Literature review outline draft',
      dueDate: addDaysIso(today, 3),
      completed: false,
      notes: 'Keep page references directly from verified PDFs.',
    },
    {
      id: 'ac_2',
      courseId: 'c_2',
      kind: 'exam',
      title: 'Midterm revision — hypothesis testing',
      dueDate: addDaysIso(today, 9),
      completed: false,
    },
    {
      id: 'ac_3',
      courseId: 'c_3',
      kind: 'revision',
      title: 'Review APA/citation formatting rules',
      dueDate: today,
      completed: true,
    },
  ];
}

export function createSeedFlashcards(): FlashcardItem[] {
  const today = getTodayIso();
  return [
    {
      id: 'fc_1',
      courseId: 'c_1',
      front: 'What is the difference between internal and external validity?',
      back: 'Internal validity asks whether the study accurately measures causal relationships within the sample. External validity asks how well findings generalize beyond the study context.',
      intervalDays: 1,
      easeFactor: 2.3,
      nextReviewDate: today,
      reviewCount: 0,
    },
    {
      id: 'fc_2',
      courseId: 'c_2',
      front: 'What does a p-value represent (and NOT represent)?',
      back: 'It is the probability of observing data at least as extreme assuming the null hypothesis is true. It is NOT the probability that the null hypothesis itself is true.',
      intervalDays: 1,
      easeFactor: 2.3,
      nextReviewDate: today,
      reviewCount: 1,
    },
  ];
}

export function createSeedReadingItems(): ReadingItem[] {
  return [
    {
      id: 'rd_1',
      title: 'How to Read a Paper (guide)',
      author: 'Your reading list',
      kind: 'paper',
      status: 'reading',
      currentPage: 12,
      totalPages: 24,
      notes: 'Three-pass reading method notes.',
    },
    {
      id: 'rd_2',
      title: 'Core Research Methods Textbook',
      author: 'Course textbook',
      kind: 'book',
      status: 'reading',
      currentPage: 84,
      totalPages: 320,
    },
  ];
}

export function createSeedResearchStages(): ResearchStage[] {
  return [
    {
      id: 'rs_1',
      level: 'undergraduate',
      title: 'Undergraduate Foundation',
      targetPeriod: 'Current Stage',
      milestoneSummary: 'Core coursework, research methods fundamentals, thesis/capstone preparation.',
      status: 'active',
    },
    {
      id: 'rs_2',
      level: 'masters',
      title: "Master's Progression",
      targetPeriod: 'Planned',
      milestoneSummary: 'Select specialization, review potential programs, build writing portfolio.',
      status: 'planned',
    },
    {
      id: 'rs_3',
      level: 'phd',
      title: 'Possible PhD Path',
      targetPeriod: 'Long-term Option',
      milestoneSummary: 'Evaluate research fit, publishable inquiry areas, and supervisor alignment.',
      status: 'planned',
    },
  ];
}
