<template>
  <div class="page-container">
    <!-- 调宿申请表单 -->
    <el-card shadow="never" class="card-gap">
      <template #header>
        <div class="card-header"><span>调宿申请</span></div>
      </template>
      <el-form ref="applyFormRef" :model="form" :rules="rules" label-width="100px" style="max-width: 560px">
        <el-form-item label="目标宿舍" prop="targetRoomId">
          <el-select v-model="form.targetRoomId" placeholder="请选择有空床的目标宿舍" filterable style="width: 100%">
            <el-option
              v-for="r in spareRooms"
              :key="r.id"
              :value="r.id"
              :label="r.fullRoomNo + '（剩余 ' + (r.bedCount - r.usedBeds) + ' 床）'"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="调宿原因" prop="reason">
          <el-input v-model.trim="form.reason" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="请填写调宿原因" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submit">提交申请</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 我的申请记录 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header"><span>我的申请记录</span></div>
      </template>
      <el-table :data="applies" border stripe v-loading="loading">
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
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { APPLY_TYPE_MAP, APPLY_STATUS_MAP, toArray } from '@/utils/dict'

const rooms = ref([])
const applies = ref([])
const loading = ref(false)
const saving = ref(false)
const applyFormRef = ref(null)
const form = reactive({ targetRoomId: '', reason: '' })
const rules = {
  targetRoomId: [{ required: true, message: '请选择目标宿舍', trigger: 'change' }],
  reason: [{ required: true, message: '请填写调宿原因', trigger: 'blur' }]
}
const applyTypeMap = APPLY_TYPE_MAP
const applyStatusMap = APPLY_STATUS_MAP

const spareRooms = computed(() => rooms.value.filter(r => (r.bedCount || 0) > (r.usedBeds || 0)))

async function fetchRooms() {
  try {
    const data = await request({ url: '/rooms/available', method: 'get' })
    rooms.value = toArray(data)
  } catch (e) {
    rooms.value = []
  }
}

async function fetchApplies() {
  loading.value = true
  try {
    const data = await request({ url: '/stay/my-applies', method: 'get' })
    applies.value = toArray(data)
  } catch (e) {
    applies.value = []
  } finally {
    loading.value = false
  }
}

function applyStatusTag(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger' }[status] || 'info'
}

async function submit() {
  const valid = await applyFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request({
      url: '/stay/apply',
      method: 'post',
      data: { type: 1, targetRoomId: form.targetRoomId, reason: form.reason }
    })
    ElMessage.success('调宿申请已提交，等待宿管审核')
    Object.assign(form, { targetRoomId: '', reason: '' })
    fetchApplies()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  fetchRooms()
  fetchApplies()
})
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
