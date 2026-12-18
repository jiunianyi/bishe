<template>
  <el-button v-if="store.roleId === 5" icon="Upload" :disabled="busy" @click="open = true">导入学生</el-button>
  <el-button icon="Download" :loading="busy" @click="download('export')">{{ store.roleId === 2 ? '导出本楼住宿' : '导出住宿明细' }}</el-button>
  <el-dialog v-if="store.roleId === 5" v-model="open" title="批量导入学生" width="min(490px, 95%)" append-to-body :close-on-click-modal="false">
    <p>请按模板填写学号、姓名、性别（男或女）、班级。学号请使用文本格式，保留前导零。</p>
    <p>仅新增学生，自动开通学号账号。每次最多 500 行、2 MB。发现重复或错误时整批不导入。</p>
    <el-button type="primary" link icon="Download" :disabled="busy" @click="download('template')">下载 Excel 模板</el-button>
    <input ref="file" hidden type="file" accept=".xlsx" @change="upload" />
    <template #footer>
      <el-button @click="open = false">取消</el-button>
      <el-button type="primary" :loading="busy" @click="file.click()">选择 .xlsx 并导入</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store'
import request from '@/utils/request'
const props = defineProps({ filters: Object })
const emit = defineEmits(['imported'])
const store = useUserStore()
const file = ref(null), busy = ref(false), open = ref(false)
async function download(action) {
  busy.value = true
  try {
    const data = await request.get('/students/excel/' + action, {
      responseType: 'blob', params: action === 'export' ? props.filters : {}, timeout: 60000
    })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(data)
    link.download = action === 'export' ? '住宿明细.xlsx' : '学生导入模板.xlsx'
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 1000)
  } catch { /* 请求拦截器显示错误 */ }
  finally { busy.value = false }
}
async function upload(event) {
  const selected = event.target.files[0]
  event.target.value = ''
  if (!selected) return
  if (!/\.xlsx$/i.test(selected.name) || selected.size > 2097152) return ElMessage.warning('请选择 2 MB 以内的 .xlsx 文件')
  const data = new FormData()
  data.append('file', selected)
  busy.value = true
  try {
    const count = await request.post('/students/excel/import', data, { timeout: 90000 })
    ElMessage.success('已导入 ' + count + ' 名学生并开通账号')
    open.value = false
    emit('imported')
  } catch { /* 请求拦截器显示错误 */ }
  finally { busy.value = false }
}
</script>
