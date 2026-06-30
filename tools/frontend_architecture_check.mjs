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

assert(!globals.includes(':root[data-theme="dark"]'), 'Remove the incomplete dark-theme stub from globals.css');
assert(!existsSync(join(root, 'web-client/src/components/ui/ThemeToggle.tsx')), 'Remove unused/incomplete ThemeToggle component');
assert(!existsSync(join(root, 'web-client/src/context/ThemeContext.tsx')), 'Remove unused/incomplete ThemeContext');
assert(!existsSync(join(root, 'web-client/src/components/ui/Toast.tsx')), 'Remove unused console-only Toast manager');

console.log(JSON.stringify({
  ok: true,
  servicesFacadeLines: lineCount(servicesFacade),
  accountPageLines: lineCount(accountPage),
  serviceModules: requiredServiceModules.length,
}));
