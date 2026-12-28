import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProfileService } from '../core/services/profile.service';
import { errorText, today } from '../core/services/nutrition.service';
import { changeText, Measurement, MeasurementHistory, MeasurementRequest } from '../core/models/profile.model';
import { MeasurementChartComponent, Metric } from './measurement-chart.component';

// UC1.4 Track Body Measurements: add a measurement, see the change and the history
@Component({
  selector: 'app-measurements',
  standalone: true,
  imports: [DatePipe, FormsModule, MeasurementChartComponent],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Body Measurements</h1>
    @if (message) { <div role="status" class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

    <form #form="ngForm" (ngSubmit)="save()" class="bg-white rounded-xl border border-slate-200 p-5 mb-6 flex flex-wrap gap-4 items-end">
      <label class="text-sm">Date
        <input type="date" name="date" [(ngModel)]="entry.measuredOn" required [max]="maxDate" class="input"></label>
      <label class="text-sm">Weight (kg)
        <input type="number" name="weight" [(ngModel)]="entry.weightKg" required min="30" max="300" step="0.1" class="input w-28"></label>
      <label class="text-sm">Waist (cm), optional
        <input type="number" name="waist" [(ngModel)]="entry.waistCm" min="40" max="200" step="0.1" class="input w-36"></label>
      <label class="text-sm">Body fat (%), optional
        <input type="number" name="fat" [(ngModel)]="entry.bodyFatPct" min="2" max="70" step="0.1" class="input w-36"></label>
      <button type="submit" [disabled]="form.invalid || busy" class="px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 disabled:opacity-60">Save</button>
      <p class="w-full text-sm text-slate-500">Saving the same date again replaces that day's values.</p>
    </form>

    @if (history; as h) {
      @if (h.progress; as p) {
        <div class="bg-white rounded-xl border border-slate-200 p-5 mb-6">
          <div class="flex flex-wrap items-center justify-between gap-4 mb-4">
            <p class="text-slate-700">
              Now <b>{{ p.latestWeightKg }} kg</b>, <b>{{ change(p.changeSinceFirst) }}</b> since {{ p.firstDate | date:'d MMM y' }}
              and <b>{{ change(p.changeSincePrevious) }}</b> since the entry before.
            </p>
            <label class="text-sm">Show
              <select [(ngModel)]="metric" class="ml-2 px-3 py-2 border border-slate-300 rounded-lg bg-white">
                @for (m of metrics; track m.key) { <option [value]="m.key">{{ m.label }}</option> }
              </select></label>
          </div>
          <app-measurement-chart [measurements]="h.measurements" [metric]="metric" [label]="metricLabel()"></app-measurement-chart>
        </div>

        <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
          <table class="w-full text-sm">
            <thead class="bg-slate-50 text-slate-600 text-left">
              <tr><th class="p-3">Date</th><th>Weight (kg)</th><th>Waist (cm)</th><th>Body fat (%)</th><th></th></tr>
            </thead>
            <tbody>
              @for (m of newestFirst(); track m.id) {
                <tr class="border-t border-slate-100">
                  <td class="p-3">{{ m.measuredOn | date:'d MMM y' }}</td>
                  <td>{{ m.weightKg }}</td><td>{{ m.waistCm ?? '-' }}</td><td>{{ m.bodyFatPct ?? '-' }}</td>
                  <td><button (click)="remove(m)" class="text-red-600 hover:underline">Delete</button></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <p class="text-slate-600">No measurements yet. Add your first one above.</p>
      }
    }
  `,
  styles: [`.input { @apply block mt-1 px-3 py-2 border border-slate-300 rounded-lg; }`]
})
export class MeasurementsComponent implements OnInit {
  maxDate = today();
  entry: MeasurementRequest = this.emptyEntry();
  history: MeasurementHistory | null = null;
  metrics: { key: Metric; label: string }[] = [
    { key: 'weightKg', label: 'Weight (kg)' },
    { key: 'waistCm', label: 'Waist (cm)' },
    { key: 'bodyFatPct', label: 'Body fat (%)' }
  ];
  metric: Metric = 'weightKg';
  message = '';
  ok = false;
  busy = false;
  change = changeText;

  constructor(private profile: ProfileService) {}

  ngOnInit() { this.load(); }

  load() {
    this.profile.getMeasurements().subscribe({
      next: h => this.history = h,
      error: err => this.show(errorText(err), false)
    });
  }

  save() {
    this.busy = true;
    this.profile.saveMeasurement(this.entry).subscribe({
      next: () => { this.show('Measurement saved', true); this.entry = this.emptyEntry(); this.load(); },
      error: err => this.show(errorText(err), false)
    });
  }

  remove(m: Measurement) {
    this.profile.deleteMeasurement(m.id).subscribe({
      next: () => { this.show('Measurement deleted', true); this.load(); },
      error: err => this.show(errorText(err), false)
    });
  }

  newestFirst() { return [...this.history!.measurements].reverse(); }

  metricLabel() { return this.metrics.find(m => m.key === this.metric)!.label; }

  private emptyEntry(): MeasurementRequest {
    return { measuredOn: today(), weightKg: null, waistCm: null, bodyFatPct: null };
  }

  private show(text: string, ok: boolean) { this.busy = false; this.message = text; this.ok = ok; }
}
