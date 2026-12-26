import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { RouterLink } from '@angular/router';
import { catchError, debounceTime, distinctUntilChanged, map, of, startWith, switchMap } from 'rxjs';
import { Card, price, why } from './api';
import { Auth } from './auth';

@Component({
  selector: 'app-catalog',
  imports: [ReactiveFormsModule, RouterLink, MatButton, MatFormFieldModule, MatInput],
  template: `
    <h1>Short courses for developers</h1>
    <p class="lead">Read the outline, enrol, and keep your place lesson by lesson.</p>

    @if (!auth.signedIn && auth.available()) {
      <div class="demo" role="group" aria-label="Demo accounts">
        <span>Try it with a demo account, password <code>Demo-pass-2026</code>:</span>
        <button mat-stroked-button (click)="auth.signIn('sara')">Student</button>
        <button mat-stroked-button (click)="auth.signIn('tarek')">Instructor</button>
      </div>
    }

    <mat-form-field appearance="outline" class="search">
      <mat-label>Search courses</mat-label>
      <input matInput type="search" [formControl]="text" />
    </mat-form-field>

    @if (results(); as r) {
      @if (r.error) {
        <p class="notice bad" role="alert">{{ r.error }}</p>
      } @else if (!r.courses.length) {
        <p>No course matches that search.</p>
      } @else {
        <ul class="grid">
          @for (course of r.courses; track course.id) {
            <li class="card">
              <h2><a [routerLink]="['/courses', course.id]">{{ course.title }}</a></h2>
              <p>{{ course.summary }}</p>
              <p class="meta">
                <span>{{ course.instructor }} · {{ course.lessons }} lessons</span>
                <strong>{{ price(course.priceCents) }}</strong>
              </p>
            </li>
          }
        </ul>
      }
    } @else {
      <p>Loading courses…</p>
    }
  `,
})
export class Catalog {
  protected readonly auth = inject(Auth);
  private readonly http = inject(HttpClient);
  protected readonly price = price;
  protected readonly text = new FormControl('', { nonNullable: true });

  /** Waits for a pause in typing, and drops the answer to an older search when a newer one starts. */
  protected readonly results = toSignal(
    this.text.valueChanges.pipe(
      debounceTime(250),
      map((value) => value.trim()),
      startWith(''),
      distinctUntilChanged(),
      switchMap((q) =>
        this.http.get<Card[]>('/api/courses', { params: { q } }).pipe(
          map((courses) => ({ courses, error: '' })),
          catchError((error) => of({ courses: [] as Card[], error: why(error) })),
        ),
      ),
    ),
  );
}
