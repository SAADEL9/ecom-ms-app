import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { CreditForm } from './credit/credit-form';
import { MyRequests } from './credit/my-requests';
import { AdvisorRequests } from './advisor/advisor-requests';
import { AdvisorCustomers } from './advisor/advisor-customers';
import { Dashboard } from './advisor/dashboard';
import { AnalyticsDashboard } from './advisor/analytics-dashboard';
import { Statements } from './statements/statements';
import { roleGuard } from './auth/role.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Accounts, canActivate: [roleGuard] },
  { path: 'credit', component: CreditForm, canActivate: [roleGuard], data: { roles: ['CLIENT'] } },
  { path: 'my-requests', component: MyRequests, canActivate: [roleGuard], data: { roles: ['CLIENT'] } },
  { path: 'statements', component: Statements, canActivate: [roleGuard], data: { roles: ['CLIENT'] } },
  { path: 'advisor/requests', component: AdvisorRequests, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  { path: 'advisor/customers', component: AdvisorCustomers, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  { path: 'advisor/dashboard', component: Dashboard, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  { path: 'advisor/analytics', component: AnalyticsDashboard, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  { path: '**', redirectTo: 'accounts' },
];
