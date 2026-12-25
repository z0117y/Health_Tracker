import { Component, Input } from '@angular/core';
import { DatePipe, DecimalPipe, LowerCasePipe } from '@angular/common';
import { changeText, ProfileOverview } from '../core/models/profile.model';

// The body numbers of one member. Used on the member's own overview and on the coach's member page.
@Component({
  selector: 'app-member-stats',
  standalone: true,
  imports: [DatePipe, DecimalPipe, LowerCasePipe],
  template: `
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="card">
        <p class="name">BMI</p>
        <p class="value">{{ overview.biometrics?.bmi ?? '-' }}</p>
        <p class="note capitalize">{{ overview.biometrics?.bmiCategory | lowercase }}</p>
      </div>
      <div class="card">
        <p class="name">BMR (at rest)</p>
        <p class="value">{{ (overview.biometrics?.bmr | number) ?? '-' }}</p>
        <p class="note">kcal per day</p>
      </div>
      <div class="card">
        <p class="name">TDEE (with activity)</p>
        <p class="value">{{ (overview.biometrics?.tdee | number) ?? '-' }}</p>
        <p class="note">kcal per day</p>
      </div>
      <div class="card">
        <p class="name">Weight</p>
        <p class="value">{{ overview.progress ? overview.progress.latestWeightKg + ' kg' : '-' }}</p>
        @if (overview.progress; as p) {
          <p class="note">{{ change(p.changeSinceFirst) }} since {{ p.firstDate | date:'d MMM y' }}</p>
        }
      </div>
    </div>
    @if (overview.biometrics; as b) {
      <p class="mt-4 text-sm text-slate-600">
        {{ b.age }} years old, {{ b.heightCm }} cm, {{ b.gender | lowercase }}, {{ b.activityLevel.replace('_', ' ') | lowercase }} activity
      </p>
    }
  `,
  styles: [`
    .card { @apply bg-white rounded-xl border border-slate-200 p-5; }
    .name { @apply text-sm text-slate-500; }
    .value { @apply text-2xl font-bold text-slate-800 mt-1; }
    .note { @apply text-sm text-slate-500 mt-1; }
  `]
})
export class MemberStatsComponent {
  @Input({ required: true }) overview!: ProfileOverview;
  change = changeText;
}
