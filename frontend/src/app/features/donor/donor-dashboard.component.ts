import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { AlertSocketService } from '../../core/alert-socket.service';
import { errorMessage } from '../../core/error-message';
import { NetworkService } from '../../core/network.service';
import { BLOOD_TYPES, BloodRequest, BloodType, displayGovernorate, DonorPledgeHistory, DonorProfile, PledgeStatusNotification, Urgency } from '../../core/models';
import { DonorRequestMapComponent } from './donor-request-map.component';

@Component({
  selector: 'bdn-donor-dashboard',
  standalone: true,
  imports: [CommonModule, DonorRequestMapComponent],
  templateUrl: './donor-dashboard.component.html',
})
export class DonorDashboardComponent implements OnInit, OnDestroy {
  private readonly network = inject(NetworkService);
  private readonly socket = inject(AlertSocketService);

  readonly profile = signal<DonorProfile | null>(null);
  readonly requests = signal<BloodRequest[]>([]);
  readonly mapVisible = signal(false);
  readonly pledgeHistory = signal<DonorPledgeHistory[]>([]);
  readonly activeTab = signal<'requests' | 'history'>('requests');
  readonly historyLoading = signal(false);
  readonly historyLoaded = signal(false);
  readonly selectedCertificate = signal<DonorPledgeHistory | null>(null);
  readonly bloodTypes = BLOOD_TYPES;
  readonly urgencyLevels: Urgency[] = ['NORMAL', 'URGENT', 'CRITICAL'];
  readonly bloodTypeFilter = signal<BloodType | 'ALL'>('ALL');
  readonly urgencyFilter = signal<Urgency | 'ALL'>('ALL');
  readonly locationFilter = signal('');
  readonly filteredRequests = computed(() => {
    const bloodType = this.bloodTypeFilter();
    const urgency = this.urgencyFilter();
    const location = this.locationFilter().trim().toLocaleLowerCase('fr-TN');
    return this.requests().filter(request => {
      const matchesLocation = !location || `${request.city} ${displayGovernorate(request.governorate)}`
        .toLocaleLowerCase('fr-TN').includes(location);
      return (bloodType === 'ALL' || request.bloodType === bloodType)
        && (urgency === 'ALL' || request.urgency === urgency)
        && matchesLocation;
    });
  });
  readonly busy = signal(false);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly connected = signal(false);
  readonly liveAlert = signal<BloodRequest | null>(null);
  readonly liveNotice = signal('');

  ngOnInit(): void {
    this.load();
    this.socket.connect(
      alert => this.receiveAlert(alert),
      update => this.receivePledgeUpdate(update),
      state => this.connected.set(state));
  }

  ngOnDestroy(): void {
    this.socket.disconnect();
  }

  get eligibleDate(): Date | null {
    const nextDate = this.profile()?.nextEligibleDate;
    if (!nextDate) return null;
    const [year, month, day] = nextDate.split('-').map(Number);
    return new Date(Date.UTC(year, month - 1, day));
  }

  get canBecomeAvailable(): boolean {
    return (this.profile()?.daysUntilEligible ?? 0) === 0;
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

  formatEligibleDate(date: string): string {
    const [year, month, day] = date.split('-');
    return `${day}/${month}/${year}`;
  }

  setBloodTypeFilter(value: string): void {
    this.bloodTypeFilter.set(value as BloodType | 'ALL');
  }

  setUrgencyFilter(value: string): void {
    this.urgencyFilter.set(value as Urgency | 'ALL');
  }

  resetFilters(): void {
    this.bloodTypeFilter.set('ALL');
    this.urgencyFilter.set('ALL');
    this.locationFilter.set('');
  }

  toggleMap(): void {
    this.mapVisible.update(visible => !visible);
  }

  inspectRequest(request: BloodRequest): void {
    this.activeTab.set('requests');
    this.mapVisible.set(false);
    setTimeout(() => document.getElementById(`donor-request-${request.id}`)
      ?.scrollIntoView({ behavior: 'smooth', block: 'center' }), 0);
  }

  showRequests(): void {
    this.activeTab.set('requests');
  }

  showHistory(): void {
    this.activeTab.set('history');
    if (this.historyLoaded() || this.historyLoading()) return;
    this.historyLoading.set(true);
    this.network.donorHistory().pipe(finalize(() => this.historyLoading.set(false))).subscribe({
      next: history => {
        this.pledgeHistory.set(history);
        this.historyLoaded.set(true);
      },
      error: error => this.error.set(errorMessage(error, 'Impossible de charger votre historique de dons.')),
    });
  }

  openCertificate(pledge: DonorPledgeHistory): void {
    this.selectedCertificate.set(pledge);
  }

  closeCertificate(): void {
    this.selectedCertificate.set(null);
  }

  printCertificate(): void {
    window.print();
  }

  pledgeDate(pledge: DonorPledgeHistory): string {
    return pledge.fulfilledAt ?? pledge.createdAt;
  }

  formatLongDate(date: string): string {
    return new Intl.DateTimeFormat('fr-TN', { day: 'numeric', month: 'long', year: 'numeric' })
      .format(new Date(date));
  }

  pledgeStatusLabel(status: DonorPledgeHistory['status']): string {
    switch (status) {
      case 'FULFILLED': return 'Don effectué';
      case 'WITHDRAWN': return 'Retiré';
      case 'CANCELLED': return 'Annulé';
      case 'NO_SHOW': return 'Absent';
      default: return 'Engagé';
    }
  }

  certificateReference(pledge: DonorPledgeHistory): string {
    return `BDN-${pledge.id.toString().padStart(8, '0')}`;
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
    this.network.setAvailability(next).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: profile => this.profile.set(profile),
      error: error => this.error.set(errorMessage(error, 'Impossible de modifier votre disponibilité.')),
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

  dismissNotice(): void {
    this.liveNotice.set('');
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

  private receivePledgeUpdate(update: PledgeStatusNotification): void {
    this.requests.update(items => items.flatMap(request => {
      if (request.id !== update.requestId) return [request];
      if (update.requestStatus !== 'ACTIVE') return [];
      const fulfilled = update.status === 'FULFILLED';
      return [{
        ...request,
        pledgedDonors: fulfilled ? request.pledgedDonors : Math.max(0, request.pledgedDonors - 1),
        alreadyPledged: fulfilled,
        myPledgeStatus: fulfilled ? 'FULFILLED' : null,
      }];
    }));
    this.liveNotice.set('Votre engagement a été mis à jour.');
  }
}
