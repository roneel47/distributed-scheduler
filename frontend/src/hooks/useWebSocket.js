import { useEffect, useRef, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const WS_URL = process.env.REACT_APP_WS_URL || 'http://localhost:8080/ws';

/**
 * useWebSocket - connects to the backend STOMP/SockJS WebSocket.
 * @param {string} topic  - STOMP topic to subscribe to (e.g. '/topic/execution_update')
 * @param {Function} onMessage - callback fired with parsed message body
 */
export function useWebSocket(topic, onMessage) {
  const clientRef = useRef(null);
  const onMessageRef = useRef(onMessage);

  useEffect(() => { onMessageRef.current = onMessage; }, [onMessage]);

  const connect = useCallback(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      reconnectDelay: 5000,
      onConnect: () => {
        console.log('[WS] Connected, subscribing to', topic);
        client.subscribe(topic, (msg) => {
          try {
            const data = JSON.parse(msg.body);
            onMessageRef.current(data);
          } catch (e) {
            console.warn('[WS] Failed to parse message:', msg.body);
          }
        });
      },
      onStompError: (frame) => {
        console.error('[WS] STOMP error:', frame);
      },
      onDisconnect: () => {
        console.log('[WS] Disconnected');
      },
    });

    client.activate();
    clientRef.current = client;
  }, [topic]);

  useEffect(() => {
    connect();
    return () => {
      if (clientRef.current?.active) {
        clientRef.current.deactivate();
      }
    };
  }, [connect]);
}
