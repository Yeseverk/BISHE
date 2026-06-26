const API = 'http://127.0.0.1:8088/api';

async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    }
  });
  const body = await response.json();
  if (!response.ok || !body.ok) {
    throw new Error(`${path}: ${body.message || response.statusText}`);
  }
  return body.data;
}

async function expectFailure(path) {
  const response = await fetch(`${API}${path}`);
  const body = await response.json();
  if (response.ok && body.ok) {
    throw new Error(`${path}: expected failure but request succeeded`);
  }
  if (!body.requestId) {
    throw new Error(`${path}: failure did not include requestId`);
  }
  return body;
}

const contactRaw = `  Student-Portal-${Date.now()}  `;
const longName = '账户中心商业化展示同学-这个名字故意写得非常非常长用于验证截断';

const portal = await request('/public/accounts/login', {
  method: 'POST',
  body: JSON.stringify({
    contact: contactRaw,
    displayName: longName
  })
});

if (portal.account.contact !== contactRaw.trim().toLowerCase()) {
  throw new Error(`contact was not normalized: ${portal.account.contact}`);
}

if (portal.account.displayName.length > 30) {
  throw new Error(`display name was not limited: ${portal.account.displayName.length}`);
}

const refreshed = await request(`/public/accounts/me/${portal.account.token}`);
if (refreshed.account.id !== portal.account.id) {
  throw new Error('account token did not resolve the same account');
}

const invalid = await expectFailure('/public/accounts/me/not-a-real-token');

console.log(JSON.stringify({
  ok: true,
  account: {
    id: refreshed.account.id,
    contact: refreshed.account.contact,
    displayNameLength: refreshed.account.displayName.length
  },
  invalidTokenMessage: invalid.message,
  invalidTokenRequestId: invalid.requestId
}, null, 2));
