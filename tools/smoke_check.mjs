const urls = [
  { name: 'frontend index', url: 'http://127.0.0.1:5301/', expect: 'id="root"' },
  { name: 'frontend spa fallback', url: 'http://127.0.0.1:5301/custom', expect: 'id="root"' },
  { name: 'backend health direct', url: 'http://127.0.0.1:8088/api/public/health', expect: '"status":"UP"' },
  { name: 'backend health via preview', url: 'http://127.0.0.1:5301/api/public/health', expect: '"status":"UP"' },
  { name: 'lead options via preview', url: 'http://127.0.0.1:5301/api/public/options', expect: 'projectTypes' },
  { name: 'packages via preview', url: 'http://127.0.0.1:5301/api/public/packages', expect: 'anchorPrice' },
  { name: 'school requirements via preview', url: 'http://127.0.0.1:5301/api/public/school-requirements', expect: 'recommendedStack' },
  {
    name: 'lead preflight via preview',
    url: 'http://127.0.0.1:5301/api/public/leads',
    expectNot: 'Invalid CORS request',
    init: {
      method: 'OPTIONS',
      headers: {
        Origin: 'http://127.0.0.1:5301',
        'Access-Control-Request-Method': 'POST',
        'Access-Control-Request-Headers': 'content-type,x-idempotency-key',
      },
    },
  },
];

const results = [];

for (const item of urls) {
  const started = Date.now();
  let response;
  let lastError;
  for (let attempt = 0; attempt < 20; attempt += 1) {
    try {
      response = await fetch(item.url, item.init);
      break;
    } catch (error) {
      lastError = error;
      await new Promise((resolveWait) => setTimeout(resolveWait, 500));
    }
  }
  if (!response) {
    throw lastError;
  }
  const text = await response.text();
  const passed = response.ok && (
    item.expectNot ? !text.includes(item.expectNot) : text.includes(item.expect)
  );
  results.push({
    name: item.name,
    status: response.status,
    ok: response.ok,
    passed,
    ms: Date.now() - started,
  });
}

console.log(JSON.stringify(results, null, 2));

if (results.some((item) => !item.passed)) {
  process.exit(1);
}
