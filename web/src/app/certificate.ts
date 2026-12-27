import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, input } from '@angular/core';
import { MatButton } from '@angular/material/button';

interface Certificate {
  student: string;
  course: string;
  lessons: number;
  completedAt: string;
}

/** The public page behind a certificate link: proof a student can send to anyone. */
@Component({
  selector: 'app-certificate',
  imports: [DatePipe, MatButton],
  template: `
    @if (certificate.hasValue()) {
      @let c = certificate.value();
      <article class="card certificate">
        <p class="meta">Certificate of completion</p>
        <h1>{{ c.student }}</h1>
        <p>completed every lesson of</p>
        <h2>{{ c.course }}</h2>
        <p class="meta">{{ c.lessons }} lessons · {{ c.completedAt | date: 'longDate' }}</p>
        <p class="meta">Verified by Lectern · {{ code() }}</p>
      </article>
      <button mat-stroked-button class="print" (click)="print()">Print or save as PDF</button>
    } @else if (certificate.error()) {
      <h1>No such certificate</h1>
      <p>Check the link. Lectern has no certificate with this code.</p>
    } @else {
      <p>Loading…</p>
    }
  `,
})
export class CertificatePage {
  readonly code = input.required<string>();
  protected readonly certificate = httpResource<Certificate>(() => `/api/certificates/${encodeURIComponent(this.code())}`);

  protected print(): void {
    window.print();
  }
}
