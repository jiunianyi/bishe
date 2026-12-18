<template>
  <div class="page-container">
    <!-- 处理时效卡片 -->
    <el-row :gutter="16">
      <el-col :xs="12" :sm="8" :md="6" v-for="card in effCards" :key="card.label">
        <el-card shadow="hover" class="card-gap">
          <div class="stat-card">
            <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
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
            <div class="card-header"><span>班级住宿分布</span></div>
          </template>
          <MyChart :option="classOption" height="300px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>报修类型占比</span></div>
          </template>
          <MyChart :option="repairTypeOption" height="300px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>工单状态分布</span></div>
          </template>
          <MyChart :option="repairStatusOption" height="300px" />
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
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'
import MyChart from '@/components/Chart.vue'
import { toArray } from '@/utils/dict'

function pieOption(data, name) {
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        name,
        type: 'pie',
        radius: ['38%', '62%'],
        center: ['50%', '45%'],
        data,
        label: { formatter: '{b}\n{c}' }
      }
    ]
  }
}

const occupancy = ref([])
const classDist = ref([])
const repairType = ref([])
const repairStatus = ref([])
const healthTrend = ref([])
const efficiency = ref(null)

const effCards = computed(() => {
  const e = efficiency.value || {}
  const fmt = v => (v === null || v === undefined || v === '' ? '-' : v)
  return [
    { label: '工单总数', value: fmt(e.repairTotal), color: '#409eff' },
    { label: '已完成工单', value: fmt(e.completedCount), color: '#52c41a' },
    { label: '完成率', value: e.finishRate === null || e.finishRate === undefined ? '-' : e.finishRate + '%', color: '#722ed1' },
    { label: '平均处理时长', value: e.avgHandleHours === null || e.avgHandleHours === undefined ? '-' : e.avgHandleHours + ' h', color: '#fa8c16' }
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

const classOption = computed(() => pieOption(classDist.value, '班级分布'))
const repairTypeOption = computed(() => pieOption(repairType.value, '报修类型'))
const repairStatusOption = computed(() => pieOption(repairStatus.value, '工单状态'))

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

async function load() {
  const [occ, cls, rt, rs, ht, eff] = await Promise.all([
    request({ url: '/stats/occupancy', method: 'get' }).catch(() => []),
    request({ url: '/stats/class-distribution', method: 'get' }).catch(() => []),
    request({ url: '/stats/repair-type', method: 'get' }).catch(() => []),
    request({ url: '/stats/repair-status', method: 'get' }).catch(() => []),
    request({ url: '/stats/health-trend', method: 'get' }).catch(() => []),
    request({ url: '/stats/repair-efficiency', method: 'get' }).catch(() => null)
  ])
  occupancy.value = toArray(occ)
  classDist.value = toArray(cls)
  repairType.value = toArray(rt)
  repairStatus.value = toArray(rs)
  healthTrend.value = toArray(ht)
  efficiency.value = eff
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
