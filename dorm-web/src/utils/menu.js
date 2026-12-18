// 菜单标题和路径。可分配范围和有效权限均由后端提供。
const TREE = [
  { key: 'dashboard', title: '首页', icon: 'HomeFilled', path: '/dashboard' },
  {
    key: 'system', title: '系统管理', icon: 'Setting',
    children: [
      { key: 'system:user', title: '用户管理', icon: 'User', path: '/system/user' },
      { key: 'system:role', title: '角色管理', icon: 'UserFilled', path: '/system/role' }
    ]
  },
  {
    key: 'dorm', title: '宿舍管理', icon: 'OfficeBuilding',
    children: [
      { key: 'dorm:building', title: '楼栋管理', icon: 'School', path: '/dorm/building' },
      { key: 'dorm:room', title: '宿舍管理', icon: 'House', path: '/dorm/room' },
      { key: 'dorm:student', title: '学生管理', icon: 'User', path: '/dorm/student' }
    ]
  },
  {
    key: 'stay', title: '住宿管理', icon: 'HomeFilled',
    children: [
      { key: 'stay:my', title: '我的住宿', icon: 'Avatar', path: '/stay/my' },
      { key: 'stay:apply', title: '调宿申请', icon: 'Document', path: '/stay/apply' },
      { key: 'stay:checkin', title: '入住与房态图', icon: 'CirclePlus', path: '/stay/checkin' },
      { key: 'stay:checkout', title: '退宿办理', icon: 'CircleClose', path: '/stay/checkout' },
      { key: 'stay:audit', title: '申请审核', icon: 'Select', path: '/stay/audit' },
      { key: 'stay:class', title: '班级住宿', icon: 'Grid', path: '/stay/class' }
    ]
  },
  {
    key: 'repair', title: '报修管理', icon: 'Tools',
    children: [
      { key: 'repair:my', title: '我的报修', icon: 'Document', path: '/repair/my' },
      { key: 'repair:manage', title: '工单管理', icon: 'Operation', path: '/repair/manage' },
      { key: 'repair:worker', title: '我的工单', icon: 'Tools', path: '/repair/worker' },
      { key: 'repair:list', title: '班级工单', icon: 'Tickets', path: '/repair/list' }
    ]
  },
  {
    key: 'health', title: '卫生管理', icon: 'Select',
    children: [
      { key: 'health:check', title: '卫生录入', icon: 'Edit', path: '/health/check' },
      { key: 'health:list', title: '卫生记录', icon: 'Document', path: '/health/list' }
    ]
  },
  {
    key: 'notice', title: '通知公告', icon: 'Bell',
    children: [
      { key: 'notice:list', title: '通知公告', icon: 'Document', path: '/notice/list' },
      { key: 'notice:publish', title: '发布公告', icon: 'Edit', path: '/notice/publish' }
    ]
  },
  { key: 'stats', title: '数据统计', icon: 'DataAnalysis', path: '/stats' }
]

const byPath = new Map(TREE.flatMap(item => item.children || [item]).map(item => [item.path, item.key]))

export function menuKey(path) {
  return byPath.get(path)
}

export function getMenuTree(keys) {
  const allowed = new Set(keys)
  return TREE.flatMap(item => {
    if (!item.children) return allowed.has(item.key) ? [{ ...item }] : []
    const children = item.children.filter(node => allowed.has(node.key)).map(node => ({ ...node }))
    return children.length ? [{ ...item, children }] : []
  })
}

export function getMenus(keys, roleId) {
  const menus = getMenuTree(keys)
  // 学生优先进入公告。只授权了一个公告子菜单时，直接显示该入口。
  if (roleId === 1) {
    const index = menus.findIndex(menu => menu.key === 'notice')
    if (index >= 0) {
      const [notice] = menus.splice(index, 1)
      menus.unshift(notice.children.length === 1 ? { ...notice.children[0], icon: notice.icon } : notice)
    }
  }
  return menus
}

export function getBreadcrumb(path, menus) {
  const trail = []
  const home = menus.find(item => item.key === 'dashboard')
  if (home && home.path !== path) trail.push(home)
  for (const item of menus) {
    if (item.path === path) return [...trail, item]
    const child = item.children?.find(node => node.path === path)
    if (child) return [...trail, item, child]
  }
  return [{ title: '暂无菜单权限' }]
}
