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
      {
        path: 'order/management',
        name: 'OrderManagement',
        component: () => import('@/views/OrderManagement.vue'),
        meta: { title: '订单管理' },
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
