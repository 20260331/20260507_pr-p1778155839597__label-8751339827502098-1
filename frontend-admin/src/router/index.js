import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '首页概览', adminOnly: true } },
      { path: 'books', name: 'Books', component: () => import('@/views/BookList.vue'), meta: { title: '图书管理', adminOnly: true } },
      { path: 'categories', name: 'Categories', component: () => import('@/views/CategoryList.vue'), meta: { title: '分类管理', adminOnly: true } },
      { path: 'borrows', name: 'Borrows', component: () => import('@/views/BorrowList.vue'), meta: { title: '借阅管理' } },
      { path: 'reservations', name: 'Reservations', component: () => import('@/views/ReservationList.vue'), meta: { title: '预约排队' } },
      { path: 'users', name: 'Users', component: () => import('@/views/UserList.vue'), meta: { title: '用户管理', adminOnly: true } },
      { path: 'logs', name: 'Logs', component: () => import('@/views/LogList.vue'), meta: { title: '操作日志', adminOnly: true } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  if (!to.meta.public && !userStore.token) {
    next('/login')
    return
  }
  // 确保 userInfo 已加载
  if (userStore.token && !userStore.userInfo) {
    try {
      await userStore.fetchUserInfo()
    } catch {
      userStore.clearToken()
      next('/login')
      return
    }
  }
  // USER 角色访问管理员页面时重定向到借阅页
  if (to.meta.adminOnly && !userStore.isAdmin) {
    next('/borrows')
    return
  }
  next()
})

export default router
