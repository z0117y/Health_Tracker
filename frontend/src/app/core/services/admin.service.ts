import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuditEntry, Role, User } from '../models/auth.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private readonly API_URL = `${environment.apiUrl}/api/admin`;

  constructor(private http: HttpClient) {}

  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.API_URL}/users`);
  }

  setRole(userId: number, role: Role): Observable<User> {
    return this.http.put<User>(`${this.API_URL}/users/${userId}/role`, { role });
  }

  // coachId = null removes the coach
  assignCoach(memberId: number, coachId: number | null): Observable<User> {
    return this.http.put<User>(`${this.API_URL}/users/${memberId}/coach`, { coachId });
  }

  suspend(userId: number): Observable<User> {
    return this.http.put<User>(`${this.API_URL}/users/${userId}/suspend`, {});
  }

  reactivate(userId: number): Observable<User> {
    return this.http.put<User>(`${this.API_URL}/users/${userId}/reactivate`, {});
  }

  getAuditLog(email: string, action: string): Observable<AuditEntry[]> {
    const params: Record<string, string> = { email };
    if (action) {
      params['action'] = action;
    }
    return this.http.get<AuditEntry[]>(`${this.API_URL}/audit`, { params });
  }
}
