<template>
  <div class="page admin-coupons">
    <div class="page-header">
      <div>
        <div class="eyebrow">PROMOTIONS</div>
        <h1 class="page-title">优惠券管理</h1>
        <p class="page-subtitle">设计满减与折扣活动，让每一杯咖啡都多一点惊喜。</p>
      </div>
      <el-button type="primary" size="large" round @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新增优惠券
      </el-button>
    </div>

    <div class="summary-strip">
      <div class="summary-item">
        <span class="summary-icon"><el-icon><Ticket /></el-icon></span>
        <div><strong class="num">{{ total }}</strong><span>优惠券总数</span></div>
      </div>
      <div class="summary-item">
        <span class="summary-icon soft-gold"><el-icon><Present /></el-icon></span>
        <div><strong class="num">{{ activeOnPage }}</strong><span>本页启用中</span></div>
      </div>
      <div class="summary-item">
        <span class="summary-icon soft-sage"><el-icon><CircleCheck /></el-icon></span>
        <div><strong class="num">{{ receivedOnPage }}</strong><span>本页已领取</span></div>
      </div>
      <div class="summary-tip">已领取的优惠券在有效期内可正常使用；停用仅影响后续领取与核销。</div>
    </div>

    <div v-if="loading && coupons.length === 0" class="coupon-grid">
      <div v-for="n in 3" :key="n" class="panel ticket-skeleton"><div class="skeleton" style="height: 146px"></div></div>
    </div>

    <div v-else-if="!loading && coupons.length === 0" class="panel empty-box">
      <div class="empty-icon"><el-icon><Ticket /></el-icon></div>
      <p class="empty-title">还没有优惠券</p>
      <p class="empty-desc">创建满减券或折扣券，开启你的第一场优惠活动。</p>
      <el-button type="primary" round @click="openCreate">新增优惠券</el-button>
    </div>

    <template v-else>
      <div class="coupon-grid" v-loading="loading && coupons.length > 0" element-loading-background="rgba(250,247,243,.8)">
        <article v-for="row in coupons" :key="row.id" class="ticket" :class="{ off: row.status !== 1 }">
          <div class="ticket-stub" :class="row.type === 'DISCOUNT' ? 'stub-discount' : 'stub-reduce'">
            <div class="stub-type"><el-icon><component :is="row.type === 'DISCOUNT' ? 'Present' : 'Coin'" /></el-icon>{{ row.type === 'DISCOUNT' ? '折扣券' : '满减券' }}</div>
            <div class="stub-value num">{{ valueText(row) }}</div>
            <div class="stub-cond">{{ thresholdText(row) }}</div>
            <i class="stub-punch top"></i><i class="stub-punch bottom"></i>
          </div>
          <div class="ticket-body">
            <div class="ticket-head">
              <h3>{{ row.name }}</h3>
              <div class="ticket-actions">
                <el-switch :model-value="row.status === 1" :loading="togglingId === row.id" @change="(val) => toggleStatus(row, val)" />
                <el-button circle size="small" plain @click="openEdit(row)" title="编辑优惠券"><el-icon><EditPen /></el-icon></el-button>
              </div>
            </div>
            <div class="ticket-meta">
              <span class="meta-line"><el-icon><Timer /></el-icon><span>{{ formatRange(row) }}</span></span>
            </div>
            <div class="ticket-stats">
              <span>已领取 <b class="num">{{ row.receivedCount || 0 }}</b></span>
              <span>发行总量 <b class="num">{{ Number(row.totalCount) === 0 ? '不限量' : row.totalCount }}</b></span>
              <span class="state" :class="row.status === 1 ? 'on' : 'off'">{{ row.status === 1 ? '启用中' : '已停用' }}</span>
            </div>
            <div v-if="Number(row.totalCount) > 0" class="stock-bar">
              <span class="stock-fill" :style="{ width: stockPercent(row) + '%' }"></span>
            </div>
          </div>
        </article>
      </div>
      <div v-if="total > pageSize" class="table-footer">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="onPageChange" />
      </div>
    </template>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑优惠券' : '新增优惠券'" width="600px" align-center destroy-on-close @closed="onDialogClosed">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="coupon-form">
        <el-form-item label="优惠券名称" prop="name">
          <el-input v-model="form.name" maxlength="50" show-word-limit placeholder="例如：周末满减券" />
        </el-form-item>
        <el-form-item label="优惠类型" prop="type">
          <div class="type-cards">
            <button type="button" class="type-card" :class="{ active: form.type === 'FULL_REDUCE' }" @click="chooseType('FULL_REDUCE')">
              <span class="type-icon"><el-icon><Coin /></el-icon></span>
              <span class="type-text"><strong>满减券</strong><small>达到门槛立减固定金额</small></span>
              <el-icon v-if="form.type === 'FULL_REDUCE'" class="type-check"><CircleCheck /></el-icon>
            </button>
            <button type="button" class="type-card" :class="{ active: form.type === 'DISCOUNT' }" @click="chooseType('DISCOUNT')">
              <span class="type-icon"><el-icon><Present /></el-icon></span>
              <span class="type-text"><strong>折扣券</strong><small>达到门槛后按折扣计价</small></span>
              <el-icon v-if="form.type === 'DISCOUNT'" class="type-check"><CircleCheck /></el-icon>
            </button>
          </div>
        </el-form-item>
        <div class="form-grid">
          <el-form-item :label="form.type === 'DISCOUNT' ? '折扣值' : '减免金额（元）'" prop="discountValue">
            <el-input-number v-model="form.discountValue" :min="form.type === 'DISCOUNT' ? 0.01 : 0.01" :max="form.type === 'DISCOUNT' ? 0.99 : 99999" :precision="2" :step="form.type === 'DISCOUNT' ? 0.05 : 1" controls-position="right" style="width: 100%" />
            <div class="field-tip">{{ form.type === 'DISCOUNT' ? '例如填 0.8 表示八折（0.01 - 0.99）' : '订单达到使用门槛后直接减免的金额' }}</div>
          </el-form-item>
          <el-form-item label="使用门槛（元）" prop="threshold">
            <el-input-number v-model="form.threshold" :min="0" :max="99999" :precision="2" :step="5" controls-position="right" style="width: 100%" />
            <div class="field-tip">订单商品金额达到该金额才可使用；填 0 表示无门槛</div>
          </el-form-item>
          <el-form-item label="发行总量（张）" prop="totalCount">
            <el-input-number v-model="form.totalCount" :min="0" :max="999999" :step="50" controls-position="right" style="width: 100%" />
            <div class="field-tip">填 0 表示不限量；编辑时不能少于已领取数量</div>
          </el-form-item>
          <el-form-item label="启用状态" prop="status">
            <div class="switch-row"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /><span>{{ form.status === 1 ? '保存后立即生效' : '保存为停用状态' }}</span></div>
          </el-form-item>
          <el-form-item label="生效时间" prop="startTime">
            <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择生效时间" :clearable="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="失效时间" prop="endTime">
            <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择失效时间" :clearable="false" style="width: 100%" />
          </el-form-item>
        </div>
        <div class="form-preview">
          <span class="preview-label">优惠预览</span>
          <span class="preview-chip num">{{ valueText(form) }}</span>
          <span class="preview-text">{{ previewText }}</span>
        </div>
      </el-form>
      <template #footer>
        <el-button round @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" round :loading="saving" @click="submit">{{ form.id ? '保存修改' : '创建优惠券' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Ticket, Present, Coin, EditPen, Timer, CircleCheck } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, localDateString } from '@/utils/helpers'

const coupons = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 9
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const togglingId = ref(null)
const formRef = ref(null)

const activeOnPage = computed(() => coupons.value.filter(c => c.status === 1).length)
const receivedOnPage = computed(() => coupons.value.reduce((sum, c) => sum + (Number(c.receivedCount) || 0), 0))

function dateAfterDays(days) {
  const d = new Date()
  d.setDate(d.getDate() + days)
  return localDateString(d)
}

// 日期控件与后端使用的时间格式不同：控件为“YYYY-MM-DD HH:mm:ss”，后端 LocalDateTime 为 ISO 格式。
function toPickerTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

function toApiTime(value) {
  if (!value) return value
  return String(value).replace(' ', 'T')
}

const emptyForm = () => ({
  id: null, name: '', type: 'FULL_REDUCE', threshold: 20, discountValue: 5, totalCount: 100,
  startTime: `${localDateString()} 00:00:00`, endTime: `${dateAfterDays(30)} 23:59:59`, status: 1
})
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入优惠券名称', trigger: 'blur' }, { max: 50, message: '名称最多 50 个字符', trigger: 'blur' }],
  type: [{ required: true, message: '请选择优惠类型', trigger: 'change' }],
  discountValue: [
    { required: true, message: '请输入优惠值', trigger: 'change' },
    { validator: (rule, value, callback) => {
      const v = Number(value)
      if (form.type === 'DISCOUNT') {
        if (!(v > 0 && v < 1)) callback(new Error('折扣券优惠值需在 0-1 之间，如 0.8 表示八折'))
        else callback()
      } else if (form.type === 'FULL_REDUCE') {
        if (!(v > 0)) callback(new Error('减免金额必须大于 0 元'))
        else if (Number(form.threshold) > 0 && v > Number(form.threshold)) callback(new Error('减免金额不能大于使用门槛'))
        else callback()
      } else callback(new Error('不支持的优惠类型'))
    }, trigger: 'change' }
  ],
  threshold: [
    { required: true, message: '请输入使用门槛', trigger: 'change' },
    { validator: (rule, value, callback) => {
      const v = Number(value)
      if (v < 0) callback(new Error('使用门槛不能小于 0 元'))
      else if (form.type === 'FULL_REDUCE' && v <= 0) callback(new Error('满减券请设置大于 0 的使用门槛'))
      else callback()
    }, trigger: 'change' }
  ],
  totalCount: [
    { required: true, message: '请输入发行总量', trigger: 'change' },
    { validator: (rule, value, callback) => {
      const v = Number(value)
      if (!(v >= 0)) callback(new Error('发行总量不能小于 0'))
      else if (form.id && v > 0 && v < Number(editReceived.value)) callback(new Error(`发行总量不能小于已领取数量 ${editReceived.value} 张`))
      else callback()
    }, trigger: 'change' }
  ],
  startTime: [{ required: true, message: '请选择生效时间', trigger: 'change' }],
  endTime: [
    { required: true, message: '请选择失效时间', trigger: 'change' },
    { validator: (rule, value, callback) => { if (!value || !form.startTime) callback(); else if (new Date(String(value).replace(/-/g, '/')).getTime() <= new Date(String(form.startTime).replace(/-/g, '/')).getTime()) callback(new Error('失效时间必须晚于生效时间')); else callback() }, trigger: 'change' }
  ]
}
const editReceived = ref(0)

const previewText = computed(() => {
  const t = Number(form.threshold) > 0 ? `订单满 ¥${formatMoney(form.threshold)} 可用` : '无门槛使用'
  if (form.type === 'DISCOUNT') return `${t}，${valueText(form)}，最高按折扣计价`
  return `${t}，直接立减 ${valueText(form)}`
})

function discountLabel(v) {
  const n = Number(v)
  if (!Number.isFinite(n)) return '—'
  return `${Number((n * 10).toFixed(1))} 折`
}
function valueText(c) {
  if (!c) return '—'
  if (c.type === 'DISCOUNT') return discountLabel(c.discountValue)
  return `¥${formatMoney(Number(c.discountValue) || 0)}`
}
function thresholdText(c) {
  const t = Number(c.threshold) || 0
  return t > 0 ? `满 ¥${formatMoney(t)} 可用` : '无门槛'
}
function stockPercent(row) {
  const totalCount = Number(row.totalCount) || 0
  if (totalCount <= 0) return 0
  return Math.min(100, Math.round(((Number(row.receivedCount) || 0) / totalCount) * 100))
}
function fmtDate(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}
function formatRange(row) {
  return `${fmtDate(row.startTime)} 至 ${fmtDate(row.endTime)}`
}

async function loadData() {
  loading.value = true
  try {
    const data = await request.get('/coupons/page', { params: { pageNum: pageNum.value, pageSize } })
    coupons.value = data.records || []
    total.value = data.total || 0
    if (coupons.value.length === 0 && pageNum.value > 1 && total.value > 0) {
      pageNum.value = Math.max(1, pageNum.value - 1)
      return loadData()
    }
  } finally {
    loading.value = false
  }
}
function onPageChange(p) { pageNum.value = p; loadData() }

function openCreate() {
  editReceived.value = 0
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}
function openEdit(row) {
  editReceived.value = Number(row.receivedCount) || 0
  Object.assign(form, {
    id: row.id, name: row.name, type: row.type, threshold: Number(row.threshold), discountValue: Number(row.discountValue),
    totalCount: Number(row.totalCount), startTime: toPickerTime(row.startTime), endTime: toPickerTime(row.endTime), status: row.status
  })
  dialogVisible.value = true
}
function chooseType(type) {
  if (form.type === type) return
  form.type = type
  form.discountValue = type === 'DISCOUNT' ? 0.8 : 5
  if (type === 'FULL_REDUCE' && Number(form.threshold) < 5) form.threshold = 20
  formRef.value?.clearValidate?.(['discountValue', 'threshold', 'type'])
}
function onDialogClosed() {
  formRef.value?.clearValidate?.()
}

async function submit() {
  if (saving.value) return
  try { await formRef.value.validate() } catch (e) { return }
  saving.value = true
  try {
    const payload = {
      id: form.id || undefined, name: form.name.trim(), type: form.type, threshold: form.threshold,
      discountValue: form.discountValue, totalCount: form.totalCount, startTime: toApiTime(form.startTime), endTime: toApiTime(form.endTime), status: form.status
    }
    await request.post('/coupons/save', payload)
    ElMessage.success(form.id ? '优惠券已更新' : '优惠券已创建')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, val) {
  const next = val ? 1 : 0
  if (next === 0) {
    try {
      await ElMessageBox.confirm(`停用「${row.name}」后，顾客将无法领取或使用该优惠券，确定继续吗？`, '停用优惠券', {
        confirmButtonText: '确定停用', cancelButtonText: '取消', type: 'warning'
      })
    } catch (e) { return }
  }
  togglingId.value = row.id
  try {
    await request.put(`/coupons/${row.id}/status/${next}`)
    ElMessage.success(next === 1 ? '优惠券已启用' : '优惠券已停用')
    await loadData()
  } finally {
    togglingId.value = null
  }
}

onMounted(loadData)
</script>

<style scoped>
.admin-coupons { max-width: 1320px; }
.summary-strip { display: flex; align-items: center; flex-wrap: wrap; gap: 26px; padding: 15px 20px; margin-bottom: 18px; border-radius: var(--radius-lg); background: var(--white); border: 1px solid var(--line-soft); box-shadow: var(--shadow-sm); }
.summary-item { display: flex; align-items: center; gap: 11px; }
.summary-icon { width: 40px; height: 40px; display: grid; place-items: center; border-radius: 12px; background: var(--cream-100); color: var(--coffee-700); font-size: 19px; }
.summary-icon.soft-gold { background: #fbf0dc; color: var(--caramel-600); }
.summary-icon.soft-sage { background: #edf5ee; color: var(--success); }
.summary-item div { display: flex; flex-direction: column; }
.summary-item strong { font-size: 22px; line-height: 1.1; color: var(--coffee-900); font-weight: 700; }
.summary-item div span { font-size: 11px; color: var(--muted); margin-top: 3px; }
.summary-tip { margin-left: auto; font-size: 11px; color: var(--muted); line-height: 1.6; max-width: 330px; text-align: right; }

.coupon-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; align-items: stretch; }
.ticket-skeleton { padding: 8px; overflow: hidden; }
.ticket { display: flex; min-height: 168px; border-radius: 18px; background: var(--white); border: 1px solid var(--line-soft); box-shadow: var(--shadow-sm); overflow: hidden; transition: transform 0.2s ease, box-shadow 0.2s ease; }
.ticket:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); }
.ticket.off { opacity: 0.72; }
.ticket-stub { position: relative; width: 112px; flex-shrink: 0; padding: 16px 10px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; text-align: center; color: #fff9ef; background: linear-gradient(150deg, #2f1b12 0%, #5a3722 60%, #7c4d2e 100%); }
.ticket-stub.stub-discount { background: linear-gradient(150deg, #783817 0%, #a85425 60%, #c8833f 100%); }
.ticket-stub.stub-reduce { background: linear-gradient(150deg, #26231f 0%, #4a3b2c 60%, #70543a 100%); }
.stub-type { display: flex; align-items: center; gap: 4px; font-size: 10.5px; letter-spacing: 1px; opacity: 0.82; }
.stub-value { font-size: 26px; font-weight: 700; line-height: 1.15; white-space: nowrap; }
.stub-cond { font-size: 10px; opacity: 0.78; white-space: nowrap; }
.stub-punch { position: absolute; right: -7px; width: 14px; height: 14px; border-radius: 50%; background: var(--cream-50); box-shadow: inset 1px 0 2px rgba(43, 28, 17, 0.12); }
.stub-punch.top { top: -7px; }
.stub-punch.bottom { bottom: -7px; }
.ticket-body { flex: 1; min-width: 0; padding: 14px 14px 13px 16px; display: flex; flex-direction: column; gap: 8px; }
.ticket-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 6px; }
.ticket-head h3 { margin: 0; font-size: 15px; font-family: var(--font-display), serif; font-weight: 600; color: var(--coffee-950); line-height: 1.35; word-break: break-word; }
.ticket-actions { display: flex; align-items: center; gap: 6px; flex-shrink: 0; }
.ticket-actions .el-button { margin-left: 0; }
.ticket-meta { font-size: 10.5px; color: var(--muted); line-height: 1.5; }
.meta-line { display: flex; gap: 5px; align-items: flex-start; }
.meta-line .el-icon { margin-top: 2px; flex-shrink: 0; font-size: 12px; }
.ticket-stats { display: flex; align-items: center; flex-wrap: wrap; gap: 5px 11px; margin-top: auto; font-size: 10.5px; color: var(--muted); }
.ticket-stats b { color: var(--ink); font-weight: 600; }
.ticket-stats .state { margin-left: auto; padding: 2px 8px; border-radius: 999px; font-size: 10px; font-weight: 600; }
.ticket-stats .state.on { background: #edf5ee; color: var(--success); }
.ticket-stats .state.off { background: #f1ece6; color: #8b8178; }
.stock-bar { height: 4px; border-radius: 3px; background: var(--cream-200); overflow: hidden; }
.stock-fill { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, var(--caramel-500), var(--caramel-300)); transition: width 0.3s ease; }

.type-cards { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; width: 100%; }
.type-card { position: relative; display: flex; align-items: center; gap: 10px; padding: 11px 12px; border-radius: 13px; border: 1.5px solid var(--line); background: var(--white); cursor: pointer; text-align: left; transition: border-color 0.15s, background 0.15s, transform 0.15s; font-family: inherit; }
.type-card:hover { border-color: var(--caramel-400); }
.type-card.active { border-color: var(--coffee-700); background: var(--cream-50); box-shadow: 0 4px 12px rgba(62, 38, 22, 0.08); }
.type-icon { width: 36px; height: 36px; flex-shrink: 0; display: grid; place-items: center; border-radius: 10px; background: var(--cream-100); color: var(--coffee-700); font-size: 18px; }
.type-card.active .type-icon { background: var(--coffee-800); color: var(--gold-100); }
.type-text { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.type-text strong { font-size: 12.5px; color: var(--coffee-900); font-weight: 600; }
.type-text small { font-size: 10.5px; color: var(--muted); }
.type-check { position: absolute; right: 8px; top: 8px; font-size: 16px; color: var(--coffee-700); }

.coupon-form :deep(.el-form-item) { margin-bottom: 14px; }
.coupon-form :deep(.el-form-item__label) { font-size: 12px; color: var(--ink-soft); font-weight: 500; padding-bottom: 5px; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.field-tip { width: 100%; font-size: 10.5px; color: var(--muted-light); line-height: 1.5; margin-top: 4px; }
.switch-row { display: flex; align-items: center; gap: 8px; height: 34px; font-size: 11.5px; color: var(--muted); }
.form-preview { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; padding: 10px 12px; border-radius: 12px; background: var(--cream-50); border: 1px dashed var(--line); }
.preview-label { font-size: 10.5px; color: var(--muted); letter-spacing: 0.5px; }
.preview-chip { padding: 2px 9px; border-radius: 999px; background: var(--coffee-800); color: var(--gold-100); font-size: 11.5px; font-weight: 600; }
.preview-text { font-size: 11px; color: var(--ink-soft); }

@media (max-width: 1160px) { .coupon-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 760px) {
  .coupon-grid { grid-template-columns: 1fr; gap: 12px; }
  .summary-tip { margin-left: 0; text-align: left; max-width: none; width: 100%; }
  .summary-strip { gap: 14px 20px; padding: 13px 14px; }
  .ticket { min-height: 148px; }
  .ticket-stub { width: 96px; }
  .stub-value { font-size: 23px; }
  .form-grid { grid-template-columns: 1fr; }
  .type-cards { grid-template-columns: 1fr; }
  .ticket-skeleton { display: none; }
}
</style>
