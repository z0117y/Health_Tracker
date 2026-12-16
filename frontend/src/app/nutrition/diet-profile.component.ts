import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NutritionService, errorText } from '../core/services/nutrition.service';
import { ALLERGENS, DietProfile } from '../core/models/nutrition.model';

// UC4.3 Set Diet Profile: allergies, diet type, daily calorie and macro targets
@Component({
  selector: 'app-diet-profile',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Diet Profile</h1>
    @if (message) { <div class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

    @if (profile) {
      <div class="bg-white rounded-xl border border-slate-200 p-6 max-w-2xl">
        <h2 class="font-semibold text-slate-800 mb-2">Diet type</h2>
        <div class="flex gap-6 mb-6">
          @for (d of dietTypes; track d) {
            <label class="flex items-center gap-2 text-sm"><input type="radio" name="diet" [value]="d" [(ngModel)]="profile.dietType">{{ d }}</label>
          }
        </div>

        <h2 class="font-semibold text-slate-800 mb-2">Allergies</h2>
        <div class="flex flex-wrap gap-4 mb-6">
          @for (a of allergens; track a) {
            <label class="flex items-center gap-2 text-sm">
              <input type="checkbox" [checked]="hasAllergy(a)" (change)="toggleAllergy(a)">{{ a }}
            </label>
          }
        </div>

        <h2 class="font-semibold text-slate-800 mb-2">Daily targets</h2>
        <div class="grid grid-cols-2 gap-4">
          <label class="text-sm">Calories (kcal)<input type="number" [(ngModel)]="profile.targetCalories" class="input"></label>
          <label class="text-sm">Protein (g)<input type="number" [(ngModel)]="profile.targetProtein" class="input"></label>
          <label class="text-sm">Carbs (g)<input type="number" [(ngModel)]="profile.targetCarbs" class="input"></label>
          <label class="text-sm">Fat (g)<input type="number" [(ngModel)]="profile.targetFat" class="input"></label>
        </div>

        <button (click)="save()" class="mt-6 px-4 py-2 bg-emerald-600 text-white rounded-lg hover:bg-emerald-700">Save profile</button>
      </div>
    }
  `,
  styles: [`.input { @apply w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg; }`]
})
export class DietProfileComponent implements OnInit {
  profile: DietProfile | null = null;
  dietTypes = ['NONE', 'HALAL', 'VEGETARIAN'];
  allergens = ALLERGENS;
  message = '';
  ok = false;

  constructor(private nutrition: NutritionService) {}

  ngOnInit() {
    this.nutrition.getProfile().subscribe({
      next: p => this.profile = p,
      error: err => this.show(errorText(err), false)
    });
  }

  hasAllergy(a: string) {
    return (this.profile?.allergies || '').split(',').includes(a);
  }

  toggleAllergy(a: string) {
    const list = (this.profile!.allergies || '').split(',').filter(x => x);
    this.profile!.allergies = (list.includes(a) ? list.filter(x => x !== a) : [...list, a]).join(',');
  }

  save() {
    this.nutrition.saveProfile(this.profile!).subscribe({
      next: p => { this.profile = p; this.show('Profile saved', true); },
      error: err => this.show(errorText(err), false)
    });
  }

  private show(text: string, ok: boolean) { this.message = text; this.ok = ok; }
}
