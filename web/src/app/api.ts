import { HttpErrorResponse } from '@angular/common/http';

export interface Card {
  id: number;
  title: string;
  summary: string;
  priceCents: number;
  instructor: string;
  published: boolean;
  lessons: number;
}
export interface Detail {
  course: Card;
  outline: string[];
}
export interface Enrolment {
  id: string;
  courseId: number;
  title: string;
  lessons: number;
  completed: number;
  /** The code of the certificate, once every lesson is done. */
  certificate: string | null;
}
export interface Study {
  enrolment: Enrolment;
  lessons: { id: number; title: string; content: string; done: boolean }[];
}
export interface Receipt {
  id: number;
  amountCents: number;
  status: 'PENDING' | 'SUCCEEDED' | 'DECLINED';
  createdAt: string;
}

export const price = (cents: number) =>
  cents === 0 ? 'Free' : new Intl.NumberFormat('en', { style: 'currency', currency: 'EUR' }).format(cents / 100);

/** The sentence the service sent, or one the reader can act on. */
export const why = (error: unknown): string =>
  (error instanceof HttpErrorResponse && error.error?.detail) ||
  'The platform is not answering. Try again in a moment.';
