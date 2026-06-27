import { createHmac } from 'node:crypto';

export const LOCAL_PAYMENT_CALLBACK_SECRET = 'demo-callback-sign';

export async function loginAccount({ api = 'http://127.0.0.1:8088/api', contact, displayName }) {
  const sendResponse = await fetch(`${api}/public/accounts/send-code`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ contact })
  });
  const sendBody = await sendResponse.json();
  if (!sendResponse.ok || !sendBody.ok) {
    throw new Error(`/public/accounts/send-code: ${sendBody.message || sendResponse.statusText}`);
  }
  const verificationCode = sendBody.data?.debugCode;
  if (!verificationCode) {
    throw new Error('/public/accounts/send-code: debugCode missing in local log-sender mode');
  }

  const loginResponse = await fetch(`${api}/public/accounts/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ contact, displayName, verificationCode })
  });
  const loginBody = await loginResponse.json();
  if (!loginResponse.ok || !loginBody.ok) {
    throw new Error(`/public/accounts/login: ${loginBody.message || loginResponse.statusText}`);
  }
  return loginBody.data;
}

export function paymentCallbackSignature({ paymentId, transactionNo, amount, secret = LOCAL_PAYMENT_CALLBACK_SECRET }) {
  return createHmac('sha256', secret)
    .update(`${paymentId}${transactionNo}${amount}`)
    .digest('hex');
}
