import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { forkJoin } from 'rxjs';
import { errorText, today } from '../core/services/nutrition.service';
import { ProfileService } from '../core/services/profile.service';
import { WorkoutApiService } from '../core/services/workout.service';
import {
  byDay, Day, Exercise, label, Routine, SessionEntry, SessionEntryRequest, unitOf, WorkoutSession
} from '../core/models/workout.model';

// One row of the form. key gives each row its own input names.
interface EntryRow {
  key: number;
  exerciseId: number | null;
  sets: number | null;
  reps: number | null;
  weightKg: number | null;
  minutes: number | null;
}

// UC3.5 Log Workout Session
@Component({
  selector: 'app-log-session',
  standalone: true,
  imports: [DatePipe, FormsModule],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Log Session</h1>
    @if (message) { <div role="status" class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

    <!-- The session that was just saved -->
    @if (saved; as s) {
      <div class="mb-6 p-5 rounded-xl bg-orange-50 border border-orange-200">
        <p class="text-lg font-semibold text-orange-800">{{ s.totalCalories }} kcal burned</p>
        @for (e of s.entries; track e.id) {
          <p class="text-sm text-slate-700 mt-1">{{ e.exercise.name }}: {{ entryText(e) }}, {{ e.calories }} kcal
            @if (e.newRecord) { <span class="badge"><i class="fas fa-trophy mr-1"></i>New record</span> }
          </p>
        }
      </div>
    }

    <form #sessionForm="ngForm" (ngSubmit)="save()" class="bg-white rounded-xl border border-slate-200 p-6 mb-6">
      <fieldset [disabled]="busy">
        <!-- Optional: fill the rows from one training day of a routine -->
        <div class="flex flex-wrap gap-4 items-end pb-4 mb-4 border-b border-slate-200">
          <label class="text-sm">Fill from a routine (optional)
            <select name="routine" [(ngModel)]="routine" (ngModelChange)="chooseRoutine()" class="input">
              <option [ngValue]="null">None</option>
              @if (myRoutines.length) {
                <optgroup label="My routines">
                  @for (r of myRoutines; track r.id) { <option [ngValue]="r">{{ r.name }}</option> }
                </optgroup>
              }
              <optgroup label="Starter routines">
                @for (r of starterRoutines; track r.id) { <option [ngValue]="r">{{ r.name }}</option> }
              </optgroup>
            </select></label>
          @if (routine) {
            <label class="text-sm">Training day
              <select name="day" [(ngModel)]="day" class="input">
                @for (d of byDay(routine); track d.day) { <option [value]="d.day">{{ label(d.day) }}</option> }
              </select></label>
            <button type="button" (click)="fillRows()" class="px-4 py-2 bg-slate-800 text-white rounded-lg">Fill rows</button>
          }
        </div>

        <div class="flex flex-wrap gap-4">
          <label class="text-sm">Date<input type="date" name="date" [(ngModel)]="date" required [max]="maxDate" class="input"></label>
          <label class="text-sm">Body weight (kg)
            <input type="number" name="bodyWeight" [(ngModel)]="bodyWeightKg" min="30" max="300" step="0.1" class="input w-36"></label>
          <label class="text-sm">Routine name (optional)<input name="routineName" [(ngModel)]="routineName" maxlength="100" class="input"></label>
        </div>
        @if (noProfileWeight) {
          <p class="text-sm text-slate-500 mt-2">Your profile has no weight yet, so type your body weight here. It is used for the calories.</p>
        }

        @for (row of rows; track row.key) {
          <div class="grid grid-cols-12 gap-3 items-end mt-3">
            <label class="text-sm col-span-4">Exercise
              <select name="exercise{{ row.key }}" [(ngModel)]="row.exerciseId" required class="input w-full">
                @for (e of exercises; track e.id) { <option [ngValue]="e.id">{{ e.name }}</option> }
              </select></label>
            <!-- Cardio only needs minutes. Bodyweight exercises need no weight. -->
            <div class="col-span-2">
              @if (unit(row) !== 'minutes') {
                <label class="text-sm">Sets<input type="number" name="sets{{ row.key }}" [(ngModel)]="row.sets" required min="1" max="20" pattern="[0-9]+" class="input w-full"></label>
              }
            </div>
            <div class="col-span-2">
              @if (unit(row) !== 'minutes') {
                <label class="text-sm">Reps<input type="number" name="reps{{ row.key }}" [(ngModel)]="row.reps" required min="1" max="100" pattern="[0-9]+" class="input w-full"></label>
              }
            </div>
            <div class="col-span-2">
              @if (unit(row) === 'kg') {
                <label class="text-sm">Weight (kg)<input type="number" name="weight{{ row.key }}" [(ngModel)]="row.weightKg" required min="0" max="500" step="0.5" class="input w-full"></label>
              }
            </div>
            <label class="text-sm">Minutes<input type="number" name="minutes{{ row.key }}" [(ngModel)]="row.minutes" required min="1" max="300" pattern="[0-9]+" class="input w-full"></label>
            <button type="button" (click)="removeRow(row)" aria-label="Remove exercise" class="py-2 text-sm text-red-600 hover:underline">Remove</button>
          </div>
        } @empty {
          <p class="text-sm text-slate-500 mt-4">Add at least one exercise.</p>
        }
        <button type="button" (click)="addRow()" class="mt-3 text-sm text-orange-700 hover:underline"><i class="fas fa-plus mr-1"></i>Add exercise</button>

        <div class="flex items-center gap-4 mt-6">
          <button type="submit" [disabled]="sessionForm.invalid || !rows.length || busy"
                  class="px-4 py-2 bg-orange-600 text-white rounded-lg hover:bg-orange-700 disabled:opacity-50">{{ busy ? 'Saving...' : 'Save session' }}</button>
          @if (sessionForm.invalid) {
            <span class="text-sm text-slate-500">Fill in every box. Sets 1-20, reps 1-100, weight 0-500 kg, minutes 1-300, body weight 30-300 kg.</span>
          }
        </div>
      </fieldset>
    </form>

    <!-- History, newest first -->
    <h2 class="font-semibold text-slate-800 mb-3">My sessions</h2>
    @for (s of sessions; track s.id) {
      <div class="bg-white rounded-xl border border-slate-200 p-5 mb-3">
        <div class="flex justify-between">
          <p class="font-medium text-slate-800">{{ s.sessionDate | date:'d MMM y' }}@if (s.routineName) {, {{ s.routineName }}}</p>
          <div class="flex gap-4 text-sm">
            <span class="text-slate-600">{{ s.totalCalories }} kcal at {{ s.bodyWeightKg }} kg</span>
            <button (click)="remove(s)" [disabled]="busy" class="text-red-600 hover:underline">Delete</button>
          </div>
        </div>
        @for (e of s.entries; track e.id) {
          <p class="text-sm text-slate-600 mt-1">{{ e.exercise.name }}: {{ entryText(e) }}, {{ e.calories }} kcal
            @if (e.newRecord) { <span class="badge"><i class="fas fa-trophy mr-1"></i>New record</span> }
          </p>
        }
      </div>
    } @empty {
      @if (loaded) { <p class="text-slate-600">No sessions yet. Save your first one above.</p> }
    }
  `,
  styles: [`
    .input { @apply block mt-1 px-3 py-2 border border-slate-300 rounded-lg bg-white; }
    .badge { @apply ml-2 px-2 py-0.5 rounded text-xs font-medium bg-amber-100 text-amber-800; }
  `]
})
export class LogSessionComponent implements OnInit {
  maxDate = today();   // local date, not UTC
  date = today();
  bodyWeightKg: number | null = null;
  noProfileWeight = false;
  routineName = '';
  rows: EntryRow[] = [];

  exercises: Exercise[] = [];
  myRoutines: Routine[] = [];
  starterRoutines: Routine[] = [];
  routine: Routine | null = null;
  day: Day | null = null;

  sessions: WorkoutSession[] = [];
  loaded = false;
  saved: WorkoutSession | null = null;
  message = '';
  ok = false;
  busy = false;
  label = label;
  byDay = byDay;
  private nextKey = 0;

  constructor(private workout: WorkoutApiService, private profile: ProfileService, private route: ActivatedRoute) {}

  ngOnInit() {
    this.addRow();
    this.loadSessions();
    this.profile.getBiometrics().subscribe({
      next: b => {
        this.noProfileWeight = !b?.weightKg;
        this.bodyWeightKg = this.bodyWeightKg ?? b?.weightKg ?? null;   // keep what was already typed
      },
      error: err => this.show(errorText(err), false)
    });
    forkJoin([this.workout.getExercises(), this.workout.getRoutines(), this.workout.getStarterRoutines()]).subscribe({
      next: ([exercises, mine, starters]) => {
        this.exercises = exercises;
        this.myRoutines = mine;
        this.starterRoutines = starters;
        this.startRecommended();
      },
      error: err => this.show(errorText(err), false)
    });
  }

  loadSessions() {
    this.workout.getSessions().subscribe({
      next: list => { this.sessions = list; this.loaded = true; },
      error: err => this.show(errorText(err), false)
    });
  }

  // UC3.7 "Start this workout" opens this page with ?routineId=1&day=MONDAY
  private startRecommended() {
    const params = this.route.snapshot.queryParamMap;
    if (!params.has('routineId')) return;
    const id = Number(params.get('routineId'));
    const found = [...this.myRoutines, ...this.starterRoutines].find(r => r.id === id);
    const day = found && byDay(found).find(d => d.day === params.get('day'))?.day;
    if (!found || !day) {
      this.show('The recommended workout was not found. Choose a routine below.', false);
      return;
    }
    this.routine = found;
    this.day = day;
    this.fillRows();
  }

  // ---------- the rows ----------

  chooseRoutine() {
    this.day = this.routine ? byDay(this.routine)[0]?.day ?? null : null;
  }

  // Sets and reps come from the routine. The member types the weight and the minutes.
  fillRows() {
    const items = this.routine!.items.filter(i => i.trainingDay === this.day);
    this.rows = items.map(i => ({
      key: this.nextKey++, exerciseId: i.exercise.id, sets: i.sets, reps: i.reps, weightKg: null, minutes: null
    }));
    this.routineName = this.routine!.name;
  }

  addRow() {
    this.rows.push({ key: this.nextKey++, exerciseId: null, sets: 3, reps: 10, weightKg: null, minutes: null });
  }

  removeRow(row: EntryRow) { this.rows = this.rows.filter(r => r !== row); }

  // What this row is measured in. A row without an exercise shows every box.
  unit(row: EntryRow) {
    const exercise = this.exercises.find(e => e.id === row.exerciseId);
    return exercise ? unitOf(exercise) : 'kg';
  }

  private toRequest(row: EntryRow): SessionEntryRequest {
    const unit = this.unit(row);
    return {
      exerciseId: row.exerciseId!,
      sets: unit === 'minutes' ? 1 : row.sets!,   // the API wants 1 x 1 for cardio
      reps: unit === 'minutes' ? 1 : row.reps!,
      weightKg: unit === 'kg' ? row.weightKg! : 0,
      minutes: row.minutes!
    };
  }

  // ---------- save and delete ----------

  save() {
    this.busy = true;
    this.message = '';
    this.saved = null;
    this.workout.logSession({
      sessionDate: this.date,
      routineName: this.routineName.trim() || null,
      bodyWeightKg: this.bodyWeightKg,
      entries: this.rows.map(row => this.toRequest(row))
    }).subscribe({
      next: session => {
        this.saved = session;
        this.show('Session saved', true);
        this.rows = [];
        this.addRow();
        this.routine = null;
        this.routineName = '';
        this.loadSessions();
        window.scrollTo(0, 0);   // the result is at the top
      },
      error: err => { this.show(errorText(err), false); window.scrollTo(0, 0); }
    });
  }

  remove(s: WorkoutSession) {
    if (!confirm('Delete this session?')) return;
    this.busy = true;
    this.workout.deleteSession(s.id).subscribe({
      next: () => {
        if (this.saved?.id === s.id) this.saved = null;
        this.show('Session deleted', true);
        this.loadSessions();
      },
      error: err => this.show(errorText(err), false)
    });
  }

  // "3 x 10 x 60 kg, 20 min", "3 x 10, 20 min" or "20 min"
  entryText(e: SessionEntry) {
    const unit = unitOf(e.exercise);
    const minutes = `${e.minutes} min`;
    if (unit === 'minutes') return minutes;
    return `${e.sets} x ${e.reps}${unit === 'kg' ? ` x ${e.weightKg} kg` : ''}, ${minutes}`;
  }

  private show(text: string, ok: boolean) { this.busy = false; this.message = text; this.ok = ok; }
}
