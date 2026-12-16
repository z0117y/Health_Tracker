import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NutritionService, errorText, today } from '../core/services/nutrition.service';
import { DaySummary, Food, MEAL_TYPES, MealLogRequest, MealType } from '../core/models/nutrition.model';

// UC4.4 Log Meal and View Calorie Balance (includes UC4.5 allergen and diet check)
@Component({
  selector: 'app-meal-log',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="flex items-center justify-between mb-6">
      <h1 class="text-2xl font-bold text-slate-800">Meal Log</h1>
      <input type="date" [(ngModel)]="date" (change)="loadDay()" class="px-3 py-2 border border-slate-300 rounded-lg">
    </div>
    @if (message) { <div class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <!-- Calorie balance -->
    @if (day) {
      <div class="grid grid-cols-4 gap-4 mb-6">
        <div class="bg-emerald-50 rounded-xl p-4">
          <p class="text-sm text-emerald-700">Calories left</p>
          <p class="text-2xl font-bold" [class.text-red-600]="day.caloriesRemaining < 0">{{ day.caloriesRemaining }}</p>
          <p class="text-xs text-slate-500">{{ day.eaten.calories }} of {{ day.target.calories }} kcal eaten</p>
        </div>
        @for (m of macroCards(); track m.label) {
          <div class="bg-white border border-slate-200 rounded-xl p-4">
            <p class="text-sm text-slate-600">{{ m.label }}</p>
            <p class="text-xl font-bold text-slate-800">{{ m.eaten }} <span class="text-sm font-normal text-slate-500">/ {{ m.target }} g</span></p>
            <div class="h-2 bg-slate-100 rounded mt-2"><div class="h-2 bg-emerald-500 rounded" [style.width.%]="pct(m.eaten, m.target)"></div></div>
          </div>
        }
      </div>
    }

    <!-- Add a meal -->
    <div class="bg-white rounded-xl border border-slate-200 p-6 mb-6">
      <h2 class="font-semibold text-slate-800 mb-4">Add a meal</h2>
      <div class="grid grid-cols-4 gap-4 items-end">
        <label class="col-span-2 text-sm">Food
          <select [(ngModel)]="foodId" class="input">
            @for (f of foods; track f.id) { <option [ngValue]="f.id">{{ f.name }} ({{ f.calories }} kcal / {{ f.servingSize }} {{ f.servingUnit }})</option> }
          </select>
        </label>
        <label class="text-sm">Servings<input type="number" step="0.5" min="0.5" [(ngModel)]="servings" class="input"></label>
        <label class="text-sm">Meal
          <select [(ngModel)]="mealType" class="input">
            @for (m of mealTypes; track m) { <option [value]="m">{{ m }}</option> }
          </select>
        </label>
      </div>
      <button (click)="log(false)" [disabled]="!foodId" class="mt-4 px-4 py-2 bg-emerald-600 text-white rounded-lg disabled:opacity-50">Log meal</button>

      <!-- UC4.5 warning: the member must confirm -->
      @if (warnings.length) {
        <div class="mt-4 p-4 rounded-lg bg-amber-50 border border-amber-200">
          <p class="font-medium text-amber-800 mb-2"><i class="fas fa-exclamation-triangle mr-2"></i>Warning</p>
          <ul class="list-disc ml-6 text-sm text-amber-800">@for (w of warnings; track w) { <li>{{ w }}</li> }</ul>
          <div class="flex gap-3 mt-3">
            <button (click)="log(true)" class="px-3 py-1 bg-amber-600 text-white rounded-lg text-sm">Log anyway</button>
            <button (click)="warnings = []" class="px-3 py-1 bg-white border rounded-lg text-sm">Cancel</button>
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
  foodId: number | null = null;
  servings = 1;
  mealType: MealType = 'BREAKFAST';
  mealTypes = MEAL_TYPES;
  warnings: string[] = [];
  message = '';

  constructor(private nutrition: NutritionService) {}

  ngOnInit() {
    this.nutrition.getFoods().subscribe(f => this.foods = f);
    this.loadDay();
  }

  loadDay() {
    this.nutrition.getDay(this.date).subscribe({
      next: d => this.day = d,
      error: err => this.message = errorText(err)
    });
  }

  log(confirmed: boolean) {
    const request: MealLogRequest = {
      foodId: this.foodId!, servings: this.servings, mealType: this.mealType, date: this.date, confirmed
    };
    this.nutrition.logMeal(request).subscribe({
      next: res => {
        this.warnings = res.logged ? [] : res.warnings;
        if (res.logged) { this.message = ''; this.loadDay(); }
      },
      error: err => this.message = errorText(err)
    });
  }

  remove(id: number) {
    this.nutrition.deleteMeal(id).subscribe(() => this.loadDay());
  }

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
