import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NutritionService, errorText } from '../core/services/nutrition.service';
import { AuthService } from '../core/services/auth.service';
import { ALLERGENS, Food, Macros, MEAL_TYPES } from '../core/models/nutrition.model';

// UC4.1 Manage Food Catalogue (Admin) + UC4.2 Search Food and Scale Servings
@Component({
  selector: 'app-food-catalogue',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="flex items-center justify-between mb-6">
      <h1 class="text-2xl font-bold text-slate-800">Food Catalogue</h1>
      @if (isAdmin) {
        <button (click)="startAdd()" class="px-4 py-2 bg-emerald-600 text-white rounded-lg hover:bg-emerald-700">
          <i class="fas fa-plus mr-2"></i>Add Food
        </button>
      }
    </div>

    @if (message) { <div class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <!-- Admin form to add or edit a food -->
    @if (editing) {
      <div class="bg-white rounded-xl border border-slate-200 p-6 mb-6">
        <h2 class="font-semibold text-slate-800 mb-4">{{ editing.id ? 'Edit' : 'Add' }} food</h2>
        <div class="grid grid-cols-4 gap-4">
          <label class="col-span-2 text-sm">Name<input [(ngModel)]="editing.name" class="input"></label>
          <label class="text-sm">Serving size<input type="number" [(ngModel)]="editing.servingSize" class="input"></label>
          <label class="text-sm">Unit<input [(ngModel)]="editing.servingUnit" class="input" placeholder="g, ml, plate"></label>
          <label class="text-sm">Calories (kcal)<input type="number" [(ngModel)]="editing.calories" class="input"></label>
          <label class="text-sm">Protein (g)<input type="number" [(ngModel)]="editing.protein" class="input"></label>
          <label class="text-sm">Carbs (g)<input type="number" [(ngModel)]="editing.carbs" class="input"></label>
          <label class="text-sm">Fat (g)<input type="number" [(ngModel)]="editing.fat" class="input"></label>
          <label class="text-sm">Meal
            <select [(ngModel)]="editing.category" class="input">
              @for (m of mealTypes; track m) { <option [value]="m">{{ m }}</option> }
            </select>
          </label>
          <label class="text-sm flex items-center gap-2 mt-6"><input type="checkbox" [(ngModel)]="editing.halal">Halal</label>
          <label class="text-sm flex items-center gap-2 mt-6"><input type="checkbox" [(ngModel)]="editing.vegetarian">Vegetarian</label>
        </div>
        <p class="text-sm mt-4 mb-2">Allergens</p>
        <div class="flex flex-wrap gap-3">
          @for (a of allergens; track a) {
            <label class="text-sm flex items-center gap-1">
              <input type="checkbox" [checked]="hasAllergen(a)" (change)="toggleAllergen(a)">{{ a }}
            </label>
          }
        </div>
        <div class="flex gap-3 mt-6">
          <button (click)="save()" class="px-4 py-2 bg-emerald-600 text-white rounded-lg">Save</button>
          <button (click)="editing = null" class="px-4 py-2 bg-slate-100 rounded-lg">Cancel</button>
        </div>
      </div>
    }

    <!-- Search -->
    <div class="flex gap-3 mb-4">
      <input [(ngModel)]="search" (keyup.enter)="load()" placeholder="Search food, e.g. rice" class="input max-w-sm">
      <button (click)="load()" class="px-4 py-2 bg-slate-800 text-white rounded-lg">Search</button>
    </div>

    <div class="bg-white rounded-xl border border-slate-200 overflow-x-auto">
      <table class="w-full text-sm whitespace-nowrap">
        <thead class="bg-slate-50 text-slate-600 text-left">
          <tr><th class="p-3">Food</th><th>Serving</th><th>kcal</th><th class="pr-3">P / C / F (g)</th><th class="pr-3">Allergens</th><th class="pr-3">Diet</th><th class="pr-3">Meal</th><th></th></tr>
        </thead>
        <tbody>
          @for (f of foods; track f.id) {
            <tr class="border-t border-slate-100 align-top">
              <td class="p-3 font-medium text-slate-800">{{ f.name }}</td>
              <td class="py-3 pr-3">{{ f.servingSize }} {{ f.servingUnit }}</td>
              <td class="py-3 pr-3">{{ f.calories }}</td>
              <td class="py-3 pr-3">{{ f.protein }} / {{ f.carbs }} / {{ f.fat }}</td>
              <td class="py-3 text-amber-700">{{ f.allergens || '-' }}</td>
              <td class="py-3 pr-3">{{ f.halal ? 'Halal' : '' }} {{ f.vegetarian ? 'Veg' : '' }}</td>
              <td class="py-3 pr-3">{{ f.category }}</td>
              <td class="py-3 pr-3">
                <!-- UC4.2 scale servings -->
                <div class="flex items-center gap-2">
                  <input type="number" step="0.5" min="0.5" [(ngModel)]="servings[f.id!]" class="input !w-20" placeholder="1.5">
                  <button (click)="scale(f)" class="text-emerald-700 hover:underline">Scale</button>
                  @if (isAdmin) {
                    <button (click)="startEdit(f)" class="text-indigo-600 hover:underline">Edit</button>
                    <button (click)="remove(f)" class="text-red-600 hover:underline">Delete</button>
                  }
                </div>
                @if (scaled[f.id!]; as s) {
                  <div class="text-xs text-slate-500 mt-1">{{ s.calories }} kcal, P {{ s.protein }}g, C {{ s.carbs }}g, F {{ s.fat }}g</div>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="8" class="p-6 text-center text-slate-500">No food found</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: [`.input { @apply w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg; }`]
})
export class FoodCatalogueComponent implements OnInit {
  foods: Food[] = [];
  search = '';
  message = '';
  editing: Food | null = null;
  servings: Record<number, number> = {};
  scaled: Record<number, Macros> = {};
  mealTypes = MEAL_TYPES;
  allergens = ALLERGENS;
  isAdmin = false;

  constructor(private nutrition: NutritionService, auth: AuthService) {
    this.isAdmin = auth.isAdmin();
  }

  ngOnInit() { this.load(); }

  load() {
    this.nutrition.getFoods(this.search).subscribe({
      next: foods => this.foods = foods,
      error: err => this.message = errorText(err)
    });
  }

  scale(f: Food) {
    this.nutrition.scaleFood(f.id!, this.servings[f.id!] || 1).subscribe({
      next: m => this.scaled[f.id!] = m,
      error: err => this.message = errorText(err)
    });
  }

  startAdd() {
    this.editing = { name: '', servingSize: 100, servingUnit: 'g', calories: 0, protein: 0, carbs: 0, fat: 0,
                     allergens: '', halal: true, vegetarian: false, category: 'LUNCH' };
  }

  startEdit(f: Food) { this.editing = { ...f }; }

  hasAllergen(a: string) {
    return (this.editing?.allergens || '').split(',').includes(a);
  }

  toggleAllergen(a: string) {
    const list = (this.editing!.allergens || '').split(',').filter(x => x);
    const next = list.includes(a) ? list.filter(x => x !== a) : [...list, a];
    this.editing!.allergens = next.join(',');
  }

  save() {
    const food = this.editing!;
    const request = food.id ? this.nutrition.updateFood(food.id, food) : this.nutrition.createFood(food);
    request.subscribe({
      next: () => { this.editing = null; this.message = ''; this.load(); },
      error: err => this.message = errorText(err)
    });
  }

  remove(f: Food) {
    if (!confirm(`Delete ${f.name}?`)) return;
    this.nutrition.deleteFood(f.id!).subscribe({
      next: () => this.load(),
      error: err => this.message = errorText(err)
    });
  }
}
