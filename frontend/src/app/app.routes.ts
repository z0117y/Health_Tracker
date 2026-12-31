import { Routes } from '@angular/router';
import { LoginComponent } from './auth/login/login.component';
import { RegisterComponent } from './auth/register/register.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { HistoryComponent } from './history/history.component';
import { AdminComponent } from './admin/admin.component';
import { adminGuard, authGuard } from './core/guards/auth.guard';
import { ForgotPasswordComponent } from './auth/forgot-password/forgot-password.component';
import { ProfileLayoutComponent } from './profile/profile-layout.component';
import { ProfileOverviewComponent } from './profile/profile-overview.component';
import { MemberDetailComponent } from './profile/member-detail.component';
import { BiometricsComponent } from './profile/biometrics.component';
import { MeasurementsComponent } from './profile/measurements.component';
import { NutritionLayoutComponent } from './nutrition/nutrition-layout.component';
import { FoodCatalogueComponent } from './nutrition/food-catalogue.component';
import { DietProfileComponent } from './nutrition/diet-profile.component';
import { MealLogComponent } from './nutrition/meal-log.component';
import { MealPlanComponent } from './nutrition/meal-plan.component';
import { NutritionSummaryComponent } from './nutrition/nutrition-summary.component';

export const routes: Routes = [
  {
  path: 'booking',
  loadComponent: () =>
    import('./booking/booking.component')
      .then(m => m.BookingComponent),
  canActivate: [authGuard]
},
  { path: '', redirectTo: '/login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'history', component: HistoryComponent, canActivate: [authGuard] },
  {
    path: 'wellness',
    loadComponent: () => import('./wellness/wellness.component').then(m => m.WellnessComponent),
    canActivate: [authGuard]
  },
  { path: 'admin', component: AdminComponent, canActivate: [adminGuard] },
  // Module 1: User Profile
  {
    path: 'profile',
    component: ProfileLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', component: ProfileOverviewComponent, pathMatch: 'full' },
      { path: 'members/:id', component: MemberDetailComponent },
      { path: 'biometrics', component: BiometricsComponent },
      { path: 'measurements', component: MeasurementsComponent }
    ]
  },
  // Module 3: Workout. Loaded only when it is opened, to keep the first download small.
  {
    path: 'workout',
    loadComponent: () => import('./workout/workout-layout.component').then(m => m.WorkoutLayoutComponent),
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'exercises', pathMatch: 'full' },
      { path: 'exercises', loadComponent: () => import('./workout/exercises.component').then(m => m.ExercisesComponent) },
      { path: 'routines', loadComponent: () => import('./workout/routines.component').then(m => m.RoutinesComponent) },
      { path: 'log', loadComponent: () => import('./workout/log-session.component').then(m => m.LogSessionComponent) },
      { path: 'progress', loadComponent: () => import('./workout/progress.component').then(m => m.WorkoutProgressComponent) },
      { path: 'recommendation', loadComponent: () => import('./workout/recommendation.component').then(m => m.RecommendationComponent) }
    ]
  },
  // Module 4: Nutrition
  {
    path: 'nutrition',
    component: NutritionLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'meals', pathMatch: 'full' },
      { path: 'meals', component: MealLogComponent },
      { path: 'foods', component: FoodCatalogueComponent },
      { path: 'plan', component: MealPlanComponent },
      { path: 'summary', component: NutritionSummaryComponent },
      { path: 'profile', component: DietProfileComponent }
    ]
  }
]; 