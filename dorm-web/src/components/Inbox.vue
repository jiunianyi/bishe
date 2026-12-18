<template>
  <div v-if="enabled" class="inbox">
    <el-badge :value="unread" :hidden="!unread" :max="99">
      <el-button circle icon="Bell" title="消息中心" :aria-label="'消息中心，' + unread + '条未读'" @click="open = true; load()" />
    </el-badge>
    <el-drawer v-model="open" title="消息中心" size="min(440px, 100%)" append-to-body>
      <div class="tools">
        <el-select v-model="category" style="width:105px" aria-label="消息类型">
          <el-option v-for="name in ['全部','公告','住宿','报修']" :key="name" :value="name" :label="name" />
        </el-select>
        <el-checkbox v-model="onlyUnread">只看未读</el-checkbox>
        <el-button link type="primary" :disabled="!unread || busy || loading" @click="mark(items.filter(i => !i.read))">全部已读</el-button>
      </div>
      <div class="caption">最近消息 · 未读 {{ unread }} 条
        <el-button link icon="Refresh" :loading="loading" @click="load()">刷新</el-button>
      </div>
      <el-alert v-if="failed" type="warning" title="暂时无法获取消息，请刷新重试" :closable="false" />
      <el-empty v-else-if="!shown.length && !loading" description="暂无消息" />
      <article v-for="item in shown" :key="item.key" :class="{ unread: !item.read }">
        <div class="caption">{{ item.category }} · {{ item.time }}
          <el-button v-if="!item.read" type="primary" link :disabled="busy || loading" @click="mark([item])">标为已读</el-button>
          <span v-else>已读</span>
        </div>
        <button class="title" :disabled="busy || loading" @click="visit(item)">{{ item.title }}</button>
      </article>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store'
import request from '@/utils/request'

const store = useUserStore()
const router = useRouter()
const enabled = computed(() => ['notice:list','stay:my','stay:apply','stay:audit','repair:my','repair:worker','repair:manage','repair:list'].some(k => store.can(k)))
const items = ref([]), category = ref('全部'), onlyUnread = ref(false), open = ref(false)
const loading = ref(false), busy = ref(false), failed = ref(false)
const unread = computed(() => items.value.filter(i => !i.read).length)
const shown = computed(() => items.value.filter(i => (!onlyUnread.value || !i.read) &&
  (category.value === '全部' || category.value === i.category)))
let timer
async function load() {
  if (!enabled.value || loading.value || busy.value || document.hidden) return
  loading.value = true
  try {
    items.value = await request.get('/messages', { silent: true })
    failed.value = false
  } catch {
    failed.value = true
    items.value = []
  } finally { loading.value = false }
}
async function mark(rows) {
  if (busy.value || loading.value) return false
  busy.value = true
  try {
    await request.post('/messages/read', rows.map(r => r.key))
    rows.forEach(r => { r.read = true })
    return true
  } catch { return false }
  finally { busy.value = false }
}
async function visit(item) {
  if (!item.read && !await mark([item])) return
  open.value = false
  router.push(item.path)
}
onMounted(() => {
  load()
  timer = setInterval(load, 60000)
  document.addEventListener('visibilitychange', load)
})
onUnmounted(() => {
  clearInterval(timer)
  document.removeEventListener('visibilitychange', load)
})
</script>

<style scoped>
.inbox { margin:0 15px 0 8px; line-height:1 }
.tools,.caption { display:flex; align-items:center; justify-content:space-between; gap:8px; flex-wrap:wrap }
.caption { color:var(--el-text-color-secondary); font-size:13px; margin:8px 0 }
article { border-bottom:1px solid var(--el-border-color-lighter); padding:10px 14px }
.unread { background:#f2f7ff; border-left:3px solid var(--el-color-primary) }
.title { padding:0; background:none; border:0; cursor:pointer; text-align:left; line-height:1.6; color:var(--el-text-color-primary); font-size:15px; overflow-wrap:anywhere }
.title:hover { color:var(--el-color-primary) }
.unread .title { font-weight:600 }
</style>
