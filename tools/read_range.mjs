import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const [, , fileArg, startArg, endArg] = process.argv;

if (!fileArg || !startArg || !endArg) {
  console.error('Usage: node tools/read_range.mjs <file> <start> <end>');
  process.exit(1);
}

const file = resolve(fileArg);
const start = Number(startArg);
const end = Number(endArg);
const lines = readFileSync(file, 'utf8').split(/\r?\n/);

for (let line = start; line <= end && line <= lines.length; line += 1) {
  console.log(`${line}: ${lines[line - 1]}`);
}
