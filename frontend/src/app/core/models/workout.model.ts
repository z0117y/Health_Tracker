// Module 3 (Workout): shapes of the data sent by /api/workout

export type MuscleGroup = 'CHEST' | 'BACK' | 'LEGS' | 'SHOULDERS' | 'ARMS' | 'CORE' | 'CARDIO';
export type Difficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type Equipment = 'BODYWEIGHT' | 'DUMBBELL' | 'BARBELL' | 'KETTLEBELL' | 'MACHINE' | 'OTHER';
export type FitnessGoal = 'BUILD_MUSCLE' | 'LOSE_WEIGHT' | 'IMPROVE_ENDURANCE' | 'STAY_FIT';
export type Trend = 'NOT_ENOUGH_DATA' | 'PROGRESSING' | 'PLATEAU' | 'DECLINING';
export type Day = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export const MUSCLE_GROUPS: MuscleGroup[] = ['CHEST', 'BACK', 'LEGS', 'SHOULDERS', 'ARMS', 'CORE', 'CARDIO'];
export const DIFFICULTIES: Difficulty[] = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'];
export const EQUIPMENT: Equipment[] = ['BODYWEIGHT', 'DUMBBELL', 'BARBELL', 'KETTLEBELL', 'MACHINE', 'OTHER'];
export const GOALS: FitnessGoal[] = ['BUILD_MUSCLE', 'LOSE_WEIGHT', 'IMPROVE_ENDURANCE', 'STAY_FIT'];
export const DAYS: Day[] = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export interface Exercise {
  id: number;
  name: string;
  muscleGroup: MuscleGroup;
  difficulty: Difficulty;
  equipment: Equipment;
  met: number;
}

// An empty filter is not sent
export interface ExerciseFilter {
  name: string;
  muscle: MuscleGroup | '';
  difficulty: Difficulty | '';
  equipment: Equipment | '';
  minMet: number | null;
  maxMet: number | null;
}

export interface RoutineItem {
  id: number;
  exercise: Exercise;
  trainingDay: Day;
  sets: number;
  reps: number;
}

export interface Routine {
  id: number;
  name: string;
  goal: FitnessGoal;
  difficulty: Difficulty;
  restDays: string;               // "SATURDAY,SUNDAY"
  coachName: string | null;       // null = not assigned by a coach
  sourceRoutineId: number | null;
  items: RoutineItem[];
}

export interface RoutineItemRequest {
  exerciseId: number;
  trainingDay: Day;
  sets: number;
  reps: number;
}

export interface RoutineRequest {
  name: string;
  goal: FitnessGoal;
  difficulty: Difficulty;
  restDays: Day[];                // sent as a list, but returned as text
  items: RoutineItemRequest[];
  confirmed: boolean;
}

// saved = false: there are errors to fix, or warnings to confirm
export interface RoutineResult {
  saved: boolean;
  errors: string[];
  warnings: string[];
  routine: Routine | null;
}

export interface SessionEntryRequest {
  exerciseId: number;
  sets: number;
  reps: number;
  weightKg: number;
  minutes: number;
}

export interface SessionRequest {
  sessionDate: string;
  routineName: string | null;
  bodyWeightKg: number | null;    // null = use the biometric profile
  entries: SessionEntryRequest[];
}

export interface SessionEntry {
  id: number;
  exercise: Exercise;
  sets: number;
  reps: number;
  weightKg: number;
  minutes: number;
  calories: number;
  newRecord: boolean;
}

export interface WorkoutSession {
  id: number;
  sessionDate: string;
  routineName: string | null;
  bodyWeightKg: number;
  totalCalories: number;
  entries: SessionEntry[];
}

export interface ProgressPoint {
  sessionId: number;
  sessionDate: string;
  volume: number;
}

export interface ProgressResponse {
  exercise: Exercise;
  progress: { best: number; bestOneRepMax: number; trend: Trend; tip: string };
  history: ProgressPoint[];       // oldest first
}

export interface RecommendedDay {
  routineId: number;
  routineName: string;
  difficulty: Difficulty;
  day: Day;
  daysRested: number;
  reason: string;
}

export interface Recommendation {
  restDay: boolean;
  message: string;
  days: RecommendedDay[];
}

// What is measured depends on the exercise, same rule as ProgressAnalyser in the backend
export function unitOf(exercise: Exercise): 'minutes' | 'reps' | 'kg' {
  if (exercise.muscleGroup === 'CARDIO') return 'minutes';
  return exercise.equipment === 'BODYWEIGHT' ? 'reps' : 'kg';
}

// "SATURDAY,SUNDAY" -> ['SATURDAY', 'SUNDAY'], and '' -> []
export function splitDays(text: string): Day[] {
  return (text || '').split(',').filter(d => d) as Day[];
}

// The training days of a routine from Monday to Sunday, each with its exercises
export function byDay(routine: Routine): { day: Day; items: RoutineItem[] }[] {
  return DAYS.map(day => ({ day, items: routine.items.filter(i => i.trainingDay === day) }))
    .filter(d => d.items.length > 0);
}

// 'BUILD_MUSCLE' -> 'Build muscle'
export function label(value: string): string {
  const text = value.replace(/_/g, ' ').toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}
