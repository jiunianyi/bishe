<template>
  <div class="page-container">
    <el-card shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="楼栋">
          <el-select v-model="query.buildingId" placeholder="全部楼栋" clearable style="width: 160px">
            <el-option v-for="b in buildings" :key="b.buildingId" :label="b.buildingName" :value="b.buildingId" />
          </el-select>
        </el-form-item>
        <el-form-item label="房号">
          <el-input v-model.trim="query.roomNo" placeholder="房号模糊查询" clearable style="width: 140px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="楼层">
          <el-input-number v-model="query.floor" :min="1" :max="30" controls-position="right" placeholder="楼层" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="primary" icon="Plus" @click="openAdd">新增宿舍</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="roomId" label="ID" width="70" />
        <el-table-column prop="buildingName" label="楼栋" min-width="110" />
        <el-table-column prop="roomNo" label="房号" min-width="100" />
        <el-table-column prop="floor" label="楼层" width="80" />
        <el-table-column label="床位" width="130">
          <template #default="scope">{{ scope.row.usedBeds }} / {{ scope.row.bedCount }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openEdit(scope.row)">编辑</el-button>
            <el-button type="danger" link @click="remove(scope.row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.roomId ? '编辑宿舍' : '新增宿舍'" width="440px" append-to-body @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属楼栋" prop="buildingId">
          <el-select v-model="form.buildingId" placeholder="请选择楼栋" style="width: 100%">
            <el-option v-for="b in buildings" :key="b.buildingId" :label="b.buildingName" :value="b.buildingId" />
          </el-select>
        </el-form-item>
        <el-form-item label="房号" prop="roomNo">
          <el-input v-model.trim="form.roomNo" placeholder="如：101" />
        </el-form-item>
        <el-form-item label="楼层" prop="floor">
          <el-input-number v-model="form.floor" :min="1" :max="30" />
        </el-form-item>
        <el-form-item label="床位数" prop="bedCount">
          <el-input-number v-model="form.bedCount" :min="1" :max="12" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model.trim="form.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { toArray, cleanParams } from '@/utils/dict'

const buildings = ref([])
const query = reactive({ pageNum: 1, pageSize: 10, buildingId: '', roomNo: '', floor: null })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ roomId: null, buildingId: '', roomNo: '', floor: 1, bedCount: 4, remark: '' })
const rules = {
  buildingId: [{ required: true, message: '请选择楼栋', trigger: 'change' }],
  roomNo: [{ required: true, message: '请输入房号', trigger: 'blur' }],
  bedCount: [{ required: true, message: '请输入床位数', trigger: 'blur' }]
}

async function fetchBuildings() {
  try {
    const data = await request({ url: '/buildings/options', method: 'get' })
    buildings.value = toArray(data)
  } catch (e) {
    buildings.value = []
  }
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/rooms', method: 'get', params: cleanParams(query) })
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
  Object.assign(query, { pageNum: 1, buildingId: '', roomNo: '', floor: null })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function openAdd() {
  Object.assign(form, { roomId: null, buildingId: '', roomNo: '', floor: 1, bedCount: 4, remark: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    roomId: row.roomId,
    buildingId: row.buildingId,
    roomNo: row.roomNo,
    floor: row.floor,
    bedCount: row.bedCount,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

function resetForm() {
  if (formRef.value) formRef.value.clearValidate()
}

async function save() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const body = {
      buildingId: form.buildingId,
      roomNo: form.roomNo,
      floor: form.floor,
      bedCount: form.bedCount,
      remark: form.remark
    }
    if (form.roomId) {
      await request({ url: '/rooms/' + form.roomId, method: 'put', data: body })
      ElMessage.success('修改成功')
    } else {
      await request({ url: '/rooms', method: 'post', data: body })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function remove(row) {
  ElMessageBox.confirm('确定删除宿舍「' + row.buildingName + ' ' + row.roomNo + '」吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/rooms/' + row.roomId, method: 'delete' })
        ElMessage.success('删除成功')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

onMounted(() => {
  fetchBuildings()
  fetchList()
})
</script>
