<template>
  <div class="page-container">
    <WorkQueue v-if="student && !historyOpen" style="max-width:1080px" />
    <el-card v-if="student && !historyOpen" v-loading="loading" class="latest" shadow="never">
      <template #header>
        <div class="card-header">
          <strong><el-icon><Bell /></el-icon> 最新公告</strong>
          <div>
            <el-button link icon="Refresh" :disabled="loading" @click="fetchList">刷新</el-button>
            <el-button type="primary" plain icon="Clock" :disabled="loading" @click="setHistory(true)">历史公告</el-button>
          </div>
        </div>
      </template>
      <article v-if="latest">
        <h1>{{ latest.title }}</h1>
        <div class="byline">{{ latest.publisherName }} · {{ latest.createTime }}</div>
        <div class="body-text">{{ latest.content }}</div>
      </article>
      <el-empty v-else-if="!loading" description="暂无公告" />
    </el-card>
    <el-card v-else shadow="never">
      <template #header>
        <div class="card-header">
          <strong>{{ student ? '历史公告' : '通知公告' }}</strong>
          <el-button v-if="student" icon="ArrowLeft" type="primary" plain @click="setHistory(false)">返回最新公告</el-button>
          <el-button type="primary" link icon="Refresh" @click="fetchList">刷新</el-button>
        </div>
      </template>

      <el-form v-if="student" inline @submit.prevent="handleSizeChange">
        <el-form-item>
          <el-input v-model.trim="keyword" clearable style="width: 260px" placeholder="搜索公告标题或正文" @clear="handleSizeChange" />
        </el-form-item>
        <el-form-item><el-button type="primary" native-type="submit" icon="Search">查询</el-button></el-form-item>
      </el-form>
      <el-table :data="list" empty-text="暂无匹配的公告" v-loading="loading" border stripe>
        <el-table-column prop="noticeId" label="ID" width="70" />
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
        <el-table-column prop="publisherName" label="发布人" min-width="100" />
        <el-table-column label="发布范围" width="100">
          <template #default="scope">
            <el-tag>{{ targetRoleMap[scope.row.targetRole] || scope.row.targetRoleText || scope.row.targetRole }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" min-width="160" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openDetail(scope.row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-box">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="fetchList"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="dialogVisible" :title="detail.title" width="560px" append-to-body>
      <div class="notice-meta">
        <span class="text-muted">{{ detail.publisherName }}</span>
        <span class="text-muted"> · </span>
        <el-tag>{{ targetRoleMap[detail.targetRole] || detail.targetRoleText || detail.targetRole }}</el-tag>
        <span class="text-muted" style="margin-left: 10px">{{ detail.createTime }}</span>
      </div>
      <div class="notice-content">{{ detail.content }}</div>
      <template #footer>
        <el-button @click="dialogVisible = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import WorkQueue from '@/components/WorkQueue.vue'
import { useRoute, useRouter } from 'vue-router'
import { ref, reactive, onMounted, watch } from 'vue'
import request from '@/utils/request'
import { TARGET_ROLE_MAP, toArray } from '@/utils/dict'

import { useUserStore } from '@/store'

const student = useUserStore().roleId === 1
const historyOpen = ref(false)
const keyword = ref('')
const latest = ref(null)
const query = reactive({ pageNum: 1, pageSize: 10 })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const targetRoleMap = TARGET_ROLE_MAP
const dialogVisible = ref(false)
const detail = ref({})

function setHistory(open) {
  historyOpen.value = open
  keyword.value = ''
  list.value = []
  total.value = 0
  handleSizeChange()
}

let requestId = 0
async function fetchList() {
  const id = ++requestId
  const showLatest = student && !historyOpen.value
  const params = showLatest ? { pageNum: 1, pageSize: 1 } : { ...query }
  if (historyOpen.value) {
    params.excludeId = latest.value?.noticeId
    params.keyword = keyword.value
  }
  loading.value = true
  try {
    const data = await request({ url: '/notices', method: 'get', params })
    if (id !== requestId) return
    if (showLatest) {
      latest.value = toArray(data)[0] || null
      return
    }
    list.value = toArray(data)
    total.value = (data && !Array.isArray(data) && data.total) || 0
  } catch (e) {
    if (id === requestId) {
      list.value = []
      total.value = 0
    }
  } finally {
    if (id === requestId) loading.value = false
  }
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function openDetail(row) {
  detail.value = {}
  dialogVisible.value = true
  try {
    const data = await request({ url: '/notices/' + row.noticeId, method: 'get' })
    detail.value = data || row
  } catch (e) {
    detail.value = row
  }
}

const route = useRoute()
const router = useRouter()
watch(() => route.query.noticeId, id => {
  if (id && /^\d+$/.test(id)) {
    openDetail({ noticeId: Number(id) })
    const { noticeId, ...query } = route.query
    router.replace({ query })
  }
}, { immediate: true })
onMounted(fetchList)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.latest { max-width: 1080px; margin: auto; border-top: 3px solid var(--el-color-primary); }
.latest strong { display: flex; align-items: center; gap: 8px; }
.latest article { max-width: 760px; margin: 0 auto; padding: clamp(12px, 4vw, 48px) 12px 56px; overflow-wrap: anywhere; }
.latest h1 { margin: 0; text-align: center; color: #183453; font-size: clamp(22px, 2vw, 30px); line-height: 1.5; }
.byline { text-align: center; color: #66778c; font-size: 14px; padding: 14px 0 26px; border-bottom: 1px solid #e4eaf1; }
.body-text { padding-top: 24px; white-space: pre-wrap; font-size: 17px; line-height: 2; color: #293d54; }
.notice-meta {
  font-size: 13px;
  margin-bottom: 14px;
}
.notice-content {
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 420px;
  overflow-y: auto;
}
</style>
