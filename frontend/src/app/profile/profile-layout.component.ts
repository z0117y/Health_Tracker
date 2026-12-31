import { Component } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/services/auth.service';

// The frame around every profile page. Members get the body pages, coaches only the overview.
@Component({
  selector: 'app-profile-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="min-h-screen bg-slate-50">
      <aside class="fixed top-0 left-0 h-full w-64 bg-white border-r border-slate-200 z-30">
        <div class="flex items-center gap-3 p-6 border-b border-slate-200">
          <div class="w-10 h-10 bg-indigo-600 rounded-xl flex items-center justify-center">
            <i class="fas fa-user text-white text-xl"></i>
          </div>
          <span class="font-semibold text-slate-800">Profile</span>
        </div>
        <nav class="p-4 space-y-1">
          @for (link of links; track link.path) {
            <a [routerLink]="link.path" routerLinkActive="bg-indigo-50 !text-indigo-600"
               [routerLinkActiveOptions]="{ exact: true }"
               class="flex items-center gap-3 px-4 py-3 text-slate-600 hover:bg-slate-50 rounded-lg font-medium">
              <i class="fas w-5" [class]="link.icon"></i><span>{{ link.label }}</span>
            </a>
          }
          <div class="border-t border-slate-200 my-3"></div>
          <button (click)="logout()" class="flex items-center gap-3 px-4 py-3 text-red-600 hover:bg-red-50 rounded-lg font-medium w-full">
            <i class="fas fa-sign-out-alt w-5"></i><span>Logout</span>
          </button>
        </nav>
      </aside>
      <main class="pl-64">
        <div class="p-8 max-w-6xl"><router-outlet></router-outlet></div>
      </main>
    </div>
  `
})
export class ProfileLayoutComponent {
  links: { path: string; label: string; icon: string }[];

  constructor(private auth: AuthService, private router: Router) {
    const role = auth.getRole();
    this.links = role === 'USER' ? [
      { path: '/profile', label: 'Overview', icon: 'fa-id-card' },
      { path: '/profile/biometrics', label: 'Biometrics', icon: 'fa-heartbeat' },
      { path: '/profile/measurements', label: 'Measurements', icon: 'fa-weight' },
      { path: '/dashboard', label: 'Back to Dashboard', icon: 'fa-home' }
    ] : role === 'COACH' ? [
      { path: '/booking', label: 'Wellness Booking',icon: 'fa-calendar-alt'},
      { path: '/profile', label: 'My Members', icon: 'fa-users' },
      { path: '/nutrition/summary', label: 'Nutrition Summary', icon: 'fa-chart-pie' },
      { path: '/dashboard', label: 'Dashboard', icon: 'fa-home' }
    ] : [
      { path: '/admin', label: 'User Management', icon: 'fa-users-cog' }
    ];
  }

  logout() {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
