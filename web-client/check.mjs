// 航恺 web-client 自检脚本（无第三方依赖，node check.mjs）
// 核对关键文件是否齐全，帮助在 npm install 前快速发现缺漏。
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const root = dirname(fileURLToPath(import.meta.url));

const required = [
  'package.json',
  'index.html',
  'vite.config.ts',
  'tsconfig.json',
  'tsconfig.node.json',
  'tailwind.config.js',
  'postcss.config.js',
  '.env.development',
  'src/main.tsx',
  'src/App.tsx',
  'src/styles/globals.css',
  'src/lib/cn.ts',
  'src/lib/brand.ts',
  'src/lib/stacks.ts',
  'src/lib/previewStyles.ts',
  'src/lib/pricing.ts',
  'src/lib/cases.ts',
  'src/lib/api.ts',
  'src/lib/services.ts',
  'src/components/ui/Button.tsx',
  'src/components/ui/GlassCard.tsx',
  'src/components/ui/Badge.tsx',
  'src/components/ui/Container.tsx',
  'src/components/layout/Header.tsx',
  'src/components/layout/Footer.tsx',
  'src/components/layout/ScrollToTop.tsx',
  'src/components/config/StylePreview.tsx',
  'src/pages/HomePage.tsx',
  'src/pages/ConfigPage.tsx',
  'src/pages/CasePage.tsx',
  'src/pages/OrderPage.tsx',
  'src/pages/AccountPage.tsx',
  'src/pages/PaymentPage.tsx',
  'src/pages/NotFoundPage.tsx',
  'README.md',
];

let missing = 0;
for (const rel of required) {
  if (!existsSync(join(root, rel))) {
    console.log('  [缺失] ' + rel);
    missing++;
  }
}

// 简单核对 package.json 依赖项
let depsOk = true;
try {
  const pkg = JSON.parse(readFileSync(join(root, 'package.json'), 'utf8'));
  const need = ['react', 'react-dom', 'react-router-dom'];
  const needDev = ['vite', '@vitejs/plugin-react', 'tailwindcss', 'typescript', 'autoprefixer', 'postcss'];
  for (const d of need) {
    if (!pkg.dependencies || !pkg.dependencies[d]) {
      console.log('  [依赖缺失] dependencies.' + d);
      depsOk = false;
    }
  }
  for (const d of needDev) {
    if (!pkg.devDependencies || !pkg.devDependencies[d]) {
      console.log('  [依赖缺失] devDependencies.' + d);
      depsOk = false;
    }
  }
} catch (e) {
  console.log('  [错误] 无法解析 package.json: ' + e.message);
  depsOk = false;
}

console.log('');
if (missing === 0 && depsOk) {
  console.log('✓ 自检通过：' + required.length + ' 个关键文件齐全，依赖声明完整。');
  console.log('  下一步：npm install && npm run dev');
} else {
  console.log('✗ 自检发现问题：缺失文件 ' + missing + ' 个' + (depsOk ? '' : '，依赖声明不完整'));
  process.exitCode = 1;
}
