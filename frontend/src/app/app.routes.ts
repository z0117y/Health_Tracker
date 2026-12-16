import { Routes } from '@angular/router';
import { LoginComponent } from './auth/login/login.component';
import { RegisterComponent } from './auth/register/register.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { HistoryComponent } from './history/history.component';
import { AdminComponent } from './admin/admin.component';
import { authGuard } from './core/guards/auth.guard';
import { NutritionLayoutComponent } from './nutrition/nutrition-layout.component';
import { FoodCatalogueComponent } from './nutrition/food-catalogue.component';
import { DietProfileComponent } from './nutrition/diet-profile.component';
import { MealLogComponent } from './nutrition/meal-log.component';
import { MealPlanComponent } from './nutrition/meal-plan.component';
import { NutritionSummaryComponent } from './nutrition/nutrition-summary.component';

export const routes: Routes = [
  { path: '', redirectTo: '/login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'history', component: HistoryComponent, canActivate: [authGuard] },
  { path: 'admin', component: AdminComponent, canActivate: [authGuard] },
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