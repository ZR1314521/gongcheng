import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
const routes = [
  { path: '/login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
  { path: '/register', component: () => import('@/views/RegisterView.vue'), meta: { public: true } },
  { path: '/', component: () => import('@/layouts/AdminLayout.vue'), children: [
    { path: '', redirect: '/dashboard' },
    { path: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '山河总览', permission: 'dashboard:view' } },
    { path: 'projects', component: () => import('@/views/ProjectsView.vue'), meta: { title: '科研项目', permission: 'project:list' } },
    { path: 'papers', component: () => import('@/views/PapersView.vue'), meta: { title: '论文成果', permission: 'paper:list' } },
    { path: 'system/users', component: () => import('@/views/SystemUsersView.vue'), meta: { title: '用户管理', permission: 'system:user' } },
    { path: 'system/roles', component: () => import('@/views/SystemRolesView.vue'), meta: { title: '角色管理', permission: 'system:role' } },
    { path: 'system/menus', component: () => import('@/views/SystemMenusView.vue'), meta: { title: '菜单管理', permission: 'system:menu' } },
    { path: 'system/logs', component: () => import('@/views/SystemLogsView.vue'), meta: { title: '操作日志', permission: 'system:log' } },
    { path: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人中心' } }
  ]},
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]
const router = createRouter({ history: createWebHistory(), routes })
router.beforeEach(async to => {
  const auth = useAuthStore()
  if (to.meta.public) return auth.isLogged ? '/dashboard' : true
  if (!auth.isLogged) return '/login'
  if (!auth.user && !auth.ready) await auth.fetchProfile()
  const permission = to.meta.permission as string | undefined
  if (permission && !auth.has(permission)) return '/dashboard'
  document.title = `${to.meta.title || '墨衡'} · 墨衡科研管理`
  return true
})
export default router
