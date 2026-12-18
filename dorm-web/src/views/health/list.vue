<template>
  <div class="page-container">
    <!-- 搜索 -->
    <el-card v-if="roleId !== 1" shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="楼栋">
          <el-select v-model="query.buildingId" placeholder="全部楼栋" clearable style="width: 150px" @change="handleBuildingChange">
            <el-option v-for="b in buildings" :key="b.buildingId" :label="b.buildingName" :value="b.buildingId" />
          </el-select>
        </el-form-item>
        <el-form-item label="宿舍">
          <el-select v-model="query.roomId" placeholder="全部宿舍" clearable filterable style="width: 170px">
            <el-option v-for="r in roomOptions" :key="r.id" :label="r.fullRoomNo" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 统计卡（宿管/辅导员/管理员） -->
    <el-row v-if="roleId !== 1" :gutter="16">
      <el-col :xs="12" :sm="8" :md="6" v-for="card in statCards" :key="card.label">
        <el-card shadow="hover" class="card-gap">
          <div class="stat-card">
            <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 楼栋均分柱状图（宿管/辅导员/管理员） -->
    <el-card v-if="roleId !== 1" shadow="never" class="card-gap">
      <template #header>
        <div class="card-header"><span>楼栋平均分对比</span></div>
      </template>
      <MyChart :option="buildingChartOption" height="280px" />
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="recordId" label="ID" width="70" />
        <el-table-column prop="buildingName" label="楼栋" min-width="100" />
        <el-table-column prop="roomNo" label="宿舍" min-width="90" />
        <el-table-column label="得分" width="90">
          <template #default="scope">
            <el-tag :type="scoreTag(scope.row.score)">{{ scope.row.score }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column prop="checkerName" label="检查人" min-width="90" />
        <el-table-column prop="checkTime" label="检查时间" min-width="160" />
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
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import request from '@/utils/request'
import MyChart from '@/components/Chart.vue'
import { toArray, cleanParams } from '@/utils/dict'
import { useUserStore } from '@/store'

const store = useUserStore()
const roleId = computed(() => store.roleId)

const buildings = ref([])
const rooms = ref([])
const dateRange = ref([])
const query = reactive({ pageNum: 1, pageSize: 10, buildingId: '', roomId: '', startDate: '', endDate: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const stats = ref(null)
const buildingStats = ref([])

const roomOptions = computed(() => {
  if (!query.buildingId) return rooms.value
  return rooms.value.filter(r => r.buildingId === query.buildingId)
})

const statCards = computed(() => {
  const s = stats.value || {}
  const fmt = v => (v === null || v === undefined || v === '' ? '-' : v)
  return [
    { label: '检查总次数', value: fmt(s.totalCount), color: '#409eff' },
    { label: '平均分', value: fmt(s.avgScore), color: '#722ed1' },
    { label: '优秀(≥90)', value: fmt(s.excellentCount), color: '#52c41a' },
    { label: '不合格(<60)', value: fmt(s.badCount), color: '#f5222d' }
  ]
})

const buildingChartOption = computed(() => {
  const names = buildingStats.value.map(i => i.buildingName)
  const scores = buildingStats.value.map(i => Number(i.avgScore) || 0)
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 30, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: names, axisLabel: { rotate: names.length > 6 ? 30 : 0 } },
    yAxis: { type: 'value', name: '平均分', min: 0, max: 100 },
    series: [
      {
        name: '平均分',
        type: 'bar',
        data: scores,
        barMaxWidth: 40,
        itemStyle: { color: '#52c41a', borderRadius: [4, 4, 0, 0] },
        label: { show: true, position: 'top' }
      }
    ]
  }
})

function scoreTag(score) {
  return score >= 90 ? 'success' : score >= 60 ? 'warning' : 'danger'
}

function buildParams() {
  const p = cleanParams(query)
  if (dateRange.value && dateRange.value.length === 2) {
    p.startDate = dateRange.value[0]
    p.endDate = dateRange.value[1]
  }
  return p
}

async function fetchBuildings() {
  try {
    rooms.value = toArray(await request.get('/rooms/all'))
    buildings.value = [...new Map(rooms.value.map(room => [room.buildingId, room])).values()]
  } catch {
    buildings.value = []
    rooms.value = []
  }
}

function handleBuildingChange() {
  if (query.roomId) {
    const room = rooms.value.find(r => r.id === query.roomId)
    if (room && room.buildingId !== query.buildingId) {
      query.roomId = ''
    }
  }
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/healths', method: 'get', params: buildParams() })
    list.value = toArray(data)
    total.value = (data && !Array.isArray(data) && data.total) || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function fetchStats() {
  try {
    const data = await request({ url: '/healths/stats', method: 'get', params: buildParams() })
    stats.value = data
    buildingStats.value = (data && data.buildingStats) || []
  } catch (e) {
    stats.value = null
    buildingStats.value = []
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
  if (roleId.value !== 1) fetchStats()
}

function handleReset() {
  Object.assign(query, { pageNum: 1, buildingId: '', roomId: '', startDate: '', endDate: '' })
  dateRange.value = []
  fetchList()
  if (roleId.value !== 1) fetchStats()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

onMounted(() => {
  if (roleId.value !== 1) fetchBuildings()
  fetchList()
  if (roleId.value !== 1) fetchStats()
})
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
