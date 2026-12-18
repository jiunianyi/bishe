<template>
  <el-container class="layout">
    <!-- 侧边栏 -->
    <el-aside :width="collapsed ? '64px' : '210px'" class="layout-aside">
      <div class="logo-box" @click="router.push(store.landingPath)">
        <span v-if="!collapsed" class="logo-text">宿舍管理系统</span>
        <span v-else class="logo-text-mini">宿</span>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="route.path"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          background-color="#001529"
          text-color="rgba(255,255,255,0.72)"
          active-text-color="#ffffff"
          class="layout-menu"
        >
          <template v-for="menu in menus" :key="menu.key">
            <el-sub-menu v-if="menu.children && menu.children.length" :index="menu.key">
              <template #title>
                <el-icon><component :is="menu.icon" /></el-icon>
                <span>{{ menu.title }}</span>
              </template>
              <el-menu-item
                v-for="child in menu.children"
                :key="child.key"
                :index="child.path"
              >
                <el-icon v-if="child.icon"><component :is="child.icon" /></el-icon>
                <template #title>{{ child.title }}</template>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="menu.path">
              <el-icon><component :is="menu.icon" /></el-icon>
              <template #title>{{ menu.title }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container>
      <!-- 头部 -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="collapsed = !collapsed">
            <Expand v-if="collapsed" />
            <Fold v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item
              v-for="(item, index) in breadcrumb"
              :key="index"
            >
              <span
                v-if="index < breadcrumb.length - 1 && item.path && item.path !== route.path"
                class="breadcrumb-link"
                @click="router.push(item.path)"
              >{{ item.title }}</span>
              <span v-else>{{ item.title }}</span>
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <Inbox :key="[store.user?.userId, store.roleId, store.user?.buildingId, store.user?.classScope, ...store.permissions].join('|')" />
          <MenuSearch v-if="menus.length" />
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <el-icon><UserFilled /></el-icon>
              {{ store.realName }}（{{ store.roleName }}）
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password" :icon="Key">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="layout-main">
        <router-view v-if="route.name === 'NoAccess' || store.can(menuKey(route.path))"
          :key="[route.query.task, store.roleId, store.user?.buildingId, store.user?.classScope, ...store.permissions].join('|')" />
      </el-main>
    </el-container>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="pwdVisible" title="修改密码" width="420px" append-to-body>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model.trim="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model.trim="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model.trim="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取 消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="submitPassword">确 定</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import Inbox from '@/components/Inbox.vue'
import MenuSearch from '@/components/MenuSearch.vue'
import { ref, reactive, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Fold, Expand, UserFilled, ArrowDown, Key, SwitchButton } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { refreshAccess } from '@/router'
import { useUserStore } from '@/store'
import { menuKey, getBreadcrumb } from '@/utils/menu'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const narrow = window.matchMedia('(max-width: 740px)')
const collapsed = ref(narrow.matches)
watch(() => route.fullPath, () => { if (narrow.matches) collapsed.value = true })
function resizeSidebar() { collapsed.value = narrow.matches }
onMounted(() => narrow.addEventListener('change', resizeSidebar))
onUnmounted(() => narrow.removeEventListener('change', resizeSidebar))
const pwdVisible = ref(false)
const pwdLoading = ref(false)
const pwdFormRef = ref(null)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const menus = computed(() => store.menus)
const breadcrumb = computed(() => getBreadcrumb(route.path, menus.value))

let timer
function syncAccess() {
  if (!document.hidden) refreshAccess().catch(() => {})
}
onMounted(() => {
  window.addEventListener('focus', syncAccess)
  document.addEventListener('visibilitychange', syncAccess)
  timer = window.setInterval(syncAccess, 15000)
})
onUnmounted(() => {
  window.removeEventListener('focus', syncAccess)
  document.removeEventListener('visibilitychange', syncAccess)
  window.clearInterval(timer)
})

const pwdRules = computed(() => {
  const checkConfirm = (rule, value, callback) => {
    if (value !== pwdForm.newPassword) {
      callback(new Error('两次输入的密码不一致'))
    } else {
      callback()
    }
  }
  return {
    oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
    newPassword: [
      { required: true, message: '请输入新密码', trigger: 'blur' },
      { min: 6, max: 20, message: '长度 6-20 位', trigger: 'blur' }
    ],
    confirmPassword: [
      { required: true, message: '请再次输入新密码', trigger: 'blur' },
      { validator: checkConfirm, trigger: 'blur' }
    ]
  }
})

function handleCommand(command) {
  if (command === 'password') {
    Object.assign(pwdForm, { oldPassword: '', newPassword: '', confirmPassword: '' })
    pwdVisible.value = true
  } else if (command === 'logout') {
    logout()
  }
}

function logout() {
  ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      store.logout()
      ElMessage.success('已退出登录')
      router.replace('/login')
    })
    .catch(() => {})
}

async function submitPassword() {
  const valid = await pwdFormRef.value.validate().catch(() => false)
  if (!valid) return
  pwdLoading.value = true
  try {
    await request({
      url: '/auth/password',
      method: 'put',
      data: {
        oldPassword: pwdForm.oldPassword,
        newPassword: pwdForm.newPassword
      }
    })
    ElMessage.success('密码修改成功')
    pwdVisible.value = false
  } catch (e) {
    // 拦截器已提示
  } finally {
    pwdLoading.value = false
  }
}
</script>

<style scoped>
.layout {
  height: 100%;
}

.layout-aside {
  background-color: #001529;
  transition: width 0.2s;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.logo-box {
  height: 56px;
  line-height: 56px;
  text-align: center;
  color: #fff;
  cursor: pointer;
  background-color: #002140;
  white-space: nowrap;
  overflow: hidden;
}

.logo-text {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 2px;
}

.logo-text-mini {
  font-size: 18px;
  font-weight: 600;
}

.menu-scroll {
  flex: 1;
}

.layout-menu {
  border-right: none;
}

.layout-menu:not(.el-menu--collapse) {
  width: 210px;
}

.layout-header {
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  z-index: 10;
}

.header-right { display: flex; align-items: center; }
@media (max-width: 740px) {
  .layout .layout-header { padding: 0 10px; }
  .header-left .el-breadcrumb { display: none; }
  .header-right .user-info { font-size: 12px; }
  .layout-aside { position: absolute; inset: 0 auto 0 0; z-index: 11; }
  .layout-aside + .el-container { margin-left: 64px; }
  .layout-aside:has(.layout-menu:not(.el-menu--collapse)) + .el-container .collapse-btn { margin-left: 142px; }
}
.header-left {
  display: flex;
  align-items: center;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  margin-right: 16px;
  color: #606266;
}

.breadcrumb-link {
  color: #409eff;
  cursor: pointer;
}

.user-info {
  cursor: pointer;
  color: #303133;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.user-info .el-icon {
  color: #409eff;
}

.layout-main {
  padding: 0;
  background: #f0f2f5;
  overflow-y: auto;
}
</style>
