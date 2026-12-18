import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { KeycloakService } from './keycloak.service';

export const roleGuard: CanActivateFn = (route) => {
  const keycloak = inject(KeycloakService);
  const router = inject(Router);
  const required: string[] = route.data?.['roles'] ?? [];

  if (required.length === 0 || required.some((r) => keycloak.hasRole(r))) {
    return true;
  }
  return router.parseUrl('/');
};