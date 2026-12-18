<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>已入住学生（共 {{ list.length }} 人）</span>
          <el-button type="primary" link icon="Refresh" @click="fetchList">刷新</el-button>
        </div>
      </template>
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column label="性别" width="70">
          <template #default="scope">{{ genderMap[scope.row.gender] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column label="宿舍" min-width="130">
          <template #default="scope">{{ scope.row.buildingName }} {{ scope.row.roomNo }} · {{ scope.row.bedNo }} 号床{{ scope.row.bedConfirmed ? '' : '（待核实）' }}</template>
        </el-table-column>
        <el-table-column prop="checkinTime" label="入住时间" min-width="160" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="scope">
            <el-button type="danger" link @click="checkout(scope.row)">退宿</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { GENDER_MAP, fetchAllPages } from '@/utils/dict'

const list = ref([])
const loading = ref(false)
const genderMap = GENDER_MAP

async function fetchList() {
  loading.value = true
  try {
    const all = await fetchAllPages(params => request({ url: '/students/checkout-candidates', method: 'get', params }), 100)
    list.value = all.filter(s => s.roomId)
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function checkout(row) {
  ElMessageBox.confirm(
    '确定为学生「' + row.name + '」办理退宿吗？退宿后将释放 ' + row.buildingName + ' ' + row.roomNo + ' 的床位。',
    '退宿确认',
    { type: 'warning', confirmButtonText: '确定退宿', confirmButtonClass: 'el-button--danger' }
  )
    .then(async () => {
      try {
        await request({ url: '/stay/checkout', method: 'post', data: { studentId: row.studentId } })
        ElMessage.success('退宿办理成功')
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
