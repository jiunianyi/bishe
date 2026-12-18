<template>
  <el-button class="trigger" icon="Search" aria-label="搜索功能" @click="open">找功能 <kbd>Ctrl K</kbd></el-button>
  <el-dialog v-model="visible" title="搜索功能" width="520px" append-to-body @opened="input?.focus()">
    <el-input ref="input" v-model="keyword" clearable size="large" prefix-icon="Search"
      placeholder="输入功能或关键词，按回车打开首项" @keydown.enter.prevent="enter" />
    <div class="results">
      <router-link v-for="item in matches" :key="item.key" :to="item.path" @click="visible = false">
        <el-icon><component :is="item.icon" /></el-icon>
        {{ item.title }} <small>{{ item.group }}</small>
      </router-link>
      <el-empty v-if="!matches.length" description="没有匹配的可用功能" :image-size="64" />
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store'

const store = useUserStore()
const router = useRouter()
const visible = ref(false)
const keyword = ref('')
const input = ref()
const aliases = {
  'system:role': '授权 权限 菜单', 'system:user': '账号 重置密码',
  'stay:class': '学生 查寝 重置密码 未入住', 'stay:my': '退宿 室友 寝室',
  'stay:apply': '换寝 换宿舍', 'repair:my': '维修 进度 验收',
  'repair:manage': '维修 审核 派单', 'repair:worker': '维修 完工',
  'health:list': '评分 分数', 'notice:list': '历史 消息', 'dorm:room': '床位 寝室'
}
const matches = computed(() => store.menus.flatMap(group =>
  group.children?.map(child => ({ ...child, group: group.title })) || [group]
).filter(item => [item.title, item.group, aliases[item.key]].join(' ').includes(keyword.value.trim())))
function open() {
  keyword.value = ''
  visible.value = true
}
function enter(event) {
  if (event.isComposing || !matches.value.length) return
  visible.value = false
  router.push(matches.value[0].path)
}
function shortcut(event) {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k'
    && !document.body.classList.contains('el-popup-parent--hidden')) {
    event.preventDefault()
    open()
  }
}
onMounted(() => window.addEventListener('keydown', shortcut))
onUnmounted(() => window.removeEventListener('keydown', shortcut))
</script>

<style scoped>
.trigger { height: 32px; margin-right: 16px; }
kbd { margin-left: 10px; color: #62758e; }
.results { max-height: 48vh; overflow: auto; margin-top: 10px; }
a { display: flex; padding: 14px; gap: 12px; align-items: center; text-decoration: none; border-radius: 6px; color: #1e3956; }
a:hover, a:focus-visible, a:first-child { background: #eef5ff; color: #1659a8; }
small { margin-left: auto; color: #566d85; }
@media(max-width: 740px) { kbd { display:none; } .trigger { margin-right: 8px; } }
</style>
