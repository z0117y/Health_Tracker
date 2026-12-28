import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { HealthService } from '../core/services/health.service';
import { WellnessDay, WellnessGoals, WellnessSummary, WearableSync } from '../core/models/wellness.model';

@Component({
  selector: 'app-wellness',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './wellness.component.html'
})
export class WellnessComponent implements OnInit {
  readonly formClass = 'block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm';
  readonly buttonClass = 'rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50';
  readonly metrics = [
    { key: 'steps', label: 'Steps', max: 100000, step: 1 },
    { key: 'calories', label: 'Active calories (kcal)', max: 10000, step: 1 },
    { key: 'sleep', label: 'Sleep (hours)', max: 24, step: 0.1 },
    { key: 'water', label: 'Water (ml)', max: 15000, step: 1 }
  ] as const;
  readonly periods = ['daily', 'weekly'] as const;
  today = this.localDate(new Date());
  record = this.emptyRecord(this.today);
  goals?: WellnessGoals;
  summary?: WellnessSummary;
  logs: WearableSync[] = [];
  days = 7;
  file?: File;
  busy = false;
  loadingSummary = false;
  message = '';
  error = '';
  private summaryRequest = 0;
  private readonly recordsByDate = new Map<string, WellnessDay>();

  constructor(private health: HealthService) {}

  ngOnInit(): void {
    this.refreshSummary();
    this.refreshLogs();
    this.health.getGoals().subscribe({
      next: goals => this.goals = goals,
      error: error => this.showError(error)
    });
    this.refreshRecords();
  }

  selectDate(date: string): void {
    const saved = this.recordsByDate.get(date);
    this.record = saved ? { ...saved } : this.emptyRecord(date);
  }

  saveRecord(): void {
    const record = { ...this.record };
    this.run(this.health.saveRecord({ ...record, date: record.date + 'T00:00:00' }), () => {
      this.recordsByDate.set(record.date, record);
      this.message = 'Daily record saved.';
      this.refreshSummary();
    });
  }

  saveGoals(): void {
    if (!this.goals) return;
    this.run(this.health.saveGoals(this.goals), goals => {
      this.goals = goals;
      this.message = 'Goals updated.';
      this.refreshSummary();
    });
  }

  selectFile(input: HTMLInputElement): void {
    this.file = input.files?.[0];
  }

  importFile(input: HTMLInputElement): void {
    if (!this.file) return;
    this.run(this.health.sync(this.file), result => {
      this.message = 'Imported ' + result.imported + ' records. Skipped ' + result.skipped + ' duplicate dates.';
      this.file = undefined;
      input.value = '';
      this.refreshSummary();
      this.refreshLogs();
      this.refreshRecords();
    });
  }

  setPeriod(days: number): void {
    this.days = days;
    this.refreshSummary();
  }

  download(format: 'csv' | 'pdf'): void {
    const days = this.days;
    this.run(this.health.report(days, format), blob => {
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'wellness-' + days + 'd.' + format;
      link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    });
  }

  private refreshRecords(): void {
    const startingRecord = { ...this.record };
    this.health.getRecords().subscribe({
      next: records => {
        this.recordsByDate.clear();
        for (const record of records) {
          if (!record.date) continue;
          const date = record.date instanceof Date ? this.localDate(record.date) : record.date.slice(0, 10);
          if (this.recordsByDate.has(date)) continue;
          const { steps, calories, heartRate, sleep, water } = record;
          this.recordsByDate.set(date, { date, steps, calories, heartRate, sleep, water });
        }
        if (JSON.stringify(this.record) === JSON.stringify(startingRecord)) {
          this.selectDate(this.record.date);
        }
      },
      error: error => this.showError(error)
    });
  }

  private refreshSummary(): void {
    const request = ++this.summaryRequest;
    this.loadingSummary = true;
    this.health.summary(this.days).subscribe({
      next: summary => {
        if (request !== this.summaryRequest) return;
        this.summary = summary;
        this.loadingSummary = false;
      },
      error: error => {
        if (request !== this.summaryRequest) return;
        this.summary = undefined;
        this.loadingSummary = false;
        this.showError(error);
      }
    });
  }

  private refreshLogs(): void {
    this.health.syncLogs().subscribe({
      next: logs => this.logs = logs,
      error: error => this.showError(error)
    });
  }

  private run<T>(request: Observable<T>, success: (value: T) => void): void {
    this.busy = true;
    this.message = '';
    this.error = '';
    request.subscribe({
      next: value => {
        this.busy = false;
        success(value);
      },
      error: error => {
        this.busy = false;
        this.showError(error);
      }
    });
  }

  private showError(error: HttpErrorResponse): void {
    this.error = error.error?.message || (error.status === 401 ? 'Please log in again.' : 'Could not complete the request.');
  }

  private emptyRecord(date: string): WellnessDay {
    return { date, steps: 0, calories: 0, heartRate: 0, sleep: 0, water: 0 };
  }

  private localDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return year + '-' + month + '-' + day;
  }
}
