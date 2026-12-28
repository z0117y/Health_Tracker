export interface Targets {
  steps: number;
  calories: number;
  sleep: number;
  water: number;
}

export interface WellnessGoals {
  daily: Targets;
  weekly: Targets;
}

export interface WellnessDay extends Targets {
  date: string;
  heartRate: number;
}

export interface GoalProgress {
  metric: string;
  unit: string;
  actual: number;
  target: number;
  percent: number;
  achieved: boolean;
}

export interface WellnessSummary {
  from: string;
  through: string;
  records: WellnessDay[];
  daily: GoalProgress[];
  dailyPercent: number;
  weekly: GoalProgress[];
  streaks: { steps: number; sleep: number; water: number };
  alerts: { date: string; message: string }[];
  trends: { metric: string; unit: string; average: number; changePercent: number | null }[];
}

export interface WearableSync {
  at: string;
  format: string;
  imported: number;
  skipped: number;
}
