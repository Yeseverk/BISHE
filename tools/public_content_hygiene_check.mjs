import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const dataRoot = resolve(root, 'web/data');

function readJson(file) {
  return JSON.parse(readFileSync(resolve(dataRoot, file), 'utf8'));
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

function stringify(record) {
  return JSON.stringify(record);
}

function assertClean(records, label, terms) {
  const hit = records.find((record) => terms.some((term) => stringify(record).includes(term)));
  assert(!hit, `${label} contains non-commercial/test copy: ${hit?.id || hit?.name || hit?.note || 'unknown'}`);
}

const forbiddenCommercialTerms = [
  '验证脚本',
  'HARDEN',
  '硬化测试',
  'keywordkeyword',
  '老师查不出来',
  '保证通过',
  '包过',
  '代写论文',
  '自动代做',
  '秒出源码'
];

const contentBlocks = readJson('content-blocks.json');
const stylePresets = readJson('style-presets.json');
const servicePackages = readJson('service-packages.json');
const schoolRequirements = readJson('school-requirements.json');
const quoteRules = readJson('quote-rules.json');
const backupSnapshots = readJson('backup-snapshots.json');

const publishedContent = contentBlocks.filter((item) => item.status === 'PUBLISHED');
const activeStyles = stylePresets.filter((item) => item.status === 'ACTIVE');
const activePackages = servicePackages.filter((item) => item.status === 'ACTIVE');
const activeRequirements = schoolRequirements.filter((item) => item.status === 'ACTIVE');
const enabledRules = quoteRules.filter((item) => item.enabled);

assert(publishedContent.length >= 3, 'published CMS content should keep a useful commercial baseline');
assert(activeStyles.length >= 3, 'active style presets should keep at least three public options');
assert(activePackages.length >= 4, 'active service packages should keep the commercial package ladder');
assert(activeRequirements.length >= 4, 'active school requirement entries should keep the requirement library');

assertClean(publishedContent, 'published CMS content', forbiddenCommercialTerms);
assertClean(activeStyles, 'active style presets', forbiddenCommercialTerms);
assertClean(activePackages, 'active service packages', forbiddenCommercialTerms);
assertClean(activeRequirements, 'active school requirements', forbiddenCommercialTerms);
assertClean(enabledRules, 'enabled quote rules', forbiddenCommercialTerms);
assertClean(backupSnapshots, 'backup snapshot notes', ['验证脚本', 'HARDEN', '硬化测试']);

assert(
  !publishedContent.some((item) => item.ctaTarget === 'admin'),
  'published CMS content should not route public users into operations admin'
);

assert(
  !activeStyles.some((item) => item.id.includes('QA') || item.name.includes('内部')),
  'internal QA style presets should never be active/public'
);

assert(
  !activePackages.some((item) => item.id.includes('QA') || item.name.includes('内部')),
  'internal QA packages should never be active/public'
);

console.log(JSON.stringify({
  ok: true,
  checked: {
    publishedContent: publishedContent.length,
    activeStyles: activeStyles.length,
    activePackages: activePackages.length,
    activeRequirements: activeRequirements.length,
    enabledRules: enabledRules.length,
    backupSnapshots: backupSnapshots.length
  }
}, null, 2));
