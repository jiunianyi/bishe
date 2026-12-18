<template>
  <div class="page-container">
    <!-- 住宿信息卡片 -->
    <el-card shadow="never" class="card-gap" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>我的住宿信息</span>
          <el-button
            v-if="student && student.roomId"
            type="danger"
            size="small"
            icon="Promotion"
            @click="openCheckout"
          >申请退宿</el-button>
        </div>
      </template>

      <template v-if="student">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="姓名">{{ student.name || '-' }}</el-descriptions-item>
          <el-descriptions-item label="学号">{{ student.studentNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="班级">{{ student.className || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="room" label="宿舍">
            <template v-if="student.roomId">{{ room.buildingName }} {{ room.roomNo }}</template>
            <el-tag v-else type="info">未入住</el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="room && student.roomId" label="床位情况">{{ room.usedBeds }} / {{ room.bedCount }}</el-descriptions-item>
          <el-descriptions-item v-if="room && student.roomId" label="所在楼层">{{ room.floor }} 层</el-descriptions-item>
          <el-descriptions-item v-if="student.roomId" label="我的床位">{{ student.bedNo }} 号床{{ student.bedConfirmed ? '' : '（待核实）' }}</el-descriptions-item>
          <el-descriptions-item label="入住时间">{{ student.checkinTime || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="student.roomId" class="section-title">室友列表</div>
        <el-table v-if="student.roomId" :data="roommates" border stripe>
          <el-table-column type="index" label="#" width="60" />
          <el-table-column prop="name" label="姓名" min-width="110" />
          <el-table-column prop="studentNo" label="学号" min-width="140" />
          <el-table-column prop="className" label="班级" min-width="140" />
        </el-table>
        <el-empty v-else description="尚未入住宿舍"></el-empty>
      </template>
    </el-card>

    <!-- 我的申请记录 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header"><span>我的申请记录</span></div>
      </template>
      <el-table :data="applies" border stripe>
        <el-table-column label="类型" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.type === 1 ? 'primary' : 'danger'">{{ applyTypeMap[scope.row.type] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="目标宿舍" min-width="140">
          <template #default="scope">
            <span v-if="scope.row.type === 1">{{ scope.row.buildingName || '' }} {{ scope.row.targetRoomNo || '-' }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="申请原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="scope">
            <el-tag :type="applyStatusTag(scope.row.status)">{{ applyStatusMap[scope.row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditRemark" label="审核备注" min-width="150" show-overflow-tooltip />
        <el-table-column prop="createTime" label="申请时间" min-width="160" />
      </el-table>
      <el-empty v-if="!applies.length" description="暂无申请记录"></el-empty>
    </el-card>

    <!-- 退宿申请弹窗 -->
    <el-dialog v-model="checkoutVisible" title="申请退宿" width="440px" append-to-body>
      <el-alert
        title="退宿申请提交后需宿管审核，审核通过后床位将被释放。"
        type="warning"
        :closable="false"
        show-icon
        class="mb12"
      />
      <el-form ref="checkoutFormRef" :model="checkoutForm" :rules="checkoutRules" label-width="90px">
        <el-form-item label="退宿原因" prop="reason">
          <el-input v-model.trim="checkoutForm.reason" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="请填写退宿原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkoutVisible = false">取 消</el-button>
        <el-button type="danger" :loading="saving" @click="submitCheckout">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { APPLY_TYPE_MAP, APPLY_STATUS_MAP, toArray } from '@/utils/dict'

const loading = ref(false)
const student = ref(null)
const room = ref(null)
const roommates = ref([])
const applies = ref([])
const checkoutVisible = ref(false)
const saving = ref(false)
const checkoutFormRef = ref(null)
const checkoutForm = reactive({ reason: '' })
const checkoutRules = {
  reason: [{ required: true, message: '请填写退宿原因', trigger: 'blur' }]
}
const applyTypeMap = APPLY_TYPE_MAP
const applyStatusMap = APPLY_STATUS_MAP

async function fetch() {
  loading.value = true
  try {
    const [mine, appliesData] = await Promise.all([
      request({ url: '/stay/my', method: 'get' }).catch(() => null),
      request({ url: '/stay/my-applies', method: 'get' }).catch(() => [])
    ])
    student.value = (mine && mine.student) || null
    room.value = (mine && mine.room) || null
    roommates.value = (mine && mine.roommates) || []
    applies.value = toArray(appliesData)
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function applyStatusTag(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger' }[status] || 'info'
}

function openCheckout() {
  checkoutForm.reason = ''
  checkoutVisible.value = true
}

async function submitCheckout() {
  const valid = await checkoutFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request({
      url: '/stay/apply',
      method: 'post',
      data: { type: 2, reason: checkoutForm.reason }
    })
    ElMessage.success('退宿申请已提交，等待宿管审核')
    checkoutVisible.value = false
    fetch()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(fetch)
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
