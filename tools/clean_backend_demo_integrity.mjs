import { readFileSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

const dataDir = resolve('web/data');

function readJson(file) {
  return JSON.parse(readFileSync(resolve(dataDir, file), 'utf8'));
}

function writeJson(file, value) {
  writeFileSync(resolve(dataDir, file), `${JSON.stringify(value, null, 2)}\n`, 'utf8');
}

const payments = readJson('payments.json');
const refunds = readJson('refunds.json');
const paidPaymentIds = new Set(
  payments
    .filter((payment) => payment.status === 'PAID')
    .map((payment) => payment.id)
);

const cleanedRefunds = refunds.filter((refund) => {
  const rejectedTestRefund =
    refund.status === 'REJECTED' &&
    String(refund.reason || '').includes('验证退款审核流程') &&
    !paidPaymentIds.has(refund.paymentId);
  return !rejectedTestRefund;
});

writeJson('refunds.json', cleanedRefunds);

console.log(JSON.stringify({
  ok: true,
  refundsBefore: refunds.length,
  refundsAfter: cleanedRefunds.length,
  removed: refunds.length - cleanedRefunds.length
}, null, 2));
