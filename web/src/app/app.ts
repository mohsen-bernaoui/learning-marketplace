import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from './auth';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatButton],
  template: `
    <a class="skip" href="#main">Skip to content</a>
    <header>
      <a class="brand" routerLink="/">Lectern</a>
      <nav aria-label="Main">
        <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">Courses</a>
        @if (auth.signedIn) {
          <a routerLink="/learning" routerLinkActive="on">My learning</a>
        }
        @if (auth.teaches) {
          <a routerLink="/teach" routerLinkActive="on">Teach</a>
        }
      </nav>
      @if (auth.signedIn) {
        <span class="who">{{ auth.name }}</span>
        <button mat-button (click)="auth.signOut()">Sign out</button>
      } @else if (auth.available()) {
        <button mat-flat-button (click)="auth.signIn()">Sign in</button>
      }
    </header>
    <main id="main" tabindex="-1">
      @if (!auth.available()) {
        <p class="notice bad">Sign-in is not available right now. You can still browse.</p>
      }
      <router-outlet />
    </main>
  `,
})
export class App {
  protected readonly auth = inject(Auth);
}
