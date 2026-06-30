import type { PaymentFlowState } from '../../hooks/usePaymentFlow';
import Container from '../ui/Container';
import PaymentConfirmationCard from './PaymentConfirmationCard';
import PaymentGuide from './PaymentGuide';
import PaymentOrderSummary from './PaymentOrderSummary';
import PaymentResultCard from './PaymentResultCard';
import PaymentSetupCard from './PaymentSetupCard';

interface PaymentWorkspaceProps {
  flow: PaymentFlowState;
}

export default function PaymentWorkspace({ flow }: PaymentWorkspaceProps) {
  const { order, payment, selectedChannel } = flow;

  if (!order) {
    return null;
  }

  return (
    <div className="py-10 sm:py-14">
      <Container>
        <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_420px]">
          <section>
            <span className="eyebrow">Secure Checkout</span>
            <h1 className="mt-4 max-w-3xl text-4xl font-black tracking-tight text-white sm:text-5xl">
              创建支付单后，由顾问人工确认到账
            </h1>
            <p className="mt-4 max-w-2xl text-sm leading-7 text-white/54">
              当前微信 / 支付宝商户还未完全开通，因此前端只负责创建后端支付单，不做虚假成功态。到账确认由后台人工处理，订单状态以服务端为准。
            </p>

            <PaymentOrderSummary order={order} payAmount={flow.payAmount} />
            {!payment && (
              <PaymentSetupCard
                channel={flow.channel}
                paymentType={flow.paymentType}
                onChannelChange={flow.setChannel}
                onPaymentTypeChange={flow.setPaymentType}
              />
            )}
            {!payment ? (
              <PaymentConfirmationCard
                checks={flow.checks}
                error={flow.error}
                payAmount={flow.payAmount}
                canCreate={flow.canCreate}
                submitting={flow.submitting}
                onCheckChange={flow.setCheck}
                onCreatePayment={flow.createPaymentRecord}
              />
            ) : (
              <PaymentResultCard payment={payment} order={order} channelLabel={selectedChannel.label} />
            )}
          </section>

          <PaymentGuide hint={selectedChannel.hint} />
        </div>
      </Container>
    </div>
  );
}
