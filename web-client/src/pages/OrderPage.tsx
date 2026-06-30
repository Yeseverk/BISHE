import { useLocation, useNavigate } from 'react-router-dom';
import OrderDetailWorkspace from '../components/order/OrderDetailWorkspace';
import OrderLookupPanel from '../components/order/OrderLookupPanel';
import Container from '../components/ui/Container';
import { useOrderWorkspace } from '../hooks/useOrderWorkspace';

export default function OrderPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const initialOrderId = (location.state as { orderId?: string } | null)?.orderId || '';
  const workspace = useOrderWorkspace(initialOrderId);

  return (
    <div className="py-10">
      <Container>
        <div className="grid gap-6 lg:grid-cols-[390px_1fr]">
          <OrderLookupPanel
            orderNo={workspace.orderNo}
            loading={workspace.loading}
            error={workspace.error}
            hasToken={workspace.hasToken}
            onOrderNoChange={workspace.setOrderNo}
            onQuery={workspace.query}
          />
          <section>
            <OrderDetailWorkspace workspace={workspace} onOpenAccount={() => navigate('/account')} />
          </section>
        </div>
      </Container>
    </div>
  );
}
