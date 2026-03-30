<template>
  <div class="user-management">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <div class="title-section">
            <el-icon :size="24" color="#409EFF"><User /></el-icon>
            <span class="title">用户服务管理</span>
            <el-tag type="success" effect="dark" size="small">运行中</el-tag>
          </div>
        </div>
      </template>

      <el-row :gutter="20">
        <!-- 左侧：用户注册 -->
        <el-col :xs="24" :sm="24" :md="14" :lg="14">
          <div class="section-container">
            <h3 class="section-title">
              <el-icon><Plus /></el-icon>
              用户注册
            </h3>
            <el-form :model="registerForm" :rules="rules" ref="formRef" label-width="80px" size="default">
              <el-form-item label="用户名" prop="username">
                <el-input v-model="registerForm.username" placeholder="请输入用户名（3-20 位）" clearable />
              </el-form-item>
              <el-form-item label="密码" prop="password">
                <el-input v-model="registerForm.password" type="password" placeholder="请输入密码（至少 6 位）" show-password clearable />
              </el-form-item>
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="registerForm.phone" placeholder="请输入手机号" clearable />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="registerForm.email" placeholder="请输入邮箱地址" clearable />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleRegister" :loading="loading" icon="UserFilled">
                  注册用户
                </el-button>
                <el-button @click="resetForm" icon="RefreshLeft">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-col>

        <!-- 右侧：用户查询 -->
        <el-col :xs="24" :sm="24" :md="10" :lg="10">
          <div class="section-container">
            <h3 class="section-title">
              <el-icon><Search /></el-icon>
              用户查询
            </h3>
            <el-form :inline="true">
              <el-form-item label="用户 ID">
                <el-input v-model="queryId" placeholder="输入用户 ID" clearable style="width: 100%;" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleQueryUser" :loading="queryLoading" icon="Search">
                  查询
                </el-button>
              </el-form-item>
            </el-form>

            <!-- 用户信息展示 -->
            <transition name="slide-fade">
              <div v-if="userInfo" class="user-info">
                <el-divider content-position="left">用户信息</el-divider>
                <el-descriptions :column="1" border size="small">
                  <el-descriptions-item label="用户 ID">
                    <el-tag type="primary" effect="plain">{{ userInfo.id }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="用户名">
                    <el-tag type="success" effect="plain">{{ userInfo.username }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="手机号">
                    {{ userInfo.phone || '-' }}
                  </el-descriptions-item>
                  <el-descriptions-item label="邮箱">
                    {{ userInfo.email || '-' }}
                  </el-descriptions-item>
                  <el-descriptions-item label="创建时间">
                    <span style="font-size: 12px;">{{ userInfo.createTime || '-' }}</span>
                  </el-descriptions-item>
                  <el-descriptions-item label="更新时间">
                    <span style="font-size: 12px;">{{ userInfo.updateTime || '-' }}</span>
                  </el-descriptions-item>
                </el-descriptions>
              </div>
            </transition>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { User, Plus, Search, UserFilled, RefreshLeft } from '@element-plus/icons-vue'
import { userRegister, getUserById } from '@/api/micro-user'

const formRef = ref(null)
const loading = ref(false)
const queryLoading = ref(false)
const queryId = ref('')
const userInfo = ref(null)

const registerForm = reactive({
  username: '',
  password: '',
  phone: '',
  email: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '长度在 3 到 20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
}

// 处理用户注册
const handleRegister = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    
    loading.value = true
    try {
      const result = await userRegister(registerForm)
      ElMessage.success('注册成功')
      console.log('注册结果:', result)
      resetForm()
    } catch (error) {
      ElMessage.error(error.message || '注册失败')
    } finally {
      loading.value = false
    }
  })
}

// 重置表单
const resetForm = () => {
  if (!formRef.value) return
  formRef.value.resetFields()
  userInfo.value = null
}

// 查询用户
const handleQueryUser = async () => {
  if (!queryId.value) {
    ElMessage.warning('请输入用户 ID')
    return
  }
  
  queryLoading.value = true
  try {
    const result = await getUserById(queryId.value)
    userInfo.value = result
    ElMessage.success('查询成功')
  } catch (error) {
    ElMessage.error(error.message || '查询失败')
    userInfo.value = null
  } finally {
    queryLoading.value = false
  }
}
</script>

<style scoped>
.user-management {
  width: 100%;
  height: 100%;
  padding: 0;
  margin: 0;
}

.box-card {
  width: 100%;
  min-height: calc(100vh - 140px);
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.section-container {
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  height: 100%;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #409EFF;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid #e4e7ed;
}

.user-info {
  margin-top: 24px;
  background: #fff;
  padding: 16px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

/* 过渡动画 */
.slide-fade-enter-active {
  transition: all 0.3s ease-out;
}

.slide-fade-leave-active {
  transition: all 0.3s cubic-bezier(1, 0.5, 0.8, 1);
}

.slide-fade-enter-from,
.slide-fade-leave-to {
  transform: translateX(20px);
  opacity: 0;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .section-container {
    margin-bottom: 16px;
  }
}
</style>
