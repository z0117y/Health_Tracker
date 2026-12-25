import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const authGuard = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.isLoggedIn()) {
    return true;
  }

  router.navigate(['/login']);
  return false;
};

// Admin pages. The backend checks the role too.
export const adminGuard = () => {
  const router = inject(Router);
  return inject(AuthService).isAdmin() || router.parseUrl('/login');
};
 