import { Link } from 'react-router-dom';
import { Button } from '../ui/Button';
import Container from '../ui/Container';
import GlassCard from '../ui/GlassCard';

export default function PaymentOrderRequired() {
  return (
    <div className="py-10 sm:py-14">
      <Container className="max-w-2xl">
        <GlassCard className="p-10 text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-white/[0.06]">
            <CreditCardIcon className="h-7 w-7 text-white" />
          </div>
          <span className="eyebrow mt-6 inline-flex">Payment</span>
          <h1 className="mt-4 text-3xl font-black text-white">先选择要支付的订单</h1>
          <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-white/52">
            支付页必须从订单详情进入，前端会携带后端订单对象并创建真实支付单。
          </p>
          <Link to="/orders">
            <Button size="lg" className="mt-7">
              去订单查询
            </Button>
          </Link>
        </GlassCard>
      </Container>
    </div>
  );
}

function CreditCardIcon({ className }: { className?: string }) {
  return (
    <svg className={className} fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 10h18M7 15h1m4 0h1m-7 4h12a3 3 0 0 0 3-3V8a3 3 0 0 0-3-3H6a3 3 0 0 0-3 3v8a3 3 0 0 0 3 3Z" />
    </svg>
  );
}
