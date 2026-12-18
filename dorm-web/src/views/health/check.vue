<template>
  <div class="page-container">
    <el-row :gutter="16">
      <!-- 录入表单 -->
      <el-col :xs="24" :md="canRead ? 10 : 24">
        <el-card shadow="never" class="card-gap">
          <template #header>
            <div class="card-header"><span>卫生检查录入</span></div>
          </template>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
            <el-form-item label="检查宿舍" prop="roomId">
              <el-select v-model="form.roomId" placeholder="请选择宿舍" filterable style="width: 100%">
                <el-option v-for="r in rooms" :key="r.id" :value="r.id" :label="r.fullRoomNo" />
              </el-select>
            </el-form-item>

            <el-form-item :label="subItemLabel('clean')">
              <el-slider v-model="form.clean" :max="25" show-input :show-input-controls="false" />
            </el-form-item>
            <el-form-item :label="subItemLabel('bed')">
              <el-slider v-model="form.bed" :max="25" show-input :show-input-controls="false" />
            </el-form-item>
            <el-form-item :label="subItemLabel('goods')">
              <el-slider v-model="form.goods" :max="25" show-input :show-input-controls="false" />
            </el-form-item>
            <el-form-item :label="subItemLabel('balcony')">
              <el-slider v-model="form.balcony" :max="25" show-input :show-input-controls="false" />
            </el-form-item>

            <el-form-item label="合计得分">
              <el-tag :type="totalScore >= 90 ? 'success' : totalScore >= 60 ? 'warning' : 'danger'" size="default">
                {{ totalScore }} 分
              </el-tag>
              <span class="text-muted" style="margin-left: 10px; font-size: 12px">四个分项各 0-25 分，合计 100 分</span>
            </el-form-item>

            <el-form-item label="检查日期">
              <el-date-picker
                v-model="form.checkTime"
                type="datetime"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="选择检查时间"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model.trim="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="检查备注（可选）" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Check" :loading="saving" @click="submit">提交记录</el-button>
              <el-button icon="Refresh" @click="resetForm">重 置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 最近记录 -->
      <el-col v-if="canRead" :xs="24" :md="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>最近检查记录</span>
              <el-button type="primary" link icon="Refresh" @click="fetchRecent">刷新</el-button>
            </div>
          </template>
          <el-table :data="recent" v-loading="recentLoading" border stripe>
            <el-table-column prop="buildingName" label="楼栋" min-width="100" />
            <el-table-column prop="roomNo" label="宿舍" min-width="90" />
            <el-table-column label="得分" width="90">
              <template #default="scope">
                <el-tag :type="scoreTag(scope.row.score)">{{ scope.row.score }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="checkerName" label="检查人" min-width="90" />
            <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
            <el-table-column prop="checkTime" label="检查时间" min-width="160" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { toArray, nowString } from '@/utils/dict'

import { useUserStore } from '@/store'

const store = useUserStore()
const canRead = computed(() => store.can('health:list'))

const SUB_ITEMS = [
  { key: 'clean', label: '地面卫生' },
  { key: 'bed', label: '床铺整理' },
  { key: 'goods', label: '物品摆放' },
  { key: 'balcony', label: '门窗阳台' }
]

const rooms = ref([])
const formRef = ref(null)
const form = reactive({ roomId: '', clean: 20, bed: 20, goods: 20, balcony: 20, checkTime: nowString(), remark: '' })
const rules = {
  roomId: [{ required: true, message: '请选择宿舍', trigger: 'change' }]
}
const saving = ref(false)
const recent = ref([])
const recentLoading = ref(false)

const totalScore = computed(() => form.clean + form.bed + form.goods + form.balcony)

function subItemLabel(key) {
  const item = SUB_ITEMS.find(i => i.key === key)
  return item ? item.label : ''
}

function scoreTag(score) {
  return score >= 90 ? 'success' : score >= 60 ? 'warning' : 'danger'
}

async function fetchRooms() {
  try {
    const data = await request({ url: '/rooms/all', method: 'get' })
    rooms.value = toArray(data)
  } catch (e) {
    rooms.value = []
  }
}

async function fetchRecent() {
  if (!canRead.value) return
  recentLoading.value = true
  try {
    const data = await request({ url: '/healths', method: 'get', params: { pageNum: 1, pageSize: 10 } })
    recent.value = toArray(data)
  } catch (e) {
    recent.value = []
  } finally {
    recentLoading.value = false
  }
}

function resetForm() {
  Object.assign(form, { roomId: '', clean: 20, bed: 20, goods: 20, balcony: 20, checkTime: nowString(), remark: '' })
  if (formRef.value) formRef.value.clearValidate()
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request({
      url: '/healths',
      method: 'post',
      data: {
        roomId: form.roomId,
        score: totalScore.value,
        remark: form.remark,
        checkTime: form.checkTime
      }
    })
    ElMessage.success('卫生记录录入成功')
    resetForm()
    fetchRecent()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  fetchRooms()
  fetchRecent()
})
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
