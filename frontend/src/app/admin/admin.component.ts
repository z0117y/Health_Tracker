import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { AdminService } from '../core/services/admin.service';
import { AuthService } from '../core/services/auth.service';
import { errorText, today } from '../core/services/nutrition.service';
import { Role, roleLabel, User } from '../core/models/auth.model';
import { displayName } from '../core/models/profile.model';
import { AuditLogComponent } from './audit-log.component';

// UC1.6 Manage Roles and Coach Assignment, UC1.7 Suspend or Reactivate Account, UC1.8 (audit log tab)
@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [DatePipe, FormsModule, AuditLogComponent],
  template: `
    <div class="min-h-screen bg-gray-50">
      <!-- Sidebar -->
      <aside class="fixed top-0 left-0 h-screen w-64 bg-white border-r border-gray-200 z-30">
        <div class="flex items-center gap-3 p-6 border-b border-gray-200">
          <div class="w-8 h-8 bg-violet-600 rounded-lg flex items-center justify-center">
            <i class="fas fa-heartbeat text-white"></i>
          </div>
          <span class="font-semibold text-gray-900">HealthTracker Admin</span>
        </div>
        <nav class="p-4 space-y-1">
          <button (click)="tab = 'users'" class="menu" [class]="tab === 'users' ? 'text-violet-600 bg-violet-50' : 'text-gray-600 hover:bg-gray-50'">
            <i class="fas fa-users w-5"></i><span>User Management</span>
          </button>
          <button (click)="tab = 'audit'" class="menu" [class]="tab === 'audit' ? 'text-violet-600 bg-violet-50' : 'text-gray-600 hover:bg-gray-50'">
            <i class="fas fa-clipboard-list w-5"></i><span>Audit Log</span>
          </button>
          <button (click)="router.navigate(['/nutrition/foods'])" class="menu text-gray-600 hover:bg-gray-50">
            <i class="fas fa-apple-alt w-5"></i><span>Food Catalogue</span>
          </button>
          <button (click)="logout()" class="menu text-red-600 hover:bg-red-50">
            <i class="fas fa-sign-out-alt w-5"></i><span>Logout</span>
          </button>
        </nav>
      </aside>

      <main class="pl-64">
        <header class="bg-white border-b border-gray-200 py-4 px-8">
          <h1 class="text-2xl font-bold text-gray-900">{{ tab === 'users' ? 'User Management' : 'Audit Log' }}</h1>
        </header>

        <div class="p-8">
          @if (tab === 'audit') {
            <app-audit-log></app-audit-log>
          } @else {
            <div class="grid grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
              @for (card of cards(); track card.name) {
                <div class="bg-white rounded-xl border border-gray-200 p-6">
                  <h3 class="text-sm font-medium text-gray-500">{{ card.name }}</h3>
                  <p class="text-2xl font-bold text-gray-900">{{ card.value }}</p>
                </div>
              }
            </div>

            @if (message) { <div role="status" class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

            <div class="bg-white rounded-xl border border-gray-200 overflow-hidden">
              <div class="border-b border-gray-200 px-6 py-4 flex items-center justify-between bg-gray-50">
                <h2 class="font-semibold text-gray-900">Users List</h2>
                <input type="search" [(ngModel)]="search" placeholder="Search name or email" aria-label="Search users"
                       class="px-4 py-2 border border-gray-200 rounded-lg">
              </div>
              <div class="overflow-x-auto">
                <table class="w-full text-sm">
                  <thead class="text-left text-gray-500 border-b border-gray-200">
                    <tr><th class="py-3 px-6">ID</th><th>User</th><th>Role</th><th>Coach</th><th>Last active</th><th>Status</th><th></th></tr>
                  </thead>
                  <tbody>
                    @for (user of shownUsers(); track user.id) {
                      <tr class="border-b border-gray-100">
                        <td class="py-3 px-6">{{ user.id }}</td>
                        <td class="pr-4">
                          <p class="font-medium text-gray-900">{{ name(user) }}</p>
                          <p class="text-gray-500">{{ user.email }}</p>
                        </td>
                        <td class="pr-4">
                          @if (user.role === 'ADMIN') { Admin } @else {
                            <select [ngModel]="user.role" (ngModelChange)="setRole(user, $event)" class="select" [attr.aria-label]="'Role of ' + user.email">
                              @for (r of roles; track r) { <option [value]="r">{{ label(r) }}</option> }
                            </select>
                          }
                        </td>
                        <td class="pr-4">
                          @if (user.role === 'USER') {
                            <select [ngModel]="user.coachId" (ngModelChange)="assignCoach(user, $event)" class="select" [attr.aria-label]="'Coach of ' + user.email">
                              <option [ngValue]="null">No coach</option>
                              @for (c of coachesFor(user); track c.id) { <option [ngValue]="c.id">{{ name(c) }}</option> }
                            </select>
                          } @else { - }
                        </td>
                        <td class="pr-4 text-gray-500 whitespace-nowrap">{{ user.lastActive | date:'d MMM, HH:mm' }}</td>
                        <td class="pr-4">
                          <span class="px-3 py-1 text-xs font-medium rounded-full"
                                [class]="user.status === 'active' ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'">{{ user.status }}</span>
                        </td>
                        <td class="pr-6">
                          @if (user.role !== 'ADMIN') {
                            @if (user.status === 'active') {
                              <button (click)="suspend(user)" class="text-red-600 font-medium hover:underline">Suspend</button>
                            } @else {
                              <button (click)="reactivate(user)" class="text-green-700 font-medium hover:underline">Reactivate</button>
                            }
                          }
                        </td>
                      </tr>
                    } @empty {
                      <tr><td colspan="7" class="p-6 text-center text-gray-500">No users found</td></tr>
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }
        </div>
      </main>
    </div>
  `,
  styles: [`
    .menu { @apply flex items-center gap-3 px-4 py-3 rounded-lg font-medium w-full; }
    .select { @apply px-2 py-1.5 border border-gray-300 rounded-lg bg-white; }
  `]
})
export class AdminComponent implements OnInit {
  tab: 'users' | 'audit' = 'users';
  users: User[] = [];
  roles: Role[] = ['USER', 'COACH', 'ADMIN'];
  search = '';
  message = '';
  ok = false;
  name = displayName;
  label = roleLabel;

  constructor(private admin: AdminService, private auth: AuthService, public router: Router) {}

  ngOnInit() { this.load(); }

  load() {
    this.admin.getUsers().subscribe({
      next: users => this.users = users,
      error: err => this.show(errorText(err), false)
    });
  }

  cards() {
    return [
      { name: 'Total Users', value: this.users.length },
      { name: 'Active Today', value: this.users.filter(u => u.lastActive?.startsWith(today())).length },
      { name: 'Coaches', value: this.users.filter(u => u.role === 'COACH').length },
      { name: 'Suspended', value: this.users.filter(u => u.status === 'suspended').length }
    ];
  }

  shownUsers() {
    const text = this.search.trim().toLowerCase();
    return this.users.filter(u => `${displayName(u)} ${u.email}`.toLowerCase().includes(text));
  }

  // Active coaches, plus the member's current coach even if that coach is suspended
  coachesFor(user: User) {
    return this.users.filter(u => u.role === 'COACH' && (u.status === 'active' || u.id === user.coachId));
  }

  setRole(user: User, role: Role) {
    if (role === 'ADMIN' && !confirm(`Make ${user.email} an admin? An admin account cannot be changed back or suspended.`)) {
      this.reset();
      return;
    }
    this.run(this.admin.setRole(user.id, role), `Role of ${displayName(user)} changed to ${roleLabel(role)}`);
  }

  assignCoach(user: User, coachId: number | null) {
    this.run(this.admin.assignCoach(user.id, coachId), coachId ? 'Coach assigned' : 'Coach removed');
  }

  suspend(user: User) { this.run(this.admin.suspend(user.id), `${displayName(user)} is suspended`); }

  reactivate(user: User) { this.run(this.admin.reactivate(user.id), `${displayName(user)} is active again`); }

  logout() {
    this.auth.logout();
    this.router.navigate(['/login']);
  }

  // Reload after every change: a role change can also remove coaches from other rows
  private run(change: Observable<User>, done: string) {
    change.subscribe({
      next: () => { this.show(done, true); this.load(); },
      error: err => { this.show(errorText(err), false); this.reset(); }
    });
  }

  // Redraw the table, so a dropdown goes back to the saved value
  private reset() {
    this.users = [];
    this.load();
  }

  private show(text: string, ok: boolean) { this.message = text; this.ok = ok; }
}
