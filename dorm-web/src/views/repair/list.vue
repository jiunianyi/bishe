<template>
  <div class="page-container">
    <el-card shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="状态">
          <el-select v-model="query.status" @change="handleSearch" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障类型">
          <el-select v-model="query.faultType" placeholder="全部类型" clearable style="width: 140px">
            <el-option v-for="t in faultTypes" :key="t" :label="t" :value="t" />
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
        <el-table-column label="维修人员" min-width="90">
          <template #default="scope">{{ scope.row.repairUserName || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="95">
          <template #default="scope">
            <span :class="['repair-tag', repairStatusClass(scope.row.status)]">{{ repairStatusText(scope.row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="报修时间" min-width="160" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="scope">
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

    <!-- 详情抽屉 -->
    <RepairDetail v-model:visible="detailVisible" :order-id="currentOrderId" />
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { ref, reactive, onMounted } from 'vue'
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
const query = reactive({ pageNum: 1, pageSize: 10, status: task === 'work' ? 2 : '', faultType: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusOptions = REPAIR_STATUS_OPTIONS
const faultTypes = FAULT_TYPES
const detailVisible = ref(false)
const currentOrderId = ref(null)

function repairStatusText(status) {
  return REPAIR_STATUS_MAP[status] || '-'
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/repairs', method: 'get', params: cleanParams(query) })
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
  Object.assign(query, { pageNum: 1, status: '', faultType: '' })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function openDetail(row) {
  currentOrderId.value = row.orderId
  detailVisible.value = true
}

onMounted(fetchList)
</script>
