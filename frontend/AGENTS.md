# frontend — 管理端前端

React 18 + TypeScript + Vite + Ant Design 5。mock 优先：内置内存 mock API，可脱离后端独立运行。

## 命令

`npm install` / `npm run dev` / `npm run lint`（eslint）/ `npm run build`（tsc -b && vite build）/ `npm run preview`

## 结构约定

- `src/api/`：按域拆分服务层（auth / merchant / order / user / customerUser / adminUser / channel / refund / log / settings + `http.ts` / `client.ts`），响应契约对齐后端 `ApiResponse`。
- `src/api/mock/`：内存 mock（`db.ts` 数据 + `handlers.ts` 路由）；刷新即重置是设计行为，不是 bug。
- `src/types/`：后端 DTO 的 TS 镜像，按域拆分；新增字段先补类型再写 UI。
- `src/pages/<域>/`：页面按域成目录；路由注册在 `src/router/index.ts`；布局在 `src/layouts/AdminLayout.tsx`。
- 状态文案 / 颜色映射集中在 `src/utils/status.tsx` 与 `src/components/StatusTag.tsx`，新增状态优先扩展这两处，不要在页面里散落写死。

## 登录（mock）

- 账号：`admin / admin123`（管理员）、`operator / operator123`（运营，只读）。
- 登录态存 localStorage，key 为 `op_admin_auth`。

## 红线

- mock 数据结构与 `src/types/` 保持一致，保证未来切换真实后端时 UI 零改动。
- `npm run lint` 与 `npm run build`（含 tsc）不过不合入。
