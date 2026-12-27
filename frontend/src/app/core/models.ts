export const BLOOD_TYPES = [
  'A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE',
  'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE',
] as const;

export const GOVERNORATES = [
  'TUNIS', 'ARIANA', 'BEN_AROUS', 'MANOUBA', 'NABEUL', 'ZAGHOUAN', 'BIZERTE',
  'BEJA', 'JENDOUBA', 'KEF', 'SILIANA', 'SOUSSE', 'MONASTIR', 'MAHDIA', 'SFAX',
  'KAIROUAN', 'KASSERINE', 'SIDI_BOUZID', 'GABES', 'MEDENINE', 'TATAOUINE',
  'GAFSA', 'TOZEUR', 'KEBILI',
] as const;

export type BloodType = typeof BLOOD_TYPES[number];
export type Governorate = typeof GOVERNORATES[number];
export type UserRole = 'DONOR' | 'HOSPITAL';
export type Urgency = 'NORMAL' | 'URGENT' | 'CRITICAL';
export type RequestStatus = 'ACTIVE' | 'FULFILLED' | 'CANCELLED' | 'EXPIRED';
export type PledgeStatus = 'COMMITTED' | 'WITHDRAWN' | 'FULFILLED' | 'CANCELLED' | 'NO_SHOW';

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  role: UserRole;
  email: string;
}

export interface DonorProfile {
  id: number;
  fullName: string;
  email: string;
  bloodType: BloodType;
  governorate: Governorate;
  city: string;
  phone: string;
  lastDonationDate: string | null;
  available: boolean;
  nextEligibleDate: string | null;
  daysUntilEligible: number;
  eligible: boolean;
}

export interface BloodRequest {
  id: number;
  bloodType: BloodType;
  governorate: Governorate;
  city: string;
  quantityBags: number;
  urgency: Urgency;
  hospitalName: string;
  hospitalPhone: string;
  contactPhone: string;
  expiresAt: string;
  status: RequestStatus;
  pledgedDonors: number;
  createdAt: string;
  alreadyPledged: boolean;
  myPledgeStatus: PledgeStatus | null;
}

export interface Pledge {
  id: number;
  donorName: string;
  donorEmail: string;
  donorPhone: string;
  status: PledgeStatus;
  createdAt: string;
}

export interface DonorPledgeHistory {
  id: number;
  hospitalName: string;
  governorate: Governorate;
  bloodType: BloodType;
  urgency: Urgency;
  status: PledgeStatus;
  createdAt: string;
  fulfilledAt: string | null;
}

export interface PledgeStatusNotification {
  requestId: number;
  pledgeId: number;
  status: Extract<PledgeStatus, 'FULFILLED' | 'CANCELLED'>;
  requestStatus: RequestStatus;
}

export interface HospitalStats {
  activeRequests: number;
  urgentRequests: number;
  committedPledges: number;
  fulfilledPledges: number;
}

export interface DonorRegistration {
  email: string;
  password: string;
  fullName: string;
  bloodType: BloodType;
  governorate: Governorate;
  city: string;
  phone: string;
  lastDonationDate: string | null;
}

export interface HospitalRegistration {
  email: string;
  password: string;
  hospitalName: string;
  governorate: Governorate;
  city: string;
  phone: string;
}

export function displayGovernorate(region: string): string {
  return region.toLocaleLowerCase('fr-TN')
    .replaceAll('_', ' ')
    .replace(/(^|\s)\p{L}/gu, letter => letter.toLocaleUpperCase('fr-TN'));
}
