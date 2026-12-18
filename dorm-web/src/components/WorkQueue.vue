<template>
  <section v-if="tasks.length" class="queue" aria-label="事项速览">
    <header>
      <strong>{{ store.roleId === 1 ? '宿舍服务' : '事项速览' }}</strong>
      <el-button link type="primary" icon="Refresh" :loading="busy" @click="load">刷新</el-button>
    </header>
    <div class="actions">
      <router-link v-for="item in tasks" :key="item.label" :to="item.to">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
        <b v-if="item.api" :class="{ pending: counts[item.label] > 0 }">
          {{ busy ? '…' : counts[item.label] == null ? '暂不可用' : counts[item.label] + ' 件' }}
        </b>
        <el-icon><ArrowRight /></el-icon>
      </router-link>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import request from '@/utils/request'
import { useUserStore } from '@/store'
import { menuKey } from '@/utils/menu'

const store = useUserStore()
const items = [
  ['提交报修', 'Plus', '/repair/my', 'new'],
  ['待我验收', 'CircleCheck', '/repair/my', 'accept', '/repairs/my', { status: 3 }],
  ['我的住宿', 'House', '/stay/my'],
  ['调宿申请', 'Switch', '/stay/apply'],
  ['报修待审核', 'DocumentChecked', '/repair/manage', 'review', '/repairs', { status: 0 }],
  ['报修待派单', 'Position', '/repair/manage', 'assign', '/repairs', { status: 1 }],
  ['住宿待审核', 'House', '/stay/audit', 'review', '/stay/applies', { status: 0 }],
  ['待我维修', 'Tools', '/repair/worker', 'work', '/repairs/worker', { status: 2 }],
  ['班级未入住', 'User', '/stay/class', 'unassigned', '/students', { onlyNoRoom: true }],
  ['班级维修中', 'Tools', '/repair/list', 'work', '/repairs', { status: 2 }]
]
const tasks = computed(() => items.filter(([, , path]) => store.can(menuKey(path)))
  .map(([label, icon, path, task, api, params]) => ({
    label, icon, to: { path, query: task ? { task } : {} }, api, params
  })))
const counts = ref({})
const busy = ref(false)
async function load() {
  if (busy.value) return
  busy.value = true
  try {
    await Promise.all(tasks.value.filter(item => item.api).map(async item => {
      const page = await request.get(item.api, {
        params: { pageSize: 1, pageNum: 1, ...item.params }, silent: true
      }).catch(() => null)
      counts.value[item.label] = page?.total
    }))
  } finally {
    busy.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.queue { margin: 0 auto 16px; border-radius: 8px; background: white; border: 1px solid #e4eaf2; padding: 14px 18px 18px; }
header, a { display: flex; align-items: center; justify-content: space-between; }
header { margin-bottom: 12px; color: #203a55; font-size: 16px; }
.actions { display: grid; gap: 10px; grid-template-columns: repeat(auto-fit,minmax(min(185px,100%),1fr)); }
a { text-decoration: none; color: #1e3956; gap: 9px; background: #f4f8fd; border: 1px solid #e4edf8; padding: 14px; border-radius: 6px; }
a:hover, a:focus-visible { background: #e8f2ff; border-color: #72a8ee; }
a span { flex: 1; }
.el-icon { color: #2869bf; font-size: 18px; }
.el-icon:last-child { color: #7891ac; font-size: 13px; }
b { color: #596e84; font-size: 13px; white-space: nowrap; }
.pending { color: #ab490a; }
@media(max-width: 600px) {
  .queue { padding: 12px; }
  .actions { grid-template-columns: 1fr 1fr; gap: 6px; }
  a { padding: 12px 6px; gap: 4px; font-size: 13px; }
  .el-icon:last-child { display: none; }
}
</style>
