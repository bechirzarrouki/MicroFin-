import { HttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { App } from './app';
import { AuthService } from './auth.service';

describe('Staff dashboard', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        { provide: HttpClient, useValue: { get: () => of([]) } },
        { provide: AuthService, useValue: { username: 'tester', isStaff: true, isMerchant: false,
            isAdmin: true, logout: () => {}, token: async () => 'test' } }
      ]
    }).compileComponents();
    spyOn(App.prototype as any, 'connectRealtime').and.stub();
  });

  it('shows the overview and staff navigation', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('h1')?.textContent).toContain('Your finance workspace');
    expect(page.querySelector('nav')?.textContent).toContain('Payments');
    expect(page.querySelector('nav')?.textContent).toContain('Loans');
  });

  it('switches to merchant onboarding', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    fixture.componentInstance.tab = 'Merchants';
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('h1')?.textContent).toContain('Merchants');
    expect(page.textContent).toContain('Register a merchant');
  });
});
