import { CommonModule } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, NgZone, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './auth.service';
import { Client, StompSubscription } from '@stomp/stompjs';
import { MerchantPortal } from './merchant-portal';

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule, MerchantPortal],
  templateUrl: './app.html',
  styleUrls: ['./app.css', './staff-workflow.css']
})
export class App implements OnInit, OnDestroy {
  private http = inject(HttpClient);
  private zone = inject(NgZone);
  auth = inject(AuthService);
  private stomp?: Client;
  private subscription?: StompSubscription;
  tab = 'Overview';
  tabs = ['Overview', 'Merchants', 'Wallets', 'Payments', 'Loans', 'Risk', 'Notifications'];
  data: Record<string, any[]> = { merchants: [], wallets: [], payments: [], products: [], loans: [], scores: [], alerts: [], notifications: [], documents: [] };
  merchantId: number | null = null;
  productId: number | null = null;
  activeLoanId: number | null = null;
  busy = false;
  error = '';
  message = '';
  merchant = { firstName: '', lastName: '', nationalId: '', email: '', phone: '', businessName: '', sector: 'RETAIL', address: '' };
  product = { code: 'MICRO-10', name: 'Micro loan', minAmount: 100, maxAmount: 5000, repaymentRate: 0.1, active: true };
  payment = { amount: 100, channel: 'MOBILE', customerPhone: '' };
  document = { type: 'NATIONAL_ID' };
  selectedFile?: File;
  refundRef: string | null = null;
  refundAmount = 10;
  refundReason = '';
  loanAmount = 300;
  repaymentAmount = 10;

  ngOnInit() { if (this.auth.isStaff) void this.refresh().then(() => this.connectRealtime()); }
  ngOnDestroy() { void this.stomp?.deactivate(); }
  selectMerchant(id: number) { this.merchantId = id; void this.refresh(); void this.subscribeNotifications(); }
  private connectRealtime() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    this.stomp = new Client({ brokerURL: `${protocol}//${window.location.host}/ws`, reconnectDelay: 5000,
      beforeConnect: async () => { this.stomp!.connectHeaders = { Authorization: `Bearer ${await this.auth.token()}` }; },
      onConnect: () => { void this.subscribeNotifications(); }
    });
    this.stomp.activate();
  }
  private async subscribeNotifications() {
    this.subscription?.unsubscribe();
    this.subscription = undefined;
    if (!this.merchantId || !this.stomp?.connected) return;
    const token = await this.auth.token();
    this.subscription = this.stomp.subscribe(`/topic/notifications/${this.merchantId}`,
      () => this.zone.run(() => { void this.refresh(); }), { Authorization: `Bearer ${token}` });
  }
  get selectedMerchant(): any { return this.data['merchants'].find(m => m.id === this.merchantId); }
  get wallet(): any { return this.data['wallets'].find(w => w.merchantId === this.merchantId); }
  get score(): any { return this.data['scores'].find(s => s.merchantId === this.merchantId); }
  get payments(): any[] { return this.data['payments'].filter(p => p.merchantId === this.merchantId); }
  get loans(): any[] { return this.data['loans'].filter(l => l.merchantId === this.merchantId); }
  get notifications(): any[] { return this.data['notifications'].filter(n => n.recipientId === this.merchantId); }
  get pendingMerchants(): any[] { return this.data['merchants'].filter(m => m.status === 'PENDING_VERIFICATION'); }
  get pendingPayments(): any[] { return this.data['payments'].filter(p => p.status === 'PENDING_REVIEW'); }
  get pendingLoans(): any[] { return this.data['loans'].filter(l => l.status === 'PENDING'); }
  get openAlerts(): any[] { return this.data['alerts'].filter(a => a.status === 'OPEN'); }
  async refresh() {
    const urls: Record<string, string> = { merchants: '/api/merchants', wallets: '/api/wallets',
      payments: '/api/transactions', products: '/api/loans/products', loans: '/api/loans',
      scores: '/api/scores', alerts: '/api/fraud/alerts', notifications: '/api/notifications' };
    const entries = Object.entries(urls);
    const results = await Promise.allSettled(entries.map(([, url]) => firstValueFrom(this.http.get<any[]>(url))));
    const failures: string[] = [];
    results.forEach((result, index) => {
      if (result.status === 'fulfilled') this.data[entries[index][0]] = result.value;
      else failures.push(entries[index][0]);
    });
    if (this.merchantId === null && this.data['merchants'].length) this.merchantId = this.data['merchants'][0].id;
    if (this.productId === null && this.data['products'].length) this.productId = this.data['products'][0].id;
    if (this.merchantId) {
      try { this.data['documents'] = await firstValueFrom(this.http.get<any[]>(`/api/merchants/${this.merchantId}/documents`)); }
      catch { failures.push('documents'); }
    } else this.data['documents'] = [];
    if (failures.length) this.error = `Could not load: ${failures.join(', ')}. Check the Docker stack.`;
  }
  async run(success: string, action: () => Promise<unknown>) {
    this.busy = true; this.error = ''; this.message = '';
    try { await action(); await this.refresh(); this.message = success; }
    catch (e) { const response = e as HttpErrorResponse;
      this.error = response.error?.message || response.error?.error || response.message || 'Request failed'; }
    finally { this.busy = false; }
  }
  createMerchant() { void this.run('Merchant submitted for verification.', async () => {
    const saved = await firstValueFrom(this.http.post<any>('/api/merchants', this.merchant));
    this.selectMerchant(saved.id);
  }); }
  review(approved: boolean) { if (!this.merchantId) return; void this.run('KYC decision saved.', () =>
    firstValueFrom(this.http.patch(`/api/merchants/${this.merchantId}/review`, {
      reviewerId: 'demo-analyst', decision: approved ? 'APPROVED' : 'REJECTED', comment: 'Dashboard review' }))); }
  selectFile(event: Event) { this.selectedFile = (event.target as HTMLInputElement).files?.[0]; }
  addDocument() { if (!this.merchantId || !this.selectedFile) return;
    const body = new FormData(); body.append('type', this.document.type); body.append('file', this.selectedFile);
    void this.run('KYC document uploaded.', () =>
      firstValueFrom(this.http.post(`/api/merchants/${this.merchantId}/documents/upload`, body))); }
  async downloadDocument(id: number, fileName: string) {
    if (!this.merchantId) return;
    try {
      const blob = await firstValueFrom(this.http.get(`/api/merchants/${this.merchantId}/documents/${id}/download`,
        { responseType: 'blob' }));
      const url = URL.createObjectURL(blob); const link = document.createElement('a');
      link.href = url; link.download = fileName; link.click(); URL.revokeObjectURL(url);
    } catch (e) { this.error = (e as HttpErrorResponse).message; }
  }
  createWallet() { if (!this.merchantId) return; void this.run('Wallet opened.', () =>
    firstValueFrom(this.http.post('/api/wallets', { merchantId: this.merchantId }))); }
  freeze(status: string) { if (!this.wallet) return; void this.run('Wallet status updated.', () =>
    firstValueFrom(this.http.patch(`/api/wallets/${this.wallet.id}/status`, { status }))); }
  createPayment() { if (!this.merchantId || !this.wallet) return; void this.run('Payment processed.', () =>
    firstValueFrom(this.http.post('/api/transactions', { reference: `PAY-${crypto.randomUUID().slice(0, 12)}`,
      merchantId: this.merchantId, walletId: this.wallet.id, ...this.payment }))); }
  approvePayment(reference: string) { void this.run('Payment approved.', () =>
    firstValueFrom(this.http.post(`/api/transactions/${reference}/approve`, {}))); }
  refundPayment(reference: string) { void this.run('Refund recorded.', () =>
    firstValueFrom(this.http.post(`/api/transactions/${reference}/refunds`, {
      amount: this.refundAmount, reason: this.refundReason, idempotencyKey: crypto.randomUUID() })));
    this.refundRef = null; }
  recompute() { if (!this.merchantId) return; void this.run('Credit score updated.', () =>
    firstValueFrom(this.http.post(`/api/scores/${this.merchantId}/recompute`, {}))); }
  createProduct() { void this.run('Loan product created.', async () => {
    const saved = await firstValueFrom(this.http.post<any>('/api/loans/products', this.product));
    this.productId = saved.id;
  }); }
  requestLoan() { if (!this.merchantId || !this.wallet || !this.productId) return;
    void this.run('Loan application submitted.', () => firstValueFrom(this.http.post('/api/loans', {
      merchantId: this.merchantId, walletId: this.wallet.id,
      productId: this.productId, requestedAmount: this.loanAmount }))); }
  decide(id: number, approved: boolean) { void this.run('Loan decision saved.', () =>
    firstValueFrom(this.http.patch(`/api/loans/${id}/decision`, { decidedBy: 'demo-analyst',
      decision: approved ? 'MANUAL_APPROVED' : 'MANUAL_REJECTED', comment: 'Dashboard review' }))); }
  disburse(id: number) { void this.run('Disbursement retried.', () =>
    firstValueFrom(this.http.post(`/api/loans/${id}/disburse`, {}))); }
  repay(id: number) { void this.run('Repayment recorded.', () =>
    firstValueFrom(this.http.post(`/api/loans/${id}/repayments`, {
      amount: this.repaymentAmount, idempotencyKey: crypto.randomUUID() }))); }
  alert(id: string) { void this.run('Alert dismissed.', () =>
    firstValueFrom(this.http.patch(`/api/fraud/alerts/${id}`, { status: 'DISMISSED' }))); }
  markRead(id: string) { void this.run('Notification marked read.', () =>
    firstValueFrom(this.http.patch(`/api/notifications/${id}/read`, {}))); }
}
