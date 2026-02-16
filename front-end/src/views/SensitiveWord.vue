<template>
  <div class="sensitive-check-page">
    <el-card class="card" shadow="hover">
      <template #header>敏感词检测</template>
      <p class="desc">输入一段文本，检测是否包含敏感词，并查看匹配结果与过滤后的内容。</p>
      <el-input
        v-model="inputText"
        type="textarea"
        :rows="6"
        placeholder="请输入待检测的文本..."
      />
      <el-button type="primary" class="mt" @click="doCheck" :loading="loading">检测</el-button>
      <div v-if="result" class="result">
        <div class="result-line">
          <span class="label">检测结果：</span>
          <el-tag :type="result.containsSensitiveWord ? 'danger' : 'success'">
            {{ result.containsSensitiveWord ? '包含敏感词' : '未发现敏感词' }}
          </el-tag>
        </div>
        <div v-if="result.matches?.length" class="matches">
          <span class="label">匹配到的敏感词：</span>
          <el-tag v-for="m in result.matches" :key="m.word" type="danger" class="mr">{{ m.word }}</el-tag>
        </div>
        <div v-if="result.filteredText !== undefined" class="filtered">
          <span class="label">过滤后内容：</span>
          <div class="filtered-text">{{ result.filteredText }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { checkContent } from '@/api/sensitiveWord'

const inputText = ref('')
const result = ref(null)
const loading = ref(false)

function doCheck() {
  if (!inputText.value.trim()) {
    ElMessage.warning('请输入待检测文本')
    return
  }
  loading.value = true
  result.value = null
  checkContent(inputText.value)
    .then((res) => {
      result.value = res && typeof res === 'object' ? res : {}
    })
    .catch((e) => ElMessage.error(e.message || '检测失败'))
    .finally(() => (loading.value = false))
}
</script>

<style scoped>
.sensitive-check-page {
  padding: 0 8px;
}

.card {
  border-radius: 12px;
  max-width: 720px;
}

.desc {
  color: #606266;
  font-size: 0.9rem;
  margin-bottom: 16px;
}

.mt {
  margin-top: 12px;
}

.mr {
  margin-right: 8px;
  margin-bottom: 4px;
}

.result {
  margin-top: 20px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.result-line {
  margin-bottom: 12px;
}

.matches {
  margin-bottom: 12px;
}

.label {
  color: #606266;
  margin-right: 8px;
}

.filtered-text {
  margin-top: 8px;
  white-space: pre-wrap;
  word-break: break-all;
  color: #303133;
}
</style>
