import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Biometrics, BiometricsRequest, Measurement, MeasurementHistory, MeasurementRequest, ProfileOverview
} from '../models/profile.model';
import { environment } from '../../../environments/environment';

// Module 1: calls the backend at /api/profile
@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly API_URL = `${environment.apiUrl}/api/profile`;

  constructor(private http: HttpClient) {}

  // null when the member has not filled it in yet
  getBiometrics(): Observable<Biometrics | null> {
    return this.http.get<Biometrics | null>(`${this.API_URL}/biometrics`);
  }

  saveBiometrics(request: BiometricsRequest): Observable<Biometrics> {
    return this.http.put<Biometrics>(`${this.API_URL}/biometrics`, request);
  }

  getMeasurements(): Observable<MeasurementHistory> {
    return this.http.get<MeasurementHistory>(`${this.API_URL}/measurements`);
  }

  saveMeasurement(request: MeasurementRequest): Observable<Measurement> {
    return this.http.post<Measurement>(`${this.API_URL}/measurements`, request);
  }

  deleteMeasurement(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/measurements/${id}`);
  }

  getOverview(): Observable<ProfileOverview> {
    return this.http.get<ProfileOverview>(`${this.API_URL}/overview`);
  }

  getMember(id: number): Observable<ProfileOverview> {
    return this.http.get<ProfileOverview>(`${this.API_URL}/members/${id}`);
  }
}
