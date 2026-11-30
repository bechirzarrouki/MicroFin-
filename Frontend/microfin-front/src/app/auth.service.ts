import { HttpInterceptorFn } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { from, switchMap } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly client = new Keycloak({
    url: `${window.location.protocol}//${window.location.hostname}:8180`,
    realm: 'microfin',
    clientId: 'microfin-web'
  });
  async init(): Promise<void> {
    await this.client.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
  }
  get username(): string { return this.client.tokenParsed?.['preferred_username'] as string || 'User'; }
  get roles(): string[] {
    const access = this.client.tokenParsed?.['realm_access'] as { roles?: string[] } | undefined;
    return access?.roles ?? [];
  }
  get isAdmin(): boolean { return this.roles.includes('ADMIN'); }
  get isAnalyst(): boolean { return this.roles.includes('ANALYST'); }
  get isMerchant(): boolean { return this.roles.includes('MERCHANT') && !this.isAdmin && !this.isAnalyst; }
  get isStaff(): boolean { return this.isAdmin || this.isAnalyst; }
  async token(): Promise<string> {
    await this.client.updateToken(30);
    return this.client.token || '';
  }
  logout(): void { void this.client.logout({ redirectUri: window.location.origin }); }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  if (!request.url.startsWith('/api/')) return next(request);
  return from(auth.token()).pipe(switchMap(token => next(request.clone({
    setHeaders: { Authorization: `Bearer ${token}` }
  }))));
};
