import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../core/services/admin.service';
import { errorText } from '../core/services/nutrition.service';
import { AUDIT_ACTIONS, AuditEntry } from '../core/models/auth.model';

// UC1.8 View Audit Log: who did what and when, newest first
@Component({
  selector: 'app-audit-log',
  standalone: true,
  imports: [DatePipe, FormsModule],
  template: `
    <form (ngSubmit)="load()" class="flex flex-wrap gap-4 items-end mb-6">
      <label class="text-sm">Email contains
        <input name="email" [(ngModel)]="email" class="block mt-1 px-3 py-2 border border-gray-300 rounded-lg"></label>
      <label class="text-sm">Action
        <select name="action" [(ngModel)]="action" class="block mt-1 px-3 py-2 border border-gray-300 rounded-lg bg-white">
          <option value="">All actions</option>
          @for (a of actions; track a) { <option [value]="a">{{ text(a) }}</option> }
        </select></label>
      <button type="submit" class="px-4 py-2 bg-violet-600 text-white rounded-lg hover:bg-violet-700">Show</button>
    </form>
    @if (message) { <div role="alert" class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    <div class="bg-white rounded-xl border border-gray-200 overflow-x-auto">
      <table class="w-full text-sm">
        <thead class="bg-gray-50 text-gray-500 text-left">
          <tr><th class="p-3">Time</th><th>Action</th><th>Account</th><th>Done by</th><th>Detail</th></tr>
        </thead>
        <tbody>
          @for (e of entries; track e.id) {
            <tr class="border-t border-gray-100">
              <td class="p-3 whitespace-nowrap">{{ e.createdAt | date:'d MMM y, HH:mm:ss' }}</td>
              <td class="pr-3"><span class="px-2 py-1 rounded text-xs font-medium whitespace-nowrap" [class]="badge(e.action)">{{ text(e.action) }}</span></td>
              <td class="pr-3">{{ e.userEmail }}</td>
              <td class="pr-3">{{ e.actorEmail }}</td>
              <td class="pr-3">{{ e.detail }}</td>
            </tr>
          } @empty {
            <tr><td colspan="5" class="p-6 text-center text-gray-500">Nothing found</td></tr>
          }
        </tbody>
      </table>
    </div>
    <p class="mt-3 text-sm text-gray-500">Shows the newest 200 lines.</p>
  `
})
export class AuditLogComponent implements OnInit {
  entries: AuditEntry[] = [];
  actions = AUDIT_ACTIONS;
  email = '';
  action = '';
  message = '';

  constructor(private admin: AdminService) {}

  ngOnInit() { this.load(); }

  load() {
    this.admin.getAuditLog(this.email, this.action).subscribe({
      next: list => { this.entries = list; this.message = ''; },
      error: err => this.message = errorText(err)
    });
  }

  // LOGIN_FAILED -> "Login failed"
  text(action: string) {
    const words = action.replaceAll('_', ' ').toLowerCase();
    return words[0].toUpperCase() + words.slice(1);
  }

  badge(action: string) {
    return /FAILED|BLOCKED|SUSPENDED/.test(action) ? 'bg-red-100 text-red-700' : 'bg-gray-100 text-gray-700';
  }
}
