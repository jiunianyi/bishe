<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model.trim="query.buildingName"
          placeholder="楼栋名称模糊查询"
          clearable
          style="width: 220px"
          class="mr8"
          @keyup.enter="fetchList"
          @clear="fetchList"
        />
        <el-button type="primary" icon="Search" @click="fetchList">查询</el-button>
        <el-button type="success" icon="Plus" @click="openAdd" style="margin-left: auto">新增楼栋</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="buildingId" label="ID" width="70" />
        <el-table-column prop="buildingName" label="楼栋名称" min-width="130" />
        <el-table-column prop="buildingCode" label="楼栋编号" min-width="120" />
        <el-table-column prop="floorCount" label="楼层数" width="90" />
        <el-table-column prop="roomCount" label="宿舍数" width="90" />
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openEdit(scope.row)">编辑</el-button>
            <el-button type="danger" link @click="remove(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.buildingId ? '编辑楼栋' : '新增楼栋'" width="440px" append-to-body @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="楼栋名称" prop="buildingName">
          <el-input v-model.trim="form.buildingName" placeholder="如：1号楼" />
        </el-form-item>
        <el-form-item label="楼栋编号" prop="buildingCode">
          <el-input v-model.trim="form.buildingCode" placeholder="如：B01（唯一）" />
        </el-form-item>
        <el-form-item label="楼层数" prop="floorCount">
          <el-input-number v-model="form.floorCount" :min="1" :max="30" />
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
import { toArray } from '@/utils/dict'

const query = reactive({ buildingName: '' })
const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ buildingId: null, buildingName: '', buildingCode: '', floorCount: 6, remark: '' })
const rules = {
  buildingName: [{ required: true, message: '请输入楼栋名称', trigger: 'blur' }],
  buildingCode: [{ required: true, message: '请输入楼栋编号', trigger: 'blur' }],
  floorCount: [{ required: true, message: '请输入楼层数', trigger: 'blur' }]
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({
      url: '/buildings',
      method: 'get',
      params: query.buildingName ? { buildingName: query.buildingName } : {}
    })
    list.value = toArray(data)
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { buildingId: null, buildingName: '', buildingCode: '', floorCount: 6, remark: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    buildingId: row.buildingId,
    buildingName: row.buildingName,
    buildingCode: row.buildingCode,
    floorCount: row.floorCount,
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
      buildingName: form.buildingName,
      buildingCode: form.buildingCode,
      floorCount: form.floorCount,
      remark: form.remark
    }
    if (form.buildingId) {
      await request({ url: '/buildings/' + form.buildingId, method: 'put', data: body })
      ElMessage.success('修改成功')
    } else {
      await request({ url: '/buildings', method: 'post', data: body })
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
  ElMessageBox.confirm('确定删除楼栋「' + row.buildingName + '」吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/buildings/' + row.buildingId, method: 'delete' })
        ElMessage.success('删除成功')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

onMounted(fetchList)
</script>
