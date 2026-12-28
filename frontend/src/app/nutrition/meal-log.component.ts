import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NutritionService, errorText, today } from '../core/services/nutrition.service';
import {
  DaySummary, Food, MacroGap, MEAL_TYPES, MealLogRequest, MealType, STATUS_LABEL
} from '../core/models/nutrition.model';

// UC4.4 Log Meal and View Calorie Balance (includes UC4.5 allergen and diet check)
@Component({
  selector: 'app-meal-log',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="flex items-center justify-between mb-6">
      <h1 class="text-2xl font-bold text-slate-800">Meal Log</h1>
      <input type="date" [(ngModel)]="date" (ngModelChange)="clearWarning(); loadDay()" class="px-3 py-2 border border-slate-300 rounded-lg">
    </div>
    @if (message) { <div class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <!-- Calorie balance. The status uses the same rule as the Summary page. -->
    @if (day) {
      <div class="grid grid-cols-4 gap-4 mb-6">
        <div class="rounded-xl p-4" [class]="cardColor(statusOf('Calories'))">
          <div class="flex justify-between items-center">
            <p class="text-sm">{{ day.caloriesRemaining >= 0 ? 'Calories left' : 'Over target by' }}</p>
            <span class="px-2 py-0.5 rounded text-xs font-medium bg-white/70">{{ label(statusOf('Calories')) }}</span>
          </div>
          <p class="text-2xl font-bold">{{ abs(day.caloriesRemaining) }} <span class="text-sm font-normal">kcal</span></p>
          <p class="text-xs text-slate-500">{{ day.eaten.calories }} of {{ day.target.calories }} kcal eaten{{ statusOf('Calories') === 'ON_TRACK' && day.caloriesRemaining !== 0 ? ', within the 10% limit' : '' }}</p>
        </div>
        @for (m of macroCards(); track m.label) {
          <div class="bg-white border border-slate-200 rounded-xl p-4">
            <div class="flex justify-between items-center">
              <p class="text-sm text-slate-600">{{ m.label }}</p>
              <span class="px-2 py-0.5 rounded text-xs font-medium" [class]="badge(statusOf(m.label))">{{ label(statusOf(m.label)) }}</span>
            </div>
            <p class="text-xl font-bold text-slate-800">{{ m.eaten }} <span class="text-sm font-normal text-slate-500">/ {{ m.target }} g</span></p>
            <div class="h-2 bg-slate-100 rounded mt-2"><div class="h-2 rounded" [class]="barColor(statusOf(m.label))" [style.width.%]="pct(m.eaten, m.target)"></div></div>
          </div>
        }
      </div>
    }

    <!-- Add a meal -->
    <div class="bg-white rounded-xl border border-slate-200 p-6 mb-6">
      <h2 class="font-semibold text-slate-800 mb-4">Add a meal</h2>
      <div class="grid grid-cols-6 gap-4 items-end">
        <label class="text-sm">Search food
          <input [(ngModel)]="search" (ngModelChange)="filterFoods()" placeholder="e.g. rice" class="input">
        </label>
        <label class="text-sm col-span-3">Food
          <select [(ngModel)]="foodId" (ngModelChange)="clearWarning()" class="input">
            @for (f of shownFoods; track f.id) { <option [ngValue]="f.id">{{ f.name }} ({{ f.calories }} kcal / {{ f.servingSize }} {{ f.servingUnit }})</option> }
          </select>
        </label>
        <label class="text-sm">Servings<input type="number" step="0.5" min="0.5" [(ngModel)]="servings" (ngModelChange)="clearWarning()" class="input"></label>
        <label class="text-sm">Meal
          <select [(ngModel)]="mealType" (ngModelChange)="clearWarning()" class="input">
            @for (m of mealTypes; track m) { <option [value]="m">{{ m }}</option> }
          </select>
        </label>
      </div>
      @if (search && !shownFoods.length) { <p class="text-sm text-slate-500 mt-2">No food found</p> }
      <button (click)="log(false)" [disabled]="!foodId" class="mt-4 px-4 py-2 bg-emerald-600 text-white rounded-lg disabled:opacity-50">Log meal</button>

      <!-- UC4.5 warning: the member must confirm. It is cleared as soon as anything above changes. -->
      @if (warnings.length) {
        <div class="mt-4 p-4 rounded-lg bg-amber-50 border border-amber-200">
          <p class="font-medium text-amber-800 mb-2"><i class="fas fa-exclamation-triangle mr-2"></i>Warning</p>
          <ul class="list-disc ml-6 text-sm text-amber-800">@for (w of warnings; track w) { <li>{{ w }}</li> }</ul>
          <div class="flex gap-3 mt-3">
            <button (click)="log(true)" class="px-3 py-1 bg-amber-600 text-white rounded-lg text-sm">Log anyway</button>
            <button (click)="clearWarning()" class="px-3 py-1 bg-white border rounded-lg text-sm">Cancel</button>
          </div>
        </div>
      }
    </div>

    <!-- Meals of the day -->
    <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-slate-600 text-left">
          <tr><th class="p-3">Meal</th><th>Food</th><th>Servings</th><th>kcal</th><th>P / C / F (g)</th><th></th></tr>
        </thead>
        <tbody>
          @for (m of day?.meals || []; track m.id) {
            <tr class="border-t border-slate-100">
              <td class="p-3">{{ m.mealType }}</td><td>{{ m.food.name }}</td><td>{{ m.servings }}</td>
              <td>{{ m.calories }}</td><td>{{ m.protein }} / {{ m.carbs }} / {{ m.fat }}</td>
              <td class="pr-3 text-right"><button (click)="remove(m.id)" class="text-red-600 hover:underline">Delete</button></td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="p-6 text-center text-slate-500">No meals logged on this day</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: [`.input { @apply w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg; }`]
})
export class MealLogComponent implements OnInit {
  date = today();
  day: DaySummary | null = null;
  foods: Food[] = [];
  shownFoods: Food[] = [];
  search = '';
  foodId: number | null = null;
  servings = 1;
  mealType: MealType = 'BREAKFAST';
  mealTypes = MEAL_TYPES;
  warnings: string[] = [];
  pending: MealLogRequest | null = null;   // the exact meal the warning is about
  message = '';

  constructor(private nutrition: NutritionService) {}

  ngOnInit() {
    this.nutrition.getFoods().subscribe(f => { this.foods = f; this.filterFoods(); });
    this.loadDay();
  }

  loadDay() {
    this.nutrition.getDay(this.date).subscribe({
      next: d => this.day = d,
      error: err => this.message = errorText(err)
    });
  }

  // UC4.4 step: search for the food, then pick it from the shorter list
  filterFoods() {
    const word = this.search.trim().toLowerCase();
    this.shownFoods = this.foods.filter(f => f.name.toLowerCase().includes(word));
    if (!this.shownFoods.some(f => f.id === this.foodId)) {
      this.foodId = this.shownFoods.length ? this.shownFoods[0].id! : null;
    }
    this.clearWarning();
  }

  // A warning belongs to one food, amount, meal and date. Changing any of them removes it.
  clearWarning() {
    this.warnings = [];
    this.pending = null;
  }

  log(confirmed: boolean) {
    // "Log anyway" saves exactly the meal that was warned about
    const request: MealLogRequest = confirmed && this.pending
      ? { ...this.pending, confirmed: true }
      : { foodId: this.foodId!, servings: this.servings, mealType: this.mealType, date: this.date, confirmed: false };
    this.nutrition.logMeal(request).subscribe({
      next: res => {
        if (res.logged) {
          this.clearWarning();
          this.message = '';
          this.loadDay();
        } else {
          this.warnings = res.warnings;
          this.pending = request;
        }
      },
      error: err => this.message = errorText(err)
    });
  }

  remove(id: number) {
    this.nutrition.deleteMeal(id).subscribe(() => this.loadDay());
  }

  statusOf(nutrient: string): MacroGap['status'] | undefined {
    return this.day?.status?.find(s => s.nutrient === nutrient)?.status;
  }

  label(status?: string) { return status ? STATUS_LABEL[status] : ''; }

  badge(status?: string) {
    return status === 'ON_TRACK' ? 'bg-emerald-100 text-emerald-700'
         : status === 'OVER' ? 'bg-red-100 text-red-700' : 'bg-amber-100 text-amber-700';
  }

  // Same bar colours as the Summary page
  barColor(status?: string) {
    return status === 'ON_TRACK' ? 'bg-emerald-500' : status === 'OVER' ? 'bg-red-500' : 'bg-amber-400';
  }

  cardColor(status?: string) {
    return status === 'OVER' ? 'bg-red-50 text-red-700'
         : status === 'ON_TRACK' ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-800';
  }

  abs(n: number) { return Math.abs(n); }

  macroCards() {
    const d = this.day!;
    return [
      { label: 'Protein', eaten: d.eaten.protein, target: d.target.protein },
      { label: 'Carbs', eaten: d.eaten.carbs, target: d.target.carbs },
      { label: 'Fat', eaten: d.eaten.fat, target: d.target.fat }
    ];
  }

  pct(eaten: number, target: number) {
    return target > 0 ? Math.min(100, eaten * 100 / target) : 0;
  }
}
