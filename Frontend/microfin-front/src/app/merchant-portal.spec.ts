import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { MerchantPortal } from './merchant-portal';

describe('Merchant portal', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MerchantPortal],
      providers: [
        { provide: AuthService, useValue: { username: 'demo-merchant', logout: () => {}, token: async () => 'test' } },
        { provide: HttpClient, useValue: { get: (path: string) => {
          if (path === '/api/me/profile') return of({ id: 123, businessName: 'My Shop',
            firstName: 'Demo', lastName: 'Merchant', status: 'VERIFIED' });
          if (path === '/api/me/wallet') return of({ id: 456, balance: 50, status: 'ACTIVE' });
          if (path === '/api/me/score') return of({ score: 620, maxEligibleAmount: 300 });
          return of([]);
        } } }
      ]
    }).compileComponents();
    spyOn(MerchantPortal.prototype as any, 'connectRealtime').and.stub();
  });

  it('shows only the linked merchant data and self-service actions', async () => {
    const fixture = TestBed.createComponent(MerchantPortal);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('h1')?.textContent).toContain('My Shop');
    expect(page.textContent).toContain('50.00 TND');
    expect(page.textContent).toContain('YOUR NEXT STEP');
    fixture.componentInstance.tab = 'Sales';
    fixture.detectChanges();
    expect(page.textContent).toContain('Record a customer payment');
    fixture.componentInstance.tab = 'Credit';
    fixture.detectChanges();
    expect(page.textContent).toContain('Apply for a microloan');
    expect(page.textContent).not.toContain('Freeze');
  });

  it('offers business setup when a signed-in merchant has no profile', async () => {
    const post = jasmine.createSpy('post').and.returnValue(of({ id: 124 }));
    TestBed.overrideProvider(HttpClient, { useValue: {
      get: (path: string) => path === '/api/me/profile'
        ? throwError(() => new HttpErrorResponse({ status: 404 })) : of([]), post
    } });
    const fixture = TestBed.createComponent(MerchantPortal);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('Tell us about your business');
    fixture.componentInstance.registration.businessName = 'New Shop';
    fixture.componentInstance.createProfile();
    expect(post).toHaveBeenCalledWith('/api/me/profile',
      jasmine.objectContaining({ businessName: 'New Shop' }));
  });
});
