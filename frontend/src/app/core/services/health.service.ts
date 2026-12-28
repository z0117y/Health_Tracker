import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { HealthRecord } from '../models/health.model';
import { WellnessGoals, WellnessSummary, WearableSync } from '../models/wellness.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class HealthService {
  private readonly API_URL = `${environment.apiUrl}/api/health`;

  constructor(private http: HttpClient) {}

  saveRecord(record: HealthRecord): Observable<HealthRecord> {
    return this.http.post<HealthRecord>(`${this.API_URL}/records`, record);
  }

  getRecords(): Observable<HealthRecord[]> {
    return this.http.get<HealthRecord[]>(`${this.API_URL}/records`);
  }

  getGoals(): Observable<WellnessGoals> {
    return this.http.get<WellnessGoals>(`${this.API_URL}/goals`);
  }

  saveGoals(goals: WellnessGoals): Observable<WellnessGoals> {
    return this.http.put<WellnessGoals>(`${this.API_URL}/goals`, goals);
  }

  summary(days: number): Observable<WellnessSummary> {
    return this.http.get<WellnessSummary>(`${this.API_URL}/summary`, { params: { days } });
  }

  sync(file: File): Observable<WearableSync> {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<WearableSync>(`${this.API_URL}/sync`, data);
  }

  syncLogs(): Observable<WearableSync[]> {
    return this.http.get<WearableSync[]>(`${this.API_URL}/sync`);
  }

  report(days: number, format: 'csv' | 'pdf'): Observable<Blob> {
    return this.http.get(`${this.API_URL}/report`, { params: { days, format }, responseType: 'blob' });
  }
} 