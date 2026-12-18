<template>
  <div class="page-container">
    <!-- 搜索与操作 -->
    <el-card shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="状态">
          <el-select v-model="query.status" @change="handleSearch" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="success" icon="Plus" style="margin-left: auto" @click="openSubmit">提交报修</el-button>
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
        <el-table-column prop="description" label="故障描述" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="95">
          <template #default="scope">
            <span :class="['repair-tag', repairStatusClass(scope.row.status)]">{{ repairStatusText(scope.row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="报修时间" min-width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openDetail(scope.row)">详情</el-button>
            <el-button v-if="scope.row.status === 3" type="primary" link @click="accept(scope.row)">验收</el-button>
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

    <!-- 提交报修弹窗 -->
    <el-dialog v-model="submitVisible" title="提交报修" width="520px" append-to-body @closed="resetForm">
      <el-form ref="submitFormRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="宿舍">
          <el-input :model-value="myRoomText" disabled placeholder="未入住宿舍" />
        </el-form-item>
        <el-form-item label="故障类型" prop="faultType">
          <el-select v-model="form.faultType" placeholder="请选择故障类型" style="width: 100%">
            <el-option v-for="t in faultTypes" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述" prop="description">
          <el-input v-model.trim="form.description" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请写明故障位置、现象和发生时间，例如洗手池水龙头从昨晚开始漏水" />
        </el-form-item>
        <el-form-item label="故障图片">
          <el-upload
            action="/api/upload/image"
            name="file"
            :headers="uploadHeaders"
            :show-file-list="false"
            :before-upload="beforeUpload"
            :on-success="onUploadSuccess"
            :on-error="onUploadError"
            accept="image/*"
          >
            <img v-if="preview" :src="preview" class="upload-img">
            <el-icon v-else class="upload-plus"><Plus /></el-icon>
          </el-upload>
          <div class="text-muted" style="font-size: 12px">支持 jpg/png/gif/webp，大小不超过 5MB（可选）</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交报修</el-button>
      </template>
    </el-dialog>

    <!-- 验收确认 -->
    <el-dialog v-model="acceptVisible" title="验收工单" width="420px" append-to-body>
      <el-alert title="确认维修已完成且验收通过吗？验收后工单状态变为「已完成」。" type="success" :closable="false" show-icon />
      <template #footer>
        <el-button @click="acceptVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAccept">确认验收</el-button>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <RepairDetail v-model:visible="detailVisible" :order-id="currentOrderId" />
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'
import RepairDetail from '@/components/RepairDetail.vue'
import { useUserStore } from '@/store'
import {
  REPAIR_STATUS_OPTIONS,
  REPAIR_STATUS_MAP,
  repairStatusClass,
  FAULT_TYPES,
  toArray,
  cleanParams
} from '@/utils/dict'

const store = useUserStore()

const task = useRoute().query.task
const query = reactive({ pageNum: 1, pageSize: 10, status: task === 'accept' ? 3 : '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusOptions = REPAIR_STATUS_OPTIONS
const faultTypes = FAULT_TYPES
const submitVisible = ref(false)
const saving = ref(false)
const myRoom = ref(null)
const submitFormRef = ref(null)
const form = reactive({ faultType: '', description: '', image: '' })
const rules = {
  faultType: [{ required: true, message: '请选择故障类型', trigger: 'change' }],
  description: [{ required: true, message: '请填写故障描述', trigger: 'blur' }]
}
const acceptVisible = ref(false)
const acceptRow = ref(null)
const detailVisible = ref(false)
const currentOrderId = ref(null)

const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + store.token }))
const myRoomText = computed(() => {
  if (!myRoom.value) return ''
  return myRoom.value.buildingName + ' ' + myRoom.value.roomNo
})

function repairStatusText(status) {
  return REPAIR_STATUS_MAP[status] || '-'
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/repairs/my', method: 'get', params: cleanParams(query) })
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
  Object.assign(query, { pageNum: 1, status: '' })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function openSubmit() {
  Object.assign(form, { faultType: '', description: '', image: '' })
  myRoom.value = null
  submitVisible.value = true
  try {
    myRoom.value = await request.get('/stay/repair-room')
    if (!myRoom.value) {
      ElMessage.warning('您尚未入住宿舍，无法提交报修')
    }
  } catch (e) {
    // 拦截器已提示
  }
}

const preview = ref('')
function clearPreview() {
  if (preview.value) URL.revokeObjectURL(preview.value)
  preview.value = ''
}
onUnmounted(clearPreview)

function resetForm() {
  clearPreview()
  if (submitFormRef.value) submitFormRef.value.clearValidate()
}

function beforeUpload(file) {
  const isImage = /^image\//.test(file.type)
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (file.size / 1024 / 1024 > 5) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

function onUploadSuccess(response, file) {
  if (!submitVisible.value) return
  if (response && response.code === 200 && response.data && response.data.url) {
    clearPreview()
    preview.value = URL.createObjectURL(file.raw)
    form.image = response.data.url
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error((response && response.msg) || '上传失败')
  }
}

function onUploadError() {
  ElMessage.error('图片上传失败')
}

async function submit() {
  const valid = await submitFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (!myRoom.value) {
    ElMessage.warning('您尚未入住宿舍，无法提交报修')
    return
  }
  saving.value = true
  try {
    await request({
      url: '/repairs',
      method: 'post',
      data: {
        faultType: form.faultType,
        description: form.description,
        image: form.image
      }
    })
    ElMessage.success('报修提交成功，等待审核')
    submitVisible.value = false
    handleSearch()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function accept(row) {
  acceptRow.value = row
  acceptVisible.value = true
}

async function submitAccept() {
  saving.value = true
  try {
    await request({ url: '/repairs/' + acceptRow.value.orderId + '/accept', method: 'put' })
    ElMessage.success('验收通过，工单已完成')
    acceptVisible.value = false
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function openDetail(row) {
  currentOrderId.value = row.orderId
  detailVisible.value = true
}

onMounted(() => {
  fetchList()
  if (task === 'new') openSubmit()
})
</script>

<style scoped>
.upload-img {
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 6px;
  display: block;
}
.upload-plus {
  font-size: 26px;
  color: #8c939d;
  width: 120px;
  height: 120px;
  line-height: 120px;
  text-align: center;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  display: block;
}
.upload-plus:hover {
  border-color: #409eff;
  color: #409eff;
}
</style>
