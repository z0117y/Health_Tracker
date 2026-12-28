import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import { CommonModule } from '@angular/common';
import { NutritionService, errorText, today } from '../core/services/nutrition.service';
import { MealPlan, PlannedMeal } from '../core/models/nutrition.model';

// UC4.6 Generate Rule-Based Meal Plan (25 / 35 / 30 / 10 split, only safe foods)
@Component({
  selector: 'app-meal-plan',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="flex items-center justify-between mb-2">
      <h1 class="text-2xl font-bold text-slate-800">Meal Plan</h1>
      <button (click)="load()" class="px-4 py-2 bg-emerald-600 text-white rounded-lg"><i class="fas fa-sync mr-2"></i>Generate</button>
    </div>
    <p class="text-slate-600 mb-6 text-sm">Breakfast 25%, lunch 35%, dinner 30% and snack 10% of your daily calories and protein,
      using only foods that match your allergies and diet type. Each meal has one or two foods.</p>
    @if (message) { <div class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

    @if (plan) {
      <div class="grid grid-cols-2 gap-4 mb-6">
        @for (m of plan.meals; track m.mealType) {
          <div class="bg-white rounded-xl border border-slate-200 p-5">
            <div class="flex justify-between">
              <p class="text-sm font-medium text-emerald-700">{{ m.mealType }}</p>
              <p class="text-xs text-slate-500">budget {{ m.calorieBudget }} kcal, {{ m.proteinBudget }} g protein</p>
            </div>
            @for (i of m.items; track i.foodId) {
              <p class="text-lg font-semibold text-slate-800 mt-1">{{ i.foodName }} x {{ i.servings }}</p>
            }
            <p class="text-sm text-slate-600">{{ m.macros.calories }} kcal, P {{ m.macros.protein }}g, C {{ m.macros.carbs }}g, F {{ m.macros.fat }}g</p>
            <button (click)="addToLog(m)" class="mt-3 text-sm text-emerald-700 hover:underline"><i class="fas fa-plus mr-1"></i>@if (m.items.length > 1) { Add both foods to today's log } @else { Add to today's log }</button>
          </div>
        } @empty {
          <p class="text-slate-500">No safe foods found for your profile.</p>
        }
      </div>
      <div class="bg-slate-800 text-white rounded-xl p-5">
        Total: <b>{{ plan.total.calories }}</b> of {{ plan.targetCalories }} kcal,
        protein <b>{{ plan.total.protein }}</b> of {{ plan.targetProtein }} g, carbs {{ plan.total.carbs }}g, fat {{ plan.total.fat }}g
      </div>
    }
  `
})
export class MealPlanComponent implements OnInit {
  plan: MealPlan | null = null;
  message = '';
  ok = false;

  constructor(private nutrition: NutritionService) {}

  ngOnInit() { this.load(); }

  load() {
    this.nutrition.getMealPlan().subscribe({
      next: p => this.plan = p,
      error: err => { this.message = errorText(err); this.ok = false; }
    });
  }

  addToLog(m: PlannedMeal) {
    // Planned foods already passed the allergen check, so confirmed = true is safe here
    forkJoin(m.items.map(i => this.nutrition.logMeal(
      { foodId: i.foodId, servings: i.servings, mealType: m.mealType, date: today(), confirmed: true })))
      .subscribe({
        next: () => {
          this.message = `${m.items.map(i => i.foodName).join(' and ')} added to today's log`;
          this.ok = true;
        },
        error: err => { this.message = errorText(err); this.ok = false; }
      });
  }
}
