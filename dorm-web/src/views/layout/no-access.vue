<template>
  <el-card shadow="never">
    <el-empty description="当前角色尚未分配菜单，请联系管理员授权。">
      <el-button type="primary" icon="Refresh" :loading="loading" @click="reload">刷新权限</el-button>
    </el-empty>
  </el-card>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { refreshAccess } from '@/router'

const loading = ref(false)
async function reload() {
  loading.value = true
  try {
    await refreshAccess(true)
  } catch {
    ElMessage.error('无法刷新权限，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>
