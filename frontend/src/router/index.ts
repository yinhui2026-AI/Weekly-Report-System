import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: Array<RouteRecordRaw> = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/',
    redirect: '/report'
  },
  {
    path: '/report',
    name: 'ReportForm',
    component: () => import('../views/employee/ReportForm.vue'),
    meta: { title: '填写周报', roles: ['EMPLOYEE', 'ADMIN'] }
  },
  {
    path: '/approval',
    name: 'LeaderApproval',
    component: () => import('../views/leader/LeaderApproval.vue'),
    meta: { title: '周报审批', roles: ['LEADER', 'ADMIN'] }
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('../views/admin/Dashboard.vue'),
    meta: { title: '管理看板', roles: ['LEADER', 'ADMIN'] }
  },
  {
    path: '/admin',
    name: 'AdminPortal',
    component: () => import('../views/admin/AdminPortal.vue'),
    meta: { title: '管理后台', roles: ['ADMIN'] }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  if (to.meta.title) {
    document.title = `${to.meta.title} - 周报系统`
  }

  const token = localStorage.getItem('token')
  const role = localStorage.getItem('roleType')

  // 白名单
  if (to.path === '/login' || to.path === '/register') {
    return next()
  }

  if (!token) {
    return next('/login')
  }

  // 权限校验
  if (to.meta.roles) {
    const roles = to.meta.roles as string[]
    if (role && !roles.includes(role)) {
      return next('/') // 无权限回首页
    }
  }

  next()
})

export default router
