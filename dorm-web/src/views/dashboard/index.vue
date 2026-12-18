<template>
  <div class="page-container">
    <WorkQueue />
    <!-- 统计卡片 -->
    <el-row v-if="store.can('stats')" :gutter="16">
      <el-col
        v-for="card in cards"
        :key="card.label"
        :xs="12" :sm="8" :md="6" :lg="4" :xl="3"
      >
        <el-card shadow="hover" class="card-gap">
          <div class="stat-card">
            <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card v-if="store.can('repair:worker')" shadow="never" class="card-gap">
      <template #header>
        <div class="card-header">
          <span>派给我的最近工单</span>
          <el-button type="primary" link @click="router.push('/repair/worker')">查看全部</el-button>
        </div>
      </template>
      <el-table :data="myOrders" v-loading="listLoading">
        <el-table-column prop="orderNo" label="工单编号" min-width="180" />
        <el-table-column label="宿舍" min-width="120">
          <template #default="scope">{{ scope.row.buildingName }} {{ scope.row.roomNo }}</template>
        </el-table-column>
        <el-table-column prop="faultType" label="故障类型" min-width="110" />
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <span :class="['repair-tag', repairStatusClass(scope.row.status)]">{{ repairStatusText(scope.row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="报修时间" min-width="160" />
      </el-table>
    </el-card>

    <!-- 图表区（宿管/辅导员/管理员） -->
    <el-row v-else-if="store.can('stats')" :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>楼栋入住率</span></div>
          </template>
          <MyChart :option="occupancyOption" height="300px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>报修类型分布</span></div>
          </template>
          <MyChart :option="repairTypeOption" height="300px" />
        </el-card>
      </el-col>
      <el-col :span="24">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>近 6 个月卫生评分趋势</span></div>
          </template>
          <MyChart :option="healthTrendOption" height="280px" />
        </el-card>
      </el-col>
    </el-row>
    <el-card v-else-if="!store.can('stay:class') && !store.can('repair:list')" shadow="never">
      <template #header>欢迎，{{ store.realName }}</template>
      <el-button v-for="item in shortcuts" :key="item.path" plain type="primary"
        :icon="item.icon" @click="router.push(item.path)">{{ item.title }}</el-button>
      <el-empty v-if="!shortcuts.length" description="暂无其他已授权功能" />
    </el-card>
  </div>
</template>

<script setup>
import WorkQueue from '@/components/WorkQueue.vue'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import MyChart from '@/components/Chart.vue'
import { REPAIR_STATUS_MAP, repairStatusClass, toArray } from '@/utils/dict'
import { useUserStore } from '@/store'

const router = useRouter()
const store = useUserStore()

const overview = ref(null)
const occupancy = ref([])
const repairType = ref([])
const healthTrend = ref([])
const myOrders = ref([])
const listLoading = ref(false)

const shortcuts = computed(() => store.menus.flatMap(item => item.children || [item])
  .filter(item => item.key !== 'dashboard'))

const cards = computed(() => {
  const o = overview.value || {}
  const fmt = v => (v === null || v === undefined || v === '' ? '-' : v)
  return [
    { label: '楼栋数量', value: fmt(o.buildingCount), color: '#409eff' },
    { label: '宿舍数量', value: fmt(o.roomCount), color: '#722ed1' },
    { label: '学生总数', value: fmt(o.studentCount), color: '#13c2c2' },
    { label: '已入住人数', value: fmt(o.occupiedCount), color: '#2f54eb' },
    { label: '报修工单数', value: fmt(o.repairTotal), color: '#fa8c16' },
    { label: '待处理报修', value: fmt(o.repairPending), color: '#f5222d' },
    { label: '卫生平均分', value: fmt(o.healthAvg), color: '#52c41a' },
    { label: '公告数量', value: fmt(o.noticeCount), color: '#eb2f96' }
  ]
})

const occupancyOption = computed(() => {
  const names = occupancy.value.map(i => i.buildingName)
  const rates = occupancy.value.map(i => Number(i.rate) || 0)
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 30, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: names, axisLabel: { rotate: names.length > 6 ? 30 : 0 } },
    yAxis: { type: 'value', max: 100, name: '%' },
    series: [
      {
        name: '入住率',
        type: 'bar',
        data: rates,
        barMaxWidth: 40,
        itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] },
        label: { show: true, position: 'top', formatter: '{c}%' }
      }
    ]
  }
})

const repairTypeOption = computed(() => {
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        name: '报修类型',
        type: 'pie',
        radius: ['38%', '62%'],
        center: ['50%', '45%'],
        data: repairType.value,
        label: { formatter: '{b}\n{c}' }
      }
    ]
  }
})

const healthTrendOption = computed(() => {
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 30, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: healthTrend.value.map(i => i.month), boundaryGap: false },
    yAxis: { type: 'value', name: '平均分', min: 0, max: 100 },
    series: [
      {
        name: '平均分',
        type: 'line',
        smooth: true,
        data: healthTrend.value.map(i => i.avgScore),
        areaStyle: { opacity: 0.15 },
        itemStyle: { color: '#52c41a' }
      }
    ]
  }
})

function repairStatusText(status) {
  return REPAIR_STATUS_MAP[status] || '-'
}

async function load() {
  if (store.can('repair:worker')) {
    listLoading.value = true
    try {
      const data = await request({
        url: '/repairs/worker',
        method: 'get',
        params: { pageNum: 1, pageSize: 5 },
        silent: true
      })
      myOrders.value = toArray(data)
    } catch (e) {
      myOrders.value = []
    } finally {
      listLoading.value = false
    }
    return
  }
  if (!store.can('stats')) return
  overview.value = await request.get('/stats/overview').catch(() => null)
  const [occ, rt, ht] = await Promise.all([
    request({ url: '/stats/occupancy', method: 'get', silent: true }).catch(() => []),
    request({ url: '/stats/repair-type', method: 'get', silent: true }).catch(() => []),
    request({ url: '/stats/health-trend', method: 'get', silent: true }).catch(() => [])
  ])
  occupancy.value = toArray(occ)
  repairType.value = toArray(rt)
  healthTrend.value = toArray(ht)
}

onMounted(load)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
