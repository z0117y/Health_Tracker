import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ProfileService } from '../core/services/profile.service';
import { errorText } from '../core/services/nutrition.service';
import { roleLabel } from '../core/models/auth.model';
import { changeText, displayName, ProfileOverview } from '../core/models/profile.model';
import { MemberStatsComponent } from './member-stats.component';

// UC1.5 View Role-Aware Overview: a member sees their own numbers, a coach sees their members
@Component({
  selector: 'app-profile-overview',
  standalone: true,
  imports: [DatePipe, RouterLink, MemberStatsComponent],
  template: `
    @if (message) { <div role="alert" class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    @if (overview; as o) {
      <div class="mb-6">
        <h1 class="text-2xl font-bold text-slate-800">{{ name(o.user) }}</h1>
        <p class="text-slate-600 mt-1">
          {{ role(o.user.role) }} · {{ o.user.email }}
          @if (o.user.role === 'USER') { · Coach: {{ o.user.coachName || 'none yet' }} }
        </p>
      </div>

      @if (o.user.role === 'USER') {
        <app-member-stats [overview]="o"></app-member-stats>
        @if (!o.biometrics) {
          <div class="mt-6 p-4 rounded-lg bg-indigo-50 text-indigo-800 text-sm">
            Fill in your <a routerLink="biometrics" class="font-semibold underline">biometric profile</a> to see your BMI, BMR and TDEE.
          </div>
        }
      } @else if (o.user.role === 'COACH') {
        <h2 class="font-semibold text-slate-800 mb-3">My members ({{ o.members.length }})</h2>
        @if (o.members.length === 0) {
          <p class="text-slate-600">No members yet. An admin assigns members to you.</p>
        } @else {
          <div class="bg-white rounded-xl border border-slate-200 overflow-x-auto">
            <table class="w-full text-sm">
              <thead class="bg-slate-50 text-slate-600 text-left">
                <tr><th class="p-3">ID</th><th>Member</th><th>BMI</th><th>TDEE</th><th>Weight</th><th>Change</th><th>Last active</th><th></th></tr>
              </thead>
              <tbody>
                @for (m of o.members; track m.user.id) {
                  <tr class="border-t border-slate-100">
                    <td class="p-3">{{ m.user.id }}</td>
                    <td class="py-3 font-medium text-slate-800">{{ name(m.user) }}</td>
                    <td>{{ m.biometrics?.bmi ?? '-' }}</td>
                    <td>{{ m.biometrics?.tdee ?? '-' }}</td>
                    <td>{{ m.progress ? m.progress.latestWeightKg + ' kg' : '-' }}</td>
                    <td>{{ m.progress ? change(m.progress.changeSinceFirst) : '-' }}</td>
                    <td>{{ m.user.lastActive | date:'d MMM, HH:mm' }}</td>
                    <td><a [routerLink]="['members', m.user.id]" class="text-indigo-600 font-medium hover:underline">View</a></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      }
    }
  `
})
export class ProfileOverviewComponent implements OnInit {
  overview: ProfileOverview | null = null;
  message = '';
  name = displayName;
  role = roleLabel;
  change = changeText;

  constructor(private profile: ProfileService) {}

  ngOnInit() {
    this.profile.getOverview().subscribe({
      next: o => this.overview = o,
      error: err => this.message = errorText(err)
    });
  }
}
