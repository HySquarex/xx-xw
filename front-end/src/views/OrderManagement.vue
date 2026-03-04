<template>
  <div class="order-management">
    <el-card class="search-card">
      <template #header>
        <div class="card-header">
          <span>订单查询条件</span>
        </div>
      </template>
      
      <el-form :model="searchForm" label-width="100px" inline>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="订单编号">
              <el-input 
                v-model="searchForm.orderSn" 
                placeholder="请输入订单编号"
                clearable
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="用户名">
              <el-input 
                v-model="searchForm.userName" 
                placeholder="请输入用户名"
                clearable
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="手机号">
              <el-input 
                v-model="searchForm.userPhone" 
                placeholder="请输入手机号"
                clearable
              />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="订单状态">
              <el-select 
                v-model="searchForm.orderStatus" 
                placeholder="请选择订单状态"
                clearable
                style="width: 100%"
              >
                <el-option
                  v-for="(label, value) in orderStatusOptions"
                  :key="value"
                  :label="label"
                  :value="Number(value)"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="支付状态">
              <el-select 
                v-model="searchForm.payStatus" 
                placeholder="请选择支付状态"
                clearable
                style="width: 100%"
              >
                <el-option
                  v-for="(label, value) in payStatusOptions"
                  :key="value"
                  :label="label"
                  :value="Number(value)"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="下单时间">
              <el-date-picker
                v-model="dateRange"
                type="datetimerange"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row>
          <el-col :span="24" style="text-align: right">
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
    
    <el-card class="result-card">
      <template #header>
        <div class="card-header">
          <span>订单列表</span>
          <span class="result-count">共 {{ pagination.total }} 条记录</span>
        </div>
      </template>
      
      <el-table
        :data="orderList"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="orderId" label="订单ID" width="100" />
        <el-table-column prop="orderSn" label="订单编号" width="180" />
        <el-table-column prop="userName" label="用户名" width="120" />
        <el-table-column prop="userPhone" label="手机号" width="120" />
        <el-table-column prop="totalAmount" label="订单总额" width="120">
          <template #default="{ row }">
            ¥{{ row.totalAmount }}
          </template>
        </el-table-column>
        <el-table-column prop="payAmount" label="实付金额" width="120">
          <template #default="{ row }">
            ¥{{ row.payAmount }}
          </template>
        </el-table-column>
        <el-table-column prop="orderStatus" label="订单状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getOrderStatusType(row.orderStatus)">
              {{ orderStatusMap[row.orderStatus] || '未知' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payStatus" label="支付状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getPayStatusType(row.payStatus)">
              {{ payStatusMap[row.payStatus] || '未知' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleViewDetail(row)">
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.currentPage"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
    
    <!-- 订单详情弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      title="订单详情"
      width="600px"
    >
      <div v-if="currentOrder" class="order-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单ID">{{ currentOrder.orderId }}</el-descriptions-item>
          <el-descriptions-item label="订单编号">{{ currentOrder.orderSn }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ currentOrder.userName }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ currentOrder.userPhone }}</el-descriptions-item>
          <el-descriptions-item label="订单总额">¥{{ currentOrder.totalAmount }}</el-descriptions-item>
          <el-descriptions-item label="实付金额">¥{{ currentOrder.payAmount }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">
            <el-tag :type="getOrderStatusType(currentOrder.orderStatus)">
              {{ orderStatusMap[currentOrder.orderStatus] || '未知' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="支付状态">
            <el-tag :type="getPayStatusType(currentOrder.payStatus)">
              {{ payStatusMap[currentOrder.payStatus] || '未知' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间" :span="2">
            {{ formatDate(currentOrder.createTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="收货地址" :span="2">
            {{ currentOrder.userAddress || '无' }}
          </el-descriptions-item>
          <el-descriptions-item label="用户备注" :span="2">
            {{ currentOrder.userRemark || '无' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getOrderList, getOrderStatusInfo } from '@/api/order'

// 搜索表单
const searchForm = reactive({
  orderSn: '',
  userName: '',
  userPhone: '',
  orderStatus: null,
  payStatus: null
})

// 日期范围
const dateRange = ref([])

// 分页信息
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 数据列表
const orderList = ref([])
const loading = ref(false)

// 状态映射
const orderStatusMap = ref({})
const payStatusMap = ref({})
const orderStatusOptions = ref({})
const payStatusOptions = ref({})

// 弹窗控制
const dialogVisible = ref(false)
const currentOrder = ref(null)

// 获取订单状态类型（用于标签颜色）
const getOrderStatusType = (status) => {
  const typeMap = {
    0: 'info',    // 待付款
    1: 'warning', // 待发货
    2: 'primary', // 待收货
    3: 'success', // 已完成
    4: 'danger'   // 已取消
  }
  return typeMap[status] || 'info'
}

// 获取支付状态类型
const getPayStatusType = (status) => {
  const typeMap = {
    0: 'info',    // 未支付
    1: 'success', // 已支付
    2: 'warning', // 退款中
    3: 'danger'   // 已退款
  }
  return typeMap[status] || 'info'
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString('zh-CN')
}

// 查询订单列表
const loadOrderList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.currentPage,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    
    // 处理时间范围
    if (dateRange.value && dateRange.value.length === 2) {
      params.startTime = dateRange.value[0]
      params.endTime = dateRange.value[1]
    }
    
    const result = await getOrderList(params)
    
    if (result && result.records) {
      orderList.value = result.records
      pagination.total = result.total || 0
    } else {
      orderList.value = []
      pagination.total = 0
    }
  } catch (error) {
    ElMessage.error('查询订单失败: ' + error.message)
    orderList.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

// 加载状态信息
const loadStatusInfo = async () => {
  try {
    const result = await getOrderStatusInfo()
    if (result) {
      orderStatusMap.value = result.orderStatus || {}
      payStatusMap.value = result.payStatus || {}
      orderStatusOptions.value = result.orderStatus || {}
      payStatusOptions.value = result.payStatus || {}
    }
  } catch (error) {
    console.error('加载状态信息失败:', error)
  }
}

// 搜索
const handleSearch = () => {
  pagination.currentPage = 1
  loadOrderList()
}

// 重置
const handleReset = () => {
  searchForm.orderSn = ''
  searchForm.userName = ''
  searchForm.userPhone = ''
  searchForm.orderStatus = null
  searchForm.payStatus = null
  dateRange.value = []
  pagination.currentPage = 1
  loadOrderList()
}

// 分页大小改变
const handleSizeChange = (val) => {
  pagination.pageSize = val
  pagination.currentPage = 1
  loadOrderList()
}

// 当前页改变
const handleCurrentChange = (val) => {
  pagination.currentPage = val
  loadOrderList()
}

// 查看详情
const handleViewDetail = (row) => {
  currentOrder.value = row
  dialogVisible.value = true
}

// 初始化
onMounted(() => {
  loadStatusInfo()
  loadOrderList()
})
</script>

<style scoped>
.order-management {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.result-count {
  font-size: 14px;
  color: #666;
}

.search-card {
  margin-bottom: 20px;
}

.result-card {
  margin-bottom: 20px;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.order-detail {
  padding: 20px 0;
}
</style>