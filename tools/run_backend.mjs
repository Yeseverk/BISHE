import { spawn } from 'node:child_process';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const mvnCommand = process.platform === 'win32' ? 'mvn.cmd' : 'mvn';
const springArgs = [
  'spring-boot:run',
  '-Dspring-boot.run.arguments=--spring.autoconfigure.exclude=org.redisson.spring.starter.RedissonAutoConfigurationV2'
];

const child = spawn(mvnCommand, springArgs, {
  cwd: join(root, 'web'),
  env: {
    ...process.env,
    BISHE_PAYMENT_CALLBACK_SECRET: process.env.BISHE_PAYMENT_CALLBACK_SECRET || 'demo-callback-sign'
  },
  stdio: 'inherit',
  windowsHide: true
});

child.on('error', (error) => {
  console.error(`Failed to start backend with ${mvnCommand}: ${error.message}`);
  process.exit(1);
});

child.on('exit', (code, signal) => {
  if (signal) {
    console.error(`Backend process exited from signal ${signal}`);
    process.exit(1);
  }
  process.exit(code ?? 0);
});
