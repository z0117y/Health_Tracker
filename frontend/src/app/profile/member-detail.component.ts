import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ProfileService } from '../core/services/profile.service';
import { errorText } from '../core/services/nutrition.service';
import { displayName, ProfileOverview } from '../core/models/profile.model';
import { MemberStatsComponent } from './member-stats.component';

// UC1.5: a coach opens one assigned member
@Component({
  selector: 'app-member-detail',
  standalone: true,
  imports: [RouterLink, MemberStatsComponent],
  template: `
    <a routerLink="/profile" class="text-sm text-indigo-600 hover:underline">Back to my members</a>
    @if (message) { <div role="alert" class="mt-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }
    @if (overview; as o) {
      <h1 class="text-2xl font-bold text-slate-800 mt-2">{{ name(o.user) }}</h1>
      <p class="text-slate-600 mt-1 mb-6">Member · {{ o.user.email }}</p>
      <app-member-stats [overview]="o"></app-member-stats>
    }
  `
})
export class MemberDetailComponent implements OnInit {
  overview: ProfileOverview | null = null;
  message = '';
  name = displayName;

  constructor(private profile: ProfileService, private route: ActivatedRoute) {}

  ngOnInit() {
    this.profile.getMember(Number(this.route.snapshot.paramMap.get('id'))).subscribe({
      next: o => this.overview = o,
      error: err => this.message = errorText(err)
    });
  }
}
