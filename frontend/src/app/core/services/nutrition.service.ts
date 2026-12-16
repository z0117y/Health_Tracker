import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ComplianceSummary, DaySummary, DietProfile, Food, Macros,
  MealLogRequest, MealLogResponse, MealPlan
} from '../models/nutrition.model';

// Talks to the Module 4 backend: /api/nutrition
@Injectable({ providedIn: 'root' })
export class NutritionService {
  private readonly API_URL = `${environment.apiUrl}/api/nutrition`;

  constructor(private http: HttpClient) {}

  // UC4.1 / UC4.2 food catalogue
  getFoods(search = ''): Observable<Food[]> {
    const params = search ? new HttpParams().set('search', search) : undefined;
    return this.http.get<Food[]>(`${this.API_URL}/foods`, { params });
  }
  createFood(food: Food): Observable<Food> {
    return this.http.post<Food>(`${this.API_URL}/foods`, food);
  }
  updateFood(id: number, food: Food): Observable<Food> {
    return this.http.put<Food>(`${this.API_URL}/foods/${id}`, food);
  }
  deleteFood(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/foods/${id}`);
  }
  scaleFood(id: number, servings: number): Observable<Macros> {
    return this.http.get<Macros>(`${this.API_URL}/foods/${id}/scale`, { params: { servings } });
  }

  // UC4.3 diet profile
  getProfile(): Observable<DietProfile> {
    return this.http.get<DietProfile>(`${this.API_URL}/profile`);
  }
  saveProfile(profile: DietProfile): Observable<DietProfile> {
    return this.http.put<DietProfile>(`${this.API_URL}/profile`, profile);
  }

  // UC4.4 / UC4.5 meal log
  logMeal(request: MealLogRequest): Observable<MealLogResponse> {
    return this.http.post<MealLogResponse>(`${this.API_URL}/meals`, request);
  }
  getDay(date: string): Observable<DaySummary> {
    return this.http.get<DaySummary>(`${this.API_URL}/meals`, { params: { date } });
  }
  deleteMeal(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/meals/${id}`);
  }

  // UC4.6 meal plan
  getMealPlan(): Observable<MealPlan> {
    return this.http.get<MealPlan>(`${this.API_URL}/meal-plan`);
  }

  // UC4.7 summary. Pass userId only when a coach looks at a member.
  getSummary(from: string, to: string, userId?: number): Observable<ComplianceSummary> {
    const url = userId ? `${this.API_URL}/summary/${userId}` : `${this.API_URL}/summary`;
    return this.http.get<ComplianceSummary>(url, { params: { from, to } });
  }
}

// Turns an HTTP error into a short message for the page
export function errorText(err: any): string {
  return err?.error?.message || err?.message || 'Something went wrong';
}

// Today as "2026-12-16" (local time, not UTC)
export function today(offsetDays = 0): string {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}
