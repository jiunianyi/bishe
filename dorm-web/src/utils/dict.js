/**
 * 角色字典、枚举映射（全局统一维护，避免散落各处）
 */

// 角色
export const ROLE_MAP = { 1: '学生', 2: '宿管', 3: '辅导员', 4: '维修人员', 5: '管理员' }
export const ROLE_OPTIONS = [1, 2, 3, 4, 5].map(v => ({ value: v, label: ROLE_MAP[v] }))

// 报修工单状态：0待审核 1待派单 2维修中 3待验收 4已完成 5已驳回
export const REPAIR_STATUS_MAP = {
  0: '待审核',
  1: '待派单',
  2: '维修中',
  3: '待验收',
  4: '已完成',
  5: '已驳回'
}
export const REPAIR_STATUS_OPTIONS = [0, 1, 2, 3, 4, 5].map(v => ({ value: v, label: REPAIR_STATUS_MAP[v] }))
// 状态 tag 颜色类名：0橙 1蓝 2青 3紫 4绿 5红
export const REPAIR_TAG_CLASS = {
  0: 'repair-tag-0',
  1: 'repair-tag-1',
  2: 'repair-tag-2',
  3: 'repair-tag-3',
  4: 'repair-tag-4',
  5: 'repair-tag-5'
}
export function repairStatusClass(status) {
  return REPAIR_TAG_CLASS[status] || 'repair-tag-1'
}

// 故障类型
export const FAULT_TYPES = ['水电故障', '门窗故障', '家具设施', '网络故障', '其他']

// 住宿申请：type 1调宿 2退宿；status 0待审核 1通过 2驳回
export const APPLY_TYPE_MAP = { 1: '调宿', 2: '退宿' }
export const APPLY_STATUS_MAP = { 0: '待审核', 1: '通过', 2: '驳回' }

// 性别 / 用户状态
export const GENDER_MAP = { 1: '男', 2: '女' }
export const USER_STATUS_MAP = { 0: '禁用', 1: '正常' }

// 通知范围
export const TARGET_ROLE_MAP = { ALL: '全部', 1: '学生', 2: '宿管', 3: '辅导员', 4: '维修人员', 5: '管理员' }
export const TARGET_ROLE_OPTIONS = [
  { value: 'ALL', label: '全部' },
  { value: 1, label: '学生' },
  { value: 2, label: '宿管' },
  { value: 3, label: '辅导员' },
  { value: 4, label: '维修人员' },
  { value: 5, label: '管理员' }
]

/** 把分页/非分页返回值统一成数组（部分接口直接返回数组） */
export function toArray(data) {
  if (!data) return []
  if (Array.isArray(data)) return data
  return data.list || []
}

/** 去掉查询对象中的空值，得到 axios params */
export function cleanParams(obj) {
  const p = {}
  Object.keys(obj).forEach(k => {
    const v = obj[k]
    if (v !== '' && v !== null && v !== undefined) p[k] = v
  })
  return p
}

/** 分页拉全量（部分接口没有 all 端点时用） */
export async function fetchAllPages(fetcher, pageSize) {
  const size = pageSize || 100
  const result = []
  let pageNum = 1
  for (let i = 0; i < 200; i++) {
    const data = await fetcher({ pageNum, pageSize: size })
    const list = toArray(data)
    const total = data && !Array.isArray(data) ? data.total || 0 : list.length
    result.push(...list)
    if (result.length >= total) break
    pageNum += 1
  }
  return result
}

/** 格式化为 yyyy-MM-dd HH:mm:ss */
export function nowString() {
  const d = new Date()
  const pad = n => (n < 10 ? '0' + n : '' + n)
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) +
    ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds())
}
