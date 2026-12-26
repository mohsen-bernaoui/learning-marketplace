import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Observable } from 'rxjs';
import { Card, price, why } from './api';
import { Auth } from './auth';

@Component({
  selector: 'app-teach',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatInput],
  template: `
    <h1>Teach</h1>
    @if (!auth.teaches) {
      <p>This account cannot create courses.</p>
    } @else {
      @if (problem()) {
        <p class="notice bad" role="alert">{{ problem() }}</p>
      }
      <div class="split">
        <section>
          <h2>Your courses</h2>
          <ul class="stack">
            @for (course of courses.hasValue() ? courses.value() : []; track course.id) {
              <li class="card">
                <h3>{{ course.title }}</h3>
                <p class="meta">{{ course.published ? 'Published' : 'Draft' }} · {{ course.lessons }} lessons · {{ price(course.priceCents) }}</p>
                <div class="row">
                  <button mat-stroked-button [attr.aria-pressed]="editing() === course.id" (click)="editing.set(course.id)">Add a lesson</button>
                  @if (!course.published) {
                    <button mat-flat-button (click)="publish(course.id)">Publish</button>
                  }
                </div>
                @if (editing() === course.id) {
                  <form [formGroup]="lesson" (ngSubmit)="addLesson(course.id)">
                    <mat-form-field><mat-label>Lesson title</mat-label><input matInput formControlName="title" maxlength="120" /></mat-form-field>
                    <mat-form-field><mat-label>Lesson text</mat-label><textarea matInput formControlName="content" rows="5"></textarea></mat-form-field>
                    <button mat-flat-button [disabled]="lesson.invalid">Save lesson</button>
                  </form>
                }
              </li>
            }
          </ul>
        </section>
        <form class="card" [formGroup]="course" (ngSubmit)="create()">
          <h2>New course</h2>
          <mat-form-field><mat-label>Title</mat-label><input matInput formControlName="title" maxlength="120" /></mat-form-field>
          <mat-form-field><mat-label>Summary</mat-label><textarea matInput formControlName="summary" rows="3" maxlength="600"></textarea></mat-form-field>
          <mat-form-field><mat-label>Price in euros (0 is free)</mat-label><input matInput type="number" formControlName="price" min="0" max="1000" /></mat-form-field>
          <button mat-flat-button [disabled]="course.invalid">Create draft</button>
        </form>
      </div>
    }
  `,
})
export class Teach {
  protected readonly auth = inject(Auth);
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder).nonNullable;
  protected readonly price = price;
  protected readonly courses = httpResource<Card[]>(() => (this.auth.teaches ? '/api/courses/mine' : undefined));
  protected readonly editing = signal(0);
  protected readonly problem = signal('');
  private readonly courseForm = viewChild(FormGroupDirective);

  protected readonly course = this.fb.group({
    title: ['', [Validators.required]],
    summary: ['', [Validators.required]],
    price: [0, [Validators.required, Validators.min(0), Validators.max(1000)]],
  });
  protected readonly lesson = this.fb.group({ title: ['', Validators.required], content: ['', Validators.required] });

  protected create(): void {
    const { title, summary, price: euros } = this.course.getRawValue();
    this.save(this.http.post('/api/courses', { title, summary, priceCents: Math.round(euros * 100) }), () =>
      this.course.reset(),
    );
  }

  protected addLesson(id: number): void {
    this.save(this.http.post(`/api/courses/${id}/lessons`, this.lesson.getRawValue()), () => {
      this.lesson.reset();
      this.editing.set(0);
    });
  }

  protected publish(id: number): void {
    this.save(this.http.put(`/api/courses/${id}/publish`, null));
  }

  private save(request: Observable<unknown>, done?: () => void): void {
    this.problem.set('');
    request.subscribe({
      next: () => {
        done?.();
        this.courses.reload();
      },
      error: (error) => this.problem.set(why(error)),
    });
  }
}
