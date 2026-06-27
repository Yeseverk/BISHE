#!/bin/bash
# web-client 快速联调测试脚本

echo "🧪 web-client 联调测试"
echo "======================"
echo ""

# 1. 检查后端
echo "1️⃣ 检查后端 API..."
if curl -s http://127.0.0.1:8088/api/public/options > /dev/null 2>&1; then
    echo "✅ 后端正常运行 (http://127.0.0.1:8088)"
else
    echo "❌ 后端未启动"
    echo "   请先启动: cd web && 运行后端服务"
    exit 1
fi

# 2. 检查前端
echo ""
echo "2️⃣ 检查前端服务..."
if curl -s http://127.0.0.1:5300 > /dev/null 2>&1; then
    echo "✅ 前端正常运行 (http://127.0.0.1:5300)"
else
    echo "⚠️  前端未启动"
    echo "   请运行: cd web-client && npm run dev"
fi

# 3. 测试提交需求 API
echo ""
echo "3️⃣ 测试提交需求 API..."
response=$(curl -s -X POST http://127.0.0.1:8088/api/public/leads \
  -H "Content-Type: application/json" \
  -d '{
    "projectType": "校园服务平台",
    "techStack": "Spring Boot + Vue3 + Element Plus + MySQL",
    "visualStyle": "科技数据风",
    "modules": ["登录注册", "用户管理", "信息发布"],
    "deliverables": ["源码结构说明", "数据库设计"],
    "deadline": "30天内",
    "budgetIntent": "标准预算",
    "schoolRequirement": "本科计算机专业毕业设计",
    "contact": "test@example.com"
  }' 2>&1)

if echo "$response" | grep -q '"ok":true'; then
    echo "✅ 提交需求 API 正常"
    leadId=$(echo "$response" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
    if [ -n "$leadId" ]; then
        echo "   需求编号: $leadId"
    fi
else
    echo "❌ 提交需求 API 测试失败"
fi

# 4. 测试查询选项 API
echo ""
echo "4️⃣ 测试查询选项 API..."
options=$(curl -s http://127.0.0.1:8088/api/public/options 2>&1)
if echo "$options" | grep -q '"ok":true'; then
    echo "✅ 查询选项 API 正常"
    projectCount=$(echo "$options" | grep -o '"projectTypes":\[' | wc -l)
    if [ "$projectCount" -gt 0 ]; then
        echo "   项目类型已加载"
    fi
else
    echo "❌ 查询选项 API 测试失败"
fi

echo ""
echo "======================"
echo "✨ 联调测试完成"
echo ""
echo "📋 手动测试步骤:"
echo "  1. 访问 http://127.0.0.1:5300"
echo "  2. 进入 /custom 页面配置项目"
echo "  3. 点击提交，查看是否返回真实需求编号"
echo "  4. 进入 /orders 页面，输入需求编号查询"
echo ""
echo "🧪 降级检查:"
echo "  1. 关闭后端服务"
echo "  2. 刷新首页和 /custom"
echo "  3. 套餐/选项可显示本地 fallback，但提交需求应给出明确后端连接错误"
echo ""
echo "📄 详细文档: INTEGRATION_GUIDE.md"
