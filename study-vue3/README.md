# study-vue3：从结构认识第一个 Vue 项目

这是一个 Vue 3 + Vite + JavaScript 的最小学习项目。
页面只做一件事：输入名字，问候语跟着更新；点击“重置”，恢复默认问候语。

## 启动项目

在项目目录中打开 PowerShell。首次获取项目时安装依赖：

```powershell
npm.cmd install
```

启动本地开发服务器：

```powershell
npm.cmd run dev
```

打开终端显示的本地地址，通常是 http://localhost:5173 。
修改代码并保存，浏览器会自动更新。终端按 Ctrl+C 可以停止服务器。

## 先认识这些文件

```text
study-vue3/
├─ index.html          浏览器入口，提供 #app 容器
├─ package.json        项目依赖，以及 dev、build、preview 命令
├─ package-lock.json   npm 自动生成，锁定依赖版本
├─ vite.config.js      Vite 配置，让构建工具识别 .vue 文件
├─ src/                我们自己写的页面源码
│  ├─ main.js          JavaScript 入口，创建并挂载 Vue 应用
│  └─ App.vue          根组件，包含页面逻辑、结构和样式
├─ node_modules/       npm 安装的依赖，通常不直接修改、不提交 Git
└─ dist/               执行 build 后生成的构建结果
```

现在没有添加路由、状态管理、组件库，也没有拆分更多目录。
等到需要第二个页面或重复使用的组件时，再逐步添加。

## 第一课：页面是怎样启动的

按下面的顺序阅读文件：

1. `index.html`：找到 `<div id="app"></div>`，这是页面容器；底部的 script 加载 `src/main.js`。
2. `src/main.js`：导入 Vue 的 `createApp` 和我们写的 `App.vue`。
3. `createApp(App).mount('#app')`：创建应用，把根组件渲染到 HTML 的容器里。
4. `src/App.vue`：浏览器里看到的问候语、输入框和按钮都在这个组件中。

可以先记住这条线：

```text
index.html → src/main.js → src/App.vue → 浏览器里的页面
```

Vite 在开发时提供本地服务器，并把 .vue 等源码转换成浏览器能执行的代码。
上面的箭头表达文件的入口关系；浏览器不能直接执行未经转换的 .vue 文件。

## 第二课：一个 .vue 文件的三个部分

`src/App.vue` 是 Vue 单文件组件。它把一个界面模块相关的内容放在一起：

| 部分 | 职责 | 本项目中的例子 |
| --- | --- | --- |
| `<script setup>` | JavaScript 数据和逻辑 | `name`、`resetName` |
| `<template>` | 页面结构、数据显示和事件绑定 | 标题、输入框、按钮 |
| `<style scoped>` | 当前组件的样式 | 颜色、间距、布局 |

先顺着这三个点读代码：

```js
const name = ref('')
```

创建响应式数据，初始值为空字符串。在 JavaScript 中通过 `name.value` 读写。

```html
<input v-model="name">
```

让输入框的值和 `name` 同步。在模板里不需要写 `.value`。

```html
<h1>你好，{{ name || '同学' }}！</h1>
```

把数据放到页面上。名字为空时显示“同学”。这里的 `||` 是 JavaScript 的运算符。
完整过程是：输入 → name 改变 → Vue 更新问候语。

## 第三课：package.json 与构建

`package.json` 中：

- `dependencies`：应用使用的依赖，这里只有 Vue。
- `devDependencies`：开发、构建工具，这里是 Vite 和 Vue 插件。
- `scripts`：项目提供的命令名称。`npm.cmd run dev` 就是执行这里的 `dev` 脚本。
- `type: module`：让 Node.js 按 ES 模块方式处理项目中的 .js 文件，支持这里的 import/export 写法。

Node.js 和 npm 在这里用于运行开发、构建工具。这个页面目前没有业务后端。

生成生产构建：

```powershell
npm.cmd run build
```

Vite 会处理 Vue 组件、JavaScript 和 CSS，生成 `dist/`。
普通 Vue 单页项目可以把这些静态文件交给 Nginx 等服务提供。
修改页面要改 `src/` 中的源码，再重新构建。

本地检查生产构建：

```powershell
npm.cmd run preview
```

打开终端显示的地址。preview 用于本地检查，不是正式的生产服务器。

Webpack 也是构建工具。当前项目选择 Vite，因此不会有 webpack.config.js。

## 现在动手改三处

1. 修改 App.vue 中“我的第一个 Vue 项目”这段文字，保存后看浏览器变化。
2. 把 `ref('')` 改成 `ref('小明')`，刷新页面，观察初始问候语和输入框。
3. 修改 button 的 background，观察样式变化。

做完后，尝试回答：HTML 入口在哪？JavaScript 入口在哪？页面组件在哪？输入框改变时，哪份数据被修改？

下一步再给页面添加一个计数按钮，练习响应式数据和点击事件。
