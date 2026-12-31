import React, { useEffect, useMemo, useState } from 'react';
import {
  BookOpen,
  Check,
  Clock,
  GraduationCap,
  Layers,
  Pause,
  Play,
  Plus,
  RotateCcw,
  Trash2,
} from 'lucide-react';
import { formatMinutesToHours } from '../data/healthSeed';
import { getTodayIso } from '../data/plannerSeed';
import {
  AcademicItem,
  FlashcardItem,
  ReadingItem,
  ResearchStage,
  StudyCourse,
  StudyNote,
  StudySession,
  StudySubTab,
} from '../types/mylife';

interface StudyWorkspaceViewProps {
  courses: StudyCourse[];
  onAddCourse: (course: Omit<StudyCourse, 'id'>) => void;
  onDeleteCourse: (id: string) => void;
  sessions: StudySession[];
  onAddSession: (session: Omit<StudySession, 'id'>) => void;
  onDeleteSession: (id: string) => void;
  notes: StudyNote[];
  onAddNote: (note: Omit<StudyNote, 'id'>) => void;
  onDeleteNote: (id: string) => void;
  academicItems: AcademicItem[];
  onAddAcademicItem: (item: Omit<AcademicItem, 'id'>) => void;
  onToggleAcademicItem: (id: string) => void;
  onDeleteAcademicItem: (id: string) => void;
  flashcards: FlashcardItem[];
  onAddFlashcard: (card: Pick<FlashcardItem, 'front' | 'back' | 'courseId'>, todayIso: string) => void;
  onReviewFlashcard: (id: string, rating: 'again' | 'good' | 'easy', todayIso: string) => void;
  onDeleteFlashcard: (id: string) => void;
  readingItems: ReadingItem[];
  onAddReadingItem: (item: Omit<ReadingItem, 'id'>) => void;
  onUpdateReadingProgress: (id: string, currentPage: number) => void;
  onDeleteReadingItem: (id: string) => void;
  researchStages: ResearchStage[];
  onCycleResearchStageStatus: (id: string) => void;
}

export const StudyWorkspaceView: React.FC<StudyWorkspaceViewProps> = ({
  courses,
  onAddCourse,
  onDeleteCourse,
  sessions,
  onAddSession,
  onDeleteSession,
  notes,
  onAddNote,
  onDeleteNote,
  academicItems,
  onAddAcademicItem,
  onToggleAcademicItem,
  onDeleteAcademicItem,
  flashcards,
  onAddFlashcard,
  onReviewFlashcard,
  onDeleteFlashcard,
  readingItems,
  onAddReadingItem,
  onUpdateReadingProgress,
  onDeleteReadingItem,
  researchStages,
  onCycleResearchStageStatus,
}) => {
  const today = getTodayIso();
  const [tab, setTab] = useState<StudySubTab>('overview');

  // Timer state
  const [timerMinutes, setTimerMinutes] = useState(25);
  const [secondsLeft, setSecondsLeft] = useState(25 * 60);
  const [isRunning, setIsRunning] = useState(false);
  const [timerTopic, setTimerTopic] = useState('Focused study session');
  const [timerCourseId, setTimerCourseId] = useState(courses[0]?.id ?? '');
  const [timerMode, setTimerMode] = useState<StudySession['mode']>('pomodoro');
  const [loggedBanner, setLoggedBanner] = useState<string | null>(null);

  useEffect(() => {
    if (!isRunning) return;
    const id = window.setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          setIsRunning(false);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [isRunning]);

  // Forms
  const [courseCode, setCourseCode] = useState('');
  const [courseTitle, setCourseTitle] = useState('');
  const [courseSemester, setCourseSemester] = useState('Current Term');
  const [noteTitle, setNoteTitle] = useState('');
  const [noteBody, setNoteBody] = useState('');
  const [acTitle, setAcTitle] = useState('');
  const [acKind, setAcKind] = useState<AcademicItem['kind']>('assignment');
  const [acDue, setAcDue] = useState(today);
  const [fcFront, setFcFront] = useState('');
  const [fcBack, setFcBack] = useState('');
  const [showBack, setShowBack] = useState(false);
  const [rdTitle, setRdTitle] = useState('');
  const [rdKind, setRdKind] = useState<ReadingItem['kind']>('paper');
  const [rdPages, setRdPages] = useState(20);

  const todayMinutes = useMemo(
    () => sessions.filter((s) => s.date === today).reduce((sum, s) => sum + s.durationMinutes, 0),
    [sessions, today]
  );

  const openAcademicCount = academicItems.filter((i) => !i.completed).length;
  const dueCards = useMemo(
    () => flashcards.filter((c) => c.nextReviewDate <= today),
    [flashcards, today]
  );
  const activeCard = dueCards[0] ?? flashcards[0];

  const courseName = (id?: string) => courses.find((c) => c.id === id)?.title ?? 'General';

  const applyPreset = (mins: number, mode: StudySession['mode']) => {
    setIsRunning(false);
    setTimerMinutes(mins);
    setSecondsLeft(mins * 60);
    setTimerMode(mode);
  };

  const handleLogTimerSession = () => {
    const elapsedMinutes = Math.max(1, Math.round((timerMinutes * 60 - secondsLeft) / 60) || timerMinutes);
    onAddSession({
      date: today,
      courseId: timerCourseId || undefined,
      topic: timerTopic.trim() || 'Study session',
      durationMinutes: elapsedMinutes,
      mode: timerMode,
    });
    setLoggedBanner(`Logged ${elapsedMinutes} min to study history`);
    setIsRunning(false);
    setSecondsLeft(timerMinutes * 60);
    window.setTimeout(() => setLoggedBanner(null), 2400);
  };

  const formattedClock = `${String(Math.floor(secondsLeft / 60)).padStart(2, '0')}:${String(
    secondsLeft % 60
  ).padStart(2, '0')}`;

  const subTabs: Array<{ id: StudySubTab; label: string }> = [
    { id: 'overview', label: 'Overview' },
    { id: 'courses', label: 'Courses & Notes' },
    { id: 'timer', label: 'Timer' },
    { id: 'assignments', label: 'Tasks & Exams' },
    { id: 'flashcards', label: `Flashcards (${dueCards.length})` },
    { id: 'reading', label: 'Reading' },
    { id: 'research', label: 'Roadmap' },
  ];

  return (
    <div className="space-y-6">
      <div className="pb-5 border-b border-[var(--border-hairline)]">
        <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 4 · Local Academic Workspace</p>
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
          Study &amp; Research
        </h1>
        <p className="text-sm text-[var(--text-secondary)] mt-1.5 max-w-2xl leading-relaxed">
          Subject-agnostic courses, focus timer, notes, exams, spaced-repetition flashcards, reading list, and research progression.
        </p>
      </div>

      {/* Tabs */}
      <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] overflow-x-auto">
        {subTabs.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setTab(item.id)}
            className={`min-h-[36px] px-3.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
              tab === item.id
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {/* OVERVIEW */}
      {tab === 'overview' && (
        <div className="space-y-5">
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Logged today</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                {formatMinutesToHours(todayMinutes)}
              </div>
            </div>
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Active courses</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                {courses.length}
              </div>
            </div>
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Open assignments &amp; exams</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                {openAcademicCount}
              </div>
            </div>
            <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <div className="text-xs text-[var(--text-muted)]">Cards due today</div>
              <div className="text-2xl font-semibold tabular-nums text-[var(--text-primary)] mt-1">
                {dueCards.length}
              </div>
            </div>
          </div>

          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <div className="flex items-center justify-between pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Recent Study Sessions</h2>
              <button
                type="button"
                onClick={() => setTab('timer')}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                Open timer
              </button>
            </div>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {sessions.slice(0, 6).map((s) => (
                <li key={s.id} className="py-3 flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <div className="text-sm text-[var(--text-primary)] font-medium truncate">{s.topic}</div>
                    <div className="text-xs text-[var(--text-muted)] tabular-nums">
                      {courseName(s.courseId)} · {s.date} · {s.mode}
                    </div>
                  </div>
                  <div className="flex items-center gap-3 shrink-0">
                    <span className="text-xs font-mono tabular-nums text-[var(--text-secondary)]">
                      {s.durationMinutes}m
                    </span>
                    <button
                      type="button"
                      onClick={() => onDeleteSession(s.id)}
                      className="text-[var(--text-muted)] hover:text-red-600"
                      aria-label="Delete session"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          </section>

          <div className="rounded-2xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-4 text-xs text-[var(--text-secondary)] leading-relaxed">
            AI Study Companion (PDF/document-grounded Q&amp;A with page citations, Socratic tutoring, and quiz generation) connects via Gemini in <strong>Phase 7</strong>. MyLife OS never fabricates citations or document content.
          </div>
        </div>
      )}

      {/* COURSES & NOTES */}
      {tab === 'courses' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <div className="lg:col-span-6 space-y-4">
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Courses &amp; Semesters</h2>
              <ul className="divide-y divide-[var(--border-hairline)]">
                {courses.map((c) => (
                  <li key={c.id} className="py-3 flex items-center justify-between gap-3">
                    <div>
                      <div className="text-sm font-medium text-[var(--text-primary)]">{c.title}</div>
                      <div className="text-xs text-[var(--text-muted)] font-mono">
                        {c.code} · {c.semester}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => onDeleteCourse(c.id)}
                      className="text-[var(--text-muted)] hover:text-red-600"
                      aria-label="Delete course"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </li>
                ))}
              </ul>
            </section>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!courseTitle.trim()) return;
                onAddCourse({
                  code: courseCode.trim() || 'COURSE',
                  title: courseTitle.trim(),
                  semester: courseSemester.trim() || 'Current Term',
                });
                setCourseCode('');
                setCourseTitle('');
              }}
              className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3"
            >
              <h3 className="text-xs font-semibold text-[var(--text-primary)]">Add Course</h3>
              <div className="grid grid-cols-2 gap-2.5">
                <input
                  value={courseCode}
                  onChange={(e) => setCourseCode(e.target.value)}
                  placeholder="Code (e.g. STAT 201)"
                  className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
                />
                <input
                  value={courseSemester}
                  onChange={(e) => setCourseSemester(e.target.value)}
                  placeholder="Semester"
                  className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
                />
              </div>
              <input
                value={courseTitle}
                onChange={(e) => setCourseTitle(e.target.value)}
                placeholder="Course title"
                className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
              <button
                type="submit"
                className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
              >
                Add course
              </button>
            </form>
          </div>

          <div className="lg:col-span-6 space-y-4">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!noteTitle.trim() || !noteBody.trim()) return;
                onAddNote({
                  title: noteTitle.trim(),
                  content: noteBody.trim(),
                  courseId: courses[0]?.id,
                  updatedAt: today,
                });
                setNoteTitle('');
                setNoteBody('');
              }}
              className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3"
            >
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Quick Study Note</h2>
              <input
                value={noteTitle}
                onChange={(e) => setNoteTitle(e.target.value)}
                placeholder="Note title"
                className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
              <textarea
                rows={3}
                value={noteBody}
                onChange={(e) => setNoteBody(e.target.value)}
                placeholder="Key concepts, questions, or summaries…"
                className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
              <button
                type="submit"
                className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
              >
                Save note
              </button>
            </form>

            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <h3 className="text-xs font-semibold text-[var(--text-primary)]">Saved Notes ({notes.length})</h3>
              <ul className="divide-y divide-[var(--border-hairline)]">
                {notes.map((n) => (
                  <li key={n.id} className="py-3 flex items-start justify-between gap-3">
                    <div>
                      <div className="text-sm font-medium text-[var(--text-primary)]">{n.title}</div>
                      <p className="text-xs text-[var(--text-secondary)] mt-1 leading-relaxed">{n.content}</p>
                      <div className="text-[11px] text-[var(--text-muted)] mt-1 tabular-nums">
                        {courseName(n.courseId)} · {n.updatedAt}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => onDeleteNote(n.id)}
                      className="text-[var(--text-muted)] hover:text-red-600"
                      aria-label="Delete note"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </li>
                ))}
              </ul>
            </section>
          </div>
        </div>
      )}

      {/* STUDY TIMER / POMODORO */}
      {tab === 'timer' && (
        <section className="max-w-xl rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-6 sm:p-8 space-y-6">
          <div className="flex flex-wrap items-center gap-2">
            {[
              { label: 'Pomodoro 25m', m: 25, mode: 'pomodoro' as const },
              { label: 'Deep Focus 50m', m: 50, mode: 'focus' as const },
              { label: 'Revision 15m', m: 15, mode: 'revision' as const },
              { label: 'Break 5m', m: 5, mode: 'focus' as const },
            ].map((p) => (
              <button
                key={p.label}
                type="button"
                onClick={() => applyPreset(p.m, p.mode)}
                className={`min-h-[34px] px-3 rounded-lg text-xs font-medium ${
                  timerMinutes === p.m
                    ? 'bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                    : 'bg-[var(--bg-subtle)] text-[var(--text-secondary)]'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>

          <div className="text-center py-4">
            <div className="text-6xl font-mono font-semibold tabular-nums tracking-tight text-[var(--text-primary)]">
              {formattedClock}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input
              value={timerTopic}
              onChange={(e) => setTimerTopic(e.target.value)}
              placeholder="Session topic"
              className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <select
              value={timerCourseId}
              onChange={(e) => setTimerCourseId(e.target.value)}
              className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            >
              <option value="">General</option>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.title}
                </option>
              ))}
            </select>
          </div>

          <div className="flex flex-wrap items-center justify-center gap-3">
            <button
              type="button"
              onClick={() => setIsRunning((r) => !r)}
              className="min-h-[44px] px-6 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium inline-flex items-center gap-2"
            >
              {isRunning ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
              <span>{isRunning ? 'Pause' : 'Start'}</span>
            </button>
            <button
              type="button"
              onClick={() => {
                setIsRunning(false);
                setSecondsLeft(timerMinutes * 60);
              }}
              className="min-h-[44px] px-4 rounded-xl border border-[var(--border-hairline)] text-sm text-[var(--text-secondary)] inline-flex items-center gap-1.5"
            >
              <RotateCcw className="w-4 h-4" />
              <span>Reset</span>
            </button>
            <button
              type="button"
              onClick={handleLogTimerSession}
              className="min-h-[44px] px-4 rounded-xl bg-[var(--bg-subtle)] text-sm font-medium text-[var(--text-primary)] inline-flex items-center gap-1.5"
            >
              <Clock className="w-4 h-4" />
              <span>Log session</span>
            </button>
          </div>

          {loggedBanner && (
            <p className="text-center text-xs text-[var(--accent-primary)]">{loggedBanner}</p>
          )}
        </section>
      )}

      {/* ASSIGNMENTS & EXAMS */}
      {tab === 'assignments' && (
        <div className="space-y-5">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!acTitle.trim()) return;
              onAddAcademicItem({
                title: acTitle.trim(),
                kind: acKind,
                dueDate: acDue,
                courseId: courses[0]?.id,
                completed: false,
              });
              setAcTitle('');
            }}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 grid grid-cols-1 sm:grid-cols-4 gap-3"
          >
            <input
              value={acTitle}
              onChange={(e) => setAcTitle(e.target.value)}
              placeholder="Assignment, exam, or revision item…"
              className="sm:col-span-2 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <select
              value={acKind}
              onChange={(e) => setAcKind(e.target.value as AcademicItem['kind'])}
              className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            >
              <option value="assignment">Assignment</option>
              <option value="exam">Exam</option>
              <option value="revision">Revision</option>
            </select>
            <div className="flex gap-2">
              <input
                type="date"
                value={acDue}
                onChange={(e) => setAcDue(e.target.value)}
                className="flex-1 min-h-[42px] px-2.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs tabular-nums text-[var(--text-primary)]"
              />
              <button
                type="submit"
                className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>
          </form>

          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
            <ul className="divide-y divide-[var(--border-hairline)]">
              {[...academicItems].sort((a, b) => a.dueDate.localeCompare(b.dueDate)).map((item) => (
                <li key={item.id} className="py-3 flex items-start justify-between gap-3">
                  <button
                    type="button"
                    onClick={() => onToggleAcademicItem(item.id)}
                    className="flex items-start gap-3 text-start flex-1 min-w-0"
                  >
                    <span
                      className={`mt-0.5 w-5 h-5 rounded-md border flex items-center justify-center shrink-0 ${
                        item.completed
                          ? 'bg-[var(--accent-primary)] border-[var(--accent-primary)] text-[var(--accent-on-primary)]'
                          : 'border-[var(--border-hairline)]'
                      }`}
                    >
                      {item.completed && <Check className="w-3.5 h-3.5" />}
                    </span>
                    <div className="min-w-0">
                      <div
                        className={`text-sm ${
                          item.completed ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                        }`}
                      >
                        {item.title}
                      </div>
                      <div className="text-xs text-[var(--text-muted)] tabular-nums capitalize">
                        {item.kind} · Due {item.dueDate} · {courseName(item.courseId)}
                      </div>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => onDeleteAcademicItem(item.id)}
                    className="text-[var(--text-muted)] hover:text-red-600"
                    aria-label="Delete item"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </li>
              ))}
            </ul>
          </section>
        </div>
      )}

      {/* FLASHCARDS & SPACED REPETITION */}
      {tab === 'flashcards' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <section className="lg:col-span-7 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-6 space-y-5">
            <div className="flex items-center justify-between text-xs text-[var(--text-muted)]">
              <span className="inline-flex items-center gap-1.5">
                <Layers className="w-4 h-4 text-[var(--accent-primary)]" />
                Active Recall Review
              </span>
              <span className="tabular-nums">{dueCards.length} due today</span>
            </div>

            {activeCard ? (
              <div className="space-y-4">
                <div className="rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-hairline)] p-6 min-h-[160px] flex flex-col justify-center gap-4">
                  <p className="text-base font-medium text-[var(--text-primary)] leading-relaxed">
                    {activeCard.front}
                  </p>
                  {showBack && (
                    <p className="text-sm text-[var(--text-secondary)] pt-3 border-t border-[var(--border-hairline)] leading-relaxed">
                      {activeCard.back}
                    </p>
                  )}
                </div>

                {!showBack ? (
                  <button
                    type="button"
                    onClick={() => setShowBack(true)}
                    className="w-full min-h-[44px] rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium"
                  >
                    Show answer
                  </button>
                ) : (
                  <div className="grid grid-cols-3 gap-2">
                    {(['again', 'good', 'easy'] as const).map((rating) => (
                      <button
                        key={rating}
                        type="button"
                        onClick={() => {
                          onReviewFlashcard(activeCard.id, rating, today);
                          setShowBack(false);
                        }}
                        className="min-h-[42px] rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-subtle)] hover:bg-[var(--bg-accent-soft)] text-xs font-medium capitalize text-[var(--text-primary)]"
                      >
                        {rating}
                      </button>
                    ))}
                  </div>
                )}

                <div className="flex items-center justify-between text-[11px] text-[var(--text-muted)] tabular-nums">
                  <span>Next interval: {activeCard.intervalDays}d · Reviews: {activeCard.reviewCount}</span>
                  <button
                    type="button"
                    onClick={() => onDeleteFlashcard(activeCard.id)}
                    className="text-red-600 hover:underline"
                  >
                    Delete card
                  </button>
                </div>
              </div>
            ) : (
              <p className="text-sm text-[var(--text-muted)] py-8 text-center">No flashcards yet.</p>
            )}
          </section>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!fcFront.trim() || !fcBack.trim()) return;
              onAddFlashcard({ front: fcFront.trim(), back: fcBack.trim(), courseId: courses[0]?.id }, today);
              setFcFront('');
              setFcBack('');
            }}
            className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3 self-start"
          >
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Add Flashcard</h2>
            <textarea
              rows={2}
              value={fcFront}
              onChange={(e) => setFcFront(e.target.value)}
              placeholder="Question / prompt"
              className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <textarea
              rows={3}
              value={fcBack}
              onChange={(e) => setFcBack(e.target.value)}
              placeholder="Answer / explanation"
              className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <button
              type="submit"
              className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
            >
              Add card
            </button>
          </form>
        </div>
      )}

      {/* READING TRACKER */}
      {tab === 'reading' && (
        <div className="space-y-5">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!rdTitle.trim()) return;
              onAddReadingItem({
                title: rdTitle.trim(),
                kind: rdKind,
                status: 'to_read',
                currentPage: 0,
                totalPages: Math.max(1, rdPages),
              });
              setRdTitle('');
            }}
            className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 grid grid-cols-1 sm:grid-cols-4 gap-3"
          >
            <input
              value={rdTitle}
              onChange={(e) => setRdTitle(e.target.value)}
              placeholder="Book or academic paper title…"
              className="sm:col-span-2 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <select
              value={rdKind}
              onChange={(e) => setRdKind(e.target.value as ReadingItem['kind'])}
              className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            >
              <option value="paper">Paper</option>
              <option value="book">Book</option>
              <option value="article">Article</option>
            </select>
            <div className="flex gap-2">
              <input
                type="number"
                min={1}
                value={rdPages}
                onChange={(e) => setRdPages(Number(e.target.value))}
                placeholder="Pages"
                className="flex-1 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
              />
              <button
                type="submit"
                className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
              >
                Add
              </button>
            </div>
          </form>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {readingItems.map((item) => {
              const pct = Math.round((item.currentPage / Math.max(1, item.totalPages)) * 100);
              return (
                <section
                  key={item.id}
                  className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <div className="text-sm font-semibold text-[var(--text-primary)] flex items-center gap-2">
                        <BookOpen className="w-4 h-4 text-[var(--accent-primary)] shrink-0" />
                        <span>{item.title}</span>
                      </div>
                      <div className="text-xs text-[var(--text-muted)] mt-0.5 capitalize">
                        {item.kind} · {item.status.replace('_', ' ')} · {item.currentPage}/{item.totalPages} pages
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => onDeleteReadingItem(item.id)}
                      className="text-[var(--text-muted)] hover:text-red-600"
                      aria-label="Delete reading item"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                  <div className="h-2 rounded-full bg-[var(--bg-subtle)] overflow-hidden">
                    <div
                      className="h-full bg-[var(--accent-primary)] transition-all"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => onUpdateReadingProgress(item.id, item.currentPage + 5)}
                      className="min-h-[34px] px-3 rounded-lg bg-[var(--bg-subtle)] hover:bg-[var(--bg-accent-soft)] text-xs font-medium text-[var(--text-primary)] tabular-nums"
                    >
                      +5 pages
                    </button>
                    <button
                      type="button"
                      onClick={() => onUpdateReadingProgress(item.id, item.totalPages)}
                      className="min-h-[34px] px-3 rounded-lg border border-[var(--border-hairline)] text-xs text-[var(--text-secondary)]"
                    >
                      Mark finished
                    </button>
                  </div>
                </section>
              );
            })}
          </div>
        </div>
      )}

      {/* RESEARCH & PROGRESSION ROADMAP */}
      {tab === 'research' && (
        <div className="space-y-4">
          {researchStages.map((stage) => (
            <button
              key={stage.id}
              type="button"
              onClick={() => onCycleResearchStageStatus(stage.id)}
              className="w-full text-start rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] hover:border-[var(--accent-primary)] p-5 transition-colors space-y-1.5"
            >
              <div className="flex items-center justify-between gap-2">
                <div className="inline-flex items-center gap-2 text-sm font-semibold text-[var(--text-primary)]">
                  <GraduationCap className="w-4 h-4 text-[var(--accent-primary)]" />
                  <span>{stage.title}</span>
                </div>
                <span className="text-xs text-[var(--accent-primary)] capitalize font-medium">
                  {stage.status}
                </span>
              </div>
              <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
                {stage.milestoneSummary}
              </p>
              <div className="text-[11px] text-[var(--text-muted)]">
                {stage.targetPeriod} · Tap to cycle status
              </div>
            </button>
          ))}
        </div>
      )}
    </div>
  );
};
