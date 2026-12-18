import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '@/store'
import { menuKey } from '@/utils/menu'

const Layout = () => import('@/views/layout/index.vue')

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: Layout,
    children: [
      {
        path: 'no-access',
        name: 'NoAccess',
        component: () => import('@/views/layout/no-access.vue'),
        meta: { title: '暂无菜单权限' }
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页' }
      },
      // 系统管理
      {
        path: 'system/user',
        name: 'SystemUser',
        component: () => import('@/views/system/user.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'system/role',
        name: 'SystemRole',
        component: () => import('@/views/system/role.vue'),
        meta: { title: '角色管理' }
      },
      // 宿舍管理
      {
        path: 'dorm/building',
        name: 'DormBuilding',
        component: () => import('@/views/dorm/building.vue'),
        meta: { title: '楼栋管理' }
      },
      {
        path: 'dorm/room',
        name: 'DormRoom',
        component: () => import('@/views/dorm/room.vue'),
        meta: { title: '宿舍管理' }
      },
      {
        path: 'dorm/student',
        name: 'DormStudent',
        component: () => import('@/views/dorm/student.vue'),
        meta: { title: '学生管理' }
      },
      // 住宿管理
      {
        path: 'stay/my',
        name: 'StayMy',
        component: () => import('@/views/stay/my.vue'),
        meta: { title: '我的住宿' }
      },
      {
        path: 'stay/apply',
        name: 'StayApply',
        component: () => import('@/views/stay/apply.vue'),
        meta: { title: '调宿申请' }
      },
      {
        path: 'stay/audit',
        name: 'StayAudit',
        component: () => import('@/views/stay/audit.vue'),
        meta: { title: '申请审核' }
      },
      {
        path: 'stay/checkin',
        name: 'StayCheckin',
        component: () => import('@/views/stay/checkin.vue'),
        meta: { title: '入住登记' }
      },
      {
        path: 'stay/checkout',
        name: 'StayCheckout',
        component: () => import('@/views/stay/checkout.vue'),
        meta: { title: '退宿办理' }
      },
      {
        path: 'stay/class',
        name: 'StayClass',
        component: () => import('@/views/stay/class.vue'),
        meta: { title: '班级住宿' }
      },
      // 报修管理
      {
        path: 'repair/my',
        name: 'RepairMy',
        component: () => import('@/views/repair/my.vue'),
        meta: { title: '我的报修' }
      },
      {
        path: 'repair/manage',
        name: 'RepairManage',
        component: () => import('@/views/repair/manage.vue'),
        meta: { title: '工单管理' }
      },
      {
        path: 'repair/worker',
        name: 'RepairWorker',
        component: () => import('@/views/repair/worker.vue'),
        meta: { title: '我的工单' }
      },
      {
        path: 'repair/list',
        name: 'RepairList',
        component: () => import('@/views/repair/list.vue'),
        meta: { title: '班级工单' }
      },
      // 卫生管理
      {
        path: 'health/check',
        name: 'HealthCheck',
        component: () => import('@/views/health/check.vue'),
        meta: { title: '卫生录入' }
      },
      {
        path: 'health/list',
        name: 'HealthList',
        component: () => import('@/views/health/list.vue'),
        meta: { title: '卫生记录' }
      },
      // 通知公告
      {
        path: 'notice/list',
        name: 'NoticeList',
        component: () => import('@/views/notice/list.vue'),
        meta: { title: '通知公告' }
      },
      {
        path: 'notice/publish',
        name: 'NoticePublish',
        component: () => import('@/views/notice/publish.vue'),
        meta: { title: '发布公告' }
      },
      // 数据统计
      {
        path: 'stats',
        name: 'Stats',
        component: () => import('@/views/stats/index.vue'),
        meta: { title: '数据统计' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

function canVisit(store, route) {
  if (route.name === 'NoAccess') return !store.menus.length
  return store.can(menuKey(route.path))
}

router.beforeEach(async to => {
  const store = useUserStore()
  if (!store.token) return to.name === 'Login' || '/login'
  try {
    // 每次导航均从服务端核对，不信任浏览器中缓存的用户信息。
    await store.refreshUser()
  } catch {
    if (!store.token) return to.name === 'Login' || '/login'
    if (store.user) return false
    store.logout()
    return '/login'
  }
  if (!store.token) return '/login'
  return canVisit(store, to) || store.landingPath
})

// 已经打开的页面也要响应其他会话中的授权变更。
export async function refreshAccess(force = false) {
  const store = useUserStore()
  if (!store.token) return
  await store.refreshUser(force)
  const current = router.currentRoute.value
  if (store.token && current.name !== 'Login' && !canVisit(store, current)) {
    await router.replace(store.landingPath)
  }
}

export default router
