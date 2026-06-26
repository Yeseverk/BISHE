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

const publicPackages = await request('/public/packages');
const publicRequirements = await request('/public/school-requirements');
const adminPackages = await request('/admin/packages', { headers: SUPER });
const adminRequirements = await request('/admin/school-requirements', { headers: SUPER });
const csPackages = await request('/admin/packages', { headers: CS });

if (publicPackages.length < 4 || adminPackages.length < 4) {
  throw new Error('service package catalog did not seed expected packages');
}

if (publicRequirements.length < 4 || adminRequirements.length < 4) {
  throw new Error('school requirement catalog did not seed expected requirements');
}

if (csPackages.length < 1) {
  throw new Error('customer service should be able to read catalog');
}

let writeDenied = false;
try {
  await request('/admin/packages', {
    method: 'POST',
    headers: CS,
    body: JSON.stringify({
      id: 'PKG-CS-DENIED',
      name: '客服不应可写套餐',
      anchorPrice: '1'
    })
  });
} catch (error) {
  writeDenied = error.message.includes('无权');
}

if (!writeDenied) {
  throw new Error('customer service unexpectedly changed package catalog');
}

const packageTarget = adminPackages.find((item) => item.id === 'PKG-PREMIUM') || adminPackages[0];
const updatedPackage = await request('/admin/packages', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: packageTarget.id,
    name: packageTarget.name,
    badge: packageTarget.badge,
    targetUser: packageTarget.targetUser,
    description: packageTarget.description,
    anchorPrice: String(Math.max(Number(packageTarget.anchorPrice || 0), 3600)),
    depositRate: String(packageTarget.depositRate || 0.35),
    includedItems: packageTarget.includedItems.join('|'),
    boundaries: packageTarget.boundaries.join('|'),
    visualLevel: packageTarget.visualLevel,
    deliveryCycle: packageTarget.deliveryCycle,
    sortOrder: String(packageTarget.sortOrder || 0),
    status: 'ACTIVE'
  })
});

const requirementTarget = adminRequirements.find((item) => item.id === 'REQ-VUE') || adminRequirements[0];
const updatedRequirement = await request('/admin/school-requirements', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: requirementTarget.id,
    scenario: requirementTarget.scenario,
    matchKeyword: requirementTarget.matchKeyword,
    recommendedStack: requirementTarget.recommendedStack,
    recommendedPackage: requirementTarget.recommendedPackage,
    requiredMaterials: requirementTarget.requiredMaterials.join('|'),
    riskWarnings: requirementTarget.riskWarnings.join('|'),
    replyScript: requirementTarget.replyScript,
    sortOrder: String(requirementTarget.sortOrder || 0),
    status: 'ACTIVE'
  })
});

console.log(JSON.stringify({
  ok: true,
  packages: {
    public: publicPackages.length,
    admin: adminPackages.length,
    csReadable: csPackages.length,
    updated: updatedPackage.id,
    writeDenied
  },
  schoolRequirements: {
    public: publicRequirements.length,
    admin: adminRequirements.length,
    updated: updatedRequirement.id
  }
}, null, 2));
