import { Component } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/services/auth.service';

// The frame around every nutrition page: a sidebar menu, then the page itself.
@Component({
  selector: 'app-nutrition-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="min-h-screen bg-slate-50">
      <aside class="fixed top-0 left-0 h-full w-64 bg-white border-r border-slate-200 z-30">
        <div class="flex items-center gap-3 p-6 border-b border-slate-200">
          <div class="w-10 h-10 bg-emerald-600 rounded-xl flex items-center justify-center">
            <i class="fas fa-apple-alt text-white text-xl"></i>
          </div>
          <span class="font-semibold text-slate-800">Nutrition</span>
        </div>
        <nav class="p-4 space-y-1">
          @for (link of links; track link.path) {
            <a [routerLink]="link.path" routerLinkActive="!text-emerald-700 bg-emerald-50"
               class="flex items-center gap-3 px-4 py-3 text-slate-600 hover:bg-slate-50 rounded-lg font-medium">
              <i class="fas {{ link.icon }} w-5"></i><span>{{ link.label }}</span>
            </a>
          }
          <div class="border-t border-slate-200 my-3"></div>
          <a routerLink="/dashboard" class="flex items-center gap-3 px-4 py-3 text-slate-600 hover:bg-slate-50 rounded-lg font-medium">
            <i class="fas fa-home w-5"></i><span>Back to Dashboard</span>
          </a>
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
export class NutritionLayoutComponent {
  links = [
    { path: 'meals', label: 'Meal Log', icon: 'fa-utensils' },
    { path: 'foods', label: 'Food Catalogue', icon: 'fa-list' },
    { path: 'plan', label: 'Meal Plan', icon: 'fa-clipboard-list' },
    { path: 'summary', label: 'Summary', icon: 'fa-chart-pie' },
    { path: 'profile', label: 'Diet Profile', icon: 'fa-user-cog' }
  ];

  constructor(private auth: AuthService, private router: Router) {}

  logout() {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
