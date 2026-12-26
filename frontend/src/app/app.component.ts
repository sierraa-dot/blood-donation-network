import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'bdn-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    @if (auth.isAuthenticated()) {
      <header class="topbar">
        <a class="brand" routerLink="/" aria-label="Réseau Don"><span class="brand-mark"><span></span></span><span>Réseau<span class="brand-accent">Don</span></span></a>
        <nav class="topnav" aria-label="Navigation principale">
          @if (auth.role() === 'DONOR') { <a routerLink="/donor" routerLinkActive="nav-active">Mon espace</a> }
          @if (auth.role() === 'HOSPITAL') { <a routerLink="/hospital" routerLinkActive="nav-active">Coordination</a> }
        </nav>
        <div class="topbar-account"><span class="account-email">{{ auth.session()?.email }}</span><button type="button" class="logout-button" (click)="logout()">Déconnexion <span aria-hidden="true">↗</span></button></div>
      </header>
    }
    <router-outlet />
  `,
})
export class AppComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
