import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { errorMessage } from '../../core/error-message';
import { NetworkService } from '../../core/network.service';
import { BLOOD_TYPES, BloodRequest, displayGovernorate, GOVERNORATES, Pledge } from '../../core/models';

@Component({
  selector: 'bdn-hospital-dashboard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './hospital-dashboard.component.html',
})
export class HospitalDashboardComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly network = inject(NetworkService);

  readonly bloodTypes = BLOOD_TYPES;
  readonly governorates = GOVERNORATES;
  readonly requests = signal<BloodRequest[]>([]);
  readonly selected = signal<BloodRequest | null>(null);
  readonly pledges = signal<Pledge[]>([]);
  readonly busy = signal(false);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly success = signal('');
  readonly today = new Date().toISOString().slice(0, 16);

  readonly requestForm = this.fb.nonNullable.group({
    bloodType: ['O_NEGATIVE', Validators.required],
    governorate: ['TUNIS', Validators.required],
    city: ['', Validators.required],
    quantityBags: [1, [Validators.required, Validators.min(1)]],
    urgency: ['URGENT', Validators.required],
    contactPhone: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(15)]],
    expiresAt: [this.defaultExpiry(), Validators.required],
  });

  ngOnInit(): void {
    this.loadRequests();
  }

  formatBlood(type: string): string {
    return type.replace('_', '').replace('POSITIVE', '+').replace('NEGATIVE', '−');
  }

  formatRegion(region: string): string {
    return displayGovernorate(region);
  }

  formatDate(date: string): string {
    return new Intl.DateTimeFormat('fr-TN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' }).format(new Date(date));
  }

  selectRequest(request: BloodRequest): void {
    this.selected.set(request);
    this.pledges.set([]);
    if (request.status !== 'ACTIVE') return;
    this.network.pledges(request.id).subscribe({
      next: pledges => this.pledges.set(pledges),
      error: error => this.error.set(errorMessage(error, 'Impossible de charger les engagements.')),
    });
  }

  createRequest(): void {
    if (this.requestForm.invalid || this.busy()) {
      this.requestForm.markAllAsTouched();
      if (this.requestForm.invalid) this.error.set('Complétez les champs obligatoires de la demande.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.success.set('');
    const value = this.requestForm.getRawValue();
    this.network.createRequest({
      ...value,
      bloodType: value.bloodType,
      governorate: value.governorate as typeof GOVERNORATES[number],
      urgency: value.urgency,
      expiresAt: new Date(value.expiresAt).toISOString(),
    }).subscribe({
      next: request => {
        this.requests.update(items => [request, ...items]);
        this.selectRequest(request);
        this.success.set('La demande a été publiée et les donneurs compatibles ont été alertés.');
        this.busy.set(false);
        this.requestForm.patchValue({ city: '', quantityBags: 1 });
      },
      error: error => {
        this.error.set(errorMessage(error, 'Impossible de publier cette demande.'));
        this.busy.set(false);
      },
    });
  }

  closeRequest(status: 'FULFILLED' | 'CANCELLED'): void {
    const request = this.selected();
    if (!request || this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.network.changeStatus(request.id, status).subscribe({
      next: updated => {
        this.requests.update(items => items.map(item => item.id === updated.id ? updated : item));
        this.selected.set(updated);
        this.success.set(status === 'FULFILLED' ? 'Demande marquée comme satisfaite.' : 'Demande annulée.');
        this.busy.set(false);
      },
      error: error => {
        this.error.set(errorMessage(error, 'Impossible de modifier la demande.'));
        this.busy.set(false);
      },
    });
  }

  private loadRequests(): void {
    this.loading.set(true);
    this.network.hospitalRequests().subscribe({
      next: requests => {
        this.requests.set(requests);
        const active = requests.find(request => request.status === 'ACTIVE');
        if (active) this.selectRequest(active);
      },
      error: error => this.error.set(errorMessage(error, 'Impossible de charger les demandes.')),
      complete: () => this.loading.set(false),
    });
  }

  private defaultExpiry(): string {
    const expiry = new Date(Date.now() + 48 * 60 * 60 * 1000);
    expiry.setMinutes(expiry.getMinutes() - expiry.getTimezoneOffset());
    return expiry.toISOString().slice(0, 16);
  }
}
