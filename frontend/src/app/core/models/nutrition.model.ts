// Module 4 (Nutrition): shapes of the data sent by /api/nutrition

export type MealType = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK';
export type DietType = 'HALAL' | 'VEGETARIAN' | 'NONE';

export const MEAL_TYPES: MealType[] = ['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK'];
export const ALLERGENS = ['PEANUT', 'DAIRY', 'EGG', 'GLUTEN', 'SOY', 'FISH', 'SHELLFISH'];

export interface Food {
  id?: number;
  name: string;
  servingSize: number;
  servingUnit: string;
  calories: number;   // per serving
  protein: number;
  carbs: number;
  fat: number;
  allergens: string;  // "PEANUT,DAIRY"
  halal: boolean;
  vegetarian: boolean;
  category: MealType;
}

export interface Macros {
  calories: number;
  protein: number;
  carbs: number;
  fat: number;
}

export interface DietProfile {
  id?: number;
  allergies: string;  // "PEANUT,DAIRY"
  dietType: DietType;
  targetCalories: number;
  targetProtein: number;
  targetCarbs: number;
  targetFat: number;
}

export interface MealLog extends Macros {
  id: number;
  food: Food;
  mealType: MealType;
  servings: number;
  logDate: string;
}

export interface MealLogRequest {
  foodId: number;
  servings: number;
  mealType: MealType;
  date?: string;
  confirmed: boolean;
}

export interface MealLogResponse {
  logged: boolean;
  warnings: string[];
  meal: MealLog | null;
}

export interface DaySummary {
  date: string;
  meals: MealLog[];
  eaten: Macros;
  target: Macros;
  caloriesRemaining: number;
  status: MacroGap[];   // same UNDER / ON_TRACK / OVER rule as the summary
}

export interface MacroGap {
  nutrient: string;
  target: number;
  actual: number;
  gap: number;
  percent: number;
  status: 'UNDER' | 'ON_TRACK' | 'OVER';
}

export interface ComplianceSummary {
  userId: number;
  from: string;
  to: string;
  days: number;
  dailyAverage: Macros;
  target: Macros;
  gaps: MacroGap[];
}

export interface PlannedItem {
  foodId: number;
  foodName: string;
  servings: number;
  macros: Macros;
}

export interface PlannedMeal {
  mealType: MealType;
  items: PlannedItem[];   // one or two foods
  calorieBudget: number;
  proteinBudget: number;
  macros: Macros;
}

export interface MealPlan {
  targetCalories: number;
  targetProtein: number;
  meals: PlannedMeal[];
  total: Macros;
}

// Words shown to the user for each status
export const STATUS_LABEL: Record<string, string> = { UNDER: 'Under', ON_TRACK: 'On track', OVER: 'Over' };
