import { existsSync, readFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');

function read(path) {
  return readFileSync(join(root, path), 'utf8');
}

function lineCount(source) {
  return source.trimEnd().split('\n').length;
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const servicesFacade = read('web-client/src/lib/services.ts');
const accountPage = read('web-client/src/pages/AccountPage.tsx');
const orderPage = read('web-client/src/pages/OrderPage.tsx');
const paymentPage = read('web-client/src/pages/PaymentPage.tsx');
const globals = read('web-client/src/styles/globals.css');

const requiredServiceModules = [
  'web-client/src/lib/services/types.ts',
  'web-client/src/lib/services/session.ts',
  'web-client/src/lib/services/account.ts',
  'web-client/src/lib/services/leads.ts',
  'web-client/src/lib/services/orders.ts',
  'web-client/src/lib/services/payments.ts',
  'web-client/src/lib/services/catalog.ts',
];

for (const modulePath of requiredServiceModules) {
  assert(existsSync(join(root, modulePath)), `Missing frontend service module: ${modulePath}`);
}

assert(lineCount(servicesFacade) <= 80, 'lib/services.ts should be a thin compatibility facade');
assert(!servicesFacade.includes('localStorage'), 'session storage belongs in lib/services/session.ts');
assert(!servicesFacade.includes('export interface'), 'domain DTO types belong in lib/services/types.ts');

assert(existsSync(join(root, 'web-client/src/hooks/useStudentPortal.ts')), 'Account page state should live in useStudentPortal hook');
assert(existsSync(join(root, 'web-client/src/components/account/LoginPanel.tsx')), 'Login panel should be extracted from AccountPage');
assert(existsSync(join(root, 'web-client/src/components/account/AuthenticatedPortal.tsx')), 'Authenticated portal should be extracted from AccountPage');
assert(lineCount(accountPage) <= 120, 'AccountPage should be a composition shell, not a 500-line feature module');
assert(accountPage.includes('useStudentPortal'), 'AccountPage should compose the account hook');

assert(existsSync(join(root, 'web-client/src/hooks/useOrderWorkspace.ts')), 'Order page state should live in useOrderWorkspace hook');
assert(existsSync(join(root, 'web-client/src/components/order/OrderLookupPanel.tsx')), 'Order lookup panel should be extracted from OrderPage');
assert(existsSync(join(root, 'web-client/src/components/order/OrderDetailWorkspace.tsx')), 'Order detail workspace should be extracted from OrderPage');
assert(existsSync(join(root, 'web-client/src/hooks/usePaymentFlow.ts')), 'Payment page state should live in usePaymentFlow hook');
assert(existsSync(join(root, 'web-client/src/components/payment/PaymentOrderRequired.tsx')), 'Missing-order payment state should be extracted from PaymentPage');
assert(existsSync(join(root, 'web-client/src/components/payment/PaymentWorkspace.tsx')), 'Payment workspace should be extracted from PaymentPage');
assert(existsSync(join(root, 'web-client/src/components/ui/MoneyStat.tsx')), 'Repeated money display should use shared MoneyStat component');
assert(existsSync(join(root, 'web-client/src/components/ui/ProgressBar.tsx')), 'Repeated progress display should use shared ProgressBar component');

const requiredFeatureComponents = [
  'web-client/src/components/order/OrderSummaryCard.tsx',
  'web-client/src/components/order/OrderMilestoneList.tsx',
  'web-client/src/components/order/OrderFilesPanel.tsx',
  'web-client/src/components/order/OrderSupportPanel.tsx',
  'web-client/src/components/payment/PaymentOrderSummary.tsx',
  'web-client/src/components/payment/PaymentSetupCard.tsx',
  'web-client/src/components/payment/PaymentConfirmationCard.tsx',
  'web-client/src/components/payment/PaymentResultCard.tsx',
  'web-client/src/components/payment/PaymentGuide.tsx',
];

for (const componentPath of requiredFeatureComponents) {
  assert(existsSync(join(root, componentPath)), `Missing focused feature component: ${componentPath}`);
}

const orderDetailWorkspace = read('web-client/src/components/order/OrderDetailWorkspace.tsx');
const paymentWorkspace = read('web-client/src/components/payment/PaymentWorkspace.tsx');

assert(lineCount(orderDetailWorkspace) <= 90, 'OrderDetailWorkspace should orchestrate focused order components');
assert(lineCount(paymentWorkspace) <= 120, 'PaymentWorkspace should orchestrate focused payment components');

assert(lineCount(orderPage) <= 100, 'OrderPage should be a route composition shell');
assert(orderPage.includes('useOrderWorkspace'), 'OrderPage should compose the order hook');
assert(!orderPage.includes('useState'), 'OrderPage should not own feature state directly');
assert(!orderPage.includes('fetchOrder'), 'OrderPage should not call order services directly');

assert(lineCount(paymentPage) <= 100, 'PaymentPage should be a route composition shell');
assert(paymentPage.includes('usePaymentFlow'), 'PaymentPage should compose the payment hook');
assert(!paymentPage.includes('useState'), 'PaymentPage should not own feature state directly');
assert(!paymentPage.includes('createPayment'), 'PaymentPage should not call payment services directly');

assert(!globals.includes(':root[data-theme="dark"]'), 'Remove the incomplete dark-theme stub from globals.css');
assert(!existsSync(join(root, 'web-client/src/components/ui/ThemeToggle.tsx')), 'Remove unused/incomplete ThemeToggle component');
assert(!existsSync(join(root, 'web-client/src/context/ThemeContext.tsx')), 'Remove unused/incomplete ThemeContext');
assert(!existsSync(join(root, 'web-client/src/components/ui/Toast.tsx')), 'Remove unused console-only Toast manager');

console.log(JSON.stringify({
  ok: true,
  servicesFacadeLines: lineCount(servicesFacade),
  accountPageLines: lineCount(accountPage),
  orderPageLines: lineCount(orderPage),
  paymentPageLines: lineCount(paymentPage),
  serviceModules: requiredServiceModules.length,
}));
