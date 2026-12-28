export interface HealthRecord {
  id?: number;
  date: Date | string;
  steps: number;
  calories: number;
  heartRate: number;
  sleep: number;
  water: number;
} 