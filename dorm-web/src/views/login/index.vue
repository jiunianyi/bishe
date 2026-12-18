<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-head">
        <h1 class="login-title">校园宿舍管理系统</h1>
        <p class="login-sub">Campus Dormitory Management System</p>
      </div>
      <el-form ref="loginFormRef" :model="form" :rules="rules" size="default">
        <el-form-item prop="username">
          <el-input
            v-model.trim="form.username"
            :prefix-icon="User"
            placeholder="请输入账号"
            clearable
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model.trim="form.password"
            type="password"
            :prefix-icon="Lock"
            placeholder="请输入密码"
            show-password
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button
          type="primary"
          class="login-btn"
          size="default"
          :loading="loading"
          @click="submit"
        >登 录</el-button>
      </el-form>
      <div class="login-tip">
        种子账号：admin / suguan / fudaoyuan / weixiu / stu20210101，初始密码 123456
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store'

const router = useRouter()
const store = useUserStore()

const loading = ref(false)
const loginFormRef = ref(null)
const form = reactive({
  username: '',
  password: ''
})
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  const valid = await loginFormRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const data = await request({
      url: '/auth/login',
      method: 'post',
      data: form
    })
    store.login({ token: data.token, user: data.user })
    ElMessage.success('登录成功')
    router.replace(store.landingPath)
  } catch (e) {
    // 拦截器已提示错误信息
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-card {
  width: 400px;
  background: #fff;
  border-radius: 10px;
  padding: 40px 36px 28px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.2);
}

.login-head {
  text-align: center;
  margin-bottom: 28px;
}

.login-title {
  margin: 0;
  font-size: 24px;
  color: #303133;
  letter-spacing: 2px;
}

.login-sub {
  margin: 8px 0 0;
  color: #909399;
  font-size: 13px;
}

.login-btn {
  width: 100%;
  margin-top: 4px;
  letter-spacing: 6px;
}

.login-tip {
  margin-top: 18px;
  text-align: center;
  color: #c0c4cc;
  font-size: 12px;
}
</style>
