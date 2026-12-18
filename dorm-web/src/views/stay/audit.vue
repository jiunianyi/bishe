<template>
  <div class="page-container">
    <el-card shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="申请类型">
          <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 130px">
            <el-option label="调宿" :value="1" />
            <el-option label="退宿" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" @change="handleSearch" placeholder="全部状态" clearable style="width: 130px">
            <el-option label="待审核" :value="0" />
            <el-option label="通过" :value="1" />
            <el-option label="驳回" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="applyId" label="ID" width="70" />
        <el-table-column label="学生" min-width="110">
          <template #default="scope">
            {{ scope.row.studentName || '-' }}<br>
            <span class="text-muted">{{ scope.row.studentNo || '' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="scope">
            <el-tag :type="scope.row.type === 1 ? 'primary' : 'danger'">{{ applyTypeMap[scope.row.type] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="原宿舍" min-width="130">
          <template #default="scope">
            {{ scope.row.originBuildingName || '-' }} {{ scope.row.currentRoomNo || scope.row.originRoomNo || scope.row.roomNo || '' }}
          </template>
        </el-table-column>
        <el-table-column label="目标宿舍" min-width="130">
          <template #default="scope">
            <span v-if="scope.row.type === 1">{{ scope.row.targetBuildingName || scope.row.buildingName || '' }} {{ scope.row.targetRoomNo || '-' }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="scope">
            <el-tag :type="applyStatusTag(scope.row.status)">{{ applyStatusMap[scope.row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditRemark" label="审核备注" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createTime" label="申请时间" min-width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <template v-if="scope.row.status === 0">
              <el-button type="primary" link @click="openAudit(scope.row, 1)">通过</el-button>
              <el-button type="danger" link @click="openAudit(scope.row, 2)">驳回</el-button>
            </template>
            <span v-else class="text-muted">已处理</span>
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

    <!-- 审核弹窗 -->
    <el-dialog v-model="dialogVisible" :title="auditForm.status === 1 ? '通过申请' : '驳回申请'" width="440px" append-to-body>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="90px">
        <el-form-item label="审核备注" prop="auditRemark">
          <el-input
            v-model.trim="auditForm.auditRemark"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            :placeholder="auditForm.status === 1 ? '备注（可选）' : '请填写驳回原因（必填）'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button :type="auditForm.status === 1 ? 'success' : 'danger'" :loading="saving" @click="submitAudit">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { APPLY_TYPE_MAP, APPLY_STATUS_MAP, toArray, cleanParams } from '@/utils/dict'

const task = useRoute().query.task
const query = reactive({ pageNum: 1, pageSize: 10, type: '', status: task === 'review' ? 0 : '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const auditFormRef = ref(null)
const auditForm = reactive({ applyId: null, status: 1, auditRemark: '' })
const applyTypeMap = APPLY_TYPE_MAP
const applyStatusMap = APPLY_STATUS_MAP

const auditRules = computed(() => ({
  auditRemark: [
    {
      validator: (rule, value, callback) => {
        if (auditForm.status === 2 && !value) {
          callback(new Error('驳回时请填写备注'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}))

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/stay/applies', method: 'get', params: cleanParams(query) })
    list.value = toArray(data)
    total.value = (data && !Array.isArray(data) && data.total) || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  Object.assign(query, { pageNum: 1, type: '', status: '' })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function applyStatusTag(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger' }[status] || 'info'
}

function openAudit(row, status) {
  Object.assign(auditForm, { applyId: row.applyId, status, auditRemark: '' })
  dialogVisible.value = true
}

async function submitAudit() {
  const valid = await auditFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request({
      url: '/stay/applies/' + auditForm.applyId + '/audit',
      method: 'put',
      data: { status: auditForm.status, auditRemark: auditForm.auditRemark }
    })
    ElMessage.success(auditForm.status === 1 ? '已通过申请' : '已驳回申请')
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(fetchList)
</script>
