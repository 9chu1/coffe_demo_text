<template>
  <div class="page queue-page">
    <div class="page-header">
      <div>
        <div class="eyebrow">BARISTA BOARD</div>
        <h1 class="page-title">订单处理</h1>
        <p class="page-subtitle">按支付时间先后处理订单，留意顾客的取消申请与备注。</p>
      </div>
      <div class="header-tools">
        <span class="live-chip"><i class="live-dot"></i>自动刷新 · {{ updatedAt || '--:--:--' }}</span>
        <el-button circle plain :loading="manualLoading" title="立即刷新" @click="manualReload">
          <el-icon v-if="!manualLoading"><Refresh /></el-icon>
        </el-button>
      </div>
    </div>

    <!-- 统计条 -->
    <div class="stat-strip">
      <button type="button" class="stat-card" :class="{ active: tab === 'PAID' }" @click="switchTab('PAID')">
        <span class="stat-icon pending"><el-icon><BellFilled /></el-icon></span>
        <span class="stat-body">
          <span class="stat-label">待接单</span>
          <strong class="stat-num num">{{ paidCount }}</strong>
        </span>
        <span class="stat-note">按支付时间排序</span>
      </button>
      <button type="button" class="stat-card" :class="{ active: tab === 'MAKING' }" @click="switchTab('MAKING')">
        <span class="stat-icon making"><el-icon><CoffeeCup /></el-icon></span>
        <span class="stat-body">
          <span class="stat-label">制作中</span>
          <strong class="stat-num num">{{ makingCount }}</strong>
        </span>
        <span class="stat-note">制作完成后及时叫号</span>
      </button>
      <div class="stat-tip">
        <el-icon><InfoFilled /></el-icon>
        <div>
          <strong>取餐号每日重新编号</strong>
          <p>完成后系统会自动叫号一次，顾客确认后您也可以再次叫号。</p>
        </div>
      </div>
    </div>

    <!-- 首次加载骨架 -->
    <div v-if="loading" class="queue-grid">
      <div v-for="n in 3" :key="n" class="panel queue-skeleton">
        <div class="skeleton" style="height: 56px; width: 42%; margin-bottom: 18px"></div>
        <div class="skeleton" style="height: 13px; width: 90%; margin-bottom: 9px"></div>
        <div class="skeleton" style="height: 13px; width: 70%; margin-bottom: 18px"></div>
        <div class="skeleton" style="height: 36px; width: 100%"></div>
      </div>
    </div>

    <!-- 空态 -->
    <div v-else-if="orders.length === 0" class="empty-box panel">
      <div class="empty-icon"><el-icon><CoffeeCup /></el-icon></div>
      <p class="empty-title">{{ tab === 'PAID' ? '暂时没有待接单的订单' : '暂时没有制作中的订单' }}</p>
      <p class="empty-desc">{{ tab === 'PAID' ? '新订单支付后会出现在这里，页面每 8 秒自动刷新。' : '接单后的订单会出现在这里，制作完成后记得叫号。' }}</p>
    </div>

    <!-- 订单卡片 -->
    <div v-else class="queue-grid" :class="{ 'is-refreshing': inFlight }">
      <article v-for="o in orders" :key="o.id" class="panel queue-card" :class="{ 'has-request': hasCancelRequest(o), 'is-making': o.status === 'MAKING' }">
        <div class="order-accent"></div>
        <header class="card-head">
          <div class="pickup-block">
            <small>取餐号</small>
            <strong class="num">{{ o.pickupNo || '—' }}</strong>
          </div>
          <div class="head-right">
            <span class="chip" :class="o.status === 'PAID' ? 'chip-primary' : 'chip-warning'">{{ statusText(o.status) }}</span>
            <span class="order-no num">{{ o.orderNo }}</span>
          </div>
        </header>

        <!-- 取消申请醒目条 -->
        <div v-if="hasCancelRequest(o)" class="cancel-request">
          <div class="cancel-request-head">
            <span class="request-icon"><el-icon><WarningFilled /></el-icon></span>
            <div>
              <strong>顾客申请取消</strong>
              <p>{{ cancelBody(o) || '顾客未填写原因' }}</p>
            </div>
          </div>
          <div class="request-actions">
            <el-button type="danger" round :loading="isBusy(o, 'agree')" :disabled="busyKey !== null && !isBusy(o, 'agree')" @click="agree(o)">同意取消</el-button>
            <el-button round plain :loading="isBusy(o, 'reject')" :disabled="busyKey !== null && !isBusy(o, 'reject')" @click="reject(o)">驳回申请</el-button>
          </div>
          <p class="request-hint">处理取消申请前暂不能接单；同意后库存与优惠券将退回。</p>
        </div>
        <div v-else-if="isCancelRejected(o)" class="reject-strip">
          <el-icon><InfoFilled /></el-icon>已驳回取消申请：{{ cancelBody(o) || '已与顾客沟通' }}
        </div>

        <!-- 商品清单 -->
        <ul class="item-list">
          <template v-if="itemMap[o.id]">
            <li v-for="(item, idx) in itemMap[o.id]" :key="idx" class="item-line">
              <span class="item-qty num">×{{ item.quantity }}</span>
              <span class="item-name">{{ item.productName }}</span>
              <span class="item-spec">{{ item.specText }}</span>
            </li>
          </template>
          <template v-else>
            <li class="item-loading"><span class="skeleton" style="height: 13px; width: 65%"></span></li>
            <li class="item-loading"><span class="skeleton" style="height: 13px; width: 45%"></span></li>
          </template>
        </ul>

        <div v-if="o.remark" class="remark-box">
          <el-icon><EditPen /></el-icon>
          <div><strong>顾客备注</strong><span>{{ o.remark }}</span></div>
        </div>

        <div class="order-meta">
          <span><el-icon><Clock /></el-icon>支付时间 {{ formatDateTime(o.payTime) }}</span>
          <span v-if="itemCount(o) > 0"><el-icon><Coffee /></el-icon>共 {{ itemCount(o) }} 件</span>
        </div>

        <footer class="card-actions">
          <template v-if="o.status === 'PAID' && !hasCancelRequest(o)">
            <el-button type="primary" round class="main-action" :loading="isBusy(o, 'accept')" :disabled="busyKey !== null && !isBusy(o, 'accept')" @click="accept(o)">
              <el-icon style="margin-right: 4px"><CircleCheck /></el-icon>接单制作
            </el-button>
          </template>
          <template v-else-if="o.status === 'MAKING'">
            <el-button type="success" round class="main-action" :loading="isBusy(o, 'complete')" :disabled="busyKey !== null && !isBusy(o, 'complete')" @click="complete(o)">完成订单</el-button>
            <el-button type="warning" plain round :loading="isBusy(o, 'call')" :disabled="busyKey !== null && !isBusy(o, 'call')" @click="call(o)">
              <el-icon style="margin-right: 4px"><Bell /></el-icon>叫号
            </el-button>
          </template>
          <el-button text class="detail-btn" @click="goDetail(o)">查看详情<el-icon style="margin-left: 2px"><ArrowRight /></el-icon></el-button>
        </footer>
      </article>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Refresh, BellFilled, CoffeeCup, InfoFilled, WarningFilled, EditPen, Clock, Coffee,
  CircleCheck, Bell, ArrowRight
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { statusText, formatDateTime } from '@/utils/helpers'

const router = useRouter()
const orders = ref([])
const itemMap = ref({})
const loading = ref(true)
const tab = ref('PAID')
const paidCount = ref(0)
const makingCount = ref(0)
const updatedAt = ref('')
const manualLoading = ref(false)
const inFlight = ref(false)
const busyKey = ref(null)
let timer = null
let mounted = true

onMounted(async () => {
  await reload()
  if (!mounted) return
  timer = setInterval(() => reload(true), 8000)
})
onUnmounted(() => {
  mounted = false
  if (timer) clearInterval(timer)
})

function clockText() {
  const d = new Date()
  return [d.getHours(), d.getMinutes(), d.getSeconds()].map(v => String(v).padStart(2, '0')).join(':')
}

async function reload(silent = false) {
  if (inFlight.value) return
  inFlight.value = true
  if (!silent) loading.value = true
  try {
    const [data, paid, making] = await Promise.all([
      request.get('/staff/orders/page', { params: { pageNum: 1, pageSize: 50, status: tab.value } }),
      request.get('/staff/orders/page', { params: { pageNum: 1, pageSize: 1, status: 'PAID' } }),
      request.get('/staff/orders/page', { params: { pageNum: 1, pageSize: 1, status: 'MAKING' } })
    ])
    const records = (data && data.records) || []
    const details = await Promise.all(records.map(o => request.get(`/staff/orders/${o.id}`).catch(() => null)))
    const nextMap = {}
    records.forEach((o, i) => {
      nextMap[o.id] = details[i] ? details[i].items : (itemMap.value[o.id] || [])
    })
    if (!mounted) return
    orders.value = records
    itemMap.value = nextMap
    paidCount.value = (paid && paid.total) || 0
    makingCount.value = (making && making.total) || 0
    updatedAt.value = clockText()
  } finally {
    inFlight.value = false
    loading.value = false
    manualLoading.value = false
  }
}

async function manualReload() {
  manualLoading.value = true
  await reload(true)
  manualLoading.value = false
}

function switchTab(next) {
  if (tab.value === next || inFlight.value) return
  tab.value = next
  reload()
}

function hasCancelRequest(o) {
  return !!(o.cancelReason && o.cancelReason.startsWith('【申请取消】'))
}
function isCancelRejected(o) {
  return !!(o.cancelReason && o.cancelReason.startsWith('【驳回取消】'))
}
function cancelBody(o) {
  if (!o.cancelReason) return ''
  return o.cancelReason.replace(/^【(申请取消|驳回取消)】/, '').trim()
}
function itemCount(o) {
  const list = itemMap.value[o.id]
  return Array.isArray(list) ? list.reduce((s, i) => s + (Number(i.quantity) || 0), 0) : 0
}
function isBusy(o, action) {
  return busyKey.value === `${o.id}:${action}`
}

async function runAction(o, action, fn) {
  if (busyKey.value !== null) return
  busyKey.value = `${o.id}:${action}`
  try {
    await fn()
  } finally {
    busyKey.value = null
  }
}

async function accept(o) {
  await runAction(o, 'accept', async () => {
    await request.put(`/staff/orders/${o.id}/accept`)
    ElMessage.success(`已接单：取餐号 ${o.pickupNo}`)
    await reload(true)
  })
}

async function complete(o) {
  await runAction(o, 'complete', async () => {
    await request.put(`/staff/orders/${o.id}/complete`)
    ElMessage.success('订单已完成，已自动叫号')
    await reload(true)
  })
}

async function call(o) {
  await runAction(o, 'call', async () => {
    await request.put(`/staff/orders/${o.id}/call`)
    ElMessage.success(`已叫号：${o.pickupNo}，请取餐`)
    await reload(true)
  })
}

async function agree(o) {
  try {
    await ElMessageBox.confirm(`同意后将为顾客取消订单并退回库存与优惠券。\n取餐号 ${o.pickupNo}`, '同意取消申请', {
      type: 'warning', confirmButtonText: '同意取消', cancelButtonText: '再想想'
    })
  } catch (e) { return }
  await runAction(o, 'agree', async () => {
    await request.put(`/staff/orders/${o.id}/cancel/agree`, { reason: '店员同意取消' })
    ElMessage.success('已同意取消申请')
    await reload(true)
  })
}

async function reject(o) {
  let value = ''
  try {
    const res = await ElMessageBox.prompt('可填写驳回原因，顾客会在订单中看到。', '驳回取消申请', {
      confirmButtonText: '驳回申请',
      cancelButtonText: '返回',
      inputPlaceholder: '例如：饮品已开始制作',
      inputValidator: (v) => !v || v.trim().length <= 100 || '驳回原因最多 100 个字符'
    })
    value = res.value
  } catch (e) { return }
  await runAction(o, 'reject', async () => {
    await request.put(`/staff/orders/${o.id}/cancel/reject`, { reason: (value || '').trim() || '取消申请未通过' })
    ElMessage.info('已驳回取消申请')
    await reload(true)
  })
}

function goDetail(o) {
  router.push(`/staff/orders/${o.id}`)
}
</script>

<style scoped>
.queue-page { max-width: 1320px; }
.header-tools { display: flex; align-items: center; gap: 10px; }
.live-chip { display: inline-flex; align-items: center; gap: 6px; padding: 6px 12px; border-radius: 99px; background: rgba(255, 255, 255, 0.64); border: 1px solid var(--line-soft); font-size: 11.5px; color: var(--muted); white-space: nowrap; }
.live-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--success); box-shadow: 0 0 0 3px rgba(76, 138, 100, 0.16); animation: livePulse 2.4s infinite; }
@keyframes livePulse { 50% { opacity: 0.45; } }

.stat-strip { display: grid; grid-template-columns: 1fr 1fr 1.3fr; gap: 14px; margin-bottom: 22px; }
.stat-card { display: flex; align-items: center; gap: 13px; padding: 16px 18px; border-radius: 18px; border: 1px solid transparent; background: rgba(255, 255, 255, 0.68); text-align: left; cursor: pointer; font-family: inherit; transition: all 0.18s; flex-wrap: wrap; }
.stat-card:hover { background: var(--white); border-color: var(--line); }
.stat-card.active { background: var(--white); border-color: var(--coffee-500); box-shadow: var(--shadow-md); }
.stat-icon { width: 44px; height: 44px; border-radius: 13px; display: grid; place-items: center; font-size: 20px; flex-shrink: 0; }
.stat-icon.pending { background: var(--gold-100); color: var(--caramel-600); }
.stat-icon.making { background: #f7e5da; color: #a96744; }
.stat-body { display: flex; flex-direction: column; line-height: 1.2; }
.stat-label { font-size: 11.5px; color: var(--muted); letter-spacing: 0.5px; }
.stat-num { font-size: 29px; font-weight: 700; color: var(--coffee-900); margin-top: 3px; }
.stat-note { margin-left: auto; font-size: 10.5px; color: var(--muted-light); align-self: flex-end; }
.stat-tip { display: flex; gap: 10px; align-items: flex-start; padding: 14px 17px; border-radius: 18px; background: rgba(112, 69, 45, 0.07); color: var(--ink-soft); }
.stat-tip > .el-icon { color: var(--caramel-500); font-size: 18px; margin-top: 2px; flex-shrink: 0; }
.stat-tip strong { font-size: 12.5px; color: var(--coffee-800); }
.stat-tip p { margin: 3px 0 0; font-size: 11px; line-height: 1.65; color: var(--muted); }

.queue-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(330px, 1fr)); gap: 16px; align-items: start; }
.queue-grid.is-refreshing { opacity: 0.94; }
.queue-skeleton { padding: 22px; }
.queue-card { position: relative; padding: 20px 20px 16px; overflow: hidden; display: flex; flex-direction: column; transition: box-shadow 0.2s; }
.queue-card:hover { box-shadow: var(--shadow-md); }
.order-accent { position: absolute; left: 0; top: 0; right: 0; height: 4px; background: linear-gradient(90deg, var(--caramel-400), var(--coffee-400)); }
.queue-card.is-making .order-accent { background: linear-gradient(90deg, #e7b777, #c98a4b); }
.queue-card.has-request .order-accent { background: linear-gradient(90deg, #e8a94a, var(--danger)); }
.queue-card.has-request { border-color: #e7c391; }
.card-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding-top: 3px; }
.pickup-block { display: flex; flex-direction: column; line-height: 1.1; }
.pickup-block small { font-size: 10.5px; letter-spacing: 1.4px; color: var(--muted); }
.pickup-block strong { font-size: 38px; color: var(--coffee-800); letter-spacing: 0.5px; margin-top: 3px; }
.head-right { display: flex; flex-direction: column; align-items: flex-end; gap: 6px; min-width: 0; padding-top: 4px; }
.order-no { font-size: 10.5px; color: var(--muted-light); letter-spacing: 0.2px; text-align: right; overflow-wrap: anywhere; }
.cancel-request { margin: 12px 0 10px; padding: 12px; border-radius: 13px; background: linear-gradient(135deg, #fff5e3, #fdedd9); border: 1px solid #f0d4ab; }
.cancel-request-head { display: flex; gap: 8px; align-items: flex-start; }
.request-icon { width: 30px; height: 30px; border-radius: 9px; display: grid; place-items: center; background: #f7dfb8; color: #b0691d; flex-shrink: 0; }
.cancel-request-head strong { font-size: 12.5px; color: #8a5316; }
.cancel-request-head p { margin: 1px 0 0; font-size: 12px; color: #7d5a37; line-height: 1.5; overflow-wrap: anywhere; }
.request-actions { display: flex; gap: 7px; margin-top: 10px; flex-wrap: wrap; }
.request-actions .el-button { flex: 1; margin-left: 0; height: 32px; padding: 0 10px; font-size: 12px; }
.request-hint { margin: 8px 0 0; font-size: 10.5px; color: #a18462; line-height: 1.5; }
.reject-strip { display: flex; align-items: flex-start; gap: 5px; margin: 9px 0 4px; padding: 7px 9px; border-radius: 9px; background: var(--cream-100); font-size: 11px; color: var(--ink-soft); line-height: 1.5; }
.reject-strip .el-icon { color: var(--muted); margin-top: 2px; flex-shrink: 0; }

.item-list { list-style: none; margin: 12px 0 0; padding: 12px 0 4px; border-top: 1px dashed var(--line); border-bottom: 1px dashed var(--line); display: flex; flex-direction: column; gap: 7px; min-height: 54px; }
.item-line { display: flex; align-items: baseline; gap: 7px; flex-wrap: wrap; font-size: 13px; }
.item-qty { flex-shrink: 0; padding: 1px 7px; border-radius: 7px; background: var(--coffee-700); color: #f8ead9; font-size: 11px; font-weight: 700; }
.item-name { font-weight: 600; color: var(--coffee-900); }
.item-spec { font-size: 11.5px; color: var(--muted); }
.item-loading { list-style: none; padding: 2px 0; }
.remark-box { display: flex; gap: 7px; margin-top: 10px; padding: 8px 10px; border-radius: 10px; background: #fff7e8; border: 1px solid #f5e3c6; color: #8b5e24; font-size: 12px; align-items: flex-start; }
.remark-box .el-icon { margin-top: 2px; flex-shrink: 0; font-size: 14px; }
.remark-box div { display: flex; flex-direction: column; line-height: 1.45; }
.remark-box strong { font-size: 10.5px; font-weight: 600; opacity: 0.75; margin-bottom: 1px; letter-spacing: 0.4px; }
.remark-box span { color: #75532a; overflow-wrap: anywhere; }
.order-meta { display: flex; flex-wrap: wrap; gap: 4px 12px; margin-top: 11px; font-size: 11px; color: var(--muted); }
.order-meta span { display: inline-flex; align-items: center; gap: 4px; }
.card-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-top: 13px; padding-top: 12px; border-top: 1px solid var(--line-soft); }
.card-actions .el-button { margin-left: 0; }
.main-action { flex: 1; min-width: 110px; height: 36px; }
.detail-btn { margin-left: auto !important; color: var(--muted); font-size: 12px; padding: 4px 2px !important; }
.detail-btn:hover { color: var(--coffee-700); }

@media (max-width: 960px) {
  .stat-strip { grid-template-columns: 1fr 1fr; }
  .stat-tip { grid-column: 1 / -1; }
}
@media (max-width: 600px) {
  .header-tools .live-chip { display: none; }
  .queue-grid { grid-template-columns: 1fr; gap: 12px; }
  .stat-strip { gap: 9px; }
  .stat-card { padding: 12px; gap: 9px; }
  .stat-icon { width: 36px; height: 36px; border-radius: 11px; font-size: 17px; }
  .stat-num { font-size: 24px; }
  .stat-note { display: none; }
  .stat-tip { padding: 11px 13px; }
  .stat-tip p { font-size: 10.5px; }
  .queue-card { padding: 17px 15px 13px; }
}
</style>
