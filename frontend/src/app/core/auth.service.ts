import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { AuthResponse, DonorRegistration, HospitalRegistration, UserRole } from './models';

const SESSION_KEY = 'bdn.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly sessionState = signal<AuthResponse | null>(this.readSession());

  readonly session = this.sessionState.asReadonly();
  readonly role = computed(() => this.sessionState()?.role ?? null);
  readonly isAuthenticated = computed(() => this.sessionState() !== null);

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password }).pipe(tap(session => this.save(session)));
  }

  registerDonor(payload: DonorRegistration): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/register/donor', payload).pipe(tap(session => this.save(session)));
  }

  registerHospital(payload: HospitalRegistration): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/register/hospital', payload).pipe(tap(session => this.save(session)));
  }

  logout(): void {
    localStorage.removeItem(SESSION_KEY);
    this.sessionState.set(null);
  }

  private save(session: AuthResponse): void {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
    this.sessionState.set(session);
  }

  private readSession(): AuthResponse | null {
    if (typeof localStorage === 'undefined') return null;
    try {
      const value = localStorage.getItem(SESSION_KEY);
      if (!value) return null;
      const session = JSON.parse(value) as Partial<AuthResponse>;
      return session.accessToken && session.email && this.isRole(session.role)
        ? session as AuthResponse
        : null;
    } catch {
      localStorage.removeItem(SESSION_KEY);
      return null;
    }
  }

  private isRole(role: unknown): role is UserRole {
    return role === 'DONOR' || role === 'HOSPITAL';
  }
}
