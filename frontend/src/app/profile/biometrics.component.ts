import { Component, OnInit } from '@angular/core';
import { DecimalPipe, LowerCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProfileService } from '../core/services/profile.service';
import { errorText } from '../core/services/nutrition.service';
import { ACTIVITY_LEVELS, Biometrics, BiometricsRequest } from '../core/models/profile.model';

// UC1.3 Manage Biometric Profile: the backend calculates BMI, BMR and TDEE when it saves
@Component({
  selector: 'app-biometrics',
  standalone: true,
  imports: [FormsModule, DecimalPipe, LowerCasePipe],
  template: `
    <h1 class="text-2xl font-bold text-slate-800 mb-6">Biometric Profile</h1>
    @if (message) { <div role="status" class="mb-4 p-3 rounded-lg" [class]="ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'">{{ message }}</div> }

    <div class="grid lg:grid-cols-2 gap-6 items-start">
      <form #form="ngForm" (ngSubmit)="save()" class="bg-white rounded-xl border border-slate-200 p-6 grid grid-cols-2 gap-4">
        <label class="text-sm">Height (cm)
          <input type="number" name="height" [(ngModel)]="body.heightCm" required min="100" max="250" step="0.1" class="input"></label>
        <label class="text-sm">Weight (kg)
          <input type="number" name="weight" [(ngModel)]="body.weightKg" required min="30" max="300" step="0.1" class="input"></label>
        <label class="text-sm">Date of birth
          <input type="date" name="birthDate" [(ngModel)]="body.birthDate" required class="input"></label>
        <label class="text-sm">Gender
          <select name="gender" [(ngModel)]="body.gender" required class="input">
            <option value="" disabled>Choose</option>
            <option value="MALE">Male</option>
            <option value="FEMALE">Female</option>
          </select></label>
        <label class="text-sm col-span-2">Activity level
          <select name="activity" [(ngModel)]="body.activityLevel" required class="input">
            <option value="" disabled>Choose</option>
            @for (a of levels; track a.value) { <option [value]="a.value">{{ a.label }}</option> }
          </select></label>
        <button type="submit" [disabled]="form.invalid || busy"
                class="col-span-2 justify-self-start px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 disabled:opacity-60">Save and calculate</button>
      </form>

      @if (result; as r) {
        <div class="bg-white rounded-xl border border-slate-200 divide-y divide-slate-100">
          <div class="p-5">
            <p class="text-sm text-slate-500">Body Mass Index (BMI)</p>
            <p class="text-2xl font-bold text-slate-800">{{ r.bmi ?? '-' }}
              <span class="text-base font-medium text-slate-600 capitalize">{{ r.bmiCategory | lowercase }}</span></p>
            <p class="text-sm text-slate-500">Normal is 18.5 to 24.9.</p>
          </div>
          <div class="p-5">
            <p class="text-sm text-slate-500">Basal Metabolic Rate (BMR)</p>
            <p class="text-2xl font-bold text-slate-800">{{ (r.bmr | number) ?? '-' }} <span class="text-base font-medium text-slate-600">kcal per day</span></p>
            <p class="text-sm text-slate-500">What your body burns at rest.</p>
          </div>
          <div class="p-5">
            <p class="text-sm text-slate-500">Total Daily Energy Expenditure (TDEE)</p>
            <p class="text-2xl font-bold text-slate-800">{{ (r.tdee | number) ?? '-' }} <span class="text-base font-medium text-slate-600">kcal per day</span></p>
            <p class="text-sm text-slate-500">BMR plus your activity. Eat about this much to keep your weight.</p>
          </div>
        </div>
      }
    </div>
  `,
  styles: [`.input { @apply w-full mt-1 px-3 py-2 border border-slate-300 rounded-lg bg-white; }`]
})
export class BiometricsComponent implements OnInit {
  body: BiometricsRequest = { heightCm: null, weightKg: null, birthDate: '', gender: '', activityLevel: '' };
  result: Biometrics | null = null;
  levels = ACTIVITY_LEVELS;
  message = '';
  ok = false;
  busy = false;

  constructor(private profile: ProfileService) {}

  ngOnInit() {
    this.profile.getBiometrics().subscribe({
      next: b => {
        this.result = b;
        if (b) {
          this.body = {
            heightCm: b.heightCm, weightKg: b.weightKg, birthDate: b.birthDate,
            gender: b.gender, activityLevel: b.activityLevel
          };
        }
      },
      error: err => this.show(errorText(err), false)
    });
  }

  save() {
    this.busy = true;
    this.profile.saveBiometrics(this.body).subscribe({
      next: b => { this.result = b; this.show('Profile saved', true); },
      error: err => this.show(errorText(err), false)
    });
  }

  private show(text: string, ok: boolean) { this.busy = false; this.message = text; this.ok = ok; }
}
