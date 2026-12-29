import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Type } from '@angular/core';
import { today } from '../core/services/nutrition.service';
import { ExercisesComponent } from './exercises.component';
import { LogSessionComponent } from './log-session.component';
import { RecommendationComponent } from './recommendation.component';
import { RoutinesComponent } from './routines.component';
import { WorkoutLayoutComponent } from './workout-layout.component';
import { WorkoutProgressComponent } from './progress.component';

// Module 3 pages with a fake backend. The JSON has the same shape as the real WorkoutController.
const API = 'http://localhost:8080/api';
const bench = { id: 1, name: 'Bench Press', muscleGroup: 'CHEST', difficulty: 'INTERMEDIATE', equipment: 'BARBELL', met: 3.5 };
const pushUp = { id: 2, name: 'Push Up', muscleGroup: 'CHEST', difficulty: 'BEGINNER', equipment: 'BODYWEIGHT', met: 3.8 };
const rope = { id: 3, name: 'Rope Jumping', muscleGroup: 'CARDIO', difficulty: 'INTERMEDIATE', equipment: 'OTHER', met: 11 };
const item = (id: number, exercise: object, trainingDay: string, sets: number, reps: number) => ({ id, exercise, trainingDay, sets, reps });
const plan = {
  id: 7, name: 'My plan', goal: 'BUILD_MUSCLE', difficulty: 'BEGINNER', restDays: 'SATURDAY,SUNDAY', coachName: null, sourceRoutineId: null,
  items: [item(1, bench, 'MONDAY', 4, 8), item(2, pushUp, 'MONDAY', 3, 10), item(3, rope, 'MONDAY', 4, 30), item(4, pushUp, 'THURSDAY', 3, 12)]
};
const coachPlan = { ...plan, id: 8, name: 'Coach plan', coachName: 'Carl Coach', sourceRoutineId: 5 };
const member = { id: 21, firstName: 'Mia', lastName: 'Member', email: 'mia@test.com', role: 'USER' };

describe('Workout pages', () => {
  let http: HttpTestingController;
  let query: Record<string, string>;

  beforeEach(() => {
    query = {};
    localStorage.setItem('role', 'USER');
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: ActivatedRoute, useFactory: () => ({ snapshot: { queryParamMap: convertToParamMap(query) } }) }
      ]
    });
  });

  afterEach(() => {
    http.verify();
    localStorage.removeItem('role');
  });

  function open<T>(component: Type<T>): ComponentFixture<T> {
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(component);
    fixture.detectChanges();
    return fixture;
  }

  async function settle(fixture: ComponentFixture<unknown>) {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  const text = (f: ComponentFixture<unknown>) => (f.nativeElement as HTMLElement).textContent!;
  const button = (f: ComponentFixture<unknown>, name: string) =>
    Array.from((f.nativeElement as HTMLElement).querySelectorAll('button')).find(b => b.textContent!.trim() === name);
  const input = (f: ComponentFixture<unknown>, name: string) =>
    (f.nativeElement as HTMLElement).querySelector<HTMLInputElement>(`input[name^="${name}"]`)!;

  function type(element: HTMLInputElement, value: string) {
    element.value = value;
    element.dispatchEvent(new Event('input', { bubbles: true }));
  }

  // ---------- Layout ----------

  it('hides Log Session and Recommendation for coaches and admins', () => {
    for (const [role, visible] of [['USER', true], ['COACH', false], ['ADMIN', false]] as const) {
      TestBed.resetTestingModule();
      localStorage.setItem('role', role);
      TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
      const page = text(open(WorkoutLayoutComponent));
      expect(page.includes('Log Session')).withContext(role).toBe(visible);
      expect(page.includes('Recommendation')).withContext(role).toBe(visible);
      expect(page).toContain('Progress');
    }
  });

  // ---------- Exercises ----------

  it('sends only the filters that are filled in, and shows server errors', async () => {
    const f = open(ExercisesComponent);
    http.expectOne(`${API}/workout/exercises`).flush([bench]);
    f.componentInstance.filter.muscle = 'CHEST';
    f.componentInstance.filter.minMet = 0;
    f.componentInstance.load();
    http.expectOne(`${API}/workout/exercises?muscle=CHEST&minMet=0`).flush([]);
    await settle(f);
    expect(text(f)).toContain('No exercise found');

    f.componentInstance.load();
    http.expectOne(r => r.url.endsWith('/exercises')).flush({ message: 'Bad MET' }, { status: 400, statusText: 'Bad Request' });
    await settle(f);
    expect(text(f)).toContain('Bad MET');
    expect(text(f)).not.toContain('No exercise found');
  });

  // ---------- Routines ----------

  async function openRoutines(list: object[] = [plan, coachPlan]) {
    const f = open(RoutinesComponent);
    http.expectOne(`${API}/workout/routines`).flush(list);
    http.expectOne(`${API}/workout/exercises`).flush([bench, pushUp, rope]);
    await settle(f);
    return f;
  }

  it('shows the coach name and no Edit button on an assigned routine', async () => {
    const f = await openRoutines([coachPlan]);
    expect(text(f)).toContain('Assigned by coach Carl Coach');
    expect(button(f, 'Edit')).toBeUndefined();
    expect(button(f, 'Delete')).toBeDefined();
    expect(button(f, 'Assign')).toBeUndefined();
  });

  it('confirms a warning, and forgets it when the form changes', async () => {
    const f = await openRoutines([plan]);
    button(f, 'Edit')!.click();
    await settle(f);
    const url = `${API}/workout/routines/7`;
    const warning = { saved: false, errors: [], warnings: ['LEGS is tired'], routine: null };

    button(f, 'Save')!.click();
    const first = http.expectOne(url);
    expect(first.request.method).toBe('PUT');
    expect(first.request.body.restDays).toEqual(['SATURDAY', 'SUNDAY']);
    expect(first.request.body.confirmed).toBeFalse();
    await settle(f);
    expect(button(f, 'Saving...')!.disabled).toBeTrue();
    first.flush(warning);
    await settle(f);
    expect(text(f)).toContain('LEGS is tired');
    expect(button(f, 'Save anyway')).toBeDefined();

    type(input(f, 'name'), 'Changed');   // a change removes the warning
    await settle(f);
    expect(button(f, 'Save anyway')).toBeUndefined();

    button(f, 'Save')!.click();
    const second = http.expectOne(url);
    expect(second.request.body.confirmed).toBeFalse();
    second.flush(warning);
    await settle(f);
    button(f, 'Save anyway')!.click();
    const third = http.expectOne(url);
    expect(third.request.body).toEqual({ ...second.request.body, confirmed: true });
    third.flush({ saved: true, errors: [], warnings: ['LEGS is tired'], routine: plan });
    http.expectOne(`${API}/workout/routines`).flush([plan]);
    await settle(f);
    expect(text(f)).toContain('Routine saved');
  });

  it('offers no way to save a routine with errors', async () => {
    const f = await openRoutines([plan]);
    button(f, 'Edit')!.click();
    await settle(f);
    button(f, 'Save')!.click();
    http.expectOne(`${API}/workout/routines/7`).flush({ saved: false, errors: ['No rest day'], warnings: ['LEGS is tired'], routine: null });
    await settle(f);
    expect(text(f)).toContain('No rest day');
    expect(button(f, 'Save anyway')).toBeUndefined();
  });

  it('disables Save for a new routine until it is complete', async () => {
    const f = await openRoutines([]);
    button(f, 'New routine')!.click();
    await settle(f);
    expect(button(f, 'Save')!.disabled).toBeTrue();
    f.componentInstance.form!.name = 'New';
    f.componentInstance.form!.rows[0].exerciseId = 1;
    await settle(f);
    expect(button(f, 'Save')!.disabled).toBeFalse();
    for (const wrong of [0, 21, 2.5]) {
      f.componentInstance.form!.rows[0].sets = wrong;
      await settle(f);
      expect(button(f, 'Save')!.disabled).withContext(`${wrong} sets`).toBeTrue();
    }
  });

  it('lets a coach assign a routine to a member', async () => {
    localStorage.setItem('role', 'COACH');
    const f = open(RoutinesComponent);
    http.expectOne(`${API}/workout/routines`).flush([plan]);
    http.expectOne(`${API}/workout/exercises`).flush([bench]);
    http.expectOne(`${API}/profile/overview`).flush({ user: {}, members: [{ user: member }] });
    await settle(f);
    f.componentInstance.startAssign(f.componentInstance.routines[0]);
    f.componentInstance.assign(f.componentInstance.routines[0]);
    const request = http.expectOne(`${API}/workout/routines/7/assign`);
    expect(request.request.body).toEqual({ memberId: 21 });
    request.flush({ message: 'This member already has this routine' }, { status: 409, statusText: 'Conflict' });
    await settle(f);
    expect(text(f)).toContain('This member already has this routine');
  });

  // ---------- Log Session ----------

  async function openLog(biometrics: object | null) {
    const f = open(LogSessionComponent);
    http.expectOne(`${API}/workout/sessions`).flush([]);
    http.expectOne(`${API}/profile/biometrics`).flush(biometrics);
    http.expectOne(`${API}/workout/exercises`).flush([bench, pushUp, rope]);
    http.expectOne(`${API}/workout/routines`).flush([plan]);
    http.expectOne(`${API}/workout/routines/starter`).flush([]);
    await settle(f);
    return f;
  }

  it('fills the rows of the recommended day and sends 1 x 1 for cardio', async () => {
    query = { routineId: '7', day: 'MONDAY' };
    const f = await openLog({ weightKg: 68 });
    const page = f.componentInstance;
    expect(page.rows.map(r => r.exerciseId)).toEqual([1, 2, 3]);
    expect(page.bodyWeightKg).toBe(68);
    expect(button(f, 'Save session')!.disabled).toBeTrue();   // minutes and weight are still empty

    page.rows.forEach(r => r.minutes = 20);
    page.rows[0].weightKg = 60;
    await settle(f);
    expect(button(f, 'Save session')!.disabled).toBeFalse();
    button(f, 'Save session')!.click();
    const request = http.expectOne(r => r.method === 'POST');
    expect(request.request.body).toEqual({
      sessionDate: today(), routineName: 'My plan', bodyWeightKg: 68,
      entries: [
        { exerciseId: 1, sets: 4, reps: 8, weightKg: 60, minutes: 20 },
        { exerciseId: 2, sets: 3, reps: 10, weightKg: 0, minutes: 20 },
        { exerciseId: 3, sets: 1, reps: 1, weightKg: 0, minutes: 20 }
      ]
    });
    const session = {
      id: 9, sessionDate: today(), routineName: 'My plan', bodyWeightKg: 68, totalCalories: 79.3,
      entries: [{ id: 1, exercise: bench, sets: 4, reps: 8, weightKg: 60, minutes: 20, calories: 79.3, newRecord: true }]
    };
    request.flush(session);
    http.expectOne(`${API}/workout/sessions`).flush([session]);
    await settle(f);
    expect(text(f)).toMatch(/\d+ \w+ \d{4}, My plan/);   // the history below the form
    expect(text(f)).toContain('4 x 8 x 60 kg, 20 min');
    expect(text(f)).toContain('79.3 kcal burned');
    expect(text(f)).toContain('New record');
  });

  it('works without a profile', async () => {
    const f = await openLog(null);
    expect(text(f)).toContain('Your profile has no weight yet');
    const page = f.componentInstance;
    Object.assign(page.rows[0], { exerciseId: 3, minutes: 10 });
    page.bodyWeightKg = 70;
    await settle(f);
    expect(button(f, 'Save session')!.disabled).toBeFalse();
    page.save();
    http.expectOne(r => r.method === 'POST').flush({ message: 'Server says no' }, { status: 400, statusText: 'Bad Request' });
    await settle(f);
    expect(text(f)).toContain('Server says no');
    expect(page.rows[0].minutes).toBe(10);   // nothing typed is lost
  });

  it('uses the local date in Malaysia just after midnight', () => {
    // 00:30 on 5 January in Malaysia is still 4 January in UTC, so toISOString would give the wrong day
    jasmine.clock().install().mockDate(new Date(2027, 0, 5, 0, 30));
    try {
      expect(today()).toBe('2027-01-05');
    } finally {
      jasmine.clock().uninstall();
      http = TestBed.inject(HttpTestingController);
    }
  });

  // ---------- Progress ----------

  const details = (trend: string, tip: string) => ({
    exercise: bench, progress: { best: 60, bestOneRepMax: 80, trend, tip },
    history: [{ sessionId: 1, sessionDate: '2027-01-02', volume: 1500 }, { sessionId: 2, sessionDate: '2027-01-04', volume: 1800 }]
  });

  it('shows my own progress, also without enough data', async () => {
    const f = open(WorkoutProgressComponent);
    http.expectOne(`${API}/workout/progress`).flush([bench]);
    http.expectOne(`${API}/workout/progress/1`).flush(details('NOT_ENOUGH_DATA', ''));
    await settle(f);
    expect(text(f)).toContain('Not enough data');
    expect(text(f)).toContain('Log at least 3 sessions');
    expect((f.nativeElement as HTMLElement).querySelector('canvas')).toBeTruthy();
  });

  it('asks a coach to choose a member first', async () => {
    localStorage.setItem('role', 'COACH');
    const f = open(WorkoutProgressComponent);
    http.expectOne(`${API}/profile/overview`).flush({ user: {}, members: [{ user: member }] });
    await settle(f);
    f.componentInstance.memberId = 21;
    f.componentInstance.loadExercises();
    http.expectOne(`${API}/workout/members/21/progress`).flush([]);
    await settle(f);
    expect(text(f)).toContain('This member has not logged a workout yet');
  });

  // ---------- Recommendation ----------

  it('shows cards, the rest day message and the no-routine message', async () => {
    const f = open(RecommendationComponent);
    const answer = async (body: object) => {
      f.componentInstance.load();
      http.expectOne(`${API}/workout/recommendations?goal=BUILD_MUSCLE`).flush(body);
      await settle(f);
    };
    await answer({ restDay: false, message: '', days: [
      { routineId: 7, routineName: 'My plan', difficulty: 'BEGINNER', day: 'MONDAY', daysRested: 3, reason: 'CHEST rested for 3 days' }] });
    expect(text(f)).toContain('CHEST rested for 3 days');
    const link = (f.nativeElement as HTMLElement).querySelector('a')!;
    expect(link.getAttribute('href')).toBe('/workout/log?routineId=7&day=MONDAY');
    await answer({ restDay: true, message: 'Take a rest day.', days: [] });
    expect(text(f)).toContain('Take a rest day.');
    await answer({ restDay: false, message: 'No routine has this goal', days: [] });
    expect(text(f)).toContain('No routine has this goal');
  });
});
