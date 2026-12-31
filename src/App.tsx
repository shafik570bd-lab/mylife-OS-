import { useState } from 'react';
import { AnalyticsWorkspaceView } from './components/AnalyticsWorkspaceView';
import { AppLockOverlay } from './components/AppLockOverlay';
import { AppShell } from './components/AppShell';
import { HealthWellnessView } from './components/HealthWellnessView';
import { HomeDashboard } from './components/HomeDashboard';
import { LifeModulesWorkspace } from './components/LifeModulesWorkspace';
import {
  AssistantFullView,
  LifeModulesShell,
} from './components/ModuleShells';
import { PlannerView } from './components/PlannerView';
import {
  AiActionProposal,
  AiCompactContext,
  QuickAiDrawer,
} from './components/QuickAiDrawer';
import { SettingsView } from './components/SettingsView';
import { StudyWorkspaceView } from './components/StudyWorkspaceView';
import { TRANSLATIONS } from './data/i18n';
import { getTodayIso } from './data/plannerSeed';
import { useMyLifeStore } from './hooks/useMyLifeStore';
import {
  ExerciseType,
  HealthSubTab,
  LifeWorkspaceTab,
  MainTab,
  MealSlot,
  PrayerCheckIn,
} from './types/mylife';
import { hasConfiguredPin } from './utils/appLock';

export default function App() {
  const [activeTab, setActiveTab] = useState<MainTab>('home');
  const [aiDrawerOpen, setAiDrawerOpen] = useState(false);
  const [activeHealthTab, setActiveHealthTab] = useState<HealthSubTab | null>(null);
  const [activeLifeTab, setActiveLifeTab] = useState<LifeWorkspaceTab | null>(null);
  const [analyticsOpen, setAnalyticsOpen] = useState(false);
  const [isLocked, setIsLocked] = useState<boolean>(() => hasConfiguredPin());

  const {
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
    clearAiActionLog,
    exportAllBackupData,
    importValidatedBackupData,
    resetAllLocalData,
    storageKeyCount,
  } = useMyLifeStore();

  const t = TRANSLATIONS[preferences.language];

  const handleSelectTab = (tab: MainTab) => {
    setActiveTab(tab);
    if (tab !== 'life') {
      setActiveHealthTab(null);
      setActiveLifeTab(null);
      setAnalyticsOpen(false);
    }
  };

  const handleOpenHealth = (subTab: HealthSubTab) => {
    setActiveLifeTab(null);
    setAnalyticsOpen(false);
    setActiveHealthTab(subTab);
    setActiveTab('life');
  };

  const handleOpenLifeModule = (subTab: LifeWorkspaceTab) => {
    setActiveHealthTab(null);
    setAnalyticsOpen(false);
    setActiveLifeTab(subTab);
    setActiveTab('life');
  };

  const handleOpenAnalytics = () => {
    setActiveHealthTab(null);
    setActiveLifeTab(null);
    setAnalyticsOpen(true);
    setActiveTab('life');
  };

  const handleToggleDark = () => {
    const prefersDark = window.matchMedia?.('(prefers-color-scheme: dark)').matches;
    const isCurrentlyDark =
      preferences.themeMode === 'dark' ||
      (preferences.themeMode === 'system' && prefersDark);
    updatePreferences({ themeMode: isCurrentlyDark ? 'light' : 'dark' });
  };

  const todayIso = getTodayIso();
  const currentMonth = todayIso.slice(0, 7);
  const aiContext: AiCompactContext = {
    todayIso,
    currency: preferences.currency,
    openTasksCount: plannerTasks.filter((tk) => !tk.done).length,
    completedTasksToday: plannerTasks.filter((tk) => tk.date === todayIso && tk.done).length,
    studyMinutesToday: studySessions
      .filter((s) => s.date === todayIso)
      .reduce((sum, s) => sum + s.durationMinutes, 0),
    mealsToday: meals.filter((m) => m.date === todayIso).length,
    waterMlToday: waterLogs
      .filter((w) => w.date === todayIso)
      .reduce((sum, w) => sum + w.amountMl, 0),
    prayersCheckedToday: prayerCheckIns.filter((p) => p.checked).length,
    monthIncome: transactions
      .filter((tx) => tx.date.startsWith(currentMonth) && tx.kind === 'income')
      .reduce((sum, tx) => sum + tx.amount, 0),
    monthExpense: transactions
      .filter((tx) => tx.date.startsWith(currentMonth) && tx.kind === 'expense')
      .reduce((sum, tx) => sum + tx.amount, 0),
    recentSleepMinutes: sleepRecords[0]?.durationMinutes ?? null,
    upcomingTaskTitles: plannerTasks
      .filter((tk) => !tk.done)
      .slice(0, 5)
      .map((tk) => tk.title),
  };

  const handleExecuteAiAction = (proposal: AiActionProposal): string => {
    const p = proposal.payload;
    const nowTime = new Date().toTimeString().slice(0, 5);
    switch (proposal.intent) {
      case 'planner.addTask': {
        const title = String(p.title ?? 'New task').trim() || 'New task';
        const date =
          typeof p.date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(p.date) ? p.date : todayIso;
        const dueTime =
          typeof p.dueTime === 'string' && /^\d{2}:\d{2}$/.test(p.dueTime) ? p.dueTime : undefined;
        const priority =
          p.priority === 'high' || p.priority === 'medium' || p.priority === 'calm'
            ? p.priority
            : 'medium';
        const kind =
          p.kind === 'appointment' || p.kind === 'reminder' || p.kind === 'task'
            ? p.kind
            : 'task';
        addPlannerTask({
          title,
          date,
          dueTime,
          category: typeof p.category === 'string' && p.category.trim() ? p.category : 'Personal',
          priority,
          done: false,
          kind,
          recurrence: 'none',
        });
        return `Added ${kind} “${title}” for ${date}${dueTime ? ` at ${dueTime}` : ''}.`;
      }
      case 'study.logSession': {
        const topic = String(p.topic ?? 'Focused study').trim() || 'Focused study';
        const durationMinutes = Math.max(5, Math.min(360, Number(p.durationMinutes) || 25));
        const mode =
          p.mode === 'pomodoro' || p.mode === 'revision' || p.mode === 'focus'
            ? p.mode
            : 'focus';
        addStudySession({ date: todayIso, topic, durationMinutes, mode });
        return `Logged ${durationMinutes} min ${mode} study session: “${topic}”.`;
      }
      case 'nutrition.logMeal': {
        const slot: MealSlot =
          p.slot === 'breakfast' || p.slot === 'lunch' || p.slot === 'dinner' || p.slot === 'snack'
            ? p.slot
            : 'snack';
        const description = String(p.description ?? 'Meal').trim() || 'Meal';
        addMeal({ date: todayIso, time: nowTime, slot, description });
        return `Logged ${slot}: “${description}” (no forced calories).`;
      }
      case 'nutrition.logWater': {
        const amountMl = Math.max(50, Math.min(2000, Number(p.amountMl) || 250));
        addWaterLog(todayIso, amountMl);
        return `Added ${amountMl} ml water log for today.`;
      }
      case 'exercise.logSession': {
        const validTypes: ExerciseType[] = [
          'walking',
          'running',
          'gym',
          'home_workout',
          'stretching',
          'cycling',
          'sports',
          'custom',
        ];
        const type: ExerciseType = validTypes.includes(p.type as ExerciseType)
          ? (p.type as ExerciseType)
          : 'walking';
        const durationMinutes = Math.max(5, Math.min(300, Number(p.durationMinutes) || 30));
        const intensity =
          p.intensity === 'light' || p.intensity === 'moderate' || p.intensity === 'vigorous'
            ? p.intensity
            : 'moderate';
        addExercise({ date: todayIso, type, durationMinutes, intensity });
        return `Logged ${durationMinutes} min ${type.replace('_', ' ')} (${intensity}).`;
      }
      case 'finance.addTransaction': {
        const kind = p.kind === 'income' ? 'income' : 'expense';
        const amount = Math.max(1, Number(p.amount) || 0);
        const category =
          typeof p.category === 'string' && p.category.trim() ? p.category : 'General';
        const description =
          typeof p.description === 'string' && p.description.trim()
            ? p.description
            : 'Manual entry';
        addTransaction({ date: todayIso, kind, category, description, amount, source: 'AI proposal' });
        return `Recorded ${kind}: ${description} (${amount.toLocaleString()} ${preferences.currency}).`;
      }
      case 'prayer.markCheckIn': {
        const validKeys: PrayerCheckIn['key'][] = ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha'];
        const key = validKeys.includes(p.prayerKey as PrayerCheckIn['key'])
          ? (p.prayerKey as PrayerCheckIn['key'])
          : null;
        if (!key) return 'No valid prayer name detected; open Prayer module to check in.';
        const current = prayerCheckIns.find((pr) => pr.key === key);
        if (current && !current.checked) {
          togglePrayerCheckIn(key);
        }
        return `Marked ${key} in today’s private prayer check-in.`;
      }
      case 'journal.addEntry': {
        const kind =
          p.kind === 'weekly' || p.kind === 'monthly' || p.kind === 'yearly' ? p.kind : 'daily';
        const title = String(p.title ?? 'Reflection').trim() || 'Reflection';
        const body = String(p.body ?? title).trim() || title;
        addJournalEntry({
          date: todayIso,
          kind,
          title,
          body,
          moodTag: typeof p.moodTag === 'string' ? p.moodTag : undefined,
        });
        return `Saved private ${kind} journal note: “${title}”.`;
      }
      default:
        return proposal.reply;
    }
  };

  return (
    <AppShell
      activeTab={activeTab}
      onSelectTab={handleSelectTab}
      onOpenAiDrawer={() => setAiDrawerOpen(true)}
      t={t}
      language={preferences.language}
      onChangeLanguage={(language) => updatePreferences({ language })}
      themeMode={preferences.themeMode}
      onToggleDark={handleToggleDark}
    >
      {activeTab === 'home' && (
        <HomeDashboard
          t={t}
          language={preferences.language}
          preferences={preferences}
          sections={sections}
          dataState={dataState}
          onChangeDataState={setDataState}
          plannerTasks={plannerTasks}
          onToggleTask={togglePlannerTask}
          onOpenPlanner={() => handleSelectTab('planner')}
          onOpenHealth={handleOpenHealth}
          onOpenLifeModule={handleOpenLifeModule}
          onOpenStudy={() => handleSelectTab('study')}
          studySessions={studySessions}
          academicItems={academicItems}
          meals={meals}
          waterLogs={waterLogs}
          exercises={exercises}
          sleepRecords={sleepRecords}
          wellbeingCheckIns={wellbeingCheckIns}
          transactions={transactions}
          prayerCheckIns={prayerCheckIns}
          onTogglePrayer={togglePrayerCheckIn}
          quickCaptures={quickCaptures}
          onAddCapture={addQuickCapture}
          onRemoveCapture={removeQuickCapture}
          onOpenCustomize={() => handleSelectTab('settings')}
          onOpenAi={() => setAiDrawerOpen(true)}
        />
      )}

      {activeTab === 'planner' && (
        <PlannerView
          t={t}
          language={preferences.language}
          preferences={preferences}
          tasks={plannerTasks}
          routines={routines}
          milestones={milestones}
          onAddTask={addPlannerTask}
          onUpdateTask={updatePlannerTask}
          onToggleTask={togglePlannerTask}
          onDeleteTask={deletePlannerTask}
          onCarryForward={carryForwardTasks}
          onAddRoutine={addRoutine}
          onDeleteRoutine={deleteRoutine}
          onApplyRoutine={applyRoutineToDate}
          onAddMilestone={addMilestone}
          onCycleMilestoneStatus={cycleMilestoneStatus}
          onDeleteMilestone={deleteMilestone}
        />
      )}

      {activeTab === 'assistant' && (
        <AssistantFullView
          t={t}
          language={preferences.language}
          requireApproval={preferences.aiRequireApproval}
          actionLog={aiActionLog}
          context={aiContext}
          onExecuteAction={handleExecuteAiAction}
          onAppendLog={appendAiLog}
        />
      )}

      {activeTab === 'study' && (
        <StudyWorkspaceView
          courses={courses}
          onAddCourse={addCourse}
          onDeleteCourse={deleteCourse}
          sessions={studySessions}
          onAddSession={addStudySession}
          onDeleteSession={deleteStudySession}
          notes={studyNotes}
          onAddNote={addStudyNote}
          onDeleteNote={deleteStudyNote}
          academicItems={academicItems}
          onAddAcademicItem={addAcademicItem}
          onToggleAcademicItem={toggleAcademicItem}
          onDeleteAcademicItem={deleteAcademicItem}
          flashcards={flashcards}
          onAddFlashcard={addFlashcard}
          onReviewFlashcard={reviewFlashcard}
          onDeleteFlashcard={deleteFlashcard}
          readingItems={readingItems}
          onAddReadingItem={addReadingItem}
          onUpdateReadingProgress={updateReadingProgress}
          onDeleteReadingItem={deleteReadingItem}
          researchStages={researchStages}
          onCycleResearchStageStatus={cycleResearchStageStatus}
        />
      )}

      {activeTab === 'life' &&
        (activeHealthTab ? (
          <HealthWellnessView
            initialTab={activeHealthTab}
            onBackToLife={() => setActiveHealthTab(null)}
            meals={meals}
            onAddMeal={addMeal}
            onDeleteMeal={deleteMeal}
            waterLogs={waterLogs}
            onAddWater={addWaterLog}
            onDeleteWater={deleteWaterLog}
            exercises={exercises}
            onAddExercise={addExercise}
            onDeleteExercise={deleteExercise}
            physicalRecords={physicalRecords}
            onAddPhysical={addPhysicalRecord}
            onDeletePhysical={deletePhysicalRecord}
            wellbeingCheckIns={wellbeingCheckIns}
            onAddWellbeing={addWellbeingCheckIn}
            onDeleteWellbeing={deleteWellbeingCheckIn}
            sleepRecords={sleepRecords}
            onAddSleep={addSleepRecord}
            onDeleteSleep={deleteSleepRecord}
          />
        ) : activeLifeTab ? (
          <LifeModulesWorkspace
            initialTab={activeLifeTab}
            onBackToLife={() => setActiveLifeTab(null)}
            currency={preferences.currency}
            students={students}
            onAddStudent={addStudent}
            onDeleteStudent={deleteStudent}
            lessons={lessons}
            onAddLesson={addLesson}
            onToggleLessonPaid={toggleLessonPaid}
            transactions={transactions}
            onAddTransaction={addTransaction}
            onDeleteTransaction={deleteTransaction}
            savingsGoals={savingsGoals}
            onContributeSavings={contributeSavingsGoal}
            shoppingItems={shoppingItems}
            onAddShoppingItem={addShoppingItem}
            onToggleShoppingItem={toggleShoppingItem}
            onDeleteShoppingItem={deleteShoppingItem}
            lifeGoals={lifeGoals}
            onAddLifeGoal={addLifeGoal}
            onUpdateLifeGoalProgress={updateLifeGoalProgress}
            onDeleteLifeGoal={deleteLifeGoal}
            habits={habits}
            onAddHabit={addHabit}
            onToggleHabitForDate={toggleHabitForDate}
            onDeleteHabit={deleteHabit}
            prayerCheckIns={prayerCheckIns}
            onTogglePrayer={togglePrayerCheckIn}
            prayerSettings={prayerSettings}
            onUpdatePrayerSettings={updatePrayerSettings}
            journalEntries={journalEntries}
            onAddJournalEntry={addJournalEntry}
            onDeleteJournalEntry={deleteJournalEntry}
          />
        ) : analyticsOpen ? (
          <AnalyticsWorkspaceView
            onBackToLife={() => setAnalyticsOpen(false)}
            currency={preferences.currency}
            data={{
              plannerTasks,
              studySessions,
              academicItems,
              readingItems,
              meals,
              waterLogs,
              exercises,
              sleepRecords,
              wellbeingCheckIns,
              transactions,
              savingsGoals,
              lessons,
              lifeGoals,
              habits,
              prayerCheckIns,
              journalEntries,
            }}
          />
        ) : (
          <LifeModulesShell
            t={t}
            language={preferences.language}
            onOpenHealth={handleOpenHealth}
            onOpenLifeModule={handleOpenLifeModule}
            onOpenAnalytics={handleOpenAnalytics}
          />
        ))}

      {activeTab === 'settings' && (
        <SettingsView
          t={t}
          preferences={preferences}
          onUpdatePreferences={updatePreferences}
          sections={sections}
          onToggleSection={toggleSectionVisibility}
          onMoveSection={moveSection}
          onResetLayout={resetSectionLayout}
          onClearAiLog={clearAiActionLog}
          aiActionCount={aiActionLog.length}
          storageKeyCount={storageKeyCount}
          onExportBackup={exportAllBackupData}
          onImportBackup={importValidatedBackupData}
          onResetAllData={resetAllLocalData}
          onLockNow={() => setIsLocked(true)}
        />
      )}

      <QuickAiDrawer
        open={aiDrawerOpen}
        onClose={() => setAiDrawerOpen(false)}
        t={t}
        language={preferences.language}
        requireApproval={preferences.aiRequireApproval}
        actionLog={aiActionLog}
        context={aiContext}
        onExecuteAction={handleExecuteAiAction}
        onAppendLog={appendAiLog}
      />

      {isLocked && <AppLockOverlay onUnlock={() => setIsLocked(false)} />}
    </AppShell>
  );
}
