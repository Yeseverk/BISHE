import { existsSync, readFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const files = ['frontend.log', 'backend.log'];

for (const file of files) {
  const path = join(root, file);
  console.log(`\n===== ${file} =====`);
  if (!existsSync(path)) {
    console.log('missing');
    continue;
  }
  const content = readFileSync(path, 'utf8');
  const lines = content.split(/\r?\n/);
  console.log(lines.slice(-120).join('\n'));
}
