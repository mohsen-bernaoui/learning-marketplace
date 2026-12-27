import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, Routes, withComponentInputBinding } from '@angular/router';
import { Auth, authInterceptor, signedInOnly } from './auth';
import { Catalog } from './catalog';
import { CertificatePage } from './certificate';
import { Course } from './course';
import { Learning, StudyPage } from './learning';
import { Teach } from './teach';

const routes: Routes = [
  { path: '', component: Catalog, title: 'Courses · Lectern' },
  { path: 'courses/:id', component: Course, title: 'Course · Lectern' },
  { path: 'learning', component: Learning, canActivate: [signedInOnly], title: 'My learning · Lectern' },
  { path: 'learning/:id', component: StudyPage, canActivate: [signedInOnly], title: 'Lessons · Lectern' },
  { path: 'teach', component: Teach, canActivate: [signedInOnly], title: 'Teach · Lectern' },
  { path: 'certificates/:code', component: CertificatePage, title: 'Certificate · Lectern' },
  { path: '**', redirectTo: '' },
];

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideAppInitializer(() => inject(Auth).init()),
  ],
};
