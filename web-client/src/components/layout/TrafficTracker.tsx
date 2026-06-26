import { useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import { trackEvent } from '../../lib/analytics';

export default function TrafficTracker() {
  const { pathname } = useLocation();

  useEffect(() => {
    trackEvent({
      eventType: 'PAGE_VIEW',
      page: pathname,
    });
  }, [pathname]);

  return null;
}
