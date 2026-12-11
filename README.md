# 墨衡 · 科研项目与论文管理系统

对应《工程案例》项目任务书项目一，采用 Vue 3 + Spring Boot + MySQL 的前后端分离系统。视觉为无人物的水墨侠客意境：宣纸、远山、孤舟、飞白与朱砂。

## 已实现功能

- JWT 登录认证、科研账户公开注册、后端拦截器、BCrypt 密码。
- 统一 `InkDialog` 响应式弹窗组件，长表单内容滚动，标题与底部操作栏固定。
- RBAC 用户、角色、菜单、按钮和接口权限。
- 科研项目增删改查、附件、模糊搜索、类别/状态筛选、日期排序、Excel 导出。
- 项目完整详情和一对多关联论文。
- 论文增删改查、可空项目外键、DOI、代表性成果、PDF 上传/预览/下载、Excel 导出。
- Dashboard 四张实时卡片、近五年论文趋势、项目类别分布、负责人排行、最近 10 条日志。
- 用户、角色、菜单、操作日志和个人中心。
- 水墨登录场景、动态导航、墨效按钮、纸张卡片、图表动效和响应式布局。

## 技术栈

- 前端：Vue 3、Vite、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts、Lucide。
- 后端：Java 21、Spring Boot 3.5、Spring JDBC、JWT、Spring Security Crypto、Apache POI。
- 数据库：MySQL 8.0。
- 接口文档：Springdoc OpenAPI / Swagger。

## 目录

```text
gongcheng/
├─ frontend/       Vue 3 前端
├─ backend/        Spring Boot 后端
├─ database/       建表与基础数据 SQL
├─ docs/           ER 图与项目报告
├─ storage/        项目和论文附件（运行后生成）
└─ README.md
```

## 初始化数据库

使用 DataGrip 打开 `database/schema.sql`，以 `root` 连接本机 MySQL 并执行整个脚本；或在命令行执行：

```bash
mysql -uroot -p < database/schema.sql
```

脚本会创建 `inkflow` 数据库、八张核心表及基础数据。请在空数据库中初始化，不要重复向已有正式数据执行种子脚本。

## 启动后端

在 `backend` 目录设置数据库密码后启动：

```bash
# Windows PowerShell
$env:DB_PASSWORD="你的MySQL密码"
mvn spring-boot:run
```

后端地址：`http://localhost:8080`

Swagger：`http://localhost:8080/swagger-ui.html`

OpenAPI：`http://localhost:8080/v3/api-docs`

## 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端地址：`http://localhost:5173`

## 初始账号

| 角色 | 用户名 | 初始密码 |
|---|---|---|
| 系统管理员 | `admin` | `123456` |
| 科研用户 | `researcher` | `123456` |

首次登录成功后，初始化密码会自动转换为 BCrypt 摘要。正式使用时请通过个人中心修改密码。

## 构建

```bash
cd frontend
npm run build

cd ../backend
mvn -DskipTests package
```

## 配置项

后端通过环境变量读取敏感配置：

- `DB_USERNAME`：默认 `root`。
- `DB_PASSWORD`：本机 MySQL 密码。
- `JWT_SECRET`：JWT 密钥，正式部署应更换。
- `FILE_STORAGE`：附件目录，默认 `../storage`。

项目根目录的 `启动系统.cmd` 为本机便捷启动脚本，包含本机配置，已在 `.gitignore` 中排除，不应提交或转发。

## 源码仓库

GitHub：https://github.com/ZR1314521/gongcheng
