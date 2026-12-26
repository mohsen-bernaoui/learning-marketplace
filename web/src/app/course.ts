import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, input, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatRadioModule } from '@angular/material/radio';
import { Router, RouterLink } from '@angular/router';
import { Detail, Enrolment, price, why } from './api';
import { Auth } from './auth';

@Component({
  selector: 'app-course',
  imports: [RouterLink, MatButton, MatRadioModule],
  template: `
    <a routerLink="/">← All courses</a>
    @if (detail.error()) {
      <h1>Course not found</h1>
    } @else if (detail.hasValue()) {
      @let course = detail.value().course;
      <div class="split">
        <section>
          <h1>{{ course.title }}</h1>
          <p class="lead">{{ course.summary }}</p>
          <p>Taught by {{ course.instructor }}</p>
          <h2>{{ course.lessons }} lessons</h2>
          <ol class="outline">
            @for (title of detail.value().outline; track $index) {
              <li>{{ title }}</li>
            }
          </ol>
        </section>
        <aside class="card">
          <p class="price">{{ price(course.priceCents) }}</p>
          @if (mine(); as enrolment) {
            <p>You are enrolled.</p>
            <a mat-flat-button [routerLink]="['/learning', enrolment.id]">Continue learning</a>
          } @else if (!auth.signedIn) {
            <button mat-flat-button (click)="auth.signIn()">Sign in to enrol</button>
          } @else {
            @if (course.priceCents > 0) {
              <fieldset>
                <legend>Test card</legend>
                <mat-radio-group [value]="card()" (change)="card.set($event.value)" aria-label="Test card">
                  <mat-radio-button value="tok_visa">Card that pays</mat-radio-button>
                  <mat-radio-button value="tok_declined">Card that is declined</mat-radio-button>
                </mat-radio-group>
                <small>No real payment is made and no card details are asked for.</small>
              </fieldset>
            }
            <button mat-flat-button [disabled]="busy()" (click)="enrol(course.id)">
              {{ course.priceCents > 0 ? 'Pay and enrol' : 'Enrol for free' }}
            </button>
          }
          @if (problem()) {
            <p class="notice bad" role="alert">{{ problem() }}</p>
          }
        </aside>
      </div>
    } @else {
      <p>Loading…</p>
    }
  `,
})
export class Course {
  readonly id = input.required<string>();
  protected readonly auth = inject(Auth);
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  protected readonly price = price;

  protected readonly detail = httpResource<Detail>(() => `/api/courses/${this.id()}`);
  private readonly enrolments = httpResource<Enrolment[]>(() => (this.auth.signedIn ? '/api/enrolments' : undefined));
  protected readonly card = signal('tok_visa');
  protected readonly busy = signal(false);
  protected readonly problem = signal('');

  protected mine(): Enrolment | undefined {
    return this.enrolments.hasValue() ? this.enrolments.value().find((e) => e.courseId === Number(this.id())) : undefined;
  }

  protected enrol(courseId: number): void {
    this.busy.set(true);
    this.problem.set('');
    this.http.post<Enrolment>('/api/enrolments', { courseId, paymentToken: this.card() }).subscribe({
      next: (enrolment) => void this.router.navigate(['/learning', enrolment.id]),
      error: (error) => {
        this.problem.set(why(error));
        this.busy.set(false);
      },
    });
  }
}
