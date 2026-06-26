const targets = [
  { name: 'frontend', url: 'http://127.0.0.1:5200' },
  { name: 'backend', url: 'http://127.0.0.1:8088/api/public/health' }
];

const results = [];

for (const target of targets) {
  try {
    const response = await fetch(target.url);
    const text = await response.text();
    results.push({
      name: target.name,
      url: target.url,
      ok: response.ok,
      status: response.status,
      sample: text.slice(0, 160)
    });
  } catch (error) {
    results.push({
      name: target.name,
      url: target.url,
      ok: false,
      error: error.message
    });
  }
}

console.log(JSON.stringify(results, null, 2));

if (results.some((item) => !item.ok)) {
  process.exit(1);
}
