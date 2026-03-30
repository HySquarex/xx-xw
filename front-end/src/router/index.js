import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layouts/MainLayout.vue'

const routes = [
  {
    path: '/',
    component: MainLayout,
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' },
      },
      {
        path: 'article/detail/:id',
        name: 'ArticleDetail',
        component: () => import('@/views/ArticleDetail.vue'),
        meta: { title: '文章详情' },
      },
      {
        path: 'article/edit',
        name: 'ArticleEdit',
        component: () => import('@/views/ArticleEdit.vue'),
        meta: { title: '写文章' },
      },
      {
        path: 'article/edit/:id',
        name: 'ArticleEditId',
        component: () => import('@/views/ArticleEdit.vue'),
        meta: { title: '编辑文章' },
      },
      {
        path: 'sensitive-word/check',
        name: 'SensitiveWordCheck',
        component: () => import('@/views/SensitiveWord.vue'),
        meta: { title: '敏感词检测' },
      },
      {
        path: 'sensitive-word/maintain',
        name: 'SensitiveWordMaintain',
        component: () => import('@/views/SensitiveWordMaintain.vue'),
        meta: { title: '敏感词维护' },
      },
        // 电商管理路由模块
      {
        path: 'order/management',
        name: 'OrderManagement',
        component: () => import('@/views/OrderManagement.vue'),
        meta: { title: '订单管理' },
      },
      // 微服务管理模块路由
      {
        path: 'micro-service',
        name: 'MicroService',
        redirect: '/micro-service/user',
        meta: { title: '微服务管理' },
        children: [
          {
            path: 'user',
            name: 'UserService',
            component: () => import('@/views/micro-service/UserManagement.vue'),
            meta: { title: '用户服务' },
          },
          {
            path: 'order',
            name: 'OrderService',
            component: () => import('@/views/micro-service/OrderManagement.vue'),
            meta: { title: '订单服务' },
          },
          {
            path: 'health',
            name: 'ServiceHealth',
            component: () => import('@/views/micro-service/ServiceHealth.vue'),
            meta: { title: '服务健康' },
          },
          {
            path: 'tcc-inventory',
            name: 'TCCInventory',
            component: () => import('@/views/micro-service/TCCInventory.vue'),
            meta: { title: 'TCC 库存演示' },
          },
        ],
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const title = to.meta?.title
  if (title) {
    document.title = `${title} - ES 接口学习`
  }
})

export default router
