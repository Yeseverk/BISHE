import json
import urllib.request

API = "http://127.0.0.1:8088/api"
TOKEN = "demo-admin-token"

def request(path, method="GET", body=None, headers=None):
    payload = None if body is None else json.dumps(body, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(API + path, data=payload, method=method, headers=headers or {"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=20) as response:
        return json.loads(response.read().decode("utf-8"))

lead = request("/public/leads", "POST", {
    "projectType": "校园二手交易平台",
    "visualStyle": "科技数据风",
    "techStack": "SSM + JSP + Bootstrap + MySQL",
    "modules": ["登录注册", "用户管理", "信息发布", "预约/订单管理", "统计报表"],
    "deliverables": ["源码结构说明", "数据库设计", "部署运行说明", "答辩演示梳理"],
    "deadline": "30天内",
    "budgetIntent": "先评估方案",
    "schoolRequirement": "本科计算机专业，要求能本地运行和答辩演示",
    "contact": "verify-contact"
})
headers = {"Content-Type": "application/json", "X-Admin-Token": TOKEN}
quote = request("/admin/quotes", "POST", {"leadId": lead["data"]["id"], "packageType": "标准答辩版"}, headers)
order = request("/admin/orders", "POST", {"leadId": lead["data"]["id"], "quoteId": quote["data"]["id"]}, headers)
payment = request("/admin/payments", "POST", {"orderId": order["data"]["id"], "paymentType": "deposit", "channel": "WECHAT", "amount": quote["data"]["depositAmount"]}, headers)
paid = request(f"/admin/payments/{payment['data']['id']}/simulate-paid", "POST", None, headers)
print(json.dumps({
    "lead": lead["data"]["id"],
    "quote": quote["data"]["id"],
    "order": order["data"]["id"],
    "payment": paid["data"]["id"],
    "publicHasInternalWorkOrder": "internalWorkOrder" in lead["data"]
}, ensure_ascii=False, indent=2))
