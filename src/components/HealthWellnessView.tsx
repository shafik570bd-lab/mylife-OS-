import React, { useMemo, useState } from 'react';
import {
  Activity,
  ArrowLeft,
  Droplets,
  HeartPulse,
  Moon,
  Plus,
  Smile,
  Trash2,
  Utensils,
} from 'lucide-react';
import {
  computeSleepDurationMinutes,
  formatMinutesToHours,
} from '../data/healthSeed';
import { addDaysIso, getTodayIso } from '../data/plannerSeed';
import {
  ExerciseEntry,
  ExerciseType,
  HealthSubTab,
  MealEntry,
  MealSlot,
  PhysicalHealthRecord,
  PhysicalRecordKind,
  SleepRecord,
  WaterLogEntry,
  WellbeingCheckIn,
} from '../types/mylife';

interface HealthWellnessViewProps {
  initialTab: HealthSubTab;
  onBackToLife: () => void;
  meals: MealEntry[];
  onAddMeal: (entry: Omit<MealEntry, 'id'>) => void;
  onDeleteMeal: (id: string) => void;
  waterLogs: WaterLogEntry[];
  onAddWater: (date: string, amountMl: number) => void;
  onDeleteWater: (id: string) => void;
  exercises: ExerciseEntry[];
  onAddExercise: (entry: Omit<ExerciseEntry, 'id'>) => void;
  onDeleteExercise: (id: string) => void;
  physicalRecords: PhysicalHealthRecord[];
  onAddPhysical: (entry: Omit<PhysicalHealthRecord, 'id'>) => void;
  onDeletePhysical: (id: string) => void;
  wellbeingCheckIns: WellbeingCheckIn[];
  onAddWellbeing: (entry: Omit<WellbeingCheckIn, 'id'>) => void;
  onDeleteWellbeing: (id: string) => void;
  sleepRecords: SleepRecord[];
  onAddSleep: (entry: Omit<SleepRecord, 'id'>) => void;
  onDeleteSleep: (id: string) => void;
}

const EXERCISE_TYPES: Array<{ id: ExerciseType; label: string }> = [
  { id: 'walking', label: 'Walking' },
  { id: 'running', label: 'Running' },
  { id: 'gym', label: 'Gym' },
  { id: 'home_workout', label: 'Home workout' },
  { id: 'stretching', label: 'Stretching' },
  { id: 'cycling', label: 'Cycling' },
  { id: 'sports', label: 'Sports' },
  { id: 'custom', label: 'Custom' },
];

const MEAL_SLOTS: Array<{ id: MealSlot; label: string }> = [
  { id: 'breakfast', label: 'Breakfast' },
  { id: 'lunch', label: 'Lunch' },
  { id: 'dinner', label: 'Dinner' },
  { id: 'snack', label: 'Snack' },
];

const PHYSICAL_KINDS: Array<{ id: PhysicalRecordKind; label: string }> = [
  { id: 'condition', label: 'Condition' },
  { id: 'illness', label: 'Illness' },
  { id: 'symptom', label: 'Symptom' },
  { id: 'medication', label: 'Medication' },
  { id: 'appointment', label: 'Appointment' },
  { id: 'weight', label: 'Weight' },
];

export const HealthWellnessView: React.FC<HealthWellnessViewProps> = ({
  initialTab,
  onBackToLife,
  meals,
  onAddMeal,
  onDeleteMeal,
  waterLogs,
  onAddWater,
  onDeleteWater,
  exercises,
  onAddExercise,
  onDeleteExercise,
  physicalRecords,
  onAddPhysical,
  onDeletePhysical,
  wellbeingCheckIns,
  onAddWellbeing,
  onDeleteWellbeing,
  sleepRecords,
  onAddSleep,
  onDeleteSleep,
}) => {
  const today = getTodayIso();
  const [activeTab, setActiveTab] = useState<HealthSubTab>(initialTab);

  // Nutrition state
  const [mealSlot, setMealSlot] = useState<MealSlot>('lunch');
  const [mealDesc, setMealDesc] = useState('');
  const [mealPortion, setMealPortion] = useState('');
  const [mealNotes, setMealNotes] = useState('');
  const [showOptionalNutrition, setShowOptionalNutrition] = useState(false);
  const [optCalories, setOptCalories] = useState('');
  const [optProtein, setOptProtein] = useState('');
  const [mealPhoto, setMealPhoto] = useState<string | undefined>(undefined);
  const [nutritionRange, setNutritionRange] = useState<'daily' | 'weekly' | 'monthly' | 'yearly'>('daily');

  // Exercise state
  const [exType, setExType] = useState<ExerciseType>('walking');
  const [exCustomName, setExCustomName] = useState('');
  const [exDuration, setExDuration] = useState(30);
  const [exDistance, setExDistance] = useState('');
  const [exIntensity, setExIntensity] = useState<ExerciseEntry['intensity']>('light');
  const [exNotes, setExNotes] = useState('');

  // Physical health state
  const [phKind, setPhKind] = useState<PhysicalRecordKind>('condition');
  const [phTitle, setPhTitle] = useState('');
  const [phStartDate, setPhStartDate] = useState(today);
  const [phEndDate, setPhEndDate] = useState('');
  const [phSeverity, setPhSeverity] = useState<1 | 2 | 3 | 4 | 5>(2);
  const [phWeight, setPhWeight] = useState('');
  const [phNotes, setPhNotes] = useState('');

  // Wellbeing state
  const [wbMood, setWbMood] = useState<1 | 2 | 3 | 4 | 5>(4);
  const [wbStress, setWbStress] = useState<1 | 2 | 3 | 4 | 5>(2);
  const [wbMotivation, setWbMotivation] = useState<1 | 2 | 3 | 4 | 5>(4);
  const [wbEnergy, setWbEnergy] = useState<1 | 2 | 3 | 4 | 5>(3);
  const [wbState, setWbState] = useState('Calm');
  const [wbReflection, setWbReflection] = useState('');

  // Sleep state
  const [slBedtime, setSlBedtime] = useState('23:15');
  const [slWakeTime, setSlWakeTime] = useState('06:35');
  const [slQuality, setSlQuality] = useState<1 | 2 | 3 | 4 | 5>(4);
  const [slTiredness, setSlTiredness] = useState<1 | 2 | 3 | 4 | 5>(2);
  const [slRestDay, setSlRestDay] = useState(false);
  const [slNotes, setSlNotes] = useState('');

  // Derived summaries
  const todayWaterMl = useMemo(
    () => waterLogs.filter((w) => w.date === today).reduce((sum, w) => sum + w.amountMl, 0),
    [waterLogs, today]
  );

  const filteredMeals = useMemo(() => {
    if (nutritionRange === 'daily') return meals.filter((m) => m.date === today);
    if (nutritionRange === 'weekly') return meals.filter((m) => m.date >= addDaysIso(today, -6));
    if (nutritionRange === 'monthly') return meals.filter((m) => m.date.slice(0, 7) === today.slice(0, 7));
    return meals.filter((m) => m.date.slice(0, 4) === today.slice(0, 4));
  }, [meals, nutritionRange, today]);

  const totalExerciseMinutes = useMemo(
    () => exercises.reduce((sum, e) => sum + e.durationMinutes, 0),
    [exercises]
  );

  const sleepChartData = useMemo(() => {
    return [...sleepRecords].sort((a, b) => a.date.localeCompare(b.date)).slice(-7);
  }, [sleepRecords]);

  const previewSleepDuration = computeSleepDurationMinutes(slBedtime, slWakeTime);

  const handlePhotoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') setMealPhoto(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const handleMealSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!mealDesc.trim()) return;
    const nowTime = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
    onAddMeal({
      date: today,
      time: nowTime,
      slot: mealSlot,
      description: mealDesc.trim(),
      portion: mealPortion.trim() || undefined,
      optionalCalories: optCalories ? Number(optCalories) : undefined,
      optionalProteinG: optProtein ? Number(optProtein) : undefined,
      nutritionIsEstimate: Boolean(optCalories || optProtein),
      notes: mealNotes.trim() || undefined,
      photoDataUrl: mealPhoto,
    });
    setMealDesc('');
    setMealPortion('');
    setMealNotes('');
    setOptCalories('');
    setOptProtein('');
    setMealPhoto(undefined);
  };

  const handleExerciseSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (exDuration <= 0) return;
    onAddExercise({
      date: today,
      type: exType,
      customName: exType === 'custom' ? exCustomName.trim() || 'Custom activity' : undefined,
      durationMinutes: exDuration,
      distanceKm: exDistance ? Number(exDistance) : undefined,
      intensity: exIntensity,
      notes: exNotes.trim() || undefined,
    });
    setExCustomName('');
    setExDistance('');
    setExNotes('');
  };

  const handlePhysicalSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!phTitle.trim()) return;
    onAddPhysical({
      kind: phKind,
      title: phTitle.trim(),
      startDate: phStartDate,
      endDate: phEndDate || undefined,
      selfReportedSeverity: phSeverity,
      weightKg: phKind === 'weight' && phWeight ? Number(phWeight) : undefined,
      observations: phNotes.trim() || undefined,
    });
    setPhTitle('');
    setPhEndDate('');
    setPhWeight('');
    setPhNotes('');
  };

  const handleWellbeingSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onAddWellbeing({
      date: today,
      mood: wbMood,
      stress: wbStress,
      motivation: wbMotivation,
      energy: wbEnergy,
      emotionalState: wbState.trim() || 'Neutral',
      reflection: wbReflection.trim() || undefined,
    });
    setWbReflection('');
  };

  const handleSleepSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onAddSleep({
      date: today,
      bedtime: slBedtime,
      wakeTime: slWakeTime,
      durationMinutes: previewSleepDuration,
      quality: slQuality,
      daytimeTiredness: slTiredness,
      isRestDay: slRestDay,
      notes: slNotes.trim() || undefined,
    });
    setSlNotes('');
    setSlRestDay(false);
  };

  const tabs: Array<{ id: HealthSubTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'nutrition', label: 'Nutrition', icon: Utensils },
    { id: 'exercise', label: 'Exercise', icon: Activity },
    { id: 'physical', label: 'Health Log', icon: HeartPulse },
    { id: 'wellbeing', label: 'Wellbeing', icon: Smile },
    { id: 'sleep', label: 'Sleep', icon: Moon },
  ];

  return (
    <div className="space-y-6">
      {/* Header */}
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
          <p className="text-xs text-[var(--accent-primary)] font-medium">Phase 3 · Private &amp; Optional</p>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)] mt-1">
            Health &amp; Wellness
          </h1>
          <p className="text-sm text-[var(--text-secondary)] mt-1.5 max-w-2xl leading-relaxed">
            Calm local records for meals, hydration, movement, physical notes, wellbeing check-ins, and sleep. No mandatory calorie counting or medical diagnoses.
          </p>
        </div>
      </div>

      {/* Sub-navigation */}
      <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] overflow-x-auto">
        {tabs.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            onClick={() => setActiveTab(id)}
            className={`min-h-[38px] px-3.5 rounded-lg text-xs font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 ${
              activeTab === id
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Icon className="w-3.5 h-3.5" />
            <span>{label}</span>
          </button>
        ))}
      </div>

      {/* NUTRITION & WATER */}
      {activeTab === 'nutrition' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <div className="lg:col-span-7 space-y-5">
            <form
              onSubmit={handleMealSubmit}
              className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3.5"
            >
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">Quick Meal Log</h2>
                <span className="text-xs text-[var(--text-muted)]">Calories optional</span>
              </div>

              <div className="grid grid-cols-4 gap-1.5 p-1 rounded-xl bg-[var(--bg-subtle)]">
                {MEAL_SLOTS.map((s) => (
                  <button
                    key={s.id}
                    type="button"
                    onClick={() => setMealSlot(s.id)}
                    className={`min-h-[34px] rounded-lg text-xs font-medium transition-colors ${
                      mealSlot === s.id
                        ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    {s.label}
                  </button>
                ))}
              </div>

              <input
                type="text"
                required
                value={mealDesc}
                onChange={(e) => setMealDesc(e.target.value)}
                placeholder="What did you eat? (e.g., Rice, lentils, and fish)"
                className="w-full min-h-[44px] px-3.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <input
                  type="text"
                  value={mealPortion}
                  onChange={(e) => setMealPortion(e.target.value)}
                  placeholder="Optional portion (e.g., 1 bowl)"
                  className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
                />
                <input
                  type="file"
                  accept="image/*"
                  onChange={handlePhotoUpload}
                  className="min-h-[42px] px-2.5 py-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs text-[var(--text-secondary)]"
                />
              </div>

              <button
                type="button"
                onClick={() => setShowOptionalNutrition((v) => !v)}
                className="text-xs text-[var(--accent-primary)] hover:underline"
              >
                {showOptionalNutrition ? 'Hide optional nutrition fields' : 'Add optional calorie / protein estimate'}
              </button>

              {showOptionalNutrition && (
                <div className="grid grid-cols-2 gap-3">
                  <input
                    type="number"
                    min={0}
                    value={optCalories}
                    onChange={(e) => setOptCalories(e.target.value)}
                    placeholder="Est. calories (optional)"
                    className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
                  />
                  <input
                    type="number"
                    min={0}
                    value={optProtein}
                    onChange={(e) => setOptProtein(e.target.value)}
                    placeholder="Est. protein g (optional)"
                    className="min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
                  />
                </div>
              )}

              <input
                type="text"
                value={mealNotes}
                onChange={(e) => setMealNotes(e.target.value)}
                placeholder="Personal note (optional)"
                className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />

              <button
                type="submit"
                className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
              >
                <Plus className="w-4 h-4" />
                <span>Log meal</span>
              </button>
            </form>

            {/* Summary list */}
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-[var(--border-hairline)]">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                  Meal History ({filteredMeals.length})
                </h2>
                <div className="flex items-center gap-1 p-1 rounded-lg bg-[var(--bg-subtle)]">
                  {(['daily', 'weekly', 'monthly', 'yearly'] as const).map((r) => (
                    <button
                      key={r}
                      type="button"
                      onClick={() => setNutritionRange(r)}
                      className={`min-h-[28px] px-2.5 rounded-md text-[11px] font-medium capitalize ${
                        nutritionRange === r
                          ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                          : 'text-[var(--text-secondary)]'
                      }`}
                    >
                      {r}
                    </button>
                  ))}
                </div>
              </div>

              {filteredMeals.length === 0 ? (
                <p className="text-xs text-[var(--text-muted)] py-4">No meals logged for this period.</p>
              ) : (
                <ul className="divide-y divide-[var(--border-hairline)]">
                  {filteredMeals.map((meal) => (
                    <li key={meal.id} className="py-3 flex items-start justify-between gap-3">
                      <div className="min-w-0 flex gap-3">
                        {meal.photoDataUrl && (
                          <img
                            src={meal.photoDataUrl}
                            alt={meal.description}
                            className="w-12 h-12 rounded-lg object-cover shrink-0 border border-[var(--border-hairline)]"
                          />
                        )}
                        <div className="min-w-0">
                          <div className="text-sm font-medium text-[var(--text-primary)]">
                            {meal.description}
                          </div>
                          <div className="text-xs text-[var(--text-muted)] tabular-nums mt-0.5">
                            {meal.slot} · {meal.date} · {meal.time}
                            {meal.portion ? ` · ${meal.portion}` : ''}
                          </div>
                          {(meal.optionalCalories || meal.optionalProteinG) && (
                            <div className="text-[11px] text-[var(--text-secondary)] tabular-nums mt-0.5">
                              {meal.optionalCalories ? `~${meal.optionalCalories} kcal` : ''}
                              {meal.optionalCalories && meal.optionalProteinG ? ' · ' : ''}
                              {meal.optionalProteinG ? `~${meal.optionalProteinG}g protein` : ''}
                              {meal.nutritionIsEstimate ? ' (estimate)' : ''}
                            </div>
                          )}
                          {meal.notes && (
                            <p className="text-xs text-[var(--text-secondary)] mt-1">{meal.notes}</p>
                          )}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => onDeleteMeal(meal.id)}
                        className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600"
                        aria-label="Delete meal"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>

          {/* Water tracker */}
          <aside className="lg:col-span-5 space-y-4">
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                  <Droplets className="w-4 h-4 text-[var(--accent-primary)]" />
                  <span>Water Intake Today</span>
                </h2>
                <span className="text-xs text-[var(--text-muted)] tabular-nums">{today}</span>
              </div>
              <div className="text-3xl font-semibold tabular-nums text-[var(--text-primary)]">
                {(todayWaterMl / 1000).toFixed(2)} L
              </div>
              <div className="flex flex-wrap gap-2">
                {[250, 500, 750].map((ml) => (
                  <button
                    key={ml}
                    type="button"
                    onClick={() => onAddWater(today, ml)}
                    className="min-h-[40px] px-4 rounded-xl bg-[var(--bg-accent-soft)] text-[var(--accent-primary)] text-xs font-medium hover:opacity-90 tabular-nums"
                  >
                    +{ml} ml
                  </button>
                ))}
              </div>
              <ul className="divide-y divide-[var(--border-hairline)] border-t border-[var(--border-hairline)]">
                {waterLogs
                  .filter((w) => w.date === today)
                  .map((w) => (
                    <li key={w.id} className="py-2 flex items-center justify-between text-xs">
                      <span className="tabular-nums text-[var(--text-secondary)]">
                        {w.time} · +{w.amountMl} ml
                      </span>
                      <button
                        type="button"
                        onClick={() => onDeleteWater(w.id)}
                        className="text-[var(--text-muted)] hover:text-red-600"
                        aria-label="Remove water entry"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </li>
                  ))}
              </ul>
            </section>
          </aside>
        </div>
      )}

      {/* EXERCISE */}
      {activeTab === 'exercise' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <form
            onSubmit={handleExerciseSubmit}
            className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3.5 self-start"
          >
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Log Activity</h2>
            <select
              value={exType}
              onChange={(e) => setExType(e.target.value as ExerciseType)}
              className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            >
              {EXERCISE_TYPES.map((opt) => (
                <option key={opt.id} value={opt.id}>
                  {opt.label}
                </option>
              ))}
            </select>
            {exType === 'custom' && (
              <input
                type="text"
                value={exCustomName}
                onChange={(e) => setExCustomName(e.target.value)}
                placeholder="Custom activity name"
                className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
              />
            )}
            <div className="grid grid-cols-2 gap-3">
              <label className="space-y-1 text-xs text-[var(--text-secondary)]">
                <span>Duration (min)</span>
                <input
                  type="number"
                  min={1}
                  value={exDuration}
                  onChange={(e) => setExDuration(Number(e.target.value))}
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
                />
              </label>
              <label className="space-y-1 text-xs text-[var(--text-secondary)]">
                <span>Distance km (opt)</span>
                <input
                  type="number"
                  step="0.1"
                  min={0}
                  value={exDistance}
                  onChange={(e) => setExDistance(e.target.value)}
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
                />
              </label>
            </div>
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[var(--bg-subtle)]">
              {(['light', 'moderate', 'vigorous'] as const).map((lvl) => (
                <button
                  key={lvl}
                  type="button"
                  onClick={() => setExIntensity(lvl)}
                  className={`min-h-[34px] rounded-lg text-xs font-medium capitalize ${
                    exIntensity === lvl
                      ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                      : 'text-[var(--text-secondary)]'
                  }`}
                >
                  {lvl}
                </button>
              ))}
            </div>
            <input
              type="text"
              value={exNotes}
              onChange={(e) => setExNotes(e.target.value)}
              placeholder="Optional notes"
              className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <button
              type="submit"
              className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
            >
              Save activity
            </button>
          </form>

          <section className="lg:col-span-7 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <div className="flex items-center justify-between pb-3 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Activity History</h2>
              <span className="text-xs text-[var(--text-muted)] tabular-nums">
                {exercises.length} sessions · {totalExerciseMinutes} min total
              </span>
            </div>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {exercises.map((item) => (
                <li key={item.id} className="py-3 flex items-start justify-between gap-3">
                  <div>
                    <div className="text-sm font-medium text-[var(--text-primary)] capitalize">
                      {item.customName ?? item.type.replace('_', ' ')}
                    </div>
                    <div className="text-xs text-[var(--text-muted)] tabular-nums mt-0.5">
                      {item.date} · {item.durationMinutes} min · {item.intensity}
                      {item.distanceKm ? ` · ${item.distanceKm} km` : ''}
                    </div>
                    {item.notes && (
                      <p className="text-xs text-[var(--text-secondary)] mt-1">{item.notes}</p>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => onDeleteExercise(item.id)}
                    className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600"
                    aria-label="Delete exercise"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </li>
              ))}
            </ul>
          </section>
        </div>
      )}

      {/* PHYSICAL HEALTH JOURNAL */}
      {activeTab === 'physical' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <form
            onSubmit={handlePhysicalSubmit}
            className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3.5 self-start"
          >
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Add Health Record</h2>
            <p className="text-[11px] text-[var(--text-muted)] leading-relaxed">
              Personal history only. MyLife OS does not diagnose conditions or provide medical certainty.
            </p>
            <select
              value={phKind}
              onChange={(e) => setPhKind(e.target.value as PhysicalRecordKind)}
              className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            >
              {PHYSICAL_KINDS.map((k) => (
                <option key={k.id} value={k.id}>
                  {k.label}
                </option>
              ))}
            </select>
            <input
              type="text"
              required
              value={phTitle}
              onChange={(e) => setPhTitle(e.target.value)}
              placeholder="Summary (e.g., Headache, Check-up, Weight log)"
              className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <div className="grid grid-cols-2 gap-3">
              <label className="space-y-1 text-xs text-[var(--text-secondary)]">
                <span>Start date</span>
                <input
                  type="date"
                  value={phStartDate}
                  onChange={(e) => setPhStartDate(e.target.value)}
                  className="w-full min-h-[40px] px-2.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs tabular-nums text-[var(--text-primary)]"
                />
              </label>
              <label className="space-y-1 text-xs text-[var(--text-secondary)]">
                <span>End date (opt)</span>
                <input
                  type="date"
                  value={phEndDate}
                  onChange={(e) => setPhEndDate(e.target.value)}
                  className="w-full min-h-[40px] px-2.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs tabular-nums text-[var(--text-primary)]"
                />
              </label>
            </div>
            {phKind === 'weight' ? (
              <input
                type="number"
                step="0.1"
                value={phWeight}
                onChange={(e) => setPhWeight(e.target.value)}
                placeholder="Weight in kg (optional)"
                className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
              />
            ) : (
              <label className="block space-y-1 text-xs text-[var(--text-secondary)]">
                <span>Self-reported severity: {phSeverity}/5</span>
                <input
                  type="range"
                  min={1}
                  max={5}
                  value={phSeverity}
                  onChange={(e) => setPhSeverity(Number(e.target.value) as 1 | 2 | 3 | 4 | 5)}
                  className="w-full accent-[var(--accent-primary)]"
                />
              </label>
            )}
            <textarea
              rows={2}
              value={phNotes}
              onChange={(e) => setPhNotes(e.target.value)}
              placeholder="Observations or recovery notes"
              className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <button
              type="submit"
              className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
            >
              Save record
            </button>
          </form>

          <section className="lg:col-span-7 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <h2 className="text-sm font-semibold text-[var(--text-primary)] pb-3 border-b border-[var(--border-hairline)]">
              Physical Health Journal ({physicalRecords.length})
            </h2>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {physicalRecords.map((rec) => (
                <li key={rec.id} className="py-3 flex items-start justify-between gap-3">
                  <div>
                    <div className="text-sm font-medium text-[var(--text-primary)]">{rec.title}</div>
                    <div className="text-xs text-[var(--text-muted)] tabular-nums mt-0.5 capitalize">
                      {rec.kind} · {rec.startDate}
                      {rec.endDate ? ` → ${rec.endDate}` : ''}
                      {rec.selfReportedSeverity ? ` · Severity ${rec.selfReportedSeverity}/5` : ''}
                      {rec.weightKg ? ` · ${rec.weightKg} kg` : ''}
                    </div>
                    {rec.observations && (
                      <p className="text-xs text-[var(--text-secondary)] mt-1">{rec.observations}</p>
                    )}
                    {rec.recoveryNotes && (
                      <p className="text-xs text-[var(--text-muted)] mt-0.5">
                        Recovery: {rec.recoveryNotes}
                      </p>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => onDeletePhysical(rec.id)}
                    className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600"
                    aria-label="Delete health record"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </li>
              ))}
            </ul>
          </section>
        </div>
      )}

      {/* MENTAL WELLBEING */}
      {activeTab === 'wellbeing' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <form
            onSubmit={handleWellbeingSubmit}
            className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3.5 self-start"
          >
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Optional Check-In</h2>
            <p className="text-[11px] text-[var(--text-muted)] leading-relaxed">
              Private self-reflection only. Never generates clinical diagnoses or causal claims.
            </p>
            {[
              { label: 'Mood', val: wbMood, set: setWbMood },
              { label: 'Stress', val: wbStress, set: setWbStress },
              { label: 'Motivation', val: wbMotivation, set: setWbMotivation },
              { label: 'Energy', val: wbEnergy, set: setWbEnergy },
            ].map((row) => (
              <label key={row.label} className="block space-y-1 text-xs text-[var(--text-secondary)]">
                <div className="flex justify-between tabular-nums">
                  <span>{row.label}</span>
                  <span>{row.val}/5</span>
                </div>
                <input
                  type="range"
                  min={1}
                  max={5}
                  value={row.val}
                  onChange={(e) => row.set(Number(e.target.value) as 1 | 2 | 3 | 4 | 5)}
                  className="w-full accent-[var(--accent-primary)]"
                />
              </label>
            ))}
            <input
              type="text"
              value={wbState}
              onChange={(e) => setWbState(e.target.value)}
              placeholder="Emotional state (e.g., Calm, Tired, Focused)"
              className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <textarea
              rows={2}
              value={wbReflection}
              onChange={(e) => setWbReflection(e.target.value)}
              placeholder="Private reflection (optional)"
              className="w-full p-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <button
              type="submit"
              className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
            >
              Save check-in
            </button>
          </form>

          <section className="lg:col-span-7 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <h2 className="text-sm font-semibold text-[var(--text-primary)] pb-3 border-b border-[var(--border-hairline)]">
              Recent Reflections ({wellbeingCheckIns.length})
            </h2>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {wellbeingCheckIns.map((item) => (
                <li key={item.id} className="py-3 flex items-start justify-between gap-3">
                  <div>
                    <div className="text-sm font-medium text-[var(--text-primary)]">
                      {item.emotionalState}
                    </div>
                    <div className="text-xs text-[var(--text-muted)] tabular-nums mt-0.5">
                      {item.date} · Mood {item.mood}/5 · Stress {item.stress}/5 · Motivation {item.motivation}/5 · Energy {item.energy}/5
                    </div>
                    {item.reflection && (
                      <p className="text-xs text-[var(--text-secondary)] mt-1 leading-relaxed">
                        {item.reflection}
                      </p>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => onDeleteWellbeing(item.id)}
                    className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600"
                    aria-label="Delete check-in"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </li>
              ))}
            </ul>
          </section>
        </div>
      )}

      {/* SLEEP & RECOVERY */}
      {activeTab === 'sleep' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <form
            onSubmit={handleSleepSubmit}
            className="lg:col-span-5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3.5 self-start"
          >
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Log Sleep</h2>
            <div className="grid grid-cols-2 gap-3">
              <label className="space-y-1 text-xs text-[var(--text-secondary)]">
                <span>Bedtime</span>
                <input
                  type="time"
                  value={slBedtime}
                  onChange={(e) => setSlBedtime(e.target.value)}
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
                />
              </label>
              <label className="space-y-1 text-xs text-[var(--text-secondary)]">
                <span>Wake time</span>
                <input
                  type="time"
                  value={slWakeTime}
                  onChange={(e) => setSlWakeTime(e.target.value)}
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm tabular-nums text-[var(--text-primary)]"
                />
              </label>
            </div>
            <div className="text-xs text-[var(--accent-primary)] font-medium tabular-nums">
              Duration: {formatMinutesToHours(previewSleepDuration)}
            </div>
            <label className="block space-y-1 text-xs text-[var(--text-secondary)]">
              <span>Sleep quality: {slQuality}/5</span>
              <input
                type="range"
                min={1}
                max={5}
                value={slQuality}
                onChange={(e) => setSlQuality(Number(e.target.value) as 1 | 2 | 3 | 4 | 5)}
                className="w-full accent-[var(--accent-primary)]"
              />
            </label>
            <label className="block space-y-1 text-xs text-[var(--text-secondary)]">
              <span>Daytime tiredness: {slTiredness}/5</span>
              <input
                type="range"
                min={1}
                max={5}
                value={slTiredness}
                onChange={(e) => setSlTiredness(Number(e.target.value) as 1 | 2 | 3 | 4 | 5)}
                className="w-full accent-[var(--accent-primary)]"
              />
            </label>
            <label className="flex items-center gap-2 text-xs text-[var(--text-secondary)] cursor-pointer">
              <input
                type="checkbox"
                checked={slRestDay}
                onChange={(e) => setSlRestDay(e.target.checked)}
                className="w-4 h-4 accent-[var(--accent-primary)]"
              />
              <span>Rest / recovery day</span>
            </label>
            <input
              type="text"
              value={slNotes}
              onChange={(e) => setSlNotes(e.target.value)}
              placeholder="Notes (optional)"
              className="w-full min-h-[40px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
            />
            <button
              type="submit"
              className="min-h-[42px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
            >
              Save sleep log
            </button>
          </form>

          <div className="lg:col-span-7 space-y-4">
            {/* Simple native SVG sleep duration bar chart */}
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                  Recent Sleep Duration
                </h2>
                <span className="text-xs text-[var(--text-muted)]">Hours</span>
              </div>
              <div className="h-36 flex items-end justify-between gap-2 pt-4">
                {sleepChartData.map((entry) => {
                  const hours = entry.durationMinutes / 60;
                  const pct = Math.min(100, Math.round((hours / 10) * 100));
                  return (
                    <div key={entry.id} className="flex-1 flex flex-col items-center gap-1.5 h-full justify-end">
                      <span className="text-[10px] font-mono tabular-nums text-[var(--text-muted)]">
                        {hours.toFixed(1)}h
                      </span>
                      <div
                        className="w-full max-w-[36px] rounded-t-lg bg-[var(--accent-primary)]/85 transition-all"
                        style={{ height: `${Math.max(12, pct)}%` }}
                      />
                      <span className="text-[10px] font-mono tabular-nums text-[var(--text-muted)]">
                        {entry.date.slice(5)}
                      </span>
                    </div>
                  );
                })}
              </div>
            </section>

            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
              <ul className="divide-y divide-[var(--border-hairline)]">
                {[...sleepRecords].sort((a, b) => b.date.localeCompare(a.date)).map((item) => (
                  <li key={item.id} className="py-3 flex items-start justify-between gap-3">
                    <div>
                      <div className="text-sm font-medium text-[var(--text-primary)] tabular-nums">
                        {formatMinutesToHours(item.durationMinutes)} · {item.bedtime} – {item.wakeTime}
                      </div>
                      <div className="text-xs text-[var(--text-muted)] tabular-nums mt-0.5">
                        {item.date} · Quality {item.quality}/5 · Tiredness {item.daytimeTiredness}/5
                        {item.isRestDay ? ' · Rest day' : ''}
                      </div>
                      {item.notes && (
                        <p className="text-xs text-[var(--text-secondary)] mt-1">{item.notes}</p>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => onDeleteSleep(item.id)}
                      className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg text-[var(--text-muted)] hover:text-red-600"
                      aria-label="Delete sleep log"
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
    </div>
  );
};
