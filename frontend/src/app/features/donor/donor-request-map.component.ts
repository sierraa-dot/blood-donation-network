import { AfterViewInit, Component, ElementRef, EventEmitter, Input, NgZone, OnChanges, OnDestroy, Output, SimpleChanges, ViewChild } from '@angular/core';
import * as L from 'leaflet';
import { BloodRequest, Governorate } from '../../core/models';

const GOVERNORATE_COORDINATES: Record<Governorate, L.LatLngTuple> = {
  TUNIS: [36.8065, 10.1815],
  ARIANA: [36.8665, 10.1647],
  BEN_AROUS: [36.7545, 10.2217],
  MANOUBA: [36.8101, 10.0972],
  NABEUL: [36.4513, 10.7357],
  ZAGHOUAN: [36.4029, 10.1429],
  BIZERTE: [37.2744, 9.8739],
  BEJA: [36.7256, 9.1817],
  JENDOUBA: [36.5011, 8.7802],
  KEF: [36.1822, 8.7147],
  SILIANA: [36.0849, 9.3708],
  SOUSSE: [35.8256, 10.6411],
  MONASTIR: [35.7643, 10.8113],
  MAHDIA: [35.5047, 11.0622],
  SFAX: [34.7406, 10.7603],
  KAIROUAN: [35.6781, 10.0963],
  KASSERINE: [35.1676, 8.8365],
  SIDI_BOUZID: [35.0382, 9.4858],
  GABES: [33.8815, 10.0982],
  MEDENINE: [33.3549, 10.5055],
  TATAOUINE: [32.9297, 10.4518],
  GAFSA: [34.425, 8.7842],
  TOZEUR: [33.9197, 8.1335],
  KEBILI: [33.7044, 8.969],
};

@Component({
  selector: 'bdn-donor-request-map',
  standalone: true,
  template: `
    <div #map class="request-map" role="application" aria-label="Carte des demandes de don en Tunisie"></div>
    <div class="request-map-legend" aria-label="Légende des urgences">
      <span><i class="map-legend-critical"></i>Critique</span>
      <span><i class="map-legend-urgent"></i>Urgent</span>
      <span><i class="map-legend-normal"></i>Normal</span>
      <span><i class="map-legend-closed"></i>Expiré / fermé</span>
    </div>
    <p class="request-map-note">Les demandes sont regroupées au centre du gouvernorat; l’adresse précise de l’établissement n’est pas géolocalisée.</p>
  `,
  styles: [`
    :host { display: block; }
    .request-map { width: 100%; height: 440px; border: 1px solid var(--line, #e4e9e3); background: #edf1ed; }
    .request-map-legend { display: flex; flex-wrap: wrap; gap: 8px 15px; padding: 10px 2px 0; }
    .request-map-legend span { display: inline-flex; align-items: center; gap: 6px; color: var(--muted, #74817b); font-size: 10px; }
    .request-map-legend i { width: 9px; height: 9px; border-radius: 50%; }
    .map-legend-critical { background: #b9323f; }
    .map-legend-urgent { background: #bc7622; }
    .map-legend-normal { background: #367955; }
    .map-legend-closed { background: #838d86; }
    .request-map-note { margin: 7px 0 0; color: var(--muted, #74817b); font-size: 10px; }
    @media (max-width: 680px) { .request-map { height: 360px; } }
  `],
})
export class DonorRequestMapComponent implements AfterViewInit, OnChanges, OnDestroy {
  @Input() requests: BloodRequest[] = [];
  @Output() requestSelected = new EventEmitter<BloodRequest>();
  @ViewChild('map') private mapElement?: ElementRef<HTMLDivElement>;

  private map?: L.Map;
  private markerLayer?: L.LayerGroup;

  constructor(private readonly zone: NgZone) {}

  ngAfterViewInit(): void {
    if (!this.mapElement) return;
    this.map = L.map(this.mapElement.nativeElement, { scrollWheelZoom: false })
      .setView([34.2, 9.7], 6.4);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(this.map);
    this.markerLayer = L.layerGroup().addTo(this.map);
    this.updateMarkers();
    requestAnimationFrame(() => this.map?.invalidateSize());
  }

  ngOnChanges(_changes: SimpleChanges): void {
    this.updateMarkers();
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private updateMarkers(): void {
    if (!this.map || !this.markerLayer) return;
    this.markerLayer.clearLayers();
    const requestsByGovernorate = new Map<Governorate, BloodRequest[]>();
    for (const request of this.requests) {
      const requests = requestsByGovernorate.get(request.governorate) ?? [];
      requests.push(request);
      requestsByGovernorate.set(request.governorate, requests);
    }

    const markers = [...requestsByGovernorate.entries()].map(([governorate, requests]) => {
      const marker = L.marker(GOVERNORATE_COORDINATES[governorate], {
        title: `${requests.length} demande${requests.length > 1 ? 's' : ''} · ${this.governorateLabel(governorate)}`,
        icon: L.divIcon({
          className: 'request-map-icon',
          html: `<span class="request-map-marker request-map-marker-${this.markerTone(requests)}"><span>${requests.length}</span></span>`,
          iconSize: [34, 40],
          iconAnchor: [17, 36],
          popupAnchor: [0, -34],
        }),
      });
      marker.bindPopup(this.popupFor(requests), { minWidth: 220, maxWidth: 300 });
      marker.addTo(this.markerLayer!);
      return marker;
    });

    if (markers.length === 1) {
      this.map.setView(markers[0].getLatLng(), 7);
    } else if (markers.length > 1) {
      this.map.fitBounds(L.featureGroup(markers).getBounds().pad(0.12), { maxZoom: 8 });
    }
  }

  private markerTone(requests: BloodRequest[]): string {
    const activeRequests = requests.filter(request => request.status === 'ACTIVE');
    if (activeRequests.length === 0) return 'closed';
    if (activeRequests.some(request => request.urgency === 'CRITICAL')) return 'critical';
    if (activeRequests.some(request => request.urgency === 'URGENT')) return 'urgent';
    return 'normal';
  }

  private popupFor(requests: BloodRequest[]): HTMLElement {
    const content = document.createElement('div');
    content.className = 'request-map-popup';
    const heading = document.createElement('strong');
    heading.textContent = `${requests.length} demande${requests.length > 1 ? 's' : ''} · ${this.governorateLabel(requests[0].governorate)}`;
    content.append(heading);

    for (const request of requests) {
      const entry = document.createElement('div');
      entry.className = 'request-map-popup-request';
      const hospital = document.createElement('strong');
      hospital.textContent = request.hospitalName;
      entry.append(hospital);

      const details = document.createElement('p');
      details.textContent = `${request.city} · ${this.bloodLabel(request.bloodType)}`;
      entry.append(details);

      const urgency = document.createElement('p');
      urgency.textContent = request.status !== 'ACTIVE'
        ? 'Demande expirée ou fermée'
        : request.urgency === 'CRITICAL' ? 'Urgence critique'
          : request.urgency === 'URGENT' ? 'Urgence' : 'Demande normale';
      entry.append(urgency);

      const action = document.createElement('button');
      action.type = 'button';
      action.className = 'request-map-popup-action';
      action.textContent = 'Voir la demande';
      action.disabled = request.status !== 'ACTIVE';
      action.addEventListener('click', () => this.zone.run(() => this.requestSelected.emit(request)));
      entry.append(action);
      content.append(entry);
    }
    return content;
  }

  private governorateLabel(governorate: Governorate): string {
    return governorate.toLocaleLowerCase('fr-TN')
      .replaceAll('_', ' ')
      .replace(/(^|\s)\p{L}/gu, letter => letter.toLocaleUpperCase('fr-TN'));
  }

  private bloodLabel(bloodType: BloodRequest['bloodType']): string {
    return bloodType.replace('_', '').replace('POSITIVE', '+').replace('NEGATIVE', '−');
  }
}