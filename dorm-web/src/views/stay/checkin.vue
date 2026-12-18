<template>
  <div class="page-container" ref="page">
    <el-card shadow="never" class="card-gap">
      <template #header>
        <div class="card-header"><span>入住登记</span></div>
      </template>
      <el-form inline>
        <el-form-item label="选择学生" style="width: 340px">
          <el-select
            v-model="form.studentId"
            placeholder="选择未入住学生"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="s in students"
              :key="s.studentId"
              :value="s.studentId"
              :label="s.name + '（' + s.studentNo + '）' + (s.className ? ' - ' + s.className : '')"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="选择宿舍" style="width: 340px">
          <el-select
            v-model="form.roomId"
            @change="form.bedNo = null"
            placeholder="选择有空床的宿舍"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="r in spareRooms"
              :key="r.id"
              :value="r.id"
              :label="r.fullRoomNo + '（已住 ' + r.usedBeds + '/' + r.bedCount + '）'"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="床号">
          <el-select v-model="form.bedNo" :disabled="!form.roomId" clearable placeholder="自动分配" style="width:140px">
            <el-option v-for="n in available" :key="n" :value="n" :label="n + ' 号床'" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Check" :loading="saving" @click="submit">办理入住</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <RoomBoard v-loading="loading" :rooms="rooms" @refresh="refresh" @choose="choose" />
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>未入住学生列表（共 {{ students.length }} 人）</span>
          <el-button type="primary" link icon="Refresh" @click="refresh">刷新</el-button>
        </div>
      </template>
      <el-table :data="students" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column label="性别" width="70">
          <template #default="scope">{{ genderMap[scope.row.gender] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="pick(scope.row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import RoomBoard from '@/components/RoomBoard.vue'
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { GENDER_MAP, toArray, fetchAllPages } from '@/utils/dict'

const students = ref([])
const rooms = ref([])
const loading = ref(false)
const saving = ref(false)
const form = reactive({ studentId: '', roomId: '', bedNo: null })
const genderMap = GENDER_MAP

const spareRooms = computed(() => rooms.value.filter(r => (r.bedCount || 0) > (r.usedBeds || 0)))

const page = ref(null)
const available = computed(() => {
  const room = spareRooms.value.find(r => r.id === form.roomId)
  if (!room) return []
  return Array.from({ length: room.bedCount }, (_, i) => i + 1).filter(n => !room.beds.some(s => s.bedNo === n))
})
function choose(roomId, bedNo) {
  Object.assign(form, { roomId, bedNo })
  page.value.scrollIntoView({ behavior: 'smooth' })
  ElMessage.success('床位已选，请在上方办理入住')
}
async function refresh() {
  loading.value = true
  try {
    const [studentData, roomData] = await Promise.all([
      fetchAllPages(params => request({ url: '/students/checkin-candidates', method: 'get', params }), 100),
      request({ url: '/rooms/all', method: 'get' }).catch(() => [])
    ])
    students.value = studentData
    rooms.value = toArray(roomData)
    if (!available.value.includes(form.bedNo)) form.bedNo = null
    if (!spareRooms.value.some(r => r.id === form.roomId)) form.roomId = ''
    if (!students.value.some(s => s.studentId === form.studentId)) form.studentId = ''
  } catch (e) {
    students.value = []
  } finally {
    loading.value = false
  }
}

function pick(row) {
  form.studentId = row.studentId
  ElMessage.info('已选择学生「' + row.name + '」，请再选择宿舍')
}

async function submit() {
  if (!form.studentId) {
    ElMessage.warning('请先选择学生')
    return
  }
  if (!form.roomId) {
    ElMessage.warning('请选择宿舍')
    return
  }
  saving.value = true
  try {
    await request({
      url: '/stay/checkin',
      method: 'post',
      data: { ...form }
    })
    ElMessage.success('入住登记成功')
    Object.assign(form, { studentId: '', roomId: '', bedNo: null })
    refresh()
  } catch (e) {
    refresh()
  } finally {
    saving.value = false
  }
}

onMounted(refresh)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
