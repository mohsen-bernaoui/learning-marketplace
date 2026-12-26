import { HttpInterceptorFn } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { from, switchMap } from 'rxjs';

/** Single sign-on through Keycloak (authorization code with PKCE). Browsing needs no account. */
@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly keycloak = new Keycloak({
    url: 'http://localhost:8182',
    realm: 'learning',
    clientId: 'learning-web',
  });

  /** False when the sign-in service could not be reached. */
  readonly available = signal(true);

  async init(): Promise<void> {
    try {
      await this.keycloak.init({
        onLoad: 'check-sso',
        silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });
    } catch {
      this.available.set(false);
    }
  }

  get signedIn(): boolean {
    return !!this.keycloak.authenticated;
  }

  get name(): string {
    return (this.keycloak.tokenParsed?.['name'] as string | undefined) ?? '';
  }

  /** Only decides what the screen offers. The services check every request themselves. */
  get teaches(): boolean {
    return this.keycloak.realmAccess?.roles.includes('INSTRUCTOR') ?? false;
  }

  /** `who` pre-fills the username, for the demo accounts. */
  signIn(who?: string, path = location.pathname): Promise<void> {
    return this.keycloak.login({ loginHint: who, redirectUri: location.origin + path });
  }

  signOut(): Promise<void> {
    return this.keycloak.logout({ redirectUri: `${location.origin}/` });
  }

  async token(): Promise<string | undefined> {
    if (!this.signedIn) return undefined;
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.keycloak.clearToken();
    }
    return this.keycloak.token;
  }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  // Only our own API ever sees the token.
  if (!request.url.startsWith('/api/')) return next(request);
  return from(inject(Auth).token()).pipe(
    switchMap((token) =>
      next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request),
    ),
  );
};

export const signedInOnly: CanActivateFn = (_route, state) => {
  const auth = inject(Auth);
  if (auth.signedIn) return true;
  if (!auth.available()) return inject(Router).createUrlTree(['/']);
  void auth.signIn(undefined, state.url);
  return false;
};
