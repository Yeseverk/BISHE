#!/bin/bash
# web-client 快速验证脚本

echo "🔍 web-client 代码审计与测试"
echo "================================"
echo ""

# 1. TypeScript 类型检查
echo "📝 1. TypeScript 类型检查..."
npx tsc --noEmit 2>&1 | grep -E "error TS" && echo "❌ 类型检查失败" || echo "✅ 类型检查通过"
echo ""

# 2. 检查开发服务器
echo "🌐 2. 检查开发服务器状态..."
if curl -s http://127.0.0.1:5300 > /dev/null; then
    echo "✅ 开发服务器运行正常 (http://127.0.0.1:5300)"
else
    echo "❌ 开发服务器未启动"
fi
echo ""

# 3. 检查文件完整性
echo "📁 3. 检查关键文件..."
files=(
    "src/App.tsx"
    "src/main.tsx"
    "src/pages/HomePage.tsx"
    "src/pages/ConfigPage.tsx"
    "src/pages/CasePage.tsx"
    "src/pages/OrderPage.tsx"
    "src/pages/AccountPage.tsx"
    "src/pages/PaymentPage.tsx"
    "src/lib/api.ts"
    "src/lib/services.ts"
    "vite-env.d.ts"
    "tailwind.config.js"
)

for file in "${files[@]}"; do
    if [ -f "$file" ]; then
        echo "  ✅ $file"
    else
        echo "  ❌ $file 缺失"
    fi
done
echo ""

# 4. 统计代码行数
echo "📊 4. 代码统计..."
echo "  总文件数: $(find src -type f \( -name "*.tsx" -o -name "*.ts" \) | wc -l)"
echo "  总代码行: $(find src -type f \( -name "*.tsx" -o -name "*.ts" \) -exec cat {} \; | wc -l)"
echo "  平均每文件: $(($(find src -type f \( -name "*.tsx" -o -name "*.ts" \) -exec cat {} \; | wc -l) / $(find src -type f \( -name "*.tsx" -o -name "*.ts" \) | wc -l))) 行"
echo ""

# 5. 依赖检查
echo "📦 5. 检查关键依赖..."
deps=("react" "react-dom" "react-router-dom" "typescript")
for dep in "${deps[@]}"; do
    if npm list "$dep" 2>/dev/null | grep -q "$dep@"; then
        version=$(npm list "$dep" 2>/dev/null | grep "$dep@" | head -1 | sed 's/.*@//')
        echo "  ✅ $dep@$version"
    else
        echo "  ❌ $dep 未安装"
    fi
done
echo ""

echo "================================"
echo "✨ 审计完成！"
echo ""
echo "📋 下一步操作:"
echo "  1. 访问 http://127.0.0.1:5300 查看页面"
echo "  2. 测试所有路由：/custom /projects /orders /account /payment"
echo "  3. 运行 npm run check:contract && npm run build"
