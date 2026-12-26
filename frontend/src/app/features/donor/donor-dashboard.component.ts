import { CommonModule } from '@angular/common';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AlertSocketService } from '../../core/alert-socket.service';
import { errorMessage } from '../../core/error-message';
import { NetworkService } from '../../core/network.service';
import { BloodRequest, displayGovernorate, DonorProfile } from '../../core/models';

@Component({
  selector: 'bdn-donor-dashboard',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './donor-dashboard.component.html',
})
export class DonorDashboardComponent implements OnInit, OnDestroy {
  private readonly network = inject(NetworkService);
  private readonly socket = inject(AlertSocketService);

  readonly profile = signal<DonorProfile | null>(null);
  readonly requests = signal<BloodRequest[]>([]);
  readonly busy = signal(false);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly connected = signal(false);
  readonly liveAlert = signal<BloodRequest | null>(null);

  ngOnInit(): void {
    this.load();
    this.socket.connect(alert => this.receiveAlert(alert), state => this.connected.set(state));
  }

  ngOnDestroy(): void {
    this.socket.disconnect();
  }

  get eligibleDate(): Date | null {
    const lastDate = this.profile()?.lastDonationDate;
    if (!lastDate) return null;
    const [year, month, day] = lastDate.split('-').map(Number);
    const targetMonth = month - 1 + 3;
    const maxDay = new Date(Date.UTC(year, targetMonth + 1, 0)).getUTCDate();
    return new Date(Date.UTC(year, targetMonth, Math.min(day, maxDay)));
  }

  get canBecomeAvailable(): boolean {
    const date = this.eligibleDate;
    return !date || date.getTime() <= new Date(new Date().toDateString()).getTime();
  }

  formatBlood(type: string): string {
    return type.replace('_', '').replace('POSITIVE', '+').replace('NEGATIVE', '−');
  }

  formatRegion(region: string): string {
    return displayGovernorate(region);
  }

  formatDate(date: string): string {
    return new Intl.DateTimeFormat('fr-TN', { day: 'numeric', month: 'short' }).format(new Date(date));
  }

  toggleAvailability(): void {
    const donor = this.profile();
    if (!donor || this.busy()) return;
    const next = !donor.available;
    if (next && !this.canBecomeAvailable) {
      this.error.set(`Vous pourrez redevenir disponible à partir du ${this.eligibleDate?.toLocaleDateString('fr-TN')}.`);
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.network.setAvailability(next).subscribe({
      next: profile => this.profile.set(profile),
      error: error => this.error.set(errorMessage(error, 'Impossible de modifier votre disponibilité.')),
      complete: () => this.busy.set(false),
    });
  }

  commit(request: BloodRequest): void {
    this.busy.set(true);
    this.error.set('');
    this.network.pledge(request.id).subscribe({
      next: () => {
        this.requests.update(items => items.map(item => item.id === request.id
          ? { ...item, pledgedDonors: item.pledgedDonors + 1,
              alreadyPledged: true, myPledgeStatus: 'COMMITTED' }
          : item));
        this.busy.set(false);
      },
      error: error => {
        this.error.set(error instanceof HttpErrorResponse && error.status === 409
          ? 'Vous êtes déjà engagé pour cette demande.'
          : errorMessage(error, 'Votre engagement n’a pas pu être enregistré.'));
        if (error instanceof HttpErrorResponse && error.status === 409) this.refreshRequests();
        this.busy.set(false);
      },
    });
  }

  withdraw(request: BloodRequest): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.network.withdrawPledge(request.id).subscribe({
      next: () => {
        this.requests.update(items => items.map(item => item.id === request.id
          ? { ...item, pledgedDonors: Math.max(0, item.pledgedDonors - 1),
              alreadyPledged: false, myPledgeStatus: 'WITHDRAWN' }
          : item));
        this.busy.set(false);
      },
      error: error => {
        this.error.set(errorMessage(error, 'Impossible d’annuler votre engagement.'));
        this.busy.set(false);
      },
    });
  }

  dismissAlert(): void {
    this.liveAlert.set(null);
  }

  private load(): void {
    this.loading.set(true);
    this.error.set('');
    this.network.donorProfile().subscribe({
      next: profile => this.profile.set(profile),
      error: error => this.error.set(errorMessage(error, 'Impossible de charger votre profil.')),
      complete: () => this.loading.set(false),
    });
    this.refreshRequests();
  }

  private refreshRequests(): void {
    this.network.matchingRequests().subscribe({
      next: requests => this.requests.set(requests),
      error: error => this.error.set(errorMessage(error, 'Impossible de charger les alertes.')),
    });
  }

  private receiveAlert(alert: BloodRequest): void {
    this.requests.update(current => [alert, ...current.filter(item => item.id !== alert.id)]);
    this.liveAlert.set(alert);
  }
}
