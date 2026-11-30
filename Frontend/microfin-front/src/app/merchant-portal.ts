import { CommonModule } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, NgZone, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Client, StompSubscription } from '@stomp/stompjs';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './auth.service';

@Component({
  selector: 'app-merchant-portal',
  imports: [CommonModule, FormsModule],
  templateUrl: './merchant-portal.html',
  styleUrls: ['./merchant-portal.css', './merchant-experience.css']
})
export class MerchantPortal implements OnInit, OnDestroy {
  private http = inject(HttpClient);
  private zone = inject(NgZone);
  auth = inject(AuthService);
  private stomp?: Client;
  private subscription?: StompSubscription;
  tab = 'Home';
  tabs = ['Home', 'Sales', 'Credit', 'Updates', 'Account'];
  profile: any = null;
  ready = false;
  unlinked = false;
  registration = { firstName: '', lastName: '', nationalId: '', email: '', phone: '',
    businessName: '', sector: 'RETAIL', address: '' };
  editingProfile = false;
  wallet: any = null;
  score: any = null;
  data: Record<string, any[]> = { documents: [], operations: [], payments: [], loans: [], products: [], notifications: [] };
  payment = { amount: 100, channel: 'MOBILE', customerPhone: '' };
  document = { type: 'NATIONAL_ID' };
  selectedFile?: File;
  loanProductId: number | null = null;
  loanAmount = 300;
  busy = false;
  error = '';
  message = '';

  get nextStep(): { text: string; action: string; button: string } {
    if (this.profile?.status === 'REJECTED')
      return { text: 'Your verification was not approved. Correct your details and upload updated evidence to resubmit.',
        action: 'Account', button: 'Update business details' };
    if (this.profile?.status !== 'VERIFIED')
      return { text: 'Your account needs KYC approval. Check that your national ID and trade register are listed.',
        action: 'Account', button: 'View KYC documents' };
    if (!this.wallet)
      return { text: 'Your verification is complete. A staff member can now open your wallet.',
        action: 'Account', button: 'View account' };
    if (!this.data['payments'].length)
      return { text: 'Record your first sale to start building a business-based credit score.',
        action: 'Sales', button: 'Record a sale' };
    if (!this.score)
      return { text: 'We are calculating your first credit score from your sales. Refresh in a moment.',
        action: 'Credit', button: 'View credit' };
    if (this.score.maxEligibleAmount < 100)
      return { text: 'Keep recording sales. Your credit eligibility grows with verified revenue.',
        action: 'Sales', button: 'View sales' };
    return { text: 'Your business activity can now support a microloan application.',
      action: 'Credit', button: 'Explore credit' };
  }

  ngOnInit() { void this.refresh().then(() => { if (this.profile) this.connectRealtime(); }); }
  ngOnDestroy() { void this.stomp?.deactivate(); }

  async refresh() {
    this.error = '';
    try { this.profile = await firstValueFrom(this.http.get<any>('/api/me/profile')); this.unlinked = false; }
    catch (e) {
      if ((e as HttpErrorResponse).status === 404) { this.unlinked = true; return; }
      this.error = this.describe(e, 'Could not load your account.'); return;
    }
    const paths: Record<string, string> = {
      wallet: '/api/me/wallet', score: '/api/me/score', documents: '/api/me/documents',
      operations: '/api/me/wallet/operations', payments: '/api/me/payments',
      loans: '/api/me/loans', products: '/api/me/loan-products',
      notifications: '/api/me/notifications'
    };
    const entries = Object.entries(paths);
    const results = await Promise.allSettled(entries.map(([, path]) => firstValueFrom(this.http.get<any>(path))));
    const failures: string[] = [];
    results.forEach((result, index) => {
      const key = entries[index][0];
      if (result.status === 'fulfilled') {
        if (key === 'wallet' || key === 'score') (this as any)[key] = result.value;
        else this.data[key] = result.value;
      } else if ((result.reason as HttpErrorResponse).status === 404 &&
                 (key === 'wallet' || key === 'score' || key === 'operations')) {
        if (key === 'wallet' || key === 'score') (this as any)[key] = null;
        else this.data[key] = [];
      } else failures.push(key);
    });
    if (this.loanProductId === null && this.data['products'].length)
      this.loanProductId = this.data['products'].find(p => p.active)?.id ?? null;
    if (failures.length) this.error = `Could not load: ${failures.join(', ')}`;
    this.ready = true;
  }
  private describe(error: unknown, fallback: string): string {
    const response = error as HttpErrorResponse;
    return response.error?.message || response.error?.error || fallback;
  }
  private async run(success: string, action: () => Promise<unknown>) {
    this.busy = true; this.error = ''; this.message = '';
    try { await action(); await this.refresh(); this.message = success; }
    catch (error) { this.error = this.describe(error, 'Request failed'); }
    finally { this.busy = false; }
  }
  selectFile(event: Event) { this.selectedFile = (event.target as HTMLInputElement).files?.[0]; }
  createProfile() { void this.run('Business profile created. Upload your KYC documents to continue.', () =>
    firstValueFrom(this.http.post('/api/me/profile', this.registration)).then(() => {
      this.tab = 'Account';
    })); }
  startProfileEdit() {
    this.registration = { firstName: this.profile.firstName, lastName: this.profile.lastName,
      nationalId: this.profile.nationalId, email: this.profile.email, phone: this.profile.phone,
      businessName: this.profile.businessName, sector: this.profile.sector, address: this.profile.address };
    this.editingProfile = true;
  }
  updateProfile() { void this.run('Business profile resubmitted for verification.', () =>
    firstValueFrom(this.http.put('/api/me/profile', this.registration)).then(() => {
      this.editingProfile = false;
    })); }
  addDocument() { if (!this.selectedFile) return;
    const body = new FormData(); body.append('type', this.document.type); body.append('file', this.selectedFile);
    void this.run('KYC document uploaded.', () =>
      firstValueFrom(this.http.post('/api/me/documents/upload', body))); }
  async downloadDocument(id: number, fileName: string) {
    try {
      const blob = await firstValueFrom(this.http.get(`/api/me/documents/${id}/download`,
        { responseType: 'blob' }));
      const url = URL.createObjectURL(blob); const link = document.createElement('a');
      link.href = url; link.download = fileName; link.click(); URL.revokeObjectURL(url);
    } catch (e) { this.error = this.describe(e, 'Download failed'); }
  }
  createPayment() { void this.run('Payment submitted.', () =>
    firstValueFrom(this.http.post('/api/me/payments', this.payment))); }
  requestLoan() { if (!this.loanProductId) return; void this.run('Loan application submitted.', () =>
    firstValueFrom(this.http.post('/api/me/loans', {
      productId: this.loanProductId, requestedAmount: this.loanAmount }))); }

  private connectRealtime() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    this.stomp = new Client({ brokerURL: `${protocol}//${window.location.host}/ws`, reconnectDelay: 5000,
      beforeConnect: async () => { this.stomp!.connectHeaders = { Authorization: `Bearer ${await this.auth.token()}` }; },
      onConnect: () => { void this.subscribe(); }
    });
    this.stomp.activate();
  }
  private async subscribe() {
    this.subscription?.unsubscribe();
    if (!this.profile?.id || !this.stomp?.connected) return;
    const token = await this.auth.token();
    this.subscription = this.stomp.subscribe(`/topic/notifications/${this.profile.id}`,
      () => this.zone.run(() => { void this.refresh(); }), { Authorization: `Bearer ${token}` });
  }
}
