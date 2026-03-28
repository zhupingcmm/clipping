import { useEffect, useRef, useCallback, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

type UnsubscribeFn = () => void;

export function useWebSocket() {
  const clientRef = useRef<Client | null>(null);
  const [connected, setConnected] = useState(false);

  useEffect(() => {
    const stompClient = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => setConnected(true),
      onDisconnect: () => setConnected(false),
      onStompError: () => setConnected(false),
    });

    stompClient.activate();
    clientRef.current = stompClient;

    return () => {
      stompClient.deactivate();
    };
  }, []);

  const subscribe = useCallback(
    (destination: string, callback: (body: string) => void): UnsubscribeFn => {
      const client = clientRef.current;
      if (!client) return () => {};

      if (client.connected) {
        const sub = client.subscribe(destination, (message) => callback(message.body));
        return () => sub.unsubscribe();
      }

      // Queue subscription until connected
      let sub: { unsubscribe: () => void } | null = null;
      const prevOnConnect = client.onConnect;
      client.onConnect = (frame) => {
        if (typeof prevOnConnect === 'function') prevOnConnect(frame);
        sub = client.subscribe(destination, (message) => callback(message.body));
      };
      return () => sub?.unsubscribe();
    },
    [],
  );

  const unsubscribe = useCallback((unsub: UnsubscribeFn) => {
    unsub();
  }, []);

  return { subscribe, unsubscribe, connected };
}
