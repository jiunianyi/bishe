<template>
  <div class="page-container">
    <!-- 搜索栏 -->
    <el-card shadow="never" class="card-gap">
      <el-radio-group v-model="query.roleId" class="role-tabs" aria-label="按角色筛选" @change="changeRole">
        <el-radio-button value="">全部角色</el-radio-button>
        <el-radio-button v-for="r in roleOptions" :key="r.value" :value="r.value">{{ r.label }}</el-radio-button>
      </el-radio-group>
      <el-form inline class="filter-bar" @submit.prevent>
        <el-form-item label="账号">
          <el-input v-model.trim="query.username" placeholder="账号模糊查询" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model.trim="query.realName" placeholder="姓名模糊查询" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item v-if="query.roleId === 1" label="班级">
          <el-select v-model="query.className" placeholder="全部班级" clearable filterable style="width: 170px" @change="handleSearch">
            <el-option v-for="name in classes" :key="name" :label="name" :value="name" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="primary" icon="Plus" @click="openAdd">新增用户</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="userId" label="ID" width="70" />
        <el-table-column prop="username" label="账号" min-width="120" />
        <el-table-column prop="realName" label="姓名" min-width="100" />
        <el-table-column label="角色" width="100">
          <template #default="scope">{{ roleMap[scope.row.roleId] || scope.row.roleName || '-' }}</template>
        </el-table-column>
        <el-table-column label="负责楼栋" min-width="110">
          <template #default="scope">{{ scope.row.buildingName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column v-if="query.roleId === '' || query.roleId === 1 || query.roleId === 3"
          :label="query.roleId === 3 ? '管辖班级' : '班级'" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ (row.roleId === 1 ? row.className : row.classScope) || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="scope">
            <el-switch
              :model-value="scope.row.status"
              :active-value="1"
              :inactive-value="0"
              @change="val => toggleStatus(scope.row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openEdit(scope.row)">编辑</el-button>
            <el-button type="primary" link @click="resetPassword(scope.row)">重置密码</el-button>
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="480px" append-to-body @closed="resetForm">
      <el-form ref="userFormRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item v-if="!form.userId" label="账号" prop="username">
          <el-input v-model.trim="form.username" placeholder="登录账号（学生账号=学号）" />
        </el-form-item>
        <el-form-item v-if="!form.userId" label="密码" prop="password">
          <el-input v-model.trim="form.password" placeholder="初始密码" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model.trim="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="角色" prop="roleId">
          <el-select v-model="form.roleId" placeholder="请选择角色" style="width: 100%">
            <el-option v-for="r in roleOptions" :key="r.value" :label="r.label" :value="r.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.roleId === 2" label="负责楼栋" prop="buildingId">
          <el-select v-model="form.buildingId" placeholder="请选择负责楼栋" style="width: 100%">
            <el-option v-for="b in buildings" :key="b.buildingId" :label="b.buildingName" :value="b.buildingId" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model.trim="form.phone" placeholder="手机号" />
        </el-form-item>
        <el-form-item v-if="form.roleId === 3" label="管辖班级">
          <el-input v-model.trim="form.classScope" type="textarea" :rows="2" placeholder="辅导员管辖班级，多个班级用英文逗号分隔，如：计科2101,计科2102" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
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
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { ROLE_MAP, ROLE_OPTIONS, cleanParams, toArray } from '@/utils/dict'

const classes = ref([])
const roleMap = ROLE_MAP
const roleOptions = ROLE_OPTIONS

const query = reactive({ pageNum: 1, pageSize: 10, username: '', realName: '', roleId: '', className: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const userFormRef = ref(null)
const buildings = ref([])
const form = reactive({ userId: null, username: '', password: '', realName: '', roleId: 1, phone: '', classScope: '', buildingId: null, status: 1 })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleId: [{ required: true, message: '请选择角色', trigger: 'change' }],
  buildingId: [{
    validator: (rule, value, callback) => {
      if (form.roleId === 2 && !value) callback(new Error('请选择负责楼栋'))
      else callback()
    },
    trigger: 'change'
  }]
}

const dialogTitle = computed(() => (form.userId ? '编辑用户' : '新增用户'))

// 角色切换：非宿管时清空负责楼栋
watch(() => form.roleId, roleId => {
  if (roleId !== 2) form.buildingId = null
})

async function fetchBuildings() {
  try {
    const data = await request({ url: '/buildings/options', method: 'get' })
    buildings.value = Array.isArray(data) ? data : (data && data.list) || []
  } catch (e) {
    buildings.value = []
  }
}

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/users', method: 'get', params: cleanParams(query) })
    list.value = toArray(data)
    total.value = (data && !Array.isArray(data) && data.total) || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function changeRole() {
  query.className = ''
  handleSearch()
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  Object.assign(query, { pageNum: 1, username: '', realName: '', roleId: '', className: '' })
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function openAdd() {
  Object.assign(form, { userId: null, username: '', password: '123456', realName: '', roleId: query.roleId || 1, phone: '', classScope: '', buildingId: null, status: 1 })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    userId: row.userId,
    username: row.username,
    password: '',
    realName: row.realName,
    roleId: row.roleId,
    phone: row.phone || '',
    classScope: row.classScope || '',
    buildingId: row.buildingId || null,
    status: row.status
  })
  dialogVisible.value = true
}

function resetForm() {
  if (userFormRef.value) userFormRef.value.clearValidate()
}

async function save() {
  const valid = await userFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (form.userId) {
      const data = {
        realName: form.realName,
        roleId: form.roleId,
        phone: form.phone,
        classScope: form.roleId === 3 ? form.classScope : '',
        status: form.status
      }
      if (form.roleId === 2) data.buildingId = form.buildingId
      await request({
        url: '/users/' + form.userId,
        method: 'put',
        data
      })
      ElMessage.success('修改成功')
    } else {
      const data = {
        username: form.username,
        password: form.password,
        realName: form.realName,
        roleId: form.roleId,
        phone: form.phone,
        classScope: form.roleId === 3 ? form.classScope : '',
        status: form.status
      }
      if (form.roleId === 2) data.buildingId = form.buildingId
      await request({
        url: '/users',
        method: 'post',
        data
      })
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

function toggleStatus(row, val) {
  ElMessageBox.confirm('确定将用户「' + row.realName + '」' + (val === 1 ? '开通' : '禁用') + '吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({
          url: '/users/' + row.userId,
          method: 'put',
          data: {
            realName: row.realName,
            roleId: row.roleId,
            phone: row.phone || '',
            classScope: row.classScope || '',
            buildingId: row.buildingId || null,
            status: val
          }
        })
        ElMessage.success('操作成功')
        fetchList()
      } catch (e) {
        // 拦截器已提示，刷新恢复开关状态
        fetchList()
      }
    })
    .catch(() => {
      fetchList()
    })
}

function resetPassword(row) {
  ElMessageBox.confirm('确定将用户「' + row.realName + '」的密码重置为 123456 吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/users/' + row.userId + '/reset-password', method: 'put' })
        ElMessage.success('重置成功，新密码为 123456')
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

function remove(row) {
  ElMessageBox.confirm('确定删除用户「' + row.realName + '」吗？删除后不可恢复。', '提示', { type: 'warning' })
    .then(async () => {
      try {
        await request({ url: '/users/' + row.userId, method: 'delete' })
        ElMessage.success('删除成功')
        fetchList()
      } catch (e) {
        // 拦截器已提示
      }
    })
    .catch(() => {})
}

onMounted(() => {
  fetchList()
  fetchBuildings()
  request.get('/students/classes').then(data => { classes.value = data }).catch(() => {})
})
</script>

<style scoped>
.role-tabs { margin-bottom: 18px; row-gap: 6px; }
</style>
