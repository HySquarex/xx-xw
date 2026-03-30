# 前端工程

基于 **Vue 3** + **Vite** + **Element Plus** 的静态前端工程，首页为纯静态展示，不调用任何接口。

## 技术栈

- Vue 3（Composition API）
- Vue Router 4
- Vite 5
- Element Plus（中文语言包）

## 开发

```bash
# 安装依赖
npm install

# 启动开发服务器（默认 http://localhost:5173）
npm run dev
```

### 若安装时报证书错误（UNABLE_TO_GET_ISSUER_CERT_LOCALLY）

可任选一种方式后重新执行 `npm install`：

- **使用国内镜像（推荐）**：`npm config set registry https://registry.npmmirror.com`
- **或关闭 SSL 校验**：`npm config set strict-ssl false`（仅在受信任网络下使用）

## 构建与预览

```bash
# 构建生产产物
npm run build

# 预览构建结果
npm run preview
```

## 项目结构

```
front-end/
├── public/          # 静态资源
├── src/
│   ├── router/      # 路由
│   ├── styles/      # 全局样式
│   ├── views/       # 页面视图（如首页 Home.vue）
│   ├── App.vue
│   └── main.js
├── index.html
├── package.json
└── vite.config.js
```

## 说明

- 首页为静态欢迎页，仅展示文案与基础布局，无接口请求。
- 如需扩展页面，在 `src/views/` 下新增组件并在 `src/router/index.js` 中配置路由即可。

## 微服务管理模块（新增）

新增了顶级菜单"微服务管理"，通过独立的 API 路径访问新的微服务项目，**不影响原有项目功能**。

### 访问路径说明

- **原有项目接口**：继续使用 `/api` 前缀，访问 `http://localhost:8081`
- **新增微服务项目接口**：使用 `/micro-api` 前缀，通过 Gateway 网关（`http://localhost:9000`）访问

### 子模块功能

#### 1. 用户服务 (`/micro-service/user`)
- **功能**：用户注册、用户查询
- **接口路径**：`/micro-api/user/*`
- **页面**：`src/views/micro-service/UserManagement.vue`

#### 2. 订单服务 (`/micro-service/order`)
- **功能**：订单创建、订单查询
- **接口路径**：`/micro-api/order/*`
- **页面**：`src/views/micro-service/OrderManagement.vue`

#### 3. 服务健康 (`/micro-service/health`)
- **功能**：检查各微服务健康状态
- **监控**：用户服务、订单服务、Nacos 注册中心、API 网关
- **页面**：`src/views/micro-service/ServiceHealth.vue`

### API 文件结构

```
src/api/
├── request.js          # 原有项目请求实例（访问 8081 端口）
├── micro-request.js    # 微服务项目请求实例（访问 9000 端口网关）
├── user.js             # 用户服务 API（使用 micro-request）
└── order.js            # 订单服务 API（使用 micro-request）
```

### 调用示例

```javascript
// 调用微服务的用户接口
import { userRegister, getUserById } from '@/api/user'

// 调用微服务的订单接口
import { createOrder, getOrderById } from '@/api/order'
```

### Vite 代理配置

```javascript
proxy: {
  // 原有项目 API（保持向后兼容）
  '/api': {
    target: 'http://localhost:8081',
    changeOrigin: true,
  },
  // 新增微服务项目 API - 通过 Gateway 网关访问
  '/micro-api': {
    target: 'http://localhost:9000',
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/micro-api/, '/api'),
  },
}
```

## 特殊处理

### Long 类型 ID 精度问题处理
由于 JavaScript Number 类型在处理大整数时存在精度丢失问题，项目采用以下方案：

1. **统一使用字符串处理 ID**：所有 ID 相关操作都转换为字符串
2. **工具函数支持**：`src/utils/idHelper.js` 提供 ID 处理工具函数
3. **API 层防护**：在请求发送前确保 ID 已正确格式化
4. **路由参数处理**：从路由获取 ID 时自动转换为字符串

主要涉及的文件：
- `src/utils/idHelper.js` - ID 处理工具函数
- `src/views/ArticleDetail.vue` - 文章详情页
- `src/views/ArticleEdit.vue` - 文章编辑页  
- `src/views/Home.vue` - 首页
- `src/api/article.js` - 文章相关 API
- `src/api/comment.js` - 评论相关 API
