<template>
  <el-drawer
    v-model="innerVisible"
    title="工单详情"
    size="500px"
    append-to-body
    @closed="reset"
  >
    <div v-loading="loading">
      <section v-if="detail" class="progress">
        <strong>{{ repairStatusText(detail.status) }}</strong>
        <p>{{ nextStep }}</p>
        <el-steps v-if="detail.status !== 5" :active="detail.status === 4 ? 5 : detail.status"
          align-center finish-status="success">
          <el-step v-for="label in ['审核', '派单', '维修', '验收', '完成']" :key="label" :title="label" />
        </el-steps>
      </section>
      <el-descriptions v-if="detail" :column="1" border size="small" class="mb12">
        <el-descriptions-item label="工单编号">{{ detail.orderNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="宿舍">{{ detail.buildingName || '' }} {{ detail.roomNo || '' }}</el-descriptions-item>
        <el-descriptions-item label="故障类型">{{ detail.faultType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="报修人">{{ detail.reporterName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="维修人员">{{ detail.repairUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="故障描述">{{ detail.description || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核备注">{{ detail.auditRemark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="维修结果">{{ detail.repairResult || '-' }}</el-descriptions-item>
        <el-descriptions-item label="耗材记录">{{ detail.material || '-' }}</el-descriptions-item>
        <el-descriptions-item label="报修时间">{{ detail.createTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="派单时间">{{ detail.assignTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="完成时间">{{ detail.finishTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="验收时间">{{ detail.acceptTime || '-' }}</el-descriptions-item>
      </el-descriptions>

      <img v-if="imageUrl" :src="imageUrl" class="detail-img" alt="报修图片">

      <div class="section-title">操作日志</div>
      <el-timeline v-if="logs.length">
        <el-timeline-item
          v-for="log in logs"
          :key="log.logId"
          :timestamp="log.createTime"
          placement="top"
        >
          <div class="log-line">
            <span class="log-operator">{{ log.operatorName || '系统' }}</span>
            <span class="log-action">{{ log.action }}</span>
          </div>
          <div v-if="log.remark" class="log-remark">{{ log.remark }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无日志"></el-empty>
    </div>
  </el-drawer>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import request from '@/utils/request'
import { REPAIR_STATUS_MAP, toArray } from '@/utils/dict'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  orderId: {
    type: [Number, String],
    default: null
  }
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const detail = ref(null)
const logs = ref([])
const nextStep = computed(() => {
  const order = detail.value
  return [
    '等待管理人员审核故障信息。',
    '审核已通过，等待管理人员指派维修人员。',
    '已派给' + (order.repairUserName || '维修人员') + '，等待提交维修结果。',
    '维修已完成。报修人确认故障解决后，请在“我的报修”中验收。',
    '报修人已确认验收，工单已完成。',
    '驳回原因：' + (order.auditRemark || '未填写，请联系宿管了解详情。')
  ][order.status]
})
const imageUrl = ref('')

watch(detail, async (order, previous, onCleanup) => {
  imageUrl.value = ''
  if (!order?.image) return
  let active = true
  onCleanup(() => {
    active = false
    if (imageUrl.value) URL.revokeObjectURL(imageUrl.value)
  })
  const image = await request.get('/repairs/' + order.orderId + '/image', { responseType: 'blob' }).catch(() => null)
  if (image && active) imageUrl.value = URL.createObjectURL(image)
})

const innerVisible = computed({
  get() {
    return props.visible
  },
  set(v) {
    emit('update:visible', v)
  }
})

function repairStatusText(status) {
  return REPAIR_STATUS_MAP[status] || '-'
}

async function fetch() {
  if (!props.orderId) return
  loading.value = true
  detail.value = null
  logs.value = []
  try {
    const data = await request.get('/repairs/' + props.orderId)
    detail.value = data
    logs.value = toArray(data.logs)
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function reset() {
  detail.value = null
  logs.value = []
}

watch(
  () => props.visible,
  val => {
    if (val) fetch()
  }
)
</script>

<style scoped>
.progress { padding: 16px; margin-bottom: 16px; border-radius: 8px; background: #f2f7ff; color: #204879; }
.progress strong { font-size: 17px; }
.progress p { margin: 8px 0 14px; line-height: 1.6; overflow-wrap: anywhere; }
.progress :deep(.el-step__title) { font-size: 13px; line-height: 26px; }
.log-line {
  font-size: 13px;
}
.log-operator {
  font-weight: 600;
  margin-right: 8px;
}
.log-action {
  color: #409eff;
}
.log-remark {
  color: #909399;
  font-size: 12px;
  margin-top: 4px;
}
</style>
