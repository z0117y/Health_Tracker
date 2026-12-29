import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { errorText } from '../core/services/nutrition.service';
import { WorkoutApiService } from '../core/services/workout.service';
import { DIFFICULTIES, EQUIPMENT, Exercise, ExerciseFilter, label, MUSCLE_GROUPS } from '../core/models/workout.model';

// UC3.1 Search and Filter Exercises
@Component({
  selector: 'app-exercises',
  standalone: true,
  imports: [FormsModule],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Exercises</h1>
    @if (message) { <div role="alert" class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <form (ngSubmit)="load()" class="bg-white rounded-xl border border-slate-200 p-5 mb-6">
      <div class="grid grid-cols-3 gap-4">
        <label class="text-sm">Name<input name="name" [(ngModel)]="filter.name" placeholder="e.g. squat" class="input"></label>
        <label class="text-sm">Muscle group
          <select name="muscle" [(ngModel)]="filter.muscle" class="input">
            <option value="">All</option>
            @for (m of muscles; track m) { <option [value]="m">{{ label(m) }}</option> }
          </select></label>
        <label class="text-sm">Difficulty
          <select name="difficulty" [(ngModel)]="filter.difficulty" class="input">
            <option value="">All</option>
            @for (d of difficulties; track d) { <option [value]="d">{{ label(d) }}</option> }
          </select></label>
        <label class="text-sm">Equipment
          <select name="equipment" [(ngModel)]="filter.equipment" class="input">
            <option value="">All</option>
            @for (e of equipment; track e) { <option [value]="e">{{ label(e) }}</option> }
          </select></label>
        <label class="text-sm">Lowest MET<input type="number" name="minMet" step="0.1" [(ngModel)]="filter.minMet" class="input"></label>
        <label class="text-sm">Highest MET<input type="number" name="maxMet" step="0.1" [(ngModel)]="filter.maxMet" class="input"></label>
      </div>
      <div class="flex items-center gap-3 mt-4">
        <button type="submit" [disabled]="busy" class="px-4 py-2 bg-orange-600 text-white rounded-lg hover:bg-orange-700 disabled:opacity-50">Search</button>
        <button type="button" (click)="reset()" [disabled]="busy" class="px-4 py-2 bg-slate-100 rounded-lg">Clear filters</button>
        <span class="text-sm text-slate-500">MET is the energy cost of an exercise. A higher MET burns more calories.</span>
      </div>
    </form>

    <div class="bg-white rounded-xl border border-slate-200 overflow-x-auto">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-slate-600 text-left">
          <tr><th class="p-3">Exercise</th><th>Muscle group</th><th>Difficulty</th><th>Equipment</th><th>MET</th></tr>
        </thead>
        <tbody>
          @for (e of exercises; track e.id) {
            <tr class="border-t border-slate-100">
              <td class="p-3 font-medium text-slate-800">{{ e.name }}</td>
              <td>{{ label(e.muscleGroup) }}</td><td>{{ label(e.difficulty) }}</td><td>{{ label(e.equipment) }}</td><td>{{ e.met }}</td>
            </tr>
          } @empty {
            @if (!busy && !message) {
              <tr><td colspan="5" class="p-6 text-center text-slate-500">No exercise found</td></tr>
            }
          }
        </tbody>
      </table>
    </div>
  `,
  styles: [`.input { @apply block w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg bg-white; }`]
})
export class ExercisesComponent implements OnInit {
  filter = this.emptyFilter();
  exercises: Exercise[] = [];
  muscles = MUSCLE_GROUPS;
  difficulties = DIFFICULTIES;
  equipment = EQUIPMENT;
  label = label;
  message = '';
  busy = false;

  constructor(private workout: WorkoutApiService) {}

  ngOnInit() { this.load(); }

  load() {
    this.busy = true;
    this.message = '';
    this.workout.getExercises(this.filter).subscribe({
      next: list => { this.exercises = list; this.busy = false; },
      error: err => { this.exercises = []; this.message = errorText(err); this.busy = false; }
    });
  }

  reset() {
    this.filter = this.emptyFilter();
    this.load();
  }

  private emptyFilter(): ExerciseFilter {
    return { name: '', muscle: '', difficulty: '', equipment: '', minMet: null, maxMet: null };
  }
}
