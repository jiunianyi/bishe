<template>
  <div class="page-container">
    <el-card shadow="never" class="card-gap">
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="学号">
          <el-input v-model.trim="query.studentNo" placeholder="学号" clearable style="width: 150px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model.trim="query.name" placeholder="姓名" clearable style="width: 130px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="班级">
          <el-input v-model.trim="query.className" placeholder="班级" clearable style="width: 150px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="只看未入住">
          <el-checkbox v-model="onlyNoRoom" @change="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="primary" icon="Plus" @click="openAdd">新增学生</el-button>
        <StudentExcel :filters="buildParams()" @imported="reloadStudents" />
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="studentId" label="ID" width="70" />
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column label="性别" width="70">
          <template #default="scope">{{ genderMap[scope.row.gender] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="className" label="班级" min-width="120" />
        <el-table-column label="宿舍" min-width="130">
          <template #default="scope">
            <span v-if="scope.row.roomNo">{{ scope.row.buildingName }} {{ scope.row.roomNo }} · {{ scope.row.bedNo }} 号床{{ scope.row.bedConfirmed ? '' : '（待核实）' }}</span>
            <el-tag v-else type="info">未入住</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkinTime" label="入住时间" min-width="160" />
        <el-table-column label="账号" width="90">
          <template #default="scope">
            <el-tag v-if="scope.row.userId" type="success">已开通</el-tag>
            <el-tag v-else type="warning">未开通</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">{{ userStatusMap[scope.row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openEdit(scope.row)">编辑</el-button>
            <el-button v-if="!scope.row.userId" type="primary" link @click="openAccount(scope.row)">开通账号</el-button>
            <el-button v-if="store.roleId === 5" type="danger" link @click="remove(scope.row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.studentId ? '编辑学生' : '新增学生'" width="440px" append-to-body @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model.trim="form.studentNo" placeholder="学号（唯一）" :disabled="!!form.studentId" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model.trim="form.name" placeholder="姓名" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="form.gender">
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="班级" prop="className">
          <el-select v-model="form.className" filterable placeholder="请选择班级" style="width: 100%">
            <el-option v-for="name in classes" :key="name" :value="name" :label="name" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!form.studentId && store.roleId === 5" label="登录账号">
          <span class="text-muted">自动开通，账号为学号，初始密码为 123456</span>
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
import StudentExcel from '@/components/StudentExcel.vue'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { GENDER_MAP, USER_STATUS_MAP, toArray, cleanParams } from '@/utils/dict'

import { useUserStore } from '@/store'

const store = useUserStore()
const classes = ref([])
const genderMap = GENDER_MAP
const userStatusMap = USER_STATUS_MAP

const query = reactive({ pageNum: 1, pageSize: 10, studentNo: '', name: '', className: '' })
const onlyNoRoom = ref(false)
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ studentId: null, studentNo: '', name: '', gender: 1, className: '' })
const rules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  className: [{ required: true, message: '请选择班级', trigger: 'change' }]
}

function buildParams() {
  const p = cleanParams(query)
  if (onlyNoRoom.value) p.onlyNoRoom = true
  return p
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/students', method: 'get', params: buildParams() })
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
  Object.assign(query, { pageNum: 1, studentNo: '', name: '', className: '' })
  onlyNoRoom.value = false
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function openAdd() {
  Object.assign(form, { studentId: null, studentNo: '', name: '', gender: 1, className: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    studentId: row.studentId,
    studentNo: row.studentNo,
    name: row.name,
    gender: row.gender,
    className: row.className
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
    if (form.studentId) {
      await request({
        url: '/students/' + form.studentId,
        method: 'put',
        data: { name: form.name, gender: form.gender, className: form.className }
      })
      ElMessage.success('修改成功')
    } else {
      await request({
        url: '/students',
        method: 'post',
        data: { studentNo: form.studentNo, name: form.name, gender: form.gender, className: form.className }
      })
      ElMessage.success(store.roleId === 5 ? '学生已新增，已开通学号登录' : '新增成功')
    }
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function openAccount(row) {
  ElMessageBox.confirm('为「' + row.name + '」开通登录账号？账号=' + row.studentNo + '，初始密码 123456。', '开通账号', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/students/' + row.studentId + '/open-account', method: 'post' })
        ElMessage.success('账号开通成功，初始密码为 123456')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

function remove(row) {
  ElMessageBox.confirm('确定删除学生「' + row.name + '」吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/students/' + row.studentId, method: 'delete' })
        ElMessage.success('删除成功')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

function reloadStudents() {
  handleSearch()
  request.get('/students/classes').then(data => { classes.value = data }).catch(() => {})
}
onMounted(reloadStudents)
</script>
