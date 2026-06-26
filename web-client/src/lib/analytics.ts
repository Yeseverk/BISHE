import { api } from './api';

const SESSION_KEY = 'hangkai_frontend_session';

export type TrafficEventType =
  | 'PAGE_VIEW'
  | 'CTA_CLICK'
  | 'FORM_SUBMIT'
  | 'ACCOUNT_LOGIN'
  | 'PAYMENT_START'
  | 'ORDER_QUERY'
  | 'CUSTOM';

export interface TrafficEventPayload {
  eventType: TrafficEventType;
  page?: string;
  target?: string;
  detail?: string;
}

function makeSessionId() {
  if (crypto.randomUUID) {
    return `web-${crypto.randomUUID()}`;
  }
  return `web-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export function getTrafficSessionId() {
  const existing = localStorage.getItem(SESSION_KEY);
  if (existing) {
    return existing;
  }
  const next = makeSessionId();
  localStorage.setItem(SESSION_KEY, next);
  return next;
}

export function trackEvent(payload: TrafficEventPayload) {
  void api
    .post('/public/events', {
      sessionId: getTrafficSessionId(),
      source: 'web-client',
      eventType: payload.eventType,
      page: payload.page || window.location.pathname,
      target: payload.target || '',
      detail: payload.detail || '',
    })
    .catch(() => {
      // Analytics must never block the commercial funnel.
    });
}
