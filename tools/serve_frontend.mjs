import { createReadStream, existsSync, statSync } from 'node:fs';
import { createServer, request as proxyRequest } from 'node:http';
import { extname, join, normalize, resolve, sep } from 'node:path';
import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const distDir = join(root, 'web-client', 'dist');
const port = 5301;
const apiTarget = { hostname: '127.0.0.1', port: 8088 };

const types = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon'
};

function resolveAsset(url) {
  const cleanUrl = decodeURIComponent(url.split('?')[0]);
  const relative = cleanUrl === '/' ? 'index.html' : cleanUrl.replace(/^\/+/, '');
  const candidate = normalize(join(distDir, relative));
  if (!candidate.startsWith(distDir + sep) && candidate !== distDir) {
    return join(distDir, 'index.html');
  }
  if (existsSync(candidate) && statSync(candidate).isFile()) {
    return candidate;
  }
  return join(distDir, 'index.html');
}

createServer((request, response) => {
  if ((request.url || '').startsWith('/api/')) {
    const headers = { ...request.headers, host: `${apiTarget.hostname}:${apiTarget.port}` };
    delete headers.origin;
    delete headers.referer;
    const upstream = proxyRequest(
      {
        hostname: apiTarget.hostname,
        port: apiTarget.port,
        path: request.url,
        method: request.method,
        headers
      },
      (upstreamResponse) => {
        response.writeHead(upstreamResponse.statusCode || 502, {
          'Content-Type': upstreamResponse.headers['content-type'] || 'application/json; charset=utf-8',
          'Cache-Control': 'no-store'
        });
        upstreamResponse.pipe(response);
      }
    );
    upstream.on('error', () => {
      response.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
      response.end(JSON.stringify({ ok: false, message: 'backend api unavailable' }));
    });
    request.pipe(upstream);
    return;
  }

  const file = resolveAsset(request.url || '/');
  if (!existsSync(file)) {
    response.writeHead(503, { 'Content-Type': 'text/plain; charset=utf-8' });
    response.end('frontend dist is missing; run npm run build first');
    return;
  }
  const type = types[extname(file)] || 'application/octet-stream';
  response.writeHead(200, {
    'Content-Type': type,
    'Cache-Control': file.endsWith('index.html') ? 'no-store' : 'public, max-age=31536000'
  });
  createReadStream(file).pipe(response);
}).listen(port, '127.0.0.1', () => {
  console.log(`frontend preview listening on http://127.0.0.1:${port}`);
});
