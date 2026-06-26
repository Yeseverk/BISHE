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
  return { response, body };
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const invalidLead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '',
    visualStyle: '',
    techStack: '',
    modules: [],
    deliverables: [],
    deadline: '',
    budgetIntent: '',
    schoolRequirement: '',
    contact: ''
  })
});

assert(invalidLead.response.status === 400, 'validation error should return 400');
assert(invalidLead.body && invalidLead.body.ok === false, 'validation error should use ApiResponse failure shape');
assert(typeof invalidLead.body.message === 'string' && invalidLead.body.message.length > 0, 'validation error message missing');
assert(/^REQ-[A-Z0-9]{12}$/.test(invalidLead.body.requestId || ''), 'validation error requestId missing or malformed');

const businessError = await request('/public/accounts/login', {
  method: 'POST',
  body: JSON.stringify({
    contact: '',
    displayName: ''
  })
});

assert(businessError.response.status === 400, 'business error should return 400');
assert(businessError.body && businessError.body.ok === false, 'business error should use ApiResponse failure shape');
assert(/^REQ-[A-Z0-9]{12}$/.test(businessError.body.requestId || ''), 'business error requestId missing or malformed');

console.log(JSON.stringify({
  ok: true,
  validation: {
    status: invalidLead.response.status,
    message: invalidLead.body.message,
    requestId: invalidLead.body.requestId
  },
  business: {
    status: businessError.response.status,
    message: businessError.body.message,
    requestId: businessError.body.requestId
  }
}, null, 2));
