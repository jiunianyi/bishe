<template>
  <div class="page-container">
    <!-- 班级统计 -->
    <el-row :gutter="16">
      <el-col :xs="12" :sm="8" :md="6" v-for="card in statCards" :key="card.label">
        <el-card shadow="hover" class="card-gap">
          <div class="stat-card">
            <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 各班住宿统计表 -->
    <el-card shadow="never" class="card-gap">
      <template #header>
        <div class="card-header"><span>班级住宿统计</span></div>
      </template>
      <el-table :data="classStats" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="total" label="总人数" width="100" />
        <el-table-column prop="occupied" label="已入住" width="100" />
        <el-table-column prop="unoccupied" label="未入住" width="100" />
        <el-table-column label="入住率" min-width="200">
          <template #default="scope">
            <el-progress :percentage="scope.row.rate" :stroke-width="14" />
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 学生明细 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header"><span>学生住宿明细</span></div>
      </template>
      <div class="detail-filters">
        <el-select v-model="selectedClass" placeholder="全部班级" clearable style="width: 175px" aria-label="筛选班级">
          <el-option v-for="item in classStats" :key="item.className" :label="item.className" :value="item.className" />
        </el-select>
        <el-input v-model="keyword" placeholder="搜索姓名、学号、楼栋或宿舍号" clearable prefix-icon="Search" style="width: 280px" />
        <el-checkbox v-model="unassigned">只看未入住</el-checkbox>
        <el-button @click="selectedClass = ''; keyword = ''; unassigned = false">重置</el-button>
        <StudentExcel :filters="{ className: selectedClass, keyword, onlyNoRoom: unassigned }" />
        <span class="text-muted">共 {{ filteredList.length }} 人</span>
      </div>
      <el-table :data="filteredList" v-loading="loading" border stripe>
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column label="性别" width="70">
          <template #default="scope">{{ genderMap[scope.row.gender] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column label="宿舍" min-width="130">
          <template #default="scope">
            <span v-if="scope.row.roomNo">{{ scope.row.buildingName }} {{ scope.row.roomNo }} · {{ scope.row.bedNo }} 号床{{ scope.row.bedConfirmed ? '' : '（待核实）' }}</span>
            <el-tag v-else type="info">未入住</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkinTime" label="入住时间" min-width="160" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="scope">
            <el-button
              v-if="scope.row.userId"
              type="primary"
              link
              :loading="resettingId === scope.row.studentId"
              @click="resetPwd(scope.row)"
            >重置密码</el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import StudentExcel from '@/components/StudentExcel.vue'
import { useRoute } from 'vue-router'
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { GENDER_MAP, fetchAllPages } from '@/utils/dict'

const list = ref([])
const unassigned = ref(useRoute().query.task === 'unassigned')
const selectedClass = ref('')
const keyword = ref('')
const filteredList = computed(() => {
  const term = keyword.value.trim().toLowerCase()
  return list.value.filter(s => {
    if (unassigned.value && s.roomId) return false
    if (selectedClass.value && selectedClass.value !== (s.className || '未知班级')) return false
    return !term || [s.name, s.studentNo, s.buildingName, s.roomNo]
      .some(value => String(value ?? '').toLowerCase().includes(term))
  })
})
const loading = ref(false)
const genderMap = GENDER_MAP
const resettingId = ref(null)

const classStats = computed(() => {
  const map = {}
  list.value.forEach(s => {
    const key = s.className || '未知班级'
    if (!map[key]) map[key] = { className: key, total: 0, occupied: 0, unoccupied: 0 }
    map[key].total += 1
    if (s.roomId) map[key].occupied += 1
    else map[key].unoccupied += 1
  })
  return Object.keys(map).map(k => {
    const item = map[k]
    item.rate = item.total ? Math.round((item.occupied / item.total) * 100) : 0
    return item
  })
})

const statCards = computed(() => {
  const occupied = list.value.filter(s => s.roomId).length
  const total = list.value.length
  return [
    { label: '学生总数', value: total, color: '#409eff' },
    { label: '已入住', value: occupied, color: '#52c41a' },
    { label: '未入住', value: total - occupied, color: '#fa8c16' },
    { label: '班级数量', value: classStats.value.length, color: '#722ed1' }
  ]
})

async function fetchList() {
  loading.value = true
  try {
    list.value = await fetchAllPages(params => request({ url: '/students', method: 'get', params }), 100)
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function resetPwd(row) {
  ElMessageBox.confirm('确定将 ' + row.name + ' 的登录密码重置为 123456 吗？', '提示', { type: 'warning' })
    .then(async () => {
      resettingId.value = row.studentId
      try {
        await request({ url: '/users/reset-student-password/' + row.studentId, method: 'put' })
        ElMessage.success('密码已重置为 123456')
      } catch (e) {
        // 拦截器已提示
      } finally {
        resettingId.value = null
      }
    })
    .catch(() => {})
}

onMounted(fetchList)
</script>

<style scoped>
.detail-filters { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 16px; }
</style>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
