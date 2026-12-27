import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, input, linkedSignal, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButton } from '@angular/material/button';
import { MatProgressBar } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { Enrolment, price, Receipt, Study, why } from './api';

@Component({
  selector: 'app-learning',
  imports: [RouterLink, MatProgressBar, DatePipe],
  template: `
    <h1>My learning</h1>
    @if (enrolments.error()) {
      <p class="notice bad" role="alert">Your courses could not be loaded. Reload to try again.</p>
    } @else if (enrolments.hasValue()) {
      <ul class="grid">
        @for (e of enrolments.value(); track e.id) {
          <li class="card">
            <h2><a [routerLink]="['/learning', e.id]">{{ e.title }}</a></h2>
            <mat-progress-bar [value]="e.lessons ? (e.completed / e.lessons) * 100 : 0" [attr.aria-label]="e.title + ' progress'" />
            <p class="meta">{{ e.completed }} of {{ e.lessons }} lessons done</p>
            @if (e.certificate) {
              <a [routerLink]="['/certificates', e.certificate]">Certificate</a>
            }
          </li>
        } @empty {
          <li>You are not enrolled in a course yet. <a routerLink="/">Browse courses</a>.</li>
        }
      </ul>
    } @else {
      <p>Loading…</p>
    }

    @if (receipts.hasValue() && receipts.value().length) {
      <h2>Payments</h2>
      <table class="receipts">
        <thead><tr><th>Date</th><th>Amount</th><th>Result</th></tr></thead>
        <tbody>
          @for (r of receipts.value(); track r.id) {
            <tr>
              <td>{{ r.createdAt | date: 'medium' }}</td>
              <td>{{ price(r.amountCents) }}</td>
              <td>{{ r.status === 'SUCCEEDED' ? 'Paid' : r.status === 'DECLINED' ? 'Declined' : 'Pending' }}</td>
            </tr>
          }
        </tbody>
      </table>
    }
  `,
})
export class Learning {
  protected readonly price = price;
  protected readonly enrolments = httpResource<Enrolment[]>(() => '/api/enrolments');
  protected readonly receipts = httpResource<Receipt[]>(() => '/api/payments');
}

@Component({
  selector: 'app-study',
  imports: [RouterLink, MatButton, MatProgressBar],
  template: `
    <a routerLink="/learning">← My learning</a>
    @if (loaded.error()) {
      <h1>Lessons not found</h1>
    } @else if (study(); as s) {
      <h1>{{ s.enrolment.title }}</h1>
      <p role="status">{{ s.enrolment.completed }} of {{ s.enrolment.lessons }} lessons done</p>
      <mat-progress-bar [value]="(s.enrolment.completed / s.enrolment.lessons) * 100" aria-label="Course progress" />
      @if (problem()) {
        <p class="notice bad" role="alert">{{ problem() }}</p>
      }
      @if (s.enrolment.certificate) {
        <p class="notice">
          You finished the course.
          <a [routerLink]="['/certificates', s.enrolment.certificate]">View your certificate</a>
        </p>
      }
      @for (lesson of s.lessons; track lesson.id; let i = $index) {
        <article class="card">
          <h2>{{ i + 1 }}. {{ lesson.title }}</h2>
          <p class="content">{{ lesson.content }}</p>
          @if (lesson.done) {
            <p class="done">✓ Done</p>
          } @else {
            <button mat-stroked-button (click)="complete(lesson.id)">Mark as done</button>
          }
        </article>
      }
    } @else {
      <p>Loading…</p>
    }
  `,
})
export class StudyPage {
  readonly id = input.required<string>();
  private readonly http = inject(HttpClient);
  protected readonly loaded = httpResource<Study>(() => `/api/enrolments/${this.id()}`);
  protected readonly study = linkedSignal(() => (this.loaded.hasValue() ? this.loaded.value() : undefined));
  protected readonly problem = signal('');

  protected complete(lessonId: number): void {
    this.http.put<Study>(`/api/enrolments/${this.id()}/lessons/${lessonId}`, null).subscribe({
      next: (study) => this.study.set(study),
      error: (error) => this.problem.set(why(error)),
    });
  }
}
