import { Injectable } from '@angular/core';
import { Client, IMessage } from '@stomp/stompjs';
import { BloodRequest, PledgeStatusNotification } from './models';

@Injectable({ providedIn: 'root' })
export class AlertSocketService {
  private client?: Client;
  private generation = 0;

  async connect(onAlert: (alert: BloodRequest) => void,
                onPledgeUpdate: (update: PledgeStatusNotification) => void,
                onState: (connected: boolean) => void): Promise<void> {
    this.disconnect();
    const generation = this.generation;
    let token: string | undefined;
    try {
      const stored = localStorage.getItem('bdn.session');
      token = stored ? (JSON.parse(stored) as { accessToken?: string }).accessToken : undefined;
    } catch {
      token = undefined;
    }
    if (!token) {
      onState(false);
      return;
    }

    const browserGlobal = globalThis as typeof globalThis & { global?: typeof globalThis };
    browserGlobal.global ??= globalThis;
    const { default: SockJS } = await import('sockjs-client');
    if (generation !== this.generation) return;

    this.client = new Client({
      webSocketFactory: () => new SockJS('/ws') as unknown as WebSocket,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        onState(true);
        this.client?.subscribe('/user/queue/alerts', (message: IMessage) => {
          try {
            onAlert(JSON.parse(message.body) as BloodRequest);
          } catch {
            console.warn('Received an unreadable blood alert notification.');
          }
        });
        this.client?.subscribe('/user/queue/pledge-updates', (message: IMessage) => {
          try {
            onPledgeUpdate(JSON.parse(message.body) as PledgeStatusNotification);
          } catch {
            console.warn('Received an unreadable pledge status notification.');
          }
        });
      },
      onDisconnect: () => onState(false),
      onWebSocketClose: () => onState(false),
      onStompError: () => onState(false),
    });
    this.client.activate();
  }

  disconnect(): void {
    this.generation += 1;
    if (this.client) {
      void this.client.deactivate();
      this.client = undefined;
    }
  }
}
