import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { errorText } from '../../core/services/nutrition.service';

// UC1.2 Reset Password with OTP: ask for a code, then use it to set a new password
@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-50 to-slate-100 px-4 py-12">
      <div class="w-full max-w-[440px]">
        <div class="text-center mb-8">
          <h1 class="text-2xl font-semibold text-slate-800">Reset your password</h1>
          <p class="text-slate-600 mt-2">
            {{ step === 'email' ? 'Enter your email and we will send you a 6-digit code.'
             : step === 'code' ? 'If the email has an account, a code was sent. It works for 10 minutes.'
             : 'Your password was changed.' }}
          </p>
        </div>

        <div class="bg-white rounded-2xl shadow-xl shadow-slate-200 p-8">
          @if (error) { <div role="alert" class="mb-6 p-4 rounded-lg bg-red-50 text-red-600 text-sm">{{ error }}</div> }

          @if (step === 'email') {
            <form #emailForm="ngForm" (ngSubmit)="sendCode()" class="space-y-5">
              <label class="label">Email address
                <input type="email" name="email" [(ngModel)]="email" required email class="input" placeholder="name@example.com">
              </label>
              <button type="submit" [disabled]="emailForm.invalid || busy" class="button">Send code</button>
            </form>
          } @else if (step === 'code') {
            <form #codeForm="ngForm" (ngSubmit)="reset()" class="space-y-5">
              <label class="label">6-digit code
                <input name="code" [(ngModel)]="code" required pattern="[0-9]{6}" inputmode="numeric" maxlength="6"
                       autocomplete="one-time-code" class="input">
              </label>
              <label class="label">New password (at least 6 characters)
                <input type="password" name="newPassword" [(ngModel)]="newPassword" required minlength="6"
                       autocomplete="new-password" class="input">
              </label>
              <label class="label">Confirm new password
                <input type="password" name="confirmPassword" [(ngModel)]="confirmPassword" required
                       autocomplete="new-password" class="input">
              </label>
              <button type="submit" [disabled]="codeForm.invalid || busy" class="button">Change password</button>
              <button type="button" (click)="sendCode()" [disabled]="busy" class="w-full text-sm text-indigo-600 hover:underline">Send a new code</button>
              <p class="text-sm text-slate-500">After 5 wrong tries, wait 10 minutes before you ask for a new code.</p>
            </form>
          } @else {
            <a routerLink="/login" class="button block text-center">Go to sign in</a>
          }
        </div>
        @if (step !== 'done') {
          <p class="mt-6 text-center"><a routerLink="/login" class="text-indigo-600 font-medium hover:underline">Back to sign in</a></p>
        }
      </div>
    </div>
  `,
  styles: [`
    .label { @apply block text-sm font-medium text-slate-700; }
    .input { @apply block w-full mt-1.5 px-4 py-2.5 text-sm text-slate-800 bg-slate-50 border border-slate-200 rounded-lg; }
    .button { @apply w-full py-2.5 px-4 bg-indigo-600 text-white text-sm font-semibold rounded-lg hover:bg-indigo-700 disabled:opacity-60; }
  `]
})
export class ForgotPasswordComponent {
  step: 'email' | 'code' | 'done' = 'email';
  email = '';
  code = '';
  newPassword = '';
  confirmPassword = '';
  error = '';
  busy = false;

  constructor(private auth: AuthService) {}

  sendCode() {
    this.start();
    this.auth.forgotPassword(this.email).subscribe({
      next: () => { this.busy = false; this.code = ''; this.step = 'code'; },
      error: err => this.fail(err)
    });
  }

  reset() {
    this.start();
    this.auth.resetPassword({
      email: this.email, code: this.code, newPassword: this.newPassword, confirmPassword: this.confirmPassword
    }).subscribe({
      next: () => { this.busy = false; this.step = 'done'; },
      error: err => this.fail(err)
    });
  }

  private start() { this.busy = true; this.error = ''; }

  private fail(err: unknown) { this.busy = false; this.error = errorText(err); }
}
