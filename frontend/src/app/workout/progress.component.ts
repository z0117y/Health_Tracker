import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { map } from 'rxjs';
import { AdminService } from '../core/services/admin.service';
import { AuthService } from '../core/services/auth.service';
import { errorText } from '../core/services/nutrition.service';
import { ProfileService } from '../core/services/profile.service';
import { WorkoutApiService } from '../core/services/workout.service';
import { User } from '../core/models/auth.model';
import { displayName } from '../core/models/profile.model';
import { Exercise, label, ProgressResponse, Trend, unitOf } from '../core/models/workout.model';
import { VolumeChartComponent } from './volume-chart.component';

// UC3.6 View Exercise Progress and Records (Member, and Coach for a member)
@Component({
  selector: 'app-workout-progress',
  standalone: true,
  imports: [FormsModule, VolumeChartComponent],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Progress</h1>
    @if (message) { <div role="alert" class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <!-- A coach or an admin chooses a member first -->
    @if (!isMember) {
      <label class="text-sm block mb-6 max-w-md">Member
        <select [(ngModel)]="memberId" (ngModelChange)="loadExercises()" class="block w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg bg-white">
          <option [ngValue]="null">Choose a member</option>
          @for (m of members; track m.id) { <option [ngValue]="m.id">{{ name(m) }} ({{ m.email }})</option> }
        </select></label>
      @if (membersLoaded && !members.length) { <p class="text-slate-600">No members yet. An admin assigns members to a coach.</p> }
    }

    @if (exercises; as list) {
      @if (list.length) {
        <div class="flex flex-wrap gap-2 mb-6">
          @for (e of list; track e.id) {
            <button (click)="select(e)" class="px-3 py-2 rounded-lg text-sm border"
                    [class]="e.id === selectedId ? 'bg-orange-600 text-white border-orange-600' : 'bg-white text-slate-700 border-slate-300 hover:bg-orange-50'">{{ e.name }}</button>
          }
        </div>
      } @else {
        <p class="text-slate-600">{{ isMember ? 'No workouts yet. Log a session to see your progress.' : 'This member has not logged a workout yet.' }}</p>
      }
    }

    @if (details; as d) {
      <div class="grid grid-cols-3 gap-4 mb-6">
        <div class="bg-white border border-slate-200 rounded-xl p-4">
          <p class="text-sm text-slate-600">{{ bestLabel(d.exercise) }}</p>
          <p class="text-2xl font-bold text-slate-800">{{ d.progress.best }} <span class="text-sm font-normal">{{ unitOf(d.exercise) }}</span></p>
        </div>
        @if (unitOf(d.exercise) === 'kg') {
          <div class="bg-white border border-slate-200 rounded-xl p-4">
            <p class="text-sm text-slate-600">Estimated one-rep max (1RM)</p>
            <p class="text-2xl font-bold text-slate-800">{{ d.progress.bestOneRepMax }} <span class="text-sm font-normal">kg</span></p>
          </div>
        }
        <div class="rounded-xl p-4" [class]="trendColor(d.progress.trend)">
          <p class="text-sm">Trend of the last 3 sessions</p>
          <p class="text-xl font-bold">{{ label(d.progress.trend) }}</p>
          <p class="text-sm">{{ d.progress.tip || 'Log at least 3 sessions with this exercise to see a trend.' }}</p>
        </div>
      </div>
      @if (d.history.length) {
        <div class="bg-white rounded-xl border border-slate-200 p-5">
          <h2 class="font-semibold text-slate-800 mb-3">{{ d.exercise.name }}: volume of each session</h2>
          <app-volume-chart [points]="d.history" [label]="volumeLabel(d.exercise)"></app-volume-chart>
        </div>
      }
    }
  `
})
export class WorkoutProgressComponent implements OnInit {
  isMember = false;
  members: User[] = [];
  membersLoaded = false;
  memberId: number | null = null;
  exercises: Exercise[] | null = null;   // null = not loaded yet
  selectedId: number | null = null;
  details: ProgressResponse | null = null;
  message = '';
  label = label;
  unitOf = unitOf;
  name = displayName;

  constructor(private workout: WorkoutApiService, private profile: ProfileService,
              private admin: AdminService, private auth: AuthService) {
    this.isMember = auth.getRole() === 'USER';
  }

  ngOnInit() {
    if (this.isMember) {
      this.loadExercises();
      return;
    }
    // A coach sees the assigned members. An admin may open any member.
    const members = this.auth.isAdmin()
      ? this.admin.getUsers().pipe(map(users => users.filter(u => u.role === 'USER')))
      : this.profile.getOverview().pipe(map(o => o.members.map(m => m.user)));
    members.subscribe({
      next: list => { this.members = list; this.membersLoaded = true; },
      error: err => this.message = errorText(err)
    });
  }

  loadExercises() {
    this.exercises = null;
    this.details = null;
    this.selectedId = null;
    this.message = '';
    const member = this.memberId;
    if (!this.isMember && member === null) return;
    this.workout.getLoggedExercises(member ?? undefined).subscribe({
      next: list => {
        if (member !== this.memberId) return;   // another member was chosen in the meantime
        this.exercises = list;
        if (list.length) this.select(list[0]);
      },
      error: err => { if (member === this.memberId) this.message = errorText(err); }
    });
  }

  select(exercise: Exercise) {
    this.selectedId = exercise.id;
    this.details = null;
    this.message = '';
    const member = this.memberId;
    const isCurrent = () => member === this.memberId && exercise.id === this.selectedId;
    this.workout.getProgress(exercise.id, member ?? undefined).subscribe({
      next: d => { if (isCurrent()) this.details = d; },
      error: err => { if (isCurrent()) this.message = errorText(err); }
    });
  }

  bestLabel(e: Exercise) {
    const unit = unitOf(e);
    return unit === 'minutes' ? 'Longest time' : unit === 'reps' ? 'Most reps in a set' : 'Heaviest weight';
  }

  volumeLabel(e: Exercise) {
    const unit = unitOf(e);
    return unit === 'minutes' ? 'Total minutes' : unit === 'reps' ? 'Sets x reps' : 'Sets x reps x kg';
  }

  trendColor(trend: Trend) {
    return trend === 'PROGRESSING' ? 'bg-emerald-50 text-emerald-700'
         : trend === 'DECLINING' ? 'bg-red-50 text-red-700'
         : trend === 'PLATEAU' ? 'bg-amber-50 text-amber-800' : 'bg-slate-100 text-slate-700';
  }
}
