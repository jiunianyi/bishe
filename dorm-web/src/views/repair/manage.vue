<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="handleTab">
        <el-tab-pane label="待审核" name="0" />
        <el-tab-pane label="待派单" name="1" />
        <el-tab-pane label="全部" name="all" />
      </el-tabs>

      <!-- 全部 tab 的筛选 -->
      <el-form v-if="activeTab === 'all'" inline class="filter-bar" @submit.prevent>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障类型">
          <el-select v-model="query.faultType" placeholder="全部类型" clearable style="width: 130px">
            <el-option v-for="t in faultTypes" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="工单编号">
          <el-input v-model.trim="query.orderNo" placeholder="工单编号" clearable style="width: 170px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="房号">
          <el-input v-model.trim="query.roomNo" placeholder="房号" clearable style="width: 110px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="orderNo" label="工单编号" min-width="180" />
        <el-table-column label="宿舍" min-width="120">
          <template #default="scope">{{ scope.row.buildingName }} {{ scope.row.roomNo }}</template>
        </el-table-column>
        <el-table-column prop="faultType" label="故障类型" min-width="100" />
        <el-table-column prop="reporterName" label="报修人" min-width="90" />
        <el-table-column label="维修人员" min-width="90">
          <template #default="scope">{{ scope.row.repairUserName || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="95">
          <template #default="scope">
            <span :class="['repair-tag', repairStatusClass(scope.row.status)]">{{ repairStatusText(scope.row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="报修时间" min-width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <template v-if="activeTab === '0'">
              <el-button type="primary" link @click="openAudit(scope.row, true)">通过</el-button>
              <el-button type="danger" link @click="openAudit(scope.row, false)">驳回</el-button>
            </template>
            <template v-else-if="activeTab === '1'">
              <el-button type="primary" link @click="openAssign(scope.row)">派单</el-button>
            </template>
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

    <!-- 审核弹窗 -->
    <el-dialog v-model="auditVisible" :title="auditForm.pass ? '审核通过' : '审核驳回'" width="440px" append-to-body>
      <el-form ref="auditFormRef" :model="auditForm" label-width="90px">
        <el-form-item :label="auditForm.pass ? '备注' : '驳回备注'" prop="remark">
          <el-input
            v-model.trim="auditForm.remark"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            :placeholder="auditForm.pass ? '备注（可选）' : '请填写驳回原因（必填）'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取 消</el-button>
        <el-button :type="auditForm.pass ? 'success' : 'danger'" :loading="saving" @click="submitAudit">确 定</el-button>
      </template>
    </el-dialog>

    <!-- 派单弹窗 -->
    <el-dialog v-model="assignVisible" title="派单" width="440px" append-to-body>
      <el-form ref="assignFormRef" :model="assignForm" label-width="90px">
        <el-form-item label="维修人员" prop="repairUserId">
          <el-select v-model="assignForm.repairUserId" placeholder="请选择维修人员" style="width: 100%">
            <el-option
              v-for="w in repairmen"
              :key="w.userId"
              :value="w.userId"
              :label="w.realName + '（' + w.username + '）'"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAssign">派 单</el-button>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <RepairDetail v-model:visible="detailVisible" :order-id="currentOrderId" />
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import RepairDetail from '@/components/RepairDetail.vue'
import {
  REPAIR_STATUS_OPTIONS,
  REPAIR_STATUS_MAP,
  repairStatusClass,
  FAULT_TYPES,
  toArray,
  cleanParams
} from '@/utils/dict'

const task = useRoute().query.task
const activeTab = ref(task === 'assign' ? '1' : '0')
const query = reactive({ pageNum: 1, pageSize: 10, status: '', faultType: '', roomNo: '', orderNo: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusOptions = REPAIR_STATUS_OPTIONS
const faultTypes = FAULT_TYPES
const auditVisible = ref(false)
const auditFormRef = ref(null)
const auditForm = reactive({ orderId: null, pass: true, remark: '' })
const assignVisible = ref(false)
const assignFormRef = ref(null)
const assignForm = reactive({ orderId: null, repairUserId: '' })
const repairmen = ref([])
const saving = ref(false)
const detailVisible = ref(false)
const currentOrderId = ref(null)

function repairStatusText(status) {
  return REPAIR_STATUS_MAP[status] || '-'
}

function buildParams() {
  const p = { pageNum: query.pageNum, pageSize: query.pageSize }
  if (activeTab.value !== 'all') {
    p.status = Number(activeTab.value)
  } else {
    Object.assign(p, cleanParams(query))
  }
  return p
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/repairs', method: 'get', params: buildParams() })
    list.value = toArray(data)
    total.value = (data && !Array.isArray(data) && data.total) || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function fetchRepairmen() {
  try {
    const data = await request({ url: '/users/repairmen', method: 'get' })
    repairmen.value = toArray(data)
  } catch (e) {
    repairmen.value = []
  }
}

function handleTab() {
  query.pageNum = 1
  fetchList()
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  Object.assign(query, { pageNum: 1, status: '', faultType: '', roomNo: '', orderNo: '' })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function openAudit(row, pass) {
  Object.assign(auditForm, { orderId: row.orderId, pass, remark: '' })
  auditVisible.value = true
}

async function submitAudit() {
  if (!auditForm.pass && !auditForm.remark) {
    ElMessage.warning('驳回时必须填写备注')
    return
  }
  saving.value = true
  try {
    await request({
      url: '/repairs/' + auditForm.orderId + '/audit',
      method: 'put',
      data: { pass: auditForm.pass, remark: auditForm.remark }
    })
    ElMessage.success(auditForm.pass ? '审核通过' : '已驳回')
    auditVisible.value = false
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function openAssign(row) {
  Object.assign(assignForm, { orderId: row.orderId, repairUserId: '' })
  fetchRepairmen()
  assignVisible.value = true
}

async function submitAssign() {
  if (!assignForm.repairUserId) {
    ElMessage.warning('请选择维修人员')
    return
  }
  saving.value = true
  try {
    await request({
      url: '/repairs/' + assignForm.orderId + '/assign',
      method: 'put',
      data: { repairUserId: assignForm.repairUserId }
    })
    ElMessage.success('派单成功')
    assignVisible.value = false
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

onMounted(() => {
  fetchList()
  fetchRepairmen()
})
</script>
