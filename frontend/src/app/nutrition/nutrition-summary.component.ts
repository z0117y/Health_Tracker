import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NutritionService, errorText, today } from '../core/services/nutrition.service';
import { AuthService } from '../core/services/auth.service';
import { ComplianceSummary, MacroGap, STATUS_LABEL } from '../core/models/nutrition.model';

// UC4.7 View Macro Compliance and Gap Summary (Member, and Coach for a member)
@Component({
  selector: 'app-nutrition-summary',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Macro Summary</h1>
    <div class="flex flex-wrap gap-4 items-end mb-6">
      <label class="text-sm">From<input type="date" [(ngModel)]="from" class="input"></label>
      <label class="text-sm">To<input type="date" [(ngModel)]="to" class="input"></label>
      @if (isCoach) {
        <label class="text-sm">Member ID (empty = me)<input type="number" [(ngModel)]="memberId" class="input"></label>
      }
      <button (click)="load()" class="px-4 py-2 bg-emerald-600 text-white rounded-lg">Show</button>
    </div>
    @if (message) { <div class="mb-4 p-3 rounded-lg bg-red-50 text-red-700">{{ message }}</div> }

    @if (summary) {
      <p class="text-sm text-slate-600 mb-4">Average per day over {{ summary.days }} {{ summary.days === 1 ? 'day' : 'days' }} ({{ summary.from }} to {{ summary.to }})</p>
      <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
        <table class="w-full text-sm">
          <thead class="bg-slate-50 text-slate-600 text-left">
            <tr><th class="p-3">Nutrient</th><th>Target</th><th>Average</th><th class="w-1/3">Progress</th><th>Gap</th><th>Status</th></tr>
          </thead>
          <tbody>
            @for (g of summary.gaps; track g.nutrient) {
              <tr class="border-t border-slate-100">
                <td class="p-3 font-medium">{{ g.nutrient }}</td>
                <td>{{ g.target }}</td>
                <td>{{ g.actual }}</td>
                <td class="pr-4">
                  <div class="h-2 bg-slate-100 rounded"><div class="h-2 rounded" [class]="barColor(g.status)" [style.width.%]="g.percent > 100 ? 100 : g.percent"></div></div>
                  <span class="text-xs text-slate-500">{{ g.percent }}%</span>
                </td>
                <td>{{ gapText(g) }}</td>
                <td><span class="px-2 py-1 rounded text-xs font-medium" [class]="badge(g.status)">{{ label(g.status) }}</span></td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
  styles: [`.input { @apply block mt-1 px-3 py-2 border border-slate-300 rounded-lg; }`]
})
export class NutritionSummaryComponent implements OnInit {
  from = today(-6);
  to = today();
  memberId: number | null = null;
  summary: ComplianceSummary | null = null;
  message = '';
  isCoach = false;

  constructor(private nutrition: NutritionService, auth: AuthService) {
    this.isCoach = auth.getRole() === 'COACH' || auth.isAdmin();
  }

  ngOnInit() { this.load(); }

  load() {
    this.nutrition.getSummary(this.from, this.to, this.memberId || undefined).subscribe({
      next: s => { this.summary = s; this.message = ''; },
      error: err => this.message = errorText(err)
    });
  }

  label(status: string) { return STATUS_LABEL[status]; }

  // "167.5 over, within the 10% limit" explains why a nutrient that is over is still On track
  gapText(g: MacroGap) {
    const text = g.gap > 0 ? g.gap + ' to go' : g.gap < 0 ? (-g.gap) + ' over' : 'On target';
    return g.gap !== 0 && g.status === 'ON_TRACK' ? text + ', within the 10% limit' : text;
  }

  barColor(status: string) {
    return status === 'ON_TRACK' ? 'bg-emerald-500' : status === 'OVER' ? 'bg-red-500' : 'bg-amber-400';
  }

  badge(status: string) {
    return status === 'ON_TRACK' ? 'bg-emerald-100 text-emerald-700'
         : status === 'OVER' ? 'bg-red-100 text-red-700' : 'bg-amber-100 text-amber-700';
  }
}
