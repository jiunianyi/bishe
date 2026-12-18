<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="roleId" label="ID" width="70" />
        <el-table-column prop="roleName" label="角色名称" min-width="120" />
        <el-table-column prop="roleKey" label="角色标识" min-width="120" />
        <el-table-column label="已授权菜单" width="130">
          <template #default="{ row }">
            <el-tag :type="row.permissions.length ? 'primary' : 'info'">
              {{ row.permissions.length }} / {{ row.assignableMenus.length }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="openEdit(scope.row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="'编辑角色：' + form.roleName" width="520px" append-to-body>
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色名称">
          <el-input v-model.trim="form.roleName" placeholder="角色名称" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model.trim="form.remark" placeholder="备注" />
        </el-form-item>
        <el-form-item label="菜单权限">
          <div class="hint">
            仅列出适用于该身份的菜单。取消勾选后，页面与对应接口将同时停用。
            <span v-if="form.roleId === 5">为避免无法再次授权，管理员保留角色管理。</span>
          </div>
          <div class="perm-tree-box">
            <el-tree
              ref="permTreeRef"
              :key="editVersion"
              :data="menuTree"
              show-checkbox
              node-key="key"
              default-expand-all
              :props="{ label: 'title', children: 'children' }"
              :default-checked-keys="checkedKeys"
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { toArray } from '@/utils/dict'
import { getMenuTree } from '@/utils/menu'
import { refreshAccess } from '@/router'

const list = ref([])
const loading = ref(false)
const editVersion = ref(0)
const menuTree = computed(() => {
  const tree = getMenuTree(form.assignableMenus)
  for (const group of tree) {
    for (const child of group.children || []) {
      if (child.key === 'system:role' && form.roleId === 5) child.disabled = true
    }
  }
  return tree
})
const dialogVisible = ref(false)
const saving = ref(false)
const permTreeRef = ref(null)
const checkedKeys = ref([])
const form = reactive({ roleId: null, roleName: '', roleKey: '', assignableMenus: [], remark: '' })

async function fetchList() {
  loading.value = true
  try {
    const data = await request({ url: '/roles', method: 'get' })
    list.value = toArray(data)
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function openEdit(row) {
  Object.assign(form, {
    roleId: row.roleId,
    roleName: row.roleName,
    roleKey: row.roleKey,
    assignableMenus: row.assignableMenus,
    remark: row.remark || ''
  })
  checkedKeys.value = [...row.permissions]
  editVersion.value++
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  const tree = permTreeRef.value
  const keys = tree.getCheckedKeys(true)
  if (form.roleId === 5 && !keys.includes('system:role')) keys.push('system:role')
  try {
    await request({
      url: '/roles/' + form.roleId,
      method: 'put',
      data: {
        roleName: form.roleName,
        perms: keys.join(','),
        remark: form.remark
      }
    })
    ElMessage.success('角色权限已更新')
    dialogVisible.value = false
    await Promise.all([fetchList(), refreshAccess(true)])
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped>
.hint { color: var(--el-text-color-secondary); font-size: 12px; line-height: 1.6; margin-bottom: 8px; }
.perm-tree-box {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 8px;
  max-height: 320px;
  overflow-y: auto;
  width: 100%;
}
</style>
