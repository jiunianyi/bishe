// 只在使用 docs/beshe.sql 初始化的独立测试实例运行。测试期间将反复修改角色权限。
import assert from 'node:assert/strict'

const base = 'http://127.0.0.1:18080/api/'
if (!process.argv.includes('--isolated')) throw Error('请先准备独立测试库和 18080 测试服务，再指定 --isolated')
let checks = 0
async function api(token, path, code = 200, method = 'GET', body) {
  const res = await fetch(base + path, {
    method,
    headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
    signal: AbortSignal.timeout(10000)
  })
  const result = await res.json()
  assert.equal(result.code, code, method + ' ' + path + ': ' + result.msg + ' (' + result.code + ')')
  checks++
  return result.data
}

const login = username => api('', 'auth/login', 200, 'POST', { username, password: '123456' })
const sessions = new Map()
for (const name of ['admin', 'weixiu', 'fudaoyuan', 'suguan', 'stu20210101']) {
  const { token, user } = await login(name)
  sessions.set(user.roleId, token)
  assert.deepEqual((await api(token, 'auth/info')).permissions, user.permissions)
}
const admin = sessions.get(5)
const original = await api(admin, 'roles')
const role = id => original.find(row => row.roleId === id)
assert.ok(['ALL', role(5).assignableMenus.join(',')].includes(role(5).perms),
  '请使用全新演示数据，不要在业务库执行')
const update = (id, perms, code = 200) => api(admin, 'roles/' + id, code, 'PUT', {
  roleName: role(id).roleName, remark: role(id).remark, perms
})
async function scenario(id, perms, allowed, denied) {
  const token = sessions.get(id)
  await update(id, perms)
  const current = await api(token, 'auth/info')
  assert.deepEqual([...current.permissions].sort(), perms.split(',').filter(Boolean).sort())
  for (const path of allowed) await api(token, path)
  for (const action of denied) {
    const [method, path] = action.includes(' ') ? action.split(' ') : ['GET', action]
    await api(token, path, 403, method, ['POST', 'PUT'].includes(method) ? {} : undefined)
  }
  console.log('PASS role', id, perms || '(empty)')
}

try {
  // 用户改派角色后，旧令牌也必须按数据库中的新身份和范围鉴权。
  const worker = (await api(admin, 'users?username=weixiu')).list.find(u => u.username === 'weixiu')
  const editWorker = data => api(admin, 'users/' + worker.userId, 200, 'PUT', data)
  try {
    await editWorker({ ...worker, roleId: 2, buildingId: 2 })
    const current = await api(sessions.get(4), 'auth/info')
    assert.equal(current.roleId, 2)
    assert.equal(current.buildingId, 2)
    await api(sessions.get(4), 'repairs/worker', 403)
    const buildings = await api(sessions.get(4), 'buildings')
    assert.deepEqual(buildings.map(row => row.buildingId), [2])
  } finally {
    await editWorker(worker)
  }
  await api(sessions.get(4), 'repairs/worker')
  // 报修附件必须兼顾菜单权限与工单归属，不能通过原文件地址匿名访问。
  const student = sessions.get(1)
  const image = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=', 'base64')
  const form = new FormData()
  form.append('file', new Blob([image], { type: 'image/png' }), 'permission.png')
  const upload = await fetch(base + 'upload/image', {
    method: 'POST', headers: { Authorization: 'Bearer ' + student }, body: form
  }).then(r => r.json())
  assert.equal(upload.code, 200)
  const order = await api(student, 'repairs', 200, 'POST', {
    faultType: '其他', description: '测试图片权限', image: upload.data.url
  })
  const path = 'repairs/' + order.orderId + '/image'
  assert.equal((await fetch(new URL(upload.data.url, base)).then(r => r.json())).code, 401)
  const visible = await fetch(base + path, { headers: { Authorization: 'Bearer ' + student } })
  assert.equal(visible.headers.get('content-type'), 'image/png')
  assert.deepEqual(Buffer.from(await visible.arrayBuffer()), image)
  await api((await login('suguan2')).token, path, 403)
  await update(5, 'system:user', 400)
  for (const key of ['ALL', 'system:role', 'stay', 'unknown']) await update(1, key, 400)
  await scenario(1, '', [], [
    path, 'roles', 'users', 'buildings', 'buildings/options', 'rooms', 'rooms/all', 'rooms/available',
    'students', 'students/classes', 'students/checkin-candidates', 'students/checkout-candidates',
    'stay/my', 'stay/my-applies', 'stay/repair-room', 'POST stay/apply', 'POST stay/checkin',
    'POST stay/checkout', 'stay/applies', 'PUT stay/applies/1/audit',
    'repairs', 'repairs/my', 'repairs/worker', 'repairs/1', 'repairs/1/logs', 'POST repairs',
    'PUT repairs/1/accept', 'POST upload/image', 'notices', 'notices/1', 'notices/published',
    'POST notices', 'DELETE notices/999999', 'healths', 'healths/stats', 'POST healths',
    'stats/overview', 'stats/health-trend', 'PUT roles/1'
  ])
  await scenario(1, 'repair:my', ['repairs/my', 'stay/repair-room'], ['stay/my', 'rooms/all', 'healths'])
  await scenario(1, 'stay:my', ['stay/my', 'stay/my-applies'], ['rooms/available', 'repairs/my'])
  await api(sessions.get(1), 'stay/apply', 403, 'POST', { type: 1 })
  await scenario(1, 'stay:apply', ['stay/my-applies', 'rooms/available'], ['stay/my', 'rooms/all'])
  await api(sessions.get(1), 'stay/apply', 403, 'POST', { type: 2 })
  await scenario(1, 'health:list', ['healths'], ['healths/stats', 'rooms/all', 'notices'])
  await scenario(2, 'stay:checkin', ['students/checkin-candidates', 'rooms/all'], [
    'students', 'students/checkout-candidates', 'rooms', 'buildings', 'POST stay/checkout'
  ])
  await scenario(2, 'stay:checkout', ['students/checkout-candidates'], [
    'students', 'rooms/all', 'students/checkin-candidates', 'POST stay/checkin'
  ])
  await scenario(2, 'health:check', ['rooms/all'], ['healths', 'healths/stats', 'POST rooms'])
  await scenario(2, 'dorm:room', ['rooms', 'buildings/options'], ['buildings', 'POST buildings'])
  await scenario(2, 'dashboard', [], [
    'stats/overview', 'stats/occupancy', 'repairs', 'PUT repairs/1/audit',
    'PUT repairs/1/assign', 'users/repairmen', 'students', 'POST healths'
  ])
  await scenario(3, 'stay:class', ['students'], ['repairs', 'stats/overview', 'healths'])
  await scenario(3, 'stats', ['stats/overview'], ['students', 'PUT users/reset-student-password/1'])
  await scenario(3, 'health:list', ['rooms/all', 'healths', 'healths/stats'], ['students', 'stats/overview'])
  await scenario(4, 'notice:list', ['notices', 'notices/1'], [
    'repairs/worker', 'repairs/1/logs', 'PUT repairs/1/start', 'PUT repairs/1/finish', 'POST notices'
  ])
  await scenario(4, 'notice:publish', ['notices/published'], ['notices', 'notices/1'])
  await scenario(4, 'repair:worker', ['repairs/worker'], ['notices', 'POST notices'])
  await scenario(5, 'system:role', ['roles'], ['users', 'students', 'stats/overview', 'buildings', 'notices'])
  await scenario(5, 'system:role,system:user', ['roles', 'users', 'students/classes', 'buildings/options'], ['students', 'buildings'])
} finally {
  for (const row of original) await update(row.roleId, row.perms)
}
for (const row of original) {
  assert.deepEqual((await api(sessions.get(row.roleId), 'auth/info')).permissions, row.permissions)
}
console.log('PASS restored all five roles. API status checks:', checks)
