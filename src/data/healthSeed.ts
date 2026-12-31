import { addDaysIso, getTodayIso } from './plannerSeed';
import {
  ExerciseEntry,
  MealEntry,
  PhysicalHealthRecord,
  SleepRecord,
  WaterLogEntry,
  WellbeingCheckIn,
} from '../types/mylife';

export function computeSleepDurationMinutes(bedtime: string, wakeTime: string): number {
  const [bh, bm] = bedtime.split(':').map(Number);
  const [wh, wm] = wakeTime.split(':').map(Number);
  if ([bh, bm, wh, wm].some((n) => Number.isNaN(n))) return 0;
  const bedTotal = bh * 60 + bm;
  const wakeTotal = wh * 60 + wm;
  return wakeTotal >= bedTotal ? wakeTotal - bedTotal : 1440 - bedTotal + wakeTotal;
}

export function formatMinutesToHours(minutes: number): string {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return `${h}h ${m}m`;
}

export function createSeedMeals(): MealEntry[] {
  const today = getTodayIso();
  const yesterday = addDaysIso(today, -1);
  return [
    {
      id: 'ml_1',
      date: today,
      time: '08:15',
      slot: 'breakfast',
      description: 'Oats with banana and warm tea',
      portion: '1 bowl',
      notes: 'Light and steady energy for morning study.',
    },
    {
      id: 'ml_2',
      date: today,
      time: '13:40',
      slot: 'lunch',
      description: 'Steamed rice, lentils, and grilled fish',
      portion: 'Regular plate',
      optionalCalories: 580,
      optionalProteinG: 32,
      nutritionIsEstimate: true,
    },
    {
      id: 'ml_3',
      date: yesterday,
      time: '20:30',
      slot: 'dinner',
      description: 'Vegetable soup and flatbread',
      portion: '1 bowl + 2 pieces',
    },
  ];
}

export function createSeedWater(): WaterLogEntry[] {
  const today = getTodayIso();
  return [
    { id: 'wt_1', date: today, time: '07:30', amountMl: 500 },
    { id: 'wt_2', date: today, time: '11:10', amountMl: 500 },
    { id: 'wt_3', date: today, time: '14:20', amountMl: 500 },
  ];
}

export function createSeedExercises(): ExerciseEntry[] {
  const today = getTodayIso();
  const twoDaysAgo = addDaysIso(today, -2);
  const fourDaysAgo = addDaysIso(today, -4);
  return [
    {
      id: 'ex_1',
      date: today,
      type: 'stretching',
      durationMinutes: 15,
      intensity: 'light',
      notes: 'Neck and shoulder mobility after reading block.',
    },
    {
      id: 'ex_2',
      date: twoDaysAgo,
      type: 'walking',
      durationMinutes: 35,
      distanceKm: 2.8,
      intensity: 'light',
      notes: 'Calm evening walk outdoors.',
    },
    {
      id: 'ex_3',
      date: fourDaysAgo,
      type: 'home_workout',
      durationMinutes: 25,
      intensity: 'moderate',
      notes: 'Bodyweight routine.',
    },
  ];
}

export function createSeedPhysicalRecords(): PhysicalHealthRecord[] {
  const today = getTodayIso();
  const tenDaysAgo = addDaysIso(today, -10);
  return [
    {
      id: 'ph_1',
      kind: 'condition',
      title: 'General physical check-in',
      startDate: today,
      selfReportedSeverity: 1,
      observations: 'Feeling rested with normal hydration and appetite.',
    },
    {
      id: 'ph_2',
      kind: 'illness',
      title: 'Mild seasonal cold (recovered)',
      startDate: tenDaysAgo,
      endDate: addDaysIso(tenDaysAgo, 3),
      selfReportedSeverity: 2,
      observations: 'Sore throat and mild fatigue.',
      recoveryNotes: 'Rest, warm fluids, gradual return to walking.',
    },
  ];
}

export function createSeedWellbeing(): WellbeingCheckIn[] {
  const today = getTodayIso();
  const yesterday = addDaysIso(today, -1);
  return [
    {
      id: 'wb_1',
      date: today,
      mood: 4,
      stress: 2,
      motivation: 4,
      energy: 4,
      emotionalState: 'Steady & focused',
      reflection: 'Unrushed morning helped keep stress low before tutoring.',
    },
    {
      id: 'wb_2',
      date: yesterday,
      mood: 3,
      stress: 3,
      motivation: 3,
      energy: 3,
      emotionalState: 'Neutral',
      reflection: 'Long study afternoon; a short break helped reset.',
    },
  ];
}

export function createSeedSleep(): SleepRecord[] {
  const today = getTodayIso();
  return [
    {
      id: 'sl_1',
      date: addDaysIso(today, -4),
      bedtime: '23:30',
      wakeTime: '06:45',
      durationMinutes: computeSleepDurationMinutes('23:30', '06:45'),
      quality: 4,
      daytimeTiredness: 2,
      isRestDay: false,
    },
    {
      id: 'sl_2',
      date: addDaysIso(today, -3),
      bedtime: '00:15',
      wakeTime: '06:45',
      durationMinutes: computeSleepDurationMinutes('00:15', '06:45'),
      quality: 3,
      daytimeTiredness: 3,
      isRestDay: false,
    },
    {
      id: 'sl_3',
      date: addDaysIso(today, -2),
      bedtime: '23:00',
      wakeTime: '06:50',
      durationMinutes: computeSleepDurationMinutes('23:00', '06:50'),
      quality: 5,
      daytimeTiredness: 1,
      isRestDay: true,
      notes: 'Good recovery rest day.',
    },
    {
      id: 'sl_4',
      date: addDaysIso(today, -1),
      bedtime: '23:20',
      wakeTime: '06:35',
      durationMinutes: computeSleepDurationMinutes('23:20', '06:35'),
      quality: 4,
      daytimeTiredness: 2,
      isRestDay: false,
    },
    {
      id: 'sl_5',
      date: today,
      bedtime: '23:10',
      wakeTime: '06:30',
      durationMinutes: computeSleepDurationMinutes('23:10', '06:30'),
      quality: 4,
      daytimeTiredness: 2,
      isRestDay: false,
      notes: 'Consistent wake-up time.',
    },
  ];
}
