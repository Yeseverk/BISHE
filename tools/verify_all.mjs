import { execFile } from 'node:child_process';
import { promisify } from 'node:util';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const execFileAsync = promisify(execFile);
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');

function command(name) {
  return process.platform === 'win32' ? `${name}.cmd` : name;
}

async function run(label, command, args, cwd = root) {
  const started = Date.now();
  try {
    const result = await execFileAsync(command, args, {
      cwd,
      windowsHide: true,
      timeout: 120000,
      maxBuffer: 1024 * 1024 * 12
    });
    return {
      label,
      ok: true,
      ms: Date.now() - started,
      output: `${result.stdout}${result.stderr}`.slice(-1200)
    };
  } catch (error) {
    return {
      label,
      ok: false,
      ms: Date.now() - started,
      output: `${error.stdout || ''}${error.stderr || ''}${error.message || ''}`.slice(-2400)
    };
  }
}

const checks = [];

checks.push(await run('stop frontend preview', process.execPath, ['tools/stop_frontend.mjs']));
checks.push(await run('frontend build', command('npm'), ['run', 'build'], join(root, 'web-client')));
checks.push(await run('frontend contract', process.execPath, ['tools/frontend_contract_check.mjs']));
checks.push(await run('backend test', command('mvn'), ['test'], join(root, 'web')));
checks.push(await run('backend schema design', process.execPath, ['tools/backend_schema_check.mjs']));
checks.push(await run('restart backend', process.execPath, ['tools/restart_backend.mjs']));
checks.push(await run('frontend preview', process.execPath, ['tools/verify_frontend_server.mjs']));
checks.push(await run('frontend smoke', process.execPath, ['tools/smoke_check.mjs']));
checks.push(await run('lead quote order payment flow', process.execPath, ['tools/workflow_check.mjs']));
checks.push(await run('lead input hardening', process.execPath, ['tools/lead_hardening_check.mjs']));
checks.push(await run('order hardening', process.execPath, ['tools/order_hardening_check.mjs']));
checks.push(await run('operations flow', process.execPath, ['tools/ops_check.mjs']));
checks.push(await run('payment callback idempotency', process.execPath, ['tools/payment_callback_check.mjs']));
checks.push(await run('restart backend before account checks', process.execPath, ['tools/restart_backend.mjs']));
checks.push(await run('payment operations hardening', process.execPath, ['tools/payment_ops_hardening_check.mjs']));
checks.push(await run('backend enterprise contract', process.execPath, ['tools/backend_enterprise_contract_check.mjs']));
checks.push(await run('backend access control', process.execPath, ['tools/backend_access_control_check.mjs']));
checks.push(await run('backend privacy contract', process.execPath, ['tools/backend_privacy_contract_check.mjs']));
checks.push(await run('backend security retention', process.execPath, ['tools/backend_security_retention_check.mjs']));
checks.push(await run('backend data integrity', process.execPath, ['tools/backend_data_integrity_check.mjs']));
checks.push(await run('restart backend before student account checks', process.execPath, ['tools/restart_backend.mjs']));
checks.push(await run('access content quote rules', process.execPath, ['tools/access_content_quote_check.mjs']));
checks.push(await run('content style quote hardening', process.execPath, ['tools/content_style_rule_hardening_check.mjs']));
checks.push(await run('student account portal', process.execPath, ['tools/account_portal_check.mjs']));
checks.push(await run('student account hardening', process.execPath, ['tools/account_hardening_check.mjs']));
checks.push(await run('commerce catalog', process.execPath, ['tools/catalog_check.mjs']));
checks.push(await run('commerce catalog hardening', process.execPath, ['tools/catalog_hardening_check.mjs']));
checks.push(await run('data backup snapshot', process.execPath, ['tools/backup_check.mjs']));
checks.push(await run('traffic analytics', process.execPath, ['tools/traffic_check.mjs']));
checks.push(await run('traffic hardening', process.execPath, ['tools/traffic_hardening_check.mjs']));
checks.push(await run('public content hygiene', process.execPath, ['tools/public_content_hygiene_check.mjs']));
checks.push(await run('error response contract', process.execPath, ['tools/error_contract_check.mjs']));
checks.push(await run('restart backend before rate limit check', process.execPath, ['tools/restart_backend.mjs']));
checks.push(await run('backend rate limit', process.execPath, ['tools/backend_rate_limit_check.mjs']));

console.log(JSON.stringify(checks, null, 2));

if (checks.some((check) => !check.ok)) {
  process.exit(1);
}
