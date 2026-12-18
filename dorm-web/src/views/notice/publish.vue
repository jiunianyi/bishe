<template>
  <div class="page-container">
    <el-row :gutter="16">
      <!-- 发布表单 -->
      <el-col :xs="24" :md="10">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>发布公告</span></div>
          </template>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
            <el-form-item label="标题" prop="title">
              <el-input v-model.trim="form.title" maxlength="100" show-word-limit placeholder="公告标题" />
            </el-form-item>
            <el-form-item label="发布范围" prop="targetRole">
              <el-select v-model="form.targetRole" style="width: 100%">
                <el-option v-for="o in targetRoleOptions" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="内容" prop="content">
              <el-input v-model="form.content" type="textarea" :rows="8" maxlength="2000" show-word-limit placeholder="公告内容" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Promotion" :loading="saving" @click="submit">发 布</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 已发布列表 -->
      <el-col :xs="24" :md="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>已发布公告</span>
              <el-button type="primary" link icon="Refresh" @click="fetchList">刷新</el-button>
            </div>
          </template>
          <el-table :data="list" v-loading="loading" border stripe>
            <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
            <el-table-column prop="publisherName" label="发布人" min-width="90" />
            <el-table-column label="范围" width="90">
              <template #default="scope">
                <el-tag>{{ targetRoleMap[scope.row.targetRole] || scope.row.targetRoleText || scope.row.targetRole }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="发布时间" min-width="160" />
            <el-table-column label="操作" width="80" fixed="right">
              <template #default="scope">
                <el-button v-if="canDelete(scope.row)" type="danger" link @click="remove(scope.row)">删除</el-button>
                <span v-else class="text-muted">-</span>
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
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/store'
import { TARGET_ROLE_MAP, TARGET_ROLE_OPTIONS, toArray } from '@/utils/dict'

const store = useUserStore()

const formRef = ref(null)
const form = reactive({ title: '', content: '', targetRole: 'ALL' })
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
  targetRole: [{ required: true, message: '请选择发布范围', trigger: 'change' }]
}
const saving = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10 })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const targetRoleMap = TARGET_ROLE_MAP
const targetRoleOptions = TARGET_ROLE_OPTIONS

function canDelete(row) {
  const u = store.user || {}
  return u.roleId === 5 || row.publisherId === u.userId
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/notices/published', method: 'get', params: query })
    list.value = toArray(data)
    total.value = (data && !Array.isArray(data) && data.total) || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request({
      url: '/notices',
      method: 'post',
      data: {
        title: form.title,
        content: form.content,
        targetRole: form.targetRole
      }
    })
    ElMessage.success('发布成功')
    Object.assign(form, { title: '', content: '', targetRole: 'ALL' })
    query.pageNum = 1
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function remove(row) {
  ElMessageBox.confirm('确定删除公告「' + row.title + '」吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/notices/' + row.noticeId, method: 'delete' })
        ElMessage.success('删除成功')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

onMounted(fetchList)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
