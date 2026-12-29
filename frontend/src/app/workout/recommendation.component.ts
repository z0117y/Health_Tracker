import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { errorText } from '../core/services/nutrition.service';
import { WorkoutApiService } from '../core/services/workout.service';
import { FitnessGoal, GOALS, label, Recommendation } from '../core/models/workout.model';

// UC3.7 Get Workout Recommendation
@Component({
  selector: 'app-recommendation',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-2">Recommendation</h1>
    <p class="text-slate-600 mb-6 text-sm">Suggests what to train today from the starter routines and your own.
      A muscle group needs at least 2 days between workouts.</p>
    @if (message) { <div role="alert" class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <div class="flex gap-4 items-end mb-6">
      <label class="text-sm">My goal
        <select [(ngModel)]="goal" (ngModelChange)="result = null" [disabled]="busy" class="block mt-1 px-3 py-2 border border-slate-300 rounded-lg bg-white">
          @for (g of goals; track g) { <option [value]="g">{{ label(g) }}</option> }
        </select></label>
      <button (click)="load()" [disabled]="busy" class="px-4 py-2 bg-orange-600 text-white rounded-lg hover:bg-orange-700 disabled:opacity-50">Get recommendation</button>
    </div>

    @if (result; as r) {
      @if (r.restDay) {
        <div class="p-5 rounded-xl bg-indigo-50 text-indigo-800"><i class="fas fa-bed mr-2"></i>{{ r.message }}</div>
      } @else if (!r.days.length) {
        <div class="p-5 rounded-xl bg-slate-100 text-slate-700">{{ r.message }}</div>
      }
      <div class="grid grid-cols-3 gap-4">
        @for (d of r.days; track d.routineId) {
          <div class="bg-white rounded-xl border border-slate-200 p-5">
            <p class="text-sm font-medium text-orange-700">{{ label(d.difficulty) }}</p>
            <p class="text-lg font-semibold text-slate-800">{{ d.routineName }}</p>
            <p class="text-sm text-slate-600">{{ label(d.day) }} workout</p>
            <p class="text-sm text-slate-700 mt-2"><i class="fas fa-check text-emerald-600 mr-1"></i>{{ d.reason }}</p>
            <a routerLink="/workout/log" [queryParams]="{ routineId: d.routineId, day: d.day }"
               class="inline-block mt-4 px-4 py-2 bg-orange-600 text-white rounded-lg text-sm hover:bg-orange-700">Start this workout</a>
          </div>
        }
      </div>
    }
  `
})
export class RecommendationComponent {
  goals = GOALS;
  goal: FitnessGoal = 'BUILD_MUSCLE';
  result: Recommendation | null = null;
  message = '';
  busy = false;
  label = label;

  constructor(private workout: WorkoutApiService) {}

  load() {
    this.busy = true;
    this.message = '';
    this.result = null;
    this.workout.getRecommendation(this.goal).subscribe({
      next: r => { this.result = r; this.busy = false; },
      error: err => { this.message = errorText(err); this.busy = false; }
    });
  }
}
