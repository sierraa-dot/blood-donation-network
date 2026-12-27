import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  BloodRequest, DonorPledgeHistory, DonorProfile, Governorate, HospitalStats, Pledge, PledgeStatus, RequestStatus,
} from './models';

@Injectable({ providedIn: 'root' })
export class NetworkService {
  private readonly http = inject(HttpClient);

  donorProfile(): Observable<DonorProfile> {
    return this.http.get<DonorProfile>('/api/donors/me');
  }

  setAvailability(available: boolean): Observable<DonorProfile> {
    return this.http.patch<DonorProfile>('/api/donors/me/availability', { available });
  }

  matchingRequests(): Observable<BloodRequest[]> {
    return this.http.get<BloodRequest[]>('/api/donors/me/requests');
  }

  donorHistory(): Observable<DonorPledgeHistory[]> {
    return this.http.get<DonorPledgeHistory[]>('/api/donors/me/history');
  }

  pledge(requestId: number): Observable<Pledge> {
    return this.http.post<Pledge>(`/api/requests/${requestId}/pledges`, {});
  }

  withdrawPledge(requestId: number): Observable<Pledge> {
    return this.http.delete<Pledge>(`/api/requests/${requestId}/pledges/me`);
  }

  hospitalRequests(): Observable<BloodRequest[]> {
    return this.http.get<BloodRequest[]>('/api/hospital/requests');
  }

  hospitalStats(): Observable<HospitalStats> {
    return this.http.get<HospitalStats>('/api/hospital/stats');
  }

  createRequest(payload: {
    bloodType: string;
    governorate: Governorate;
    city: string;
    quantityBags: number;
    urgency: string;
    contactPhone: string;
    expiresAt: string;
  }): Observable<BloodRequest> {
    return this.http.post<BloodRequest>('/api/hospital/requests', payload);
  }

  pledges(requestId: number): Observable<Pledge[]> {
    return this.http.get<Pledge[]>(`/api/hospital/requests/${requestId}/pledges`);
  }

  updatePledgeStatus(requestId: number, pledgeId: number,
                      status: Extract<PledgeStatus, 'FULFILLED' | 'CANCELLED' | 'NO_SHOW'>): Observable<Pledge> {
    return this.http.patch<Pledge>(
      `/api/hospital/requests/${requestId}/pledges/${pledgeId}/status`, { status });
  }

  changeStatus(requestId: number, status: Extract<RequestStatus, 'FULFILLED' | 'CANCELLED'>): Observable<BloodRequest> {
    return this.http.patch<BloodRequest>(`/api/hospital/requests/${requestId}/status`, { status });
  }
}
