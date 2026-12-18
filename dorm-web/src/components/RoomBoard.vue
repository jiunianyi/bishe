<template>
  <el-card shadow="never" class="card-gap">
    <template #header>
      <div class="line"><strong>宿舍房态图</strong>
        <el-button link type="primary" icon="Refresh" @click="emit('refresh')">刷新房态</el-button>
      </div>
    </template>
    <div class="filters">
      <el-select v-model="building" clearable placeholder="全部楼栋" style="width:150px" @change="floor = null">
        <el-option v-for="[id, name] in buildings" :key="id" :value="id" :label="name" />
      </el-select>
      <el-select v-model="floor" clearable placeholder="全部楼层" style="width:125px">
        <el-option v-for="f in floors" :key="f" :value="f" :label="f + ' 层'" />
      </el-select>
      <el-input v-model.trim="search" placeholder="搜索宿舍号" clearable style="width:150px" />
      <el-radio-group v-model="status">
        <el-radio-button v-for="s in ['全部','空房','有空床','已满','待核实']" :key="s" :value="s">{{ s }}</el-radio-button>
      </el-radio-group>
    </div>
    <div class="summary">共 {{ filtered.length }} 间 · 剩余 {{ vacancies }} 张床 · 点击房间查看或调整床位</div>
    <div class="scroll">
      <section v-for="[key, group] in groups" :key="key">
        <h4>{{ group[0].buildingName }} · {{ group[0].floor }} 层</h4>
        <div class="grid">
          <button v-for="r in group" :key="r.id" class="room" :class="{ full: !free(r), empty: !r.usedBeds }" @click="show(r)">
            <span class="line"><strong>{{ r.roomNo }}</strong>{{ state(r) }}</span>
            <span class="bar"><i :style="{ width: (100 * r.usedBeds / r.bedCount) + '%' }"></i></span>
            <span class="line">已住 {{ r.usedBeds }}/{{ r.bedCount }}<small>{{ pending(r) ? '待核实' : '空 ' + free(r) }}</small></span>
          </button>
        </div>
      </section>
      <el-empty v-if="!filtered.length" description="没有符合条件的宿舍" />
    </div>
    <el-drawer v-model="open" :title="current?.fullRoomNo + ' · 床位管理'" size="min(440px, 100%)" append-to-body>
      <template v-if="current">
        <el-alert v-if="pending(current)" type="warning" :closable="false" title="待核实床号由系统暂编，请核实后确认或调整。互换将同时确认两张床。" />
        <div v-for="n in current.bedCount" :key="n" class="bed">
          <b>{{ n }} 号床</b>
          <template v-if="byBed[n]">
            <span>{{ byBed[n].name }} · {{ byBed[n].studentNo }}
              <small v-if="!byBed[n].bedConfirmed">待核实</small>
            </span>
            <el-button link type="primary" @click="source = n; target = n">调整 / 核实</el-button>
          </template>
          <template v-else>
            <span>空床</span>
            <el-button link type="success" @click="emit('choose', current.id, n); open = false">选此床入住</el-button>
          </template>
        </div>
        <div v-if="byBed[source]" class="change">
          <p>将 {{ byBed[source].name }}（{{ source }} 号床）安排至</p>
          <el-select v-model="target">
            <el-option v-for="n in current.bedCount" :key="n" :value="n"
              :label="n + ' 号床 · ' + (source === n ? '确认原床位' : byBed[n] ? '与 ' + byBed[n].name + ' 互换' : '空床')" />
          </el-select>
          <el-button type="primary" :loading="saving" @click="save">{{ source === target ? '确认床位' : byBed[target] ? '确认互换' : '确认换床' }}</el-button>
        </div>
      </template>
    </el-drawer>
  </el-card>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const props = defineProps({ rooms: { type: Array, required: true } })
const emit = defineEmits(['choose','refresh'])
const building = ref(null), floor = ref(null), search = ref(''), status = ref('全部')
const open = ref(false), roomId = ref(null), source = ref(null), target = ref(null), saving = ref(false)
const buildings = computed(() => new Map(props.rooms.map(r => [r.buildingId, r.buildingName])))
const inBuilding = computed(() => props.rooms.filter(r => !building.value || r.buildingId === building.value))
const floors = computed(() => [...new Set(inBuilding.value.map(r => r.floor))].sort((a,b) => a-b))
const free = r => r.bedCount - r.usedBeds
const pending = r => r.beds?.some(s => !s.bedConfirmed)
const state = r => !free(r) ? '已满' : r.usedBeds ? '有空床' : '空房'
const filtered = computed(() => inBuilding.value.filter(r =>
  (floor.value == null || r.floor === floor.value) && String(r.roomNo).includes(search.value) &&
  (status.value === '全部' || (status.value === '待核实' ? pending(r) : status.value === '有空床' ? free(r)>0 : state(r) === status.value))))
const vacancies = computed(() => filtered.value.reduce((sum,r) => sum + free(r), 0))
const groups = computed(() => {
  const result = new Map()
  for (const r of filtered.value) {
    const key = r.buildingId + '-' + r.floor
    if (!result.has(key)) result.set(key, [])
    result.get(key).push(r)
  }
  return result
})
const current = computed(() => props.rooms.find(r => r.id === roomId.value))
const byBed = computed(() => Object.fromEntries((current.value?.beds || []).map(s => [s.bedNo,s])))
function show(r) {
  roomId.value = r.id
  source.value = null
  open.value = true
}
async function save() {
  saving.value = true
  try {
    await request.put('/stay/bed', { roomId: roomId.value, studentId: byBed.value[source.value].studentId,
      oldBedNo: source.value, bedNo: target.value, targetStudentId: byBed.value[target.value]?.studentId })
    ElMessage.success('床位已更新')
  } catch { /* 请求拦截器显示错误 */ }
  finally {
    saving.value = false
    source.value = null
    emit('refresh')
  }
}
</script>

<style scoped>
.line,.filters,.bed { display:flex; gap:10px; align-items:center; justify-content:space-between; flex-wrap:wrap }
.filters { justify-content:flex-start }
.summary { font-size:13px; color:var(--el-text-color-secondary); margin:14px 0 4px }
.scroll { max-height:430px; overflow:auto; padding-right:6px }
h4 { margin:16px 0 10px }
.grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(155px,1fr)); gap:12px }
.room { background:#eff6ff; color:#235199; padding:14px; border-radius:10px; border:1px solid transparent; cursor:pointer; text-align:left }
.room:hover,.room:focus-visible { border-color:currentColor }
.room strong { font-size:18px }
.empty { background:#ecfaf4; color:#107355 }
.full { background:#fff1ed; color:#a34224 }
.bar,.bar i { display:block; border-radius:6px; height:5px }
.bar { margin:12px 0; background:#0001 }
.bar i { background:currentColor }
small { font-size:12px; font-weight:600 }
.bed { padding:15px 0; border-bottom:1px solid var(--el-border-color-lighter); font-size:14px }
.bed small { color:#ad5b0b }
.change { position:sticky; bottom:0; background:white; padding:12px 0 }
.change .el-button { margin-top:12px }
</style>
