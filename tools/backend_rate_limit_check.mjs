const API = 'http://127.0.0.1:8088/api';

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

let firstResponse;
let limitedResponse;
let limitedBody;
const requestPrefix = `RATE-LIMIT-${Date.now()}`;
const clientIp = `203.0.113.${String(Date.now()).slice(-3)}`;

for (let index = 0; index < 140; index += 1) {
  const response = await fetch(`${API}/public/events`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-Forwarded-For': clientIp,
      'X-Request-Id': `${requestPrefix}-${index}`
    },
    body: JSON.stringify({
      eventType: 'CUSTOM',
      page: 'rate-limit-check',
      target: `burst-${index}`,
      source: 'backend-rate-limit-check'
    })
  });

  if (index === 0) {
    firstResponse = response;
  }

  if (response.status === 429) {
    limitedResponse = response;
    limitedBody = await response.json();
    break;
  }

  await response.text();
}

assert(firstResponse, 'first response should exist');
assert(firstResponse.headers.get('x-ratelimit-limit') === '120', 'public write rate limit header should be 120');
assert(firstResponse.headers.has('x-ratelimit-remaining'), 'rate limit remaining header should be returned');
assert(limitedResponse, 'burst public writes should eventually be rate limited');
assert(limitedResponse.status === 429, `expected 429, got ${limitedResponse.status}`);
assert(limitedResponse.headers.get('retry-after'), '429 should include Retry-After header');
assert(limitedBody && limitedBody.ok === false, '429 should use API error envelope');
assert(String(limitedBody.message || '').includes('请求过于频繁'), '429 message should explain rate limiting');
assert(limitedBody.requestId && limitedBody.requestId.startsWith(requestPrefix), '429 should include requestId');

console.log(JSON.stringify({
  ok: true,
  first: {
    limit: firstResponse.headers.get('x-ratelimit-limit'),
    remaining: firstResponse.headers.get('x-ratelimit-remaining')
  },
  limited: {
    status: limitedResponse.status,
    retryAfter: limitedResponse.headers.get('retry-after'),
    requestId: limitedBody.requestId
  }
}, null, 2));
