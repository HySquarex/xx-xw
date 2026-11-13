<script setup>
import { ref } from 'vue'

// ref 创建响应式数据：值变化时，使用它的页面也会更新。
const name = ref('')

function resetName() {
  // 在 JavaScript 中，使用 .value 读写 ref 的值。
  name.value = ''
}
  const count = ref(0)
  function increaseCount()
  {
    count.value++
  }

  const users = ref([
    { id: 1, name: '小明' },
    { id: 2, name: '小红' },
    { id: 3, name: '小王' },
  ])

  function addUser(){
    users.value.push(
      {
        id:4,
        name:"小青"
      }
    )
  }
</script>

<template>
  <main class="page">
    <section class="card">
      <p class="eyebrow">我的前端学习笔记</p>

      <!-- 在模板中直接使用 name，双大括号会显示它的值。 -->
      <h1>你好，{{ name || '同学' }}！</h1>
      <p class="description">输入你的名字，看看这句问候语会怎样变化。</p>

      <label for="name">你的名字</label>
      <div class="controls">
        <!-- v-model 让输入框和 name 保持同步。 -->
        <input id="name" v-model="name" type="text" maxlength="30" placeholder="例如：小明">
        <!-- @click 绑定点击事件，点击时执行 resetName 函数。 -->
        <button type="button" @click="resetName">重置</button>
      </div>

      <p class="hint">修改数据，页面会自动更新。</p>

      <p>按钮点击了{{count}}次</p>
      <button type="button" @click="increaseCount">加一</button>

      <button @click="addUser">新增用户</button>
    </section>
  </main>

  <h2>用户列表</h2>
  <ul v-if="users.length>0">
    <li v-for="user in users" :key="user.id">
      {{user.name}}
    </li>
  </ul>
</template>

<!-- scoped 让这些样式主要作用于当前组件的元素。 -->
<style scoped>
.page {
  min-height: calc(100vh - 16px);
  display: grid;
  place-items: center;
  background: #f4f7f5;
  color: #21352b;
  font-family: system-ui, "Microsoft YaHei", sans-serif;
}

.card {
  box-sizing: border-box;
  width: min(100% - 32px, 520px);
  padding: 36px;
  border: 1px solid #dce5df;
  border-radius: 16px;
  background: #ffffff;
}

.eyebrow, .hint {
  color: #527060;
  font-size: 14px;
}

h1 {
  margin: 16px 0;
  font-size: 32px;
  overflow-wrap: anywhere;
}

.description {
  margin-bottom: 28px;
  line-height: 1.7;
}

label {
  display: block;
  margin-bottom: 8px;
}

.controls {
  display: flex;
  gap: 12px;
}

input, button {
  box-sizing: border-box;
  min-height: 44px;
  padding: 10px 14px;
  border: 1px solid #9caf9f;
  border-radius: 8px;
  font: inherit;
}

input {
  flex: 1;
  min-width: 0;
}

button {
  flex-shrink: 0;
  background: #226043;
  color: #ffffff;
  cursor: pointer;
}

input:focus-visible, button:focus-visible {
  outline: 3px solid #8bc9a5;
  outline-offset: 3px;
}

.hint {
  margin: 20px 0 0;
}

@media (max-width: 480px) {
  .card {
    padding: 24px;
  }
}
</style>
