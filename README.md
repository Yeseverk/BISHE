# HangKai 毕设服务平台

面向课程设计、毕业设计与项目定制服务的前后端一体化工程。

## 项目结构

- `web`：Spring Boot 后端，提供线索、账户、订单、支付、交付资料、售后工单、流量事件等 API。
- `web-client`：React + Vite 前端，提供项目展示、意向单、定制需求、用户中心、订单查询和支付引导。
- `tools`：本地启动、预览代理、契约检查和 smoke 验证脚本。

## 本地运行

清理后不保留 `node_modules`、`dist`、`target` 等生成产物。首次运行先恢复依赖并构建前端：

```bash
cd web-client
npm install
npm run build
```

回到项目根目录启动后端和前端预览：

```bash
cd ..
node tools/start_services.mjs
```

访问地址：

- 前端预览：http://127.0.0.1:5301
- 后端接口：http://127.0.0.1:8088/api

停止本地服务：

```bash
node tools/stop_local_services.mjs
```

## 常用验证

```bash
cd web-client
npm run check:contract
npm run smoke
```

```bash
cd ..
node tools/verify_frontend_server.mjs
```

## 交接

当前状态、核心页面、后端契约和后续接入事项见 `交接文档.md`。

预览代理默认把 `/api/*` 转发到 `127.0.0.1:8088`，并过滤浏览器 `Origin/Referer`，用于本地联调避免 CORS 误判。正式部署建议通过网关或反向代理保持同源 `/api`。
