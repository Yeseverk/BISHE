const API = 'http://127.0.0.1:8088/api';
const SUPER = { 'X-Admin-Token': 'demo-admin-token' };
const CS = { 'X-Admin-Token': 'demo-cs-token' };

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

const before = await request('/admin/backups', { headers: SUPER });

let readDenied = false;
try {
  await request('/admin/backups', { headers: CS });
} catch (error) {
  readDenied = error.message.includes('无权');
}

const snapshot = await request('/admin/backups', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    note: '运营数据备份快照'
  })
});

const after = await request('/admin/backups', { headers: SUPER });

if (!readDenied) {
  throw new Error('customer service unexpectedly read backup snapshots');
}

if (!snapshot.id || !snapshot.snapshotPath || !Array.isArray(snapshot.files) || snapshot.files.length === 0) {
  throw new Error('backup snapshot was not created with expected manifest');
}

if (!snapshot.manifestPath || !snapshot.checksum || snapshot.verificationStatus !== 'VERIFIED') {
  throw new Error('backup snapshot did not include verification manifest metadata');
}

if (Number(snapshot.totalBytes || 0) <= 0) {
  throw new Error('backup snapshot has no byte size');
}

if (!after.some((item) => item.id === snapshot.id)) {
  throw new Error('created backup snapshot was not listed');
}

const verification = await request(`/admin/backups/${snapshot.id}/verify`, {
  method: 'POST',
  headers: SUPER
});

if (verification.status !== 'VERIFIED' || (verification.errors || []).length > 0) {
  throw new Error(`backup snapshot verification failed: ${(verification.errors || []).join(' | ')}`);
}

console.log(JSON.stringify({
  ok: true,
  before: before.length,
  after: after.length,
  snapshot: {
    id: snapshot.id,
    files: snapshot.files.length,
    totalBytes: snapshot.totalBytes,
    path: snapshot.snapshotPath,
    manifestPath: snapshot.manifestPath,
    verificationStatus: verification.status
  },
  readDenied
}, null, 2));
