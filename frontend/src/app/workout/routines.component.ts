import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../core/services/auth.service';
import { errorText } from '../core/services/nutrition.service';
import { ProfileService } from '../core/services/profile.service';
import { WorkoutApiService } from '../core/services/workout.service';
import { User } from '../core/models/auth.model';
import { displayName } from '../core/models/profile.model';
import {
  byDay, Day, DAYS, Difficulty, DIFFICULTIES, Exercise, FitnessGoal, GOALS, label, Routine, RoutineRequest, splitDays
} from '../core/models/workout.model';

// One row of the form. key gives each row its own input names.
interface ItemRow { key: number; exerciseId: number | null; trainingDay: Day; sets: number | null; reps: number | null; }

interface RoutineForm {
  id: number | null;   // null = a new routine
  name: string;
  goal: FitnessGoal;
  difficulty: Difficulty;
  restDays: Day[];
  rows: ItemRow[];
}

// UC3.2 Build Workout Routine (includes UC3.3 validation) and UC3.4 Assign Routine to Member
@Component({
  selector: 'app-routines',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="flex items-center justify-between mb-6">
      <h1 class="text-2xl font-bold text-slate-800">Routines</h1>
      @if (!form) {
        <button (click)="startAdd()" class="px-4 py-2 bg-orange-600 text-white rounded-lg hover:bg-orange-700">
          <i class="fas fa-plus mr-2"></i>New routine
        </button>
      }
    </div>
    @if (message) { <div role="status" class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

    <!-- Build or edit a routine. Any change in the form removes the old errors and warnings. -->
    @if (form; as f) {
      <form #routineForm="ngForm" (ngSubmit)="save(false)" (input)="clearProblems()" (change)="clearProblems()"
            class="bg-white rounded-xl border border-slate-200 p-6 mb-6">
        <fieldset [disabled]="busy">
          <h2 class="font-semibold text-slate-800 mb-4">{{ f.id === null ? 'New routine' : 'Edit routine' }}</h2>
          <div class="grid grid-cols-4 gap-4">
            <label class="text-sm col-span-2">Name<input name="name" [(ngModel)]="f.name" required maxlength="100" class="input"></label>
            <label class="text-sm">Goal
              <select name="goal" [(ngModel)]="f.goal" class="input">
                @for (g of goals; track g) { <option [value]="g">{{ label(g) }}</option> }
              </select></label>
            <label class="text-sm">Difficulty
              <select name="difficulty" [(ngModel)]="f.difficulty" class="input">
                @for (d of difficulties; track d) { <option [value]="d">{{ label(d) }}</option> }
              </select></label>
          </div>

          <p class="text-sm mt-4 mb-2">Rest days</p>
          <div class="flex flex-wrap gap-4">
            @for (d of days; track d) {
              <label class="text-sm flex items-center gap-1">
                <input type="checkbox" [checked]="f.restDays.includes(d)" (change)="toggleRestDay(d)">{{ label(d) }}
              </label>
            }
          </div>

          <p class="text-sm mt-4">Exercises (sets 1-20, reps 1-100)</p>
          @for (row of f.rows; track row.key) {
            <div class="grid grid-cols-12 gap-3 items-end">
              <label class="text-sm col-span-5">Exercise
                <select name="exercise{{ row.key }}" [(ngModel)]="row.exerciseId" required class="input">
                  @for (e of exercises; track e.id) { <option [ngValue]="e.id">{{ e.name }} ({{ label(e.muscleGroup) }})</option> }
                </select></label>
              <label class="text-sm col-span-3">Day
                <select name="day{{ row.key }}" [(ngModel)]="row.trainingDay" class="input">
                  @for (d of days; track d) { <option [value]="d">{{ label(d) }}</option> }
                </select></label>
              <label class="text-sm">Sets
                <input type="number" name="sets{{ row.key }}" [(ngModel)]="row.sets" required min="1" max="20" pattern="[0-9]+" class="input"></label>
              <label class="text-sm">Reps
                <input type="number" name="reps{{ row.key }}" [(ngModel)]="row.reps" required min="1" max="100" pattern="[0-9]+" class="input"></label>
              <button type="button" (click)="removeRow(row)" class="col-span-2 py-2 text-sm text-red-600 hover:underline text-left">Remove</button>
            </div>
          } @empty {
            <p class="text-sm text-slate-500 mt-2">Add at least one exercise.</p>
          }
          <button type="button" (click)="addRow()" class="mt-3 text-sm text-orange-700 hover:underline"><i class="fas fa-plus mr-1"></i>Add exercise</button>

          <div class="flex gap-3 mt-6">
            <button type="submit" [disabled]="routineForm.invalid || !f.rows.length || busy"
                    class="px-4 py-2 bg-orange-600 text-white rounded-lg hover:bg-orange-700 disabled:opacity-50">{{ busy ? 'Saving...' : 'Save' }}</button>
            <button type="button" (click)="closeForm()" class="px-4 py-2 bg-slate-100 rounded-lg">Cancel</button>
          </div>

          <!-- UC3.3 errors must be fixed. They cannot be confirmed. -->
          @if (errors.length) {
            <div role="alert" class="mt-4 p-4 rounded-lg bg-red-50 border border-red-200 text-red-700">
              <p class="font-medium mb-2"><i class="fas fa-times-circle mr-2"></i>Not saved. Please fix:</p>
              <ul class="list-disc ml-6 text-sm">@for (e of errors; track $index) { <li>{{ e }}</li> }</ul>
            </div>
          }
          <!-- UC3.3 warnings: the user may save anyway -->
          @if (warnings.length) {
            <div role="alert" class="mt-4 p-4 rounded-lg bg-amber-50 border border-amber-200 text-amber-800">
              <p class="font-medium mb-2"><i class="fas fa-exclamation-triangle mr-2"></i>Warning</p>
              <ul class="list-disc ml-6 text-sm">@for (w of warnings; track $index) { <li>{{ w }}</li> }</ul>
              @if (pending) {
                <button type="button" (click)="save(true)" class="mt-3 px-3 py-1 bg-amber-600 text-white rounded-lg text-sm disabled:opacity-50">Save anyway</button>
              }
            </div>
          }
        </fieldset>
      </form>
    }

    <!-- My routines -->
    @for (r of routines; track r.id) {
      <div class="bg-white rounded-xl border border-slate-200 p-5 mb-4">
        <div class="flex items-start justify-between gap-4">
          <div>
            <h2 class="font-semibold text-slate-800">{{ r.name }}</h2>
            <p class="text-sm text-slate-600">{{ label(r.goal) }}, {{ label(r.difficulty) }}. Rest: {{ restText(r) }}</p>
            @if (r.coachName) {
              <span class="inline-block mt-1 px-2 py-0.5 rounded text-xs font-medium bg-orange-100 text-orange-700">Assigned by coach {{ r.coachName }}</span>
            }
          </div>
          <div class="flex gap-4 text-sm">
            @if (isCoach) { <button (click)="startAssign(r)" class="text-orange-700 hover:underline">Assign</button> }
            @if (!r.coachName) { <button (click)="startEdit(r)" [disabled]="busy" class="text-indigo-600 hover:underline">Edit</button> }
            <button (click)="remove(r)" [disabled]="busy" class="text-red-600 hover:underline">Delete</button>
          </div>
        </div>

        <!-- UC3.4 the member gets a copy -->
        @if (assigning === r) {
          <div class="mt-4 p-4 rounded-lg bg-orange-50">
            @if (members.length) {
              <div class="flex gap-3 items-end">
                <label class="text-sm">Member
                  <select [(ngModel)]="memberId" class="input">
                    @for (m of members; track m.id) { <option [ngValue]="m.id">{{ name(m) }} ({{ m.email }})</option> }
                  </select></label>
                <button (click)="assign(r)" [disabled]="busy || memberId === null" class="px-4 py-2 bg-orange-600 text-white rounded-lg disabled:opacity-50">Assign</button>
                <button (click)="assigning = null" class="px-4 py-2 bg-white border rounded-lg">Cancel</button>
              </div>
            } @else {
              <p class="text-sm text-slate-600">No members yet. An admin assigns members to you.</p>
            }
          </div>
        }

        <div class="grid grid-cols-3 gap-4 mt-4">
          @for (d of byDay(r); track d.day) {
            <div>
              <p class="text-sm font-medium text-orange-700">{{ label(d.day) }}</p>
              @for (i of d.items; track i.id) { <p class="text-sm text-slate-700">{{ i.exercise.name }} {{ i.sets }} x {{ i.reps }}</p> }
            </div>
          }
        </div>
      </div>
    } @empty {
      @if (loaded) { <p class="text-slate-600">No routines yet. Click New routine to build your first one.</p> }
    }
  `,
  styles: [`.input { @apply block w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg bg-white; }`]
})
export class RoutinesComponent implements OnInit {
  routines: Routine[] = [];
  exercises: Exercise[] = [];
  members: User[] = [];
  loaded = false;
  form: RoutineForm | null = null;
  errors: string[] = [];
  warnings: string[] = [];
  pending: RoutineRequest | null = null;   // the exact routine the warnings are about
  assigning: Routine | null = null;
  memberId: number | null = null;
  message = '';
  ok = false;
  busy = false;
  isCoach = false;

  goals = GOALS;
  difficulties = DIFFICULTIES;
  days = DAYS;
  label = label;
  byDay = byDay;
  name = displayName;
  private nextKey = 0;

  constructor(private workout: WorkoutApiService, private profile: ProfileService, auth: AuthService) {
    this.isCoach = auth.getRole() === 'COACH';
  }

  ngOnInit() {
    this.load();
    this.workout.getExercises().subscribe({
      next: list => this.exercises = list,
      error: err => this.show(errorText(err), false)
    });
    if (this.isCoach) {
      this.profile.getOverview().subscribe({
        next: o => this.members = o.members.map(m => m.user),
        error: err => this.show(errorText(err), false)
      });
    }
  }

  load() {
    this.workout.getRoutines().subscribe({
      next: list => { this.routines = list; this.loaded = true; },
      error: err => this.show(errorText(err), false)
    });
  }

  // ---------- the form ----------

  startAdd() {
    this.openForm({ id: null, name: '', goal: 'BUILD_MUSCLE', difficulty: 'BEGINNER', restDays: ['SATURDAY', 'SUNDAY'], rows: [] });
    this.addRow();
  }

  startEdit(r: Routine) {
    this.openForm({
      id: r.id, name: r.name, goal: r.goal, difficulty: r.difficulty, restDays: splitDays(r.restDays),
      rows: r.items.map(i => ({ key: this.nextKey++, exerciseId: i.exercise.id, trainingDay: i.trainingDay, sets: i.sets, reps: i.reps }))
    });
    window.scrollTo(0, 0);   // the form is above the list
  }

  closeForm() {
    this.form = null;
    this.clearProblems();
  }

  addRow() {
    // The next exercise is often on the same day
    const last = this.form!.rows[this.form!.rows.length - 1];
    this.form!.rows.push({ key: this.nextKey++, exerciseId: null, trainingDay: last ? last.trainingDay : 'MONDAY', sets: 3, reps: 10 });
    this.clearProblems();
  }

  removeRow(row: ItemRow) {
    this.form!.rows = this.form!.rows.filter(r => r !== row);
    this.clearProblems();
  }

  toggleRestDay(day: Day) {
    const list = this.form!.restDays;
    this.form!.restDays = list.includes(day) ? list.filter(d => d !== day) : [...list, day];
  }

  clearProblems() {
    this.errors = [];
    this.warnings = [];
    this.pending = null;
  }

  // confirmed = true is "Save anyway": it sends exactly the routine that was warned about
  save(confirmed: boolean) {
    const f = this.form!;
    const request: RoutineRequest = confirmed && this.pending
      ? { ...this.pending, confirmed: true }
      : {
          name: f.name, goal: f.goal, difficulty: f.difficulty, restDays: f.restDays,
          items: f.rows.map(r => ({ exerciseId: r.exerciseId!, trainingDay: r.trainingDay, sets: r.sets!, reps: r.reps! })),
          confirmed: false
        };
    this.busy = true;
    this.message = '';
    this.workout.saveRoutine(f.id, request).subscribe({
      next: result => {
        this.busy = false;
        if (result.saved) {
          this.closeForm();
          this.show('Routine saved', true);
          this.load();
        } else {
          this.errors = result.errors;
          this.warnings = result.warnings;
          this.pending = result.errors.length ? null : request;   // errors cannot be confirmed
        }
      },
      error: err => this.show(errorText(err), false)
    });
  }

  // ---------- the list ----------

  remove(r: Routine) {
    if (!confirm(`Delete ${r.name}?`)) return;
    this.busy = true;
    this.workout.deleteRoutine(r.id).subscribe({
      next: () => {
        if (this.form?.id === r.id) this.closeForm();
        this.show('Routine deleted', true);
        this.load();
      },
      error: err => this.show(errorText(err), false)
    });
  }

  startAssign(r: Routine) {
    this.assigning = r;
    this.memberId = this.members.length ? this.members[0].id : null;
    this.message = '';
  }

  assign(r: Routine) {
    const member = this.members.find(m => m.id === this.memberId)!;
    this.busy = true;
    this.workout.assignRoutine(r.id, member.id).subscribe({
      next: () => { this.assigning = null; this.show(`${r.name} assigned to ${displayName(member)}`, true); },
      error: err => this.show(errorText(err), false)
    });
  }

  restText(r: Routine) { return splitDays(r.restDays).map(label).join(', ') || 'none'; }

  private openForm(form: RoutineForm) {
    this.clearProblems();
    this.message = '';
    this.form = form;
  }

  private show(text: string, ok: boolean) { this.busy = false; this.message = text; this.ok = ok; }
}
