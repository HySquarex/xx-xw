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
