import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Exercise, ExerciseFilter, FitnessGoal, ProgressResponse, Recommendation,
  Routine, RoutineRequest, RoutineResult, SessionRequest, WorkoutSession
} from '../models/workout.model';

// Talks to the Module 3 backend: /api/workout
@Injectable({ providedIn: 'root' })
export class WorkoutApiService {
  private readonly API_URL = `${environment.apiUrl}/api/workout`;

  constructor(private http: HttpClient) {}

  // UC3.1 exercises. Only the filters that are filled in are sent.
  getExercises(filter: Partial<ExerciseFilter> = {}): Observable<Exercise[]> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filter)) {
      if (value !== null && value !== '') {
        params = params.set(key, value);
      }
    }
    return this.http.get<Exercise[]>(`${this.API_URL}/exercises`, { params });
  }

  // UC3.2 / UC3.3 routines. Check "saved" in the result: errors and warnings are not HTTP errors.
  getRoutines(): Observable<Routine[]> {
    return this.http.get<Routine[]>(`${this.API_URL}/routines`);
  }
  getStarterRoutines(): Observable<Routine[]> {
    return this.http.get<Routine[]>(`${this.API_URL}/routines/starter`);
  }
  saveRoutine(id: number | null, request: RoutineRequest): Observable<RoutineResult> {
    return id === null
      ? this.http.post<RoutineResult>(`${this.API_URL}/routines`, request)
      : this.http.put<RoutineResult>(`${this.API_URL}/routines/${id}`, request);
  }
  deleteRoutine(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/routines/${id}`);
  }

  // UC3.4 a coach assigns a routine
  assignRoutine(id: number, memberId: number): Observable<Routine> {
    return this.http.post<Routine>(`${this.API_URL}/routines/${id}/assign`, { memberId });
  }

  // UC3.5 sessions
  logSession(request: SessionRequest): Observable<WorkoutSession> {
    return this.http.post<WorkoutSession>(`${this.API_URL}/sessions`, request);
  }
  getSessions(): Observable<WorkoutSession[]> {
    return this.http.get<WorkoutSession[]>(`${this.API_URL}/sessions`);
  }
  deleteSession(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/sessions/${id}`);
  }

  // UC3.6 progress. Pass memberId only when a coach looks at a member.
  getLoggedExercises(memberId?: number): Observable<Exercise[]> {
    return this.http.get<Exercise[]>(this.progressUrl(memberId));
  }
  getProgress(exerciseId: number, memberId?: number): Observable<ProgressResponse> {
    return this.http.get<ProgressResponse>(`${this.progressUrl(memberId)}/${exerciseId}`);
  }

  // UC3.7 recommendation
  getRecommendation(goal: FitnessGoal): Observable<Recommendation> {
    return this.http.get<Recommendation>(`${this.API_URL}/recommendations`, { params: { goal } });
  }

  private progressUrl(memberId?: number): string {
    return memberId ? `${this.API_URL}/members/${memberId}/progress` : `${this.API_URL}/progress`;
  }
}
