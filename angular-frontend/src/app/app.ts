import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { KeycloakService } from './auth/keycloak.service';
import { NotificationsBell } from './notifications/notifications-bell';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NotificationsBell],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected keycloak = inject(KeycloakService);
}