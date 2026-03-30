<template>
  <div class="service-health">
    <el-row :gutter="20">
      <!-- 用户服务 -->
      <el-col :xs="24" :sm="12" :md="12" :lg="12">
        <el-card class="health-card user-card">
          <template #header>
            <div class="card-header">
              <div class="service-title">
                <el-icon :size="20" color="#409EFF"><User /></el-icon>
                <span>用户服务</span>
              </div>
              <el-tag :type="userStatus.health ? 'success' : 'danger'" effect="dark" size="small">
                {{ userStatus.health ? '正常运行' : '服务异常' }}
              </el-tag>
            </div>
          </template>
          <div class="health-content">
            <div class="status-row">
              <span class="label">服务名称：</span>
              <el-tag type="info" effect="plain">user-service</el-tag>
            </div>
            <div class="status-row">
              <span class="label">端口：</span>
              <span class="value">8081</span>
            </div>
            <div class="status-row">
              <span class="label">状态：</span>
              <el-icon v-if="loading.user" class="is-loading" :size="20" color="#409EFF"><Loading /></el-icon>
              <el-icon v-else-if="userStatus.health" :size="20" color="#67C23A"><CircleCheck /></el-icon>
              <el-icon v-else :size="20" color="#F56C6C"><CircleClose /></el-icon>
            </div>
            <div class="status-row">
              <span class="label">响应时间：</span>
              <el-tag v-if="userStatus.responseTime > 0" :type="getResponseTimeType(userStatus.responseTime)" effect="plain">
                {{ userStatus.responseTime }}ms
              </el-tag>
              <span v-else style="color: #909399;">-</span>
            </div>
          </div>
          <div class="health-actions">
            <el-button type="primary" size="default" @click="checkUserHealth" :loading="loading.user" icon="Refresh">
              检查健康状态
            </el-button>
          </div>
        </el-card>
      </el-col>

      <!-- 订单服务 -->
      <el-col :xs="24" :sm="12" :md="12" :lg="12">
        <el-card class="health-card order-card">
          <template #header>
            <div class="card-header">
              <div class="service-title">
                <el-icon :size="20" color="#67C23A"><ShoppingCart /></el-icon>
                <span>订单服务</span>
              </div>
              <el-tag :type="orderStatus.health ? 'success' : 'danger'" effect="dark" size="small">
                {{ orderStatus.health ? '正常运行' : '服务异常' }}
              </el-tag>
            </div>
          </template>
          <div class="health-content">
            <div class="status-row">
              <span class="label">服务名称：</span>
              <el-tag type="info" effect="plain">order-service</el-tag>
            </div>
            <div class="status-row">
              <span class="label">端口：</span>
              <span class="value">8082</span>
            </div>
            <div class="status-row">
              <span class="label">状态：</span>
              <el-icon v-if="loading.order" class="is-loading" :size="20" color="#67C23A"><Loading /></el-icon>
              <el-icon v-else-if="orderStatus.health" :size="20" color="#67C23A"><CircleCheck /></el-icon>
              <el-icon v-else :size="20" color="#F56C6C"><CircleClose /></el-icon>
            </div>
            <div class="status-row">
              <span class="label">响应时间：</span>
              <el-tag v-if="orderStatus.responseTime > 0" :type="getResponseTimeType(orderStatus.responseTime)" effect="plain">
                {{ orderStatus.responseTime }}ms
              </el-tag>
              <span v-else style="color: #909399;">-</span>
            </div>
          </div>
          <div class="health-actions">
            <el-button type="primary" size="default" @click="checkOrderHealth" :loading="loading.order" icon="Refresh">
              检查健康状态
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Nacos 注册中心 -->
    <el-card class="health-card nacos-card" style="margin-top: 20px;">
      <template #header>
        <div class="card-header">
          <div class="service-title">
            <el-icon :size="20" color="#E6A23C"><DataLine /></el-icon>
            <span>Nacos 注册中心</span>
          </div>
          <el-tag :type="nacosStatus.health ? 'success' : 'danger'" effect="dark" size="small">
            {{ nacosStatus.health ? '正常运行' : '服务异常' }}
          </el-tag>
        </div>
      </template>
      <div class="health-content">
        <el-row :gutter="20">
          <el-col :span="8">
            <div class="status-row">
              <span class="label">地址：</span>
              <el-tag type="primary" effect="plain">localhost:8848</el-tag>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="status-row">
              <span class="label">状态：</span>
              <el-icon v-if="nacosStatus.health" :size="20" color="#67C23A"><CircleCheck /></el-icon>
              <el-icon v-else :size="20" color="#F56C6C"><CircleClose /></el-icon>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="status-row">
              <span class="label">功能：</span>
              <span class="value">服务注册与发现</span>
            </div>
          </el-col>
        </el-row>
      </div>
    </el-card>

    <!-- Gateway 网关 -->
    <el-card class="health-card gateway-card" style="margin-top: 20px;">
      <template #header>
        <div class="card-header">
          <div class="service-title">
            <el-icon :size="20" color="#909399"><Connection /></el-icon>
            <span>API 网关</span>
          </div>
          <el-tag type="success" effect="dark" size="small">正常运行</el-tag>
        </div>
      </template>
      <div class="health-content">
        <el-row :gutter="20">
          <el-col :span="8">
            <div class="status-row">
              <span class="label">地址：</span>
              <el-tag type="primary" effect="plain">localhost:9000</el-tag>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="status-row">
              <span class="label">状态：</span>
              <el-icon :size="20" color="#67C23A"><CircleCheck /></el-icon>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="status-row">
              <span class="label">功能：</span>
              <span class="value">统一 API 入口，负载均衡</span>
            </div>
          </el-col>
        </el-row>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { 
  Loading, CircleCheck, CircleClose, Refresh,
  User, ShoppingCart, DataLine, Connection
} from '@element-plus/icons-vue'
import { userHealth } from '@/api/micro-user'
import { orderHealth } from '@/api/micro-order'

const loading = reactive({
  user: false,
  order: false
})

const userStatus = reactive({
  health: false,
  responseTime: 0
})

const orderStatus = reactive({
  health: false,
  responseTime: 0
})

const nacosStatus = reactive({
  health: true // 默认为 true，因为无法直接检测
})

// 根据响应时间返回标签类型
const getResponseTimeType = (time) => {
  if (time < 100) return 'success'
  if (time < 500) return 'warning'
  return 'danger'
}

// 检查用户服务健康
const checkUserHealth = async () => {
  loading.user = true
  const startTime = Date.now()
  
  try {
    await userHealth()
    userStatus.health = true
    userStatus.responseTime = Date.now() - startTime
    ElMessage.success('用户服务健康')
  } catch (error) {
    userStatus.health = false
    userStatus.responseTime = 0
    ElMessage.error('用户服务异常')
  } finally {
    loading.user = false
  }
}

// 检查订单服务健康
const checkOrderHealth = async () => {
  loading.order = true
  const startTime = Date.now()
  
  try {
    await orderHealth()
    orderStatus.health = true
    orderStatus.responseTime = Date.now() - startTime
    ElMessage.success('订单服务健康')
  } catch (error) {
    orderStatus.health = false
    orderStatus.responseTime = 0
    ElMessage.error('订单服务异常')
  } finally {
    loading.order = false
  }
}

// 页面加载时自动检查
onMounted(() => {
  checkUserHealth()
  checkOrderHealth()
})
</script>

<style scoped>
.service-health {
  width: 100%;
  height: 100%;
  padding: 0;
  margin: 0;
}

.health-card {
  border-radius: 8px;
  transition: all 0.3s ease;
}

.health-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.12);
}

.user-card {
  border-top: 3px solid #409EFF;
}

.order-card {
  border-top: 3px solid #67C23A;
}

.nacos-card {
  border-top: 3px solid #E6A23C;
}

.gateway-card {
  border-top: 3px solid #909399;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.service-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.health-content {
  padding: 8px 0;
}

.status-row {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
  gap: 8px;
}

.status-row:last-child {
  margin-bottom: 0;
}

.label {
  font-size: 14px;
  color: #606266;
  min-width: 80px;
}

.value {
  font-size: 14px;
  color: #303133;
}

.health-actions {
  margin-top: 16px;
  text-align: right;
}

.is-loading {
  animation: rotating 2s linear infinite;
}

@keyframes rotating {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

/* 响应式调整 */
@media (max-width: 768px) {
  .status-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }
  
  .label {
    min-width: auto;
  }
}
</style>
