import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs';
import { dirname, extname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const clientRoot = join(root, 'web-client');
const srcRoot = join(clientRoot, 'src');
const distRoot = join(clientRoot, 'dist');

function read(relativePath) {
  return readFileSync(join(root, relativePath), 'utf8');
}

function walk(dir) {
  return readdirSync(dir).flatMap((name) => {
    const file = join(dir, name);
    if (statSync(file).isDirectory()) {
      return walk(file);
    }
    return ['.ts', '.tsx', '.css', '.js', '.html'].includes(extname(file)) ? [file] : [];
  });
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const files = Object.fromEntries(
  walk(srcRoot).map((file) => [relative(srcRoot, file).replaceAll('\\', '/'), readFileSync(file, 'utf8')]),
);

const allSource = Object.values(files).join('\n');
const app = files['App.tsx'];
const services = files['lib/services.ts'];
const serviceSources = Object.entries(files)
  .filter(([name]) => name === 'lib/services.ts' || name.startsWith('lib/services/'))
  .map(([, content]) => content)
  .join('\n');
const api = files['lib/api.ts'];
const analytics = files['lib/analytics.ts'];
const catalog = files['lib/catalog.ts'];
const orderPage = files['pages/OrderPage.tsx'];
const paymentPage = files['pages/PaymentPage.tsx'];
const orderWorkspace = files['hooks/useOrderWorkspace.ts'] || orderPage;
const paymentFlow = files['hooks/usePaymentFlow.ts'] || paymentPage;
const accountPage = files['pages/AccountPage.tsx'];
const configPage = files['pages/ConfigPage.tsx'];
const homePage = files['pages/HomePage.tsx'];
const caseDetailPage = files['pages/CaseDetailPage.tsx'];
const header = files['components/layout/Header.tsx'];
const systemStatus = files['components/layout/SystemStatus.tsx'];
const conversionDock = files['components/layout/ConversionDock.tsx'];
const serveFrontend = read('tools/serve_frontend.mjs');
const startServices = read('tools/start_services.mjs');
const runBackend = read('tools/run_backend.cmd');
const runBackendNode = read('tools/run_backend.mjs');
const packageJson = read('web-client/package.json');
const productionEnv = read('web-client/.env.production');
const verifyFrontend = read('tools/verify_frontend_server.mjs');
const smokeCheck = read('tools/smoke_check.mjs');
const verifyAll = read('tools/verify_all.mjs');

for (const [name, content] of Object.entries(files)) {
  assert(!content.includes('\uFFFD'), `${name} contains replacement characters`);
}

for (const route of ['/', '/projects', '/projects/:id', '/cart', '/custom', '/account', '/orders', '/payment']) {
  assert(app.includes(`path="${route}"`), `App route missing: ${route}`);
}

for (const endpoint of [
  '/public/leads',
  '/public/health',
  '/public/options',
  '/public/packages',
  '/public/school-requirements',
  '/public/accounts/send-code',
  '/public/accounts/login',
  '/public/accounts/me',
  '/public/payments',
  '/files',
  '/tickets',
]) {
  assert(serviceSources.includes(endpoint), `frontend services missing endpoint: ${endpoint}`);
}

assert(api.includes("'X-Student-Token'"), 'student token must be sent through X-Student-Token header');
assert(api.includes("'X-Idempotency-Key'"), 'lead/payment idempotency header must be supported');
assert(api.includes('请求超时，请稍后重试'), 'api layer should expose timeout errors');
assert(api.includes('无法连接到服务'), 'api layer should expose backend connectivity errors');
assert(!serviceSources.includes("channel: 'WECHAT' | 'ALIPAY' | 'BANK' | 'MOCK'"), 'frontend must not expose MOCK payment channel');
assert(!allSource.includes('location.href'), 'SPA should not use full page location.href navigation');
assert(!allSource.includes('?token='), 'student token must not be passed through query string');
assert(catalog.includes('PROJECT_ALIASES'), 'catalog should preserve project URL aliases');
assert(catalog.includes('spring-boot-campus-food'), 'catalog should support common detail URL alias');

assert(analytics.includes('/public/events'), 'analytics must post to public traffic event endpoint');
for (const eventType of ['PAGE_VIEW', 'CTA_CLICK', 'FORM_SUBMIT', 'ACCOUNT_LOGIN', 'PAYMENT_START', 'ORDER_QUERY']) {
  assert(allSource.includes(eventType), `traffic event missing: ${eventType}`);
}

assert(orderWorkspace.includes('fetchOrderTickets'), 'order workspace should load after-sales tickets');
assert(orderWorkspace.includes('createTicket'), 'order workspace should create after-sales tickets');
assert(paymentFlow.includes('createPayment'), 'payment flow should create backend payment records');
assert(!paymentPage.includes('setPaid(true)'), 'payment page must not fake local paid success');
assert(allSource.includes('codeCooldown'), 'account login should protect send-code with cooldown');
assert(allSource.includes('refreshPortal'), 'account page should support portal refresh');
assert(allSource.includes('Account Portal'), 'account page should render the redesigned account portal');
assert(allSource.includes('登录用户中心'), 'account page should use a concise login heading');
assert(!accountPage.includes('accountProofs'), 'account login should not keep the cluttered proof-card layout');
assert(!accountPage.includes('loginSteps'), 'account login should not keep the cluttered step-card layout');
assert(!accountPage.includes('text-white'), 'account page should not retain the old dark login styling');
assert(serviceSources.includes('fetchPublicHealth'), 'services should expose public health endpoint');
assert(serviceSources.includes('fetchLeadOptions'), 'services should expose public lead options endpoint');
assert(header.includes('SystemStatus'), 'header should show backend service status');
assert(systemStatus.includes('服务在线'), 'system status should show online state');
assert(systemStatus.includes('服务待确认'), 'system status should show neutral degraded/offline state');
assert(configPage.includes('fetchLeadOptions'), 'custom request page should load backend lead options');
assert(configPage.includes('optionsSource'), 'custom request page should expose backend/fallback option source');
assert(serviceSources.includes('fetchServicePackages'), 'services should expose public packages endpoint');
assert(serviceSources.includes('fetchSchoolRequirements'), 'services should expose public school requirements endpoint');
assert(homePage.includes('PackageBoard'), 'home page should render service package board');
assert(homePage.includes('Backend Live'), 'home package board should expose backend data source');
assert(homePage.includes('HK Command Center'), 'home page should present a light SaaS command-center hero');
assert(homePage.includes('Project Concierge'), 'home page should include a concierge-style commercial proof panel');
assert(allSource.includes('bg-[#f8fafc]') || allSource.includes('bg-[var(--page-bg)]'), 'frontend should use a light SaaS page background');
assert(api.includes("'/api'"), 'api layer should keep same-origin API default');
for (const imageAsset of ['hk-hero-workspace.png', 'hk-advisor-workflow.png', 'hk-deliverables-package.png']) {
  assert(existsSync(join(clientRoot, 'public', 'images', imageAsset)), `generated frontend image missing: ${imageAsset}`);
}
assert(homePage.includes('hk-hero-workspace.png'), 'home hero should use generated workspace image');
assert(homePage.includes('hk-advisor-workflow.png'), 'home service board should use generated advisor workflow image');
assert(homePage.includes('hk-deliverables-package.png'), 'home advisor panel should use generated deliverables image');
assert(caseDetailPage.includes('hk-deliverables-package.png'), 'project detail should use generated deliverables image');
assert(app.includes('ConversionDock'), 'app should mount commercial conversion dock');
assert(conversionDock.includes('dock_custom'), 'conversion dock should track custom CTA');
assert(conversionDock.includes('dock_cart'), 'conversion dock should track cart CTA');
assert(conversionDock.includes('dock_account'), 'conversion dock should track account/order CTA');

assert(serveFrontend.includes("join(root, 'web-client', 'dist')"), 'static preview must serve web-client/dist');
assert(serveFrontend.includes("startsWith('/api/')"), 'static preview must proxy /api to backend');
assert(serveFrontend.includes('delete headers.origin'), 'static preview proxy must not forward browser Origin to backend');
assert(packageJson.includes('"preview": "node ../tools/serve_frontend.mjs"'), 'npm preview must use proxied static preview server');
assert(packageJson.includes('"smoke": "node ../tools/smoke_check.mjs"'), 'npm scripts should expose current smoke check');
assert(productionEnv.includes('VITE_API_BASE=/api'), 'production build should default to same-origin /api');
assert(!productionEnv.includes('api.hangkai.com'), 'production env must not hard-code unreachable API origin');
assert(startServices.includes('5301'), 'start_services should use static preview port 5301');
assert(startServices.includes('run_backend.mjs'), 'start_services should use the cross-platform backend runner');
assert(runBackend.includes('RedissonAutoConfigurationV2'), 'backend local runner should exclude Redisson auto config when Redis is off');
assert(runBackendNode.includes('RedissonAutoConfigurationV2'), 'cross-platform backend runner should exclude Redisson auto config when Redis is off');
assert(runBackendNode.includes("process.platform === 'win32' ? 'mvn.cmd' : 'mvn'"), 'cross-platform backend runner should pick the platform Maven command');
assert(!runBackend.includes('backend.log'), 'backend runner should not redirect to backend.log internally');
assert(verifyFrontend.includes('http://127.0.0.1:5301'), 'frontend verifier should target current preview port');
assert(verifyFrontend.includes('id="root"'), 'frontend verifier should check React root');
assert(verifyFrontend.includes('apiLeadPreflight'), 'frontend verifier should check lead preflight through preview proxy');
assert(smokeCheck.includes('http://127.0.0.1:5301'), 'smoke check should target current preview port');
assert(smokeCheck.includes('id="root"'), 'smoke check should check React root');
assert(smokeCheck.includes('lead preflight via preview'), 'smoke check should cover browser-like lead preflight');
assert(verifyAll.includes('web-client'), 'verify_all should build current web-client frontend');

const forbiddenPublicCopy = [
  '保证通过',
  '老师查不出来',
  '代写论文',
  '一键代做',
  '包过',
  '免签支付',
  '支付成功演示',
];

for (const phrase of forbiddenPublicCopy) {
  assert(!allSource.includes(phrase), `public frontend contains forbidden phrase: ${phrase}`);
}

if (existsSync(distRoot)) {
  const distText = walk(distRoot).map((file) => readFileSync(file, 'utf8')).join('\n');
  assert(!distText.includes('api.hangkai.com'), 'dist must not hard-code external API origin');
}

console.log(JSON.stringify({
  ok: true,
  checkedFiles: Object.keys(files).length,
  routes: 8,
  endpoints: 11,
  staticPreviewProxy: true,
  backendRunnerRedisFallback: true,
}, null, 2));
