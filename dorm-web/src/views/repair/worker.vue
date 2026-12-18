<template>
  <div class="page-container">
    <el-card shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="状态">
          <el-select v-model="query.status" @change="handleSearch" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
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
        <el-table-column prop="orderNo" label="工单编号" min-width="180" />
        <el-table-column label="宿舍" min-width="120">
          <template #default="scope">{{ scope.row.buildingName }} {{ scope.row.roomNo }}</template>
        </el-table-column>
        <el-table-column prop="faultType" label="故障类型" min-width="100" />
        <el-table-column prop="reporterName" label="报修人" min-width="90" />
        <el-table-column prop="description" label="故障描述" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="95">
          <template #default="scope">
            <span :class="['repair-tag', repairStatusClass(scope.row.status)]">{{ repairStatusText(scope.row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="报修时间" min-width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button v-if="scope.row.status === 2" type="primary" link @click="start(scope.row)">开始维修</el-button>
            <el-button v-if="scope.row.status === 2" type="primary" link @click="openFinish(scope.row)">提交完成</el-button>
            <el-button type="primary" link @click="openDetail(scope.row)">详情</el-button>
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

    <!-- 提交完成弹窗 -->
    <el-dialog v-model="finishVisible" title="提交维修完成" width="480px" append-to-body>
      <el-form ref="finishFormRef" :model="finishForm" :rules="finishRules" label-width="90px">
        <el-form-item label="维修结果" prop="repairResult">
          <el-input v-model.trim="finishForm.repairResult" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请填写维修结果（必填）" />
        </el-form-item>
        <el-form-item label="耗材记录">
          <el-input v-model.trim="finishForm.material" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="如：更换水龙头 1 个（可选）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="finishVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="submitFinish">提交完成</el-button>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <RepairDetail v-model:visible="detailVisible" :order-id="currentOrderId" />
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import RepairDetail from '@/components/RepairDetail.vue'
import {
  REPAIR_STATUS_OPTIONS,
  REPAIR_STATUS_MAP,
  repairStatusClass,
  toArray,
  cleanParams
} from '@/utils/dict'

const task = useRoute().query.task
const query = reactive({ pageNum: 1, pageSize: 10, status: task === 'work' ? 2 : '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusOptions = REPAIR_STATUS_OPTIONS
const finishVisible = ref(false)
const saving = ref(false)
const finishFormRef = ref(null)
const finishForm = reactive({ orderId: null, repairResult: '', material: '' })
const finishRules = {
  repairResult: [{ required: true, message: '请填写维修结果', trigger: 'blur' }]
}
const detailVisible = ref(false)
const currentOrderId = ref(null)

function repairStatusText(status) {
  return REPAIR_STATUS_MAP[status] || '-'
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/repairs/worker', method: 'get', params: cleanParams(query) })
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
  Object.assign(query, { pageNum: 1, status: '' })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function start(row) {
  ElMessageBox.confirm('确认开始维修工单「' + row.orderNo + '」吗？', '提示', { type: 'info' })
    .then(async () => {
      try {
        await request({ url: '/repairs/' + row.orderId + '/start', method: 'put' })
        ElMessage.success('已开始维修')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

function openFinish(row) {
  Object.assign(finishForm, { orderId: row.orderId, repairResult: '', material: '' })
  finishVisible.value = true
}

async function submitFinish() {
  const valid = await finishFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request({
      url: '/repairs/' + finishForm.orderId + '/finish',
      method: 'put',
      data: { repairResult: finishForm.repairResult, material: finishForm.material }
    })
    ElMessage.success('维修完成已提交，等待学生验收')
    finishVisible.value = false
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function openDetail(row) {
  currentOrderId.value = row.orderId
  detailVisible.value = true
}

onMounted(fetchList)
</script>
