import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/error-message';
import { BLOOD_TYPES, displayGovernorate, GOVERNORATES } from '../../core/models';

@Component({
  selector: 'bdn-auth',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './auth.component.html',
})
export class AuthComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly bloodTypes = BLOOD_TYPES;
  readonly governorates = GOVERNORATES;
  readonly mode = signal<'login' | 'register'>('login');
  readonly accountType = signal<'DONOR' | 'HOSPITAL'>('DONOR');
  readonly busy = signal(false);
  readonly error = signal('');
  readonly today = new Date().toISOString().slice(0, 10);

  readonly loginForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  readonly donorForm = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    bloodType: ['O_POSITIVE', Validators.required],
    governorate: ['TUNIS', Validators.required],
    city: ['', Validators.required],
    phone: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(15)]],
    lastDonationDate: [''],
  });

  readonly hospitalForm = this.fb.nonNullable.group({
    hospitalName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    governorate: ['TUNIS', Validators.required],
    city: ['', Validators.required],
    phone: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(15)]],
  });

  setMode(mode: 'login' | 'register'): void {
    this.mode.set(mode);
    this.error.set('');
  }

  setAccountType(type: 'DONOR' | 'HOSPITAL'): void {
    this.accountType.set(type);
    this.error.set('');
  }

  formatBlood(type: string): string {
    return type.replace('_', '').replace('POSITIVE', '+').replace('NEGATIVE', '−');
  }

  formatRegion(region: string): string {
    return displayGovernorate(region);
  }

  submitLogin(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      this.error.set('Saisissez une adresse e-mail valide et votre mot de passe.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const { email, password } = this.loginForm.getRawValue();
    this.auth.login(email, password).subscribe({
      next: session => void this.router.navigateByUrl(session.role === 'DONOR' ? '/donor' : '/hospital'),
      error: error => this.fail(error),
      complete: () => this.busy.set(false),
    });
  }

  submitRegistration(): void {
    const form = this.accountType() === 'DONOR' ? this.donorForm : this.hospitalForm;
    if (form.invalid) {
      form.markAllAsTouched();
      this.error.set('Vérifiez les informations obligatoires avant de continuer.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const request = this.accountType() === 'DONOR'
      ? this.auth.registerDonor({
          ...this.donorForm.getRawValue(),
          email: this.donorForm.controls.email.value.trim().toLowerCase(),
          bloodType: this.donorForm.controls.bloodType.value as typeof BLOOD_TYPES[number],
          governorate: this.donorForm.controls.governorate.value as typeof GOVERNORATES[number],
          lastDonationDate: this.donorForm.controls.lastDonationDate.value || null,
        })
      : this.auth.registerHospital({
          ...this.hospitalForm.getRawValue(),
          email: this.hospitalForm.controls.email.value.trim().toLowerCase(),
          governorate: this.hospitalForm.controls.governorate.value as typeof GOVERNORATES[number],
        });
    request.subscribe({
      next: session => void this.router.navigateByUrl(session.role === 'DONOR' ? '/donor' : '/hospital'),
      error: error => this.fail(error),
      complete: () => this.busy.set(false),
    });
  }

  private fail(error: unknown): void {
    this.error.set(errorMessage(error, 'Something went wrong. Please try again.'));
    this.busy.set(false);
  }
}
