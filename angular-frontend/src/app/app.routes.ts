import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { roleGuard } from './auth/role.guard';

export const routes: Routes = [
  { path: 'accounts', component: Accounts, canActivate: [roleGuard] },
  // Later, when you build the pages:
  // { path: 'credit', component: CreditForm, canActivate: [roleGuard], data: { roles: ['CLIENT'] } },
  // { path: 'my-requests', component: MyRequests, canActivate: [roleGuard], data: { roles: ['CLIENT'] } },
  // { path: 'advisor/requests', component: AdvisorRequests, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  // { path: 'advisor/dashboard', component: Dashboard, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
];