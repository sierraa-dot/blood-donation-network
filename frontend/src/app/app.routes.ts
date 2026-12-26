import { Routes } from '@angular/router';
import { AuthComponent } from './features/auth/auth.component';
import { DonorDashboardComponent } from './features/donor/donor-dashboard.component';
import { HospitalDashboardComponent } from './features/hospital/hospital-dashboard.component';
import { guestGuard, roleGuard } from './core/auth.guards';

export const routes: Routes = [
	{ path: '', pathMatch: 'full', redirectTo: 'login' },
	{ path: 'login', component: AuthComponent, canActivate: [guestGuard] },
	{ path: 'donor', component: DonorDashboardComponent, canActivate: [roleGuard('DONOR')] },
	{ path: 'hospital', component: HospitalDashboardComponent, canActivate: [roleGuard('HOSPITAL')] },
	{ path: '**', redirectTo: 'login' },
];
