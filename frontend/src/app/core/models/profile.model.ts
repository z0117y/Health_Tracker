import { User } from './auth.model';

export type Gender = 'MALE' | 'FEMALE';
export type ActivityLevel = 'SEDENTARY' | 'LIGHT' | 'MODERATE' | 'ACTIVE' | 'VERY_ACTIVE';

export const ACTIVITY_LEVELS: { value: ActivityLevel; label: string }[] = [
  { value: 'SEDENTARY', label: 'Sedentary: little or no exercise' },
  { value: 'LIGHT', label: 'Light: exercise 1-3 days a week' },
  { value: 'MODERATE', label: 'Moderate: exercise 3-5 days a week' },
  { value: 'ACTIVE', label: 'Active: exercise 6-7 days a week' },
  { value: 'VERY_ACTIVE', label: 'Very active: hard exercise every day' }
];

export interface BiometricsRequest {
  heightCm: number | null;
  weightKg: number | null;
  birthDate: string;
  gender: Gender | '';
  activityLevel: ActivityLevel | '';
}

export interface Biometrics {
  heightCm: number;
  weightKg: number | null;
  birthDate: string;
  age: number;
  gender: Gender;
  activityLevel: ActivityLevel;
  bmi: number | null;
  bmiCategory: string | null;
  bmr: number | null;
  tdee: number | null;
}

export interface MeasurementRequest {
  measuredOn: string;
  weightKg: number | null;
  waistCm: number | null;
  bodyFatPct: number | null;
}

export interface Measurement {
  id: number;
  measuredOn: string;
  weightKg: number;
  waistCm: number | null;
  bodyFatPct: number | null;
}

export interface WeightProgress {
  entries: number;
  firstDate: string;
  latestDate: string;
  latestWeightKg: number;
  changeSinceFirst: number;
  changeSincePrevious: number;
}

export interface MeasurementHistory {
  measurements: Measurement[];
  progress: WeightProgress | null;
}

export interface ProfileOverview {
  user: User;
  biometrics: Biometrics | null;
  progress: WeightProgress | null;
  members: ProfileOverview[];
}

// -1.5 -> "-1.5 kg", 2 -> "+2 kg"
export function changeText(kg: number): string {
  return `${kg > 0 ? '+' : ''}${kg} kg`;
}

export function displayName(user: User): string {
  return `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.email;
}
