import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const file = resolve('frontend/src/main.js');
const text = readFileSync(file, 'utf8');
const lines = text.split(/\r?\n/);

const interesting = [];
for (let index = 0; index < lines.length; index += 1) {
  const line = lines[index];
  if (
    line.includes('setup()') ||
    line.includes('const admin') ||
    line.includes('const stats') ||
    line.includes('async function loadAdmin') ||
    line.includes('return {')
  ) {
    interesting.push({ line: index + 1, text: line.trim() });
  }
}

console.log(JSON.stringify({
  lines: lines.length,
  interesting,
  imports: lines.slice(0, 36)
}, null, 2));
