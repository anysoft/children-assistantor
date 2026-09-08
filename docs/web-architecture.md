# Web 架构

`web/` 是单一 Vue 3 + TypeScript + Vite 应用，通过 Router 使用两套布局：`/app` 面向家庭，`/admin` 面向平台运营。Pinia 保存当前账号与 `currentChildId`；每个儿童 API 仍显式携带 URL 中的 `childId`，不会把全局状态当成安全边界。

家庭端包含登录/注册、儿童切换、儿童档案、周课表、今日接送、告警与卡片式家庭成员/邀请。桌面使用侧栏，窄屏切换到底部导航和精简布局。管理端使用独立深色 Console 视觉与表格视图。

开发启动：

```bash
cd web
npm install
npm run dev
```

Vite 将 `/api` 代理到 `http://localhost:8080`。生产镜像执行 `npm run build` 后由 Nginx 托管，并把 `/api` 反向代理到 backend 服务。
