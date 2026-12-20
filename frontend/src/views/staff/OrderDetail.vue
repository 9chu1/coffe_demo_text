<template>
  <div class="page staff-detail-page">
    <div class="top-line">
      <el-button text class="back-btn" @click="goBack">
        <el-icon><ArrowLeft /></el-icon>返回订单处理
      </el-button>
      <span class="live-chip"><i class="live-dot"></i>每 5 秒自动同步 · {{ updatedAt || '--:--:--' }}</span>
    </div>

    <div v-if="loading" class="panel detail-skeleton">
      <div class="skeleton" style="height: 18px; width: 30%; margin-bottom: 16px"></div>
      <div class="skeleton" style="height: 96px; width: 100%; margin-bottom: 16px"></div>
      <div class="skeleton" style="height: 150px; width: 100%"></div>
    </div>

    <div v-else-if="!detail" class="panel empty-box">
      <div class="empty-icon"><el-icon><Document /></el-icon></div>
      <p class="empty-title">没有找到这笔订单</p>
      <p class="empty-desc">订单可能不存在，或者您没有查看它的权限。</p>
      <el-button type="primary" round @click="goBack">返回订单处理</el-button>
    </div>

    <template v-else>
      <!-- 状态主卡 -->
      <section class="hero-card panel" :class="'hero-' + detail.order.status">
        <div class="hero-main">
          <div class="hero-left">
            <span class="chip hero-chip">{{ statusText(detail.order.status) }}</span>
            <p class="hero-eyebrow">ORDER TICKET · 订单详情</p>
            <h1 class="hero-title">{{ heroTitle }}</h1>
            <p class="hero-desc">{{ heroDesc }}</p>
            <div class="hero-meta">
              <span><el-icon><Document /></el-icon>订单号 <b class="num">{{ detail.order.orderNo }}</b></span>
              <span><el-icon><Clock /></el-icon>下单 {{ formatDateTime(detail.order.createdAt) }}</span>
            </div>
          </div>
          <div class="pickup-ticket">
            <small>取餐号</small>
            <strong class="num">{{ detail.order.pickupNo || '—' }}</strong>
            <span>{{ detail.order.pickupNo ? '请顾客凭号取餐' : '支付后生成取餐号' }}</span>
          </div>
        </div>
      </section>

      <!-- 取消申请 -->
      <section v-if="hasCancelRequest" class="panel request-panel">
        <div class="request-head">
          <span class="request-icon"><el-icon><WarningFilled /></el-icon></span>
          <div>
            <h3>顾客申请取消</h3>
            <p>{{ cancelBody || '顾客未填写取消原因' }}</p>
            <small>处理取消申请前暂不能接单。同意后将退还库存与优惠券。</small>
          </div>
        </div>
        <div v-if="order.status === 'PAID'" class="request-actions">
          <el-button type="danger" round :loading="busy === 'agree'" :disabled="busy && busy !== 'agree'" @click="agree">同意取消</el-button>
          <el-button round plain :loading="busy === 'reject'" :disabled="busy && busy !== 'reject'" @click="reject">驳回申请</el-button>
        </div>
      </section>
      <section v-else-if="hasRejectedRequest" class="panel reject-panel">
        <el-icon><InfoFilled /></el-icon>
        <div><strong>已驳回取消申请</strong><span>{{ cancelBody || '已与顾客沟通' }}</span></div>
      </section>
      <section v-if="order.status === 'CANCELLED'" class="panel cancel-panel">
        <el-icon><CircleCloseFilled /></el-icon>
        <div>
          <strong>订单已取消</strong>
          <span>{{ order.cancelReason || '未填写取消原因' }}<template v-if="order.cancelTime"> · {{ formatDateTime(order.cancelTime) }}</template></span>
        </div>
      </section>

      <div class="detail-grid">
        <div class="col-main">
          <!-- 操作 -->
          <section v-if="showActions" class="panel action-panel">
            <div class="panel-header">
              <h3 class="panel-title">下一步操作</h3>
              <span class="panel-desc">{{ actionHint }}</span>
            </div>
            <div class="action-row">
              <template v-if="order.status === 'PAID' && !hasCancelRequest">
                <el-button type="primary" size="large" round :loading="busy === 'accept'" :disabled="!!busy && busy !== 'accept'" @click="accept">
                  <el-icon style="margin-right: 5px"><CircleCheck /></el-icon>接单制作
                </el-button>
              </template>
              <template v-if="order.status === 'MAKING'">
                <el-button type="success" size="large" round :loading="busy === 'complete'" :disabled="!!busy && busy !== 'complete'" @click="complete">完成订单</el-button>
              </template>
              <template v-if="order.status === 'MAKING' || order.status === 'COMPLETED'">
                <el-button type="warning" plain size="large" round :loading="busy === 'call'" :disabled="!!busy && busy !== 'call'" @click="call">
                  <el-icon style="margin-right: 5px"><Bell /></el-icon>叫号 · {{ order.pickupNo }}
                </el-button>
              </template>
            </div>
            <p v-if="order.status === 'MAKING' || order.status === 'COMPLETED'" class="call-hint">完成后系统自动叫号一次；顾客确认后可以再次叫号。</p>
          </section>

          <!-- 商品 -->
          <section class="panel items-panel">
            <div class="panel-header">
              <h3 class="panel-title">商品明细</h3>
              <span class="panel-desc">共 {{ totalQuantity }} 件</span>
            </div>
            <ul class="staff-items">
              <li v-for="(item, idx) in detail.items" :key="idx" class="staff-item">
                <DrinkVisual :name="item.productName" :image-url="item.imageUrl" size="sm" class="thumb" />
                <div class="item-info">
                  <strong>{{ item.productName }}</strong>
                  <span>{{ item.specText || '默认规格' }}</span>
                  <small>¥{{ formatMoney(item.unitPrice) }} × {{ item.quantity }}</small>
                </div>
                <strong class="item-subtotal num">¥{{ formatMoney(item.subtotal) }}</strong>
              </li>
            </ul>
            <div class="amount-box">
              <div class="amount-row"><span>商品总额</span><span class="num">¥{{ formatMoney(order.totalAmount) }}</span></div>
              <div v-if="Number(order.discountAmount) > 0" class="amount-row discount"><span>优惠金额{{ detail.couponName ? ' · ' + detail.couponName : '' }}</span><span class="num">-¥{{ formatMoney(order.discountAmount) }}</span></div>
              <div class="amount-row total"><span>实付金额</span><strong class="num">¥{{ formatMoney(order.payAmount) }}</strong></div>
            </div>
          </section>
        </div>

        <aside class="col-side">
          <!-- 顾客 -->
          <section class="panel">
            <div class="panel-header"><h3 class="panel-title">顾客信息</h3></div>
            <div class="customer-row">
              <span class="avatar-letter">{{ (detail.customerName || detail.username || '客').slice(0, 1).toUpperCase() }}</span>
              <div>
                <strong>{{ detail.customerName || detail.username || '顾客' }}</strong>
                <span>@{{ detail.username || '—' }}</span>
              </div>
            </div>
            <dl class="info-list">
              <div><dt>手机号</dt><dd class="num">{{ detail.customerPhone || '未填写' }}</dd></div>
              <div><dt>优惠券</dt><dd>{{ detail.couponName || '未使用' }}</dd></div>
              <div><dt>订单备注</dt><dd :class="{ empty: !order.remark }">{{ order.remark || '无备注' }}</dd></div>
            </dl>
          </section>

          <!-- 时间节点 -->
          <section class="panel timeline-panel">
            <div class="panel-header"><h3 class="panel-title">订单进度</h3></div>
            <ol class="mini-timeline">
              <li v-for="node in timeline" :key="node.label" :class="{ done: node.time, current: node.current }">
                <i class="dot"></i>
                <div><strong>{{ node.label }}</strong><span class="num">{{ node.time ? formatDateTime(node.time) : '待完成' }}</span></div>
              </li>
            </ol>
          </section>
        </aside>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, Document, Clock, WarningFilled, InfoFilled, CircleCloseFilled,
  CircleCheck, Bell
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { statusText, formatMoney, formatDateTime } from '@/utils/helpers'
import DrinkVisual from '@/components/DrinkVisual.vue'

const route = useRoute()
const router = useRouter()
const detail = ref(null)
const loading = ref(true)
const busy = ref('')
const updatedAt = ref('')
const mounted = ref(true)
let timer = null
let ticker = null
let inFlight = false

const order = computed(() => detail.value ? detail.value.order : {})
const hasCancelRequest = computed(() => !!(order.value.cancelReason && order.value.cancelReason.startsWith('【申请取消】')))
const hasRejectedRequest = computed(() => !!(order.value.cancelReason && order.value.cancelReason.startsWith('【驳回取消】')))
const cancelBody = computed(() => (order.value.cancelReason || '').replace(/^【(申请取消|驳回取消)】/, '').trim())
const totalQuantity = computed(() => (detail.value?.items || []).reduce((s, i) => s + (Number(i.quantity) || 0), 0))
const showActions = computed(() => ['PAID', 'MAKING', 'COMPLETED'].includes(order.value.status) && !(hasCancelRequest.value && order.value.status === 'PAID'))

const heroTitle = computed(() => {
  switch (order.value.status) {
    case 'PAID': return hasCancelRequest.value ? '顾客正在等待取消申请的处理' : '新订单已支付，等待接单'
    case 'MAKING': return '咖啡正在制作中'
    case 'COMPLETED': return '制作完成，等待顾客取餐'
    case 'CANCELLED': return '这笔订单已取消'
    default: return '订单等待支付'
  }
})
const heroDesc = computed(() => {
  switch (order.value.status) {
    case 'PAID': return hasCancelRequest.value ? '请先查看顾客的取消申请，再决定同意或驳回。' : '请确认商品与备注后接单，接单后状态将变为制作中。'
    case 'MAKING': return '制作完成后点击完成订单，系统会自动叫号一次。'
    case 'COMPLETED': return '如顾客还未取餐，可以再次点击叫号提醒顾客。'
    case 'CANCELLED': return '如为顾客申请取消，库存与优惠券已按规则退回。'
    default: return '顾客完成支付后，订单会进入待接单列表。'
  }
})
const actionHint = computed(() => {
  if (order.value.status === 'PAID') return hasCancelRequest.value ? '请先处理上方的取消申请' : '确认后开始制作'
  if (order.value.status === 'MAKING') return '完成后自动叫号'
  return '可随时再次叫号'
})
const timeline = computed(() => {
  const o = order.value
  const nodes = [
    { label: '提交订单', time: o.createdAt },
    { label: '支付成功', time: o.payTime },
    { label: '店员接单', time: o.acceptTime },
    { label: '制作完成', time: o.completeTime }
  ]
  if (o.cancelTime || o.status === 'CANCELLED') nodes.push({ label: '订单取消', time: o.cancelTime })
  const lastDone = nodes.reduce((idx, n, i) => (n.time ? i : idx), -1)
  return nodes.map((n, i) => ({ ...n, current: i === lastDone }))
})

function nowText() {
  const d = new Date()
  return [d.getHours(), d.getMinutes(), d.getSeconds()].map(v => String(v).padStart(2, '0')).join(':')
}

async function reload(silent = false) {
  if (inFlight) return
  inFlight = true
  if (!silent) loading.value = true
  try {
    const data = await request.get(`/staff/orders/${route.params.id}`)
    if (!mounted.value) return
    detail.value = data
    updatedAt.value = nowText()
  } catch (e) {
    if (!mounted.value) return
    if (!silent) detail.value = null
  } finally {
    inFlight = false
    loading.value = false
  }
}

onMounted(async () => {
  await reload()
  ticker = setInterval(() => { if (!inFlight) reload(true) }, 5000)
})
onUnmounted(() => {
  mounted.value = false
  if (ticker) clearInterval(ticker)
})

function goBack() {
  router.push('/staff/queue')
}

async function runAction(key, fn) {
  if (busy.value) return
  busy.value = key
  try {
    await fn()
  } finally {
    busy.value = ''
  }
}

async function accept() {
  await runAction('accept', async () => {
    await request.put(`/staff/orders/${route.params.id}/accept`)
    ElMessage.success('已接单，订单进入制作中')
    await reload(true)
  })
}
async function complete() {
  await runAction('complete', async () => {
    await request.put(`/staff/orders/${route.params.id}/complete`)
    ElMessage.success('订单已完成，已自动叫号')
    await reload(true)
  })
}
async function call() {
  await runAction('call', async () => {
    await request.put(`/staff/orders/${route.params.id}/call`)
    ElMessage.success(`已叫号：${order.value.pickupNo}，请取餐`)
    await reload(true)
  })
}
async function agree() {
  try {
    await ElMessageBox.confirm('同意后将为顾客取消订单，并退回库存与优惠券。', '同意取消申请', {
      type: 'warning', confirmButtonText: '同意取消', cancelButtonText: '再想想'
    })
  } catch (e) { return }
  await runAction('agree', async () => {
    await request.put(`/staff/orders/${route.params.id}/cancel/agree`, { reason: '店员同意取消' })
    ElMessage.success('已同意取消申请')
    await reload(true)
  })
}
async function reject() {
  let value = ''
  try {
    const res = await ElMessageBox.prompt('可填写驳回原因，顾客会在订单中看到。', '驳回取消申请', {
      confirmButtonText: '驳回申请', cancelButtonText: '返回',
      inputPlaceholder: '例如：饮品已开始制作',
      inputValidator: (v) => !v || v.trim().length <= 100 || '驳回原因最多 100 个字符'
    })
    value = res.value
  } catch (e) { return }
  await runAction('reject', async () => {
    await request.put(`/staff/orders/${route.params.id}/cancel/reject`, { reason: (value || '').trim() || '取消申请未通过' })
    ElMessage.info('已驳回取消申请')
    await reload(true)
  })
}
</script>

<style scoped>
.staff-detail-page { max-width: 1200px; }
.top-line { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 15px; }
.back-btn { padding-left: 0; color: var(--muted); font-size: 12.5px; }
.back-btn:hover { color: var(--coffee-700); }
.live-chip { display: inline-flex; align-items: center; gap: 6px; font-size: 11.5px; color: var(--muted); }
.live-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--success); animation: livePulse 2.4s infinite; }
@keyframes livePulse { 50% { opacity: 0.4; } }
.detail-skeleton { padding: 24px; }

.hero-card { padding: 0; overflow: hidden; margin-bottom: 16px; border: none; background: linear-gradient(125deg, #2e1e15, #593725 55%, #8f5d3b); color: #fff6eb; box-shadow: var(--shadow-lg); }
.hero-main { display: flex; align-items: stretch; justify-content: space-between; gap: 20px; padding: 32px 34px; position: relative; }
.hero-main::before { content: ''; position: absolute; left: -60px; bottom: -110px; width: 280px; height: 280px; border-radius: 50%; border: 1px solid rgba(255, 255, 255, 0.12); }
.hero-main::after { content: ''; position: absolute; right: 24%; top: -80px; width: 200px; height: 200px; border-radius: 50%; background: radial-gradient(circle, rgba(224, 166, 106, 0.18), transparent 68%); }
.hero-left { position: relative; z-index: 1; min-width: 0; }
.hero-chip { background: rgba(255, 255, 255, 0.16); color: #fff1dc; backdrop-filter: blur(6px); }
.hero-eyebrow { margin: 14px 0 6px; font-size: 10.5px; letter-spacing: 2.2px; color: #d8b998; }
.hero-title { margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(23px, 3vw, 32px); letter-spacing: 0.3px; line-height: 1.35; }
.hero-desc { margin: 8px 0 0; font-size: 13px; line-height: 1.7; color: #e3cdb9; max-width: 560px; }
.hero-meta { display: flex; flex-wrap: wrap; gap: 7px 20px; margin-top: 18px; font-size: 11.5px; color: #d9c2ad; }
.hero-meta span { display: inline-flex; align-items: center; gap: 5px; }
.hero-meta b { font-weight: 500; color: #fff4e6; }
.pickup-ticket { position: relative; z-index: 1; flex-shrink: 0; align-self: center; min-width: 180px; padding: 16px 22px; border-radius: 20px; background: rgba(255, 248, 237, 0.96); color: var(--coffee-800); text-align: center; transform: rotate(-2deg); box-shadow: 0 16px 36px rgba(0, 0, 0, 0.2); display: flex; flex-direction: column; align-items: center; }
.pickup-ticket::before, .pickup-ticket::after { content: ''; position: absolute; top: 50%; width: 16px; height: 16px; margin-top: -8px; border-radius: 50%; background: #593725; }
.pickup-ticket::before { left: -8px; }
.pickup-ticket::after { right: -8px; }
.pickup-ticket small { font-size: 10px; letter-spacing: 2.5px; color: var(--muted); }
.pickup-ticket strong { font-size: 50px; line-height: 1.15; letter-spacing: 1px; }
.pickup-ticket span { font-size: 10px; color: var(--muted); }
.hero-completed { background: linear-gradient(125deg, #2c3e33, #4b7058 58%, #7b9a80); }
.hero-completed .pickup-ticket::before, .hero-completed .pickup-ticket::after { background: #4b7058; }
.hero-cancelled { background: linear-gradient(125deg, #2e2a28, #5a514b 60%, #81766c); }
.hero-cancelled .pickup-ticket::before, .hero-cancelled .pickup-ticket::after { background: #5a514b; }
.hero-cancelled .pickup-ticket { display: none; }

.request-panel { padding: 18px 20px; margin-bottom: 16px; background: linear-gradient(135deg, #fff8eb, #fdf0db); border: 1px solid #efd3a8; display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 14px; }
.request-head { display: flex; gap: 11px; align-items: flex-start; }
.request-icon { width: 38px; height: 38px; border-radius: 12px; display: grid; place-items: center; background: #f6ddb4; color: #a86218; font-size: 19px; flex-shrink: 0; }
.request-head h3 { margin: 0 0 2px; font-size: 14px; color: #7d4a12; }
.request-head p { margin: 0 0 3px; font-size: 13px; color: #765330; line-height: 1.55; max-width: 620px; overflow-wrap: anywhere; }
.request-head small { font-size: 11px; color: #9a7f5e; }
.request-actions { display: flex; gap: 8px; }
.request-actions .el-button { margin-left: 0; }
.reject-panel, .cancel-panel { display: flex; gap: 9px; align-items: flex-start; padding: 12px 15px; margin-bottom: 16px; }
.reject-panel { background: var(--cream-100); border: 1px solid var(--line-soft); color: var(--ink-soft); }
.cancel-panel { background: #f1eeeb; border: 1px solid #e1dbd4; color: #695d53; }
.reject-panel > .el-icon, .cancel-panel > .el-icon { margin-top: 2px; font-size: 16px; }
.reject-panel div, .cancel-panel div { display: flex; flex-direction: column; line-height: 1.5; }
.reject-panel strong, .cancel-panel strong { font-size: 12.5px; }
.reject-panel span, .cancel-panel span { font-size: 12px; opacity: 0.86; overflow-wrap: anywhere; }

.detail-grid { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(270px, 0.9fr); gap: 16px; align-items: start; }
.col-main, .col-side { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.action-panel { padding: 18px 20px; }
.action-row { display: flex; gap: 10px; flex-wrap: wrap; margin-top: 12px; }
.action-row .el-button { margin-left: 0; }
.call-hint { margin: 10px 0 0; font-size: 11px; color: var(--muted); }
.items-panel { padding: 20px; }
.staff-items { list-style: none; padding: 0; margin: 14px 0 0; display: flex; flex-direction: column; }
.staff-item { display: flex; align-items: center; gap: 12px; padding: 11px 0; border-bottom: 1px dashed var(--line-soft); }
.staff-item:first-child { padding-top: 2px; }
.thumb { width: 58px; height: 52px; border-radius: 11px; overflow: hidden; flex-shrink: 0; }
.item-info { display: flex; flex-direction: column; gap: 2px; min-width: 0; flex: 1; }
.item-info strong { font-size: 13.5px; color: var(--coffee-900); font-weight: 600; }
.item-info span { font-size: 11.5px; color: var(--muted); overflow-wrap: anywhere; }
.item-info small { font-size: 11px; color: var(--muted-light); }
.item-subtotal { font-size: 14px; color: var(--coffee-900); flex-shrink: 0; }
.amount-box { margin-top: 14px; padding-top: 13px; display: flex; flex-direction: column; gap: 8px; }
.amount-row { display: flex; justify-content: space-between; align-items: baseline; font-size: 12.5px; color: var(--muted); }
.amount-row .num { color: var(--ink-soft); }
.amount-row.discount .num { color: var(--danger); }
.amount-row.total { margin-top: 4px; padding-top: 11px; border-top: 1px dashed var(--line); align-items: center; color: var(--ink); font-size: 13px; }
.amount-row.total strong { font-size: 24px; color: var(--caramel-600); }
.col-side .panel { padding: 18px 19px; }
.customer-row { display: flex; align-items: center; gap: 10px; margin: 14px 0 12px; }
.avatar-letter { width: 42px; height: 42px; border-radius: 14px; display: grid; place-items: center; background: var(--coffee-700); color: var(--gold-100); font-family: var(--font-display); font-size: 19px; flex-shrink: 0; }
.customer-row div { display: flex; flex-direction: column; line-height: 1.4; }
.customer-row strong { font-size: 13.5px; color: var(--coffee-900); }
.customer-row span { font-size: 11px; color: var(--muted); }
.info-list { margin: 0; display: flex; flex-direction: column; gap: 10px; border-top: 1px dashed var(--line-soft); padding-top: 12px; }
.info-list > div { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; font-size: 12px; }
.info-list dt { color: var(--muted); flex-shrink: 0; padding-top: 1px; }
.info-list dd { margin: 0; color: var(--ink-soft); text-align: right; line-height: 1.55; overflow-wrap: anywhere; }
.info-list dd.empty { color: var(--muted-light); }
.mini-timeline { list-style: none; margin: 16px 0 0 4px; padding: 0 0 0 18px; border-left: 1px dashed var(--line); display: flex; flex-direction: column; gap: 14px; }
.mini-timeline li { position: relative; display: flex; gap: 8px; }
.mini-timeline .dot { position: absolute; left: -23px; top: 4px; width: 9px; height: 9px; border-radius: 50%; background: var(--white); border: 2px solid var(--line); }
.mini-timeline li.done .dot { background: var(--caramel-500); border-color: var(--caramel-500); }
.mini-timeline li.current .dot { box-shadow: 0 0 0 4px rgba(201, 138, 75, 0.18); }
.mini-timeline div { display: flex; flex-direction: column; gap: 1px; line-height: 1.45; }
.mini-timeline strong { font-size: 12px; color: var(--ink-soft); font-weight: 500; }
.mini-timeline li.current strong { color: var(--coffee-900); font-weight: 600; }
.mini-timeline span { font-size: 10.5px; color: var(--muted-light); }
.mini-timeline li.done span { color: var(--muted); }

@media (max-width: 900px) {
  .detail-grid { grid-template-columns: 1fr; }
  .hero-main { padding: 24px 22px; flex-wrap: wrap; }
  .pickup-ticket { min-width: 140px; padding: 12px 17px; }
  .pickup-ticket strong { font-size: 40px; }
}
@media (max-width: 560px) {
  .top-line .live-chip { display: none; }
  .hero-main { padding: 20px 17px; gap: 14px; }
  .hero-desc { font-size: 12px; }
  .pickup-ticket { min-width: 120px; }
  .items-panel { padding: 16px 14px; }
  .request-panel { padding: 14px; }
  .request-actions { width: 100%; }
  .request-actions .el-button { flex: 1; }
}
</style>
