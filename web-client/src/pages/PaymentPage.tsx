import { useLocation } from 'react-router-dom';
import PaymentOrderRequired from '../components/payment/PaymentOrderRequired';
import PaymentWorkspace from '../components/payment/PaymentWorkspace';
import { usePaymentFlow } from '../hooks/usePaymentFlow';
import type { ServiceOrder } from '../lib/services';

export default function PaymentPage() {
  const location = useLocation();
  const order = (location.state as { order?: ServiceOrder } | null)?.order;
  const flow = usePaymentFlow(order);

  if (!order) {
    return <PaymentOrderRequired />;
  }

  return <PaymentWorkspace flow={flow} />;
}
