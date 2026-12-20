<template>
  <div class="page order-detail-page">
    <button class="back-link" type="button" @click="router.push('/customer/orders')">
      <el-icon><ArrowLeft /></el-icon> 返回我的订单
    </button>

    <!-- 首次加载骨架 -->
    <template v-if="loading && !detail">
      <div class="panel hero-skeleton">
        <div class="skeleton" style="height: 14px; width: 210px; margin-bottom: 18px"></div>
        <div class="skeleton" style="height: 38px; width: 55%; margin-bottom: 14px"></div>
        <div class="skeleton" style="height: 14px; width: 38%"></div>
      </div>
      <div class="detail-grid">
        <div class="panel"><div class="skeleton" style="height: 180px"></div></div>
        <div class="panel"><div class="skeleton" style="height: 180px"></div></div>
      </div>
    </template>

    <!-- 加载失败 -->
    <div v-else-if="loadError" class="empty-box panel">
      <div class="empty-icon"><el-icon><DocumentDelete /></el-icon></div>
      <p class="empty-title">没有找到这笔订单</p>
      <p class="empty-desc">{{ loadError }}</p>
      <el-button type="primary" round @click="router.push('/customer/orders')">返回订单列表</el-button>
    </div>

    <template v-else-if="detail && order">
      <!-- 状态主卡 -->
      <section class="panel hero" :class="'hero-' + order.status">
        <div class="hero-main">
          <div class="hero-eyebrow">
            ORDER DETAIL <span class="sep">/</span> <span class="num">{{ order.orderNo }}</span>
          </div>
          <h1 class="hero-title">{{ headline }}</h1>
          <p class="hero-sub">{{ hint }}</p>

          <div v-if="order.status === 'PENDING_PAYMENT'" class="countdown">
            <el-icon><Timer /></el-icon>
            <span>剩余支付时间</span>
            <strong class="num">{{ countdownText }}</strong>
            <span v-if="isExpired" class="expired-tip">订单已超过支付时限，系统将自动取消</span>
          </div>

          <div v-if="order.status === 'CANCELLED'" class="cancel-note">
            <el-icon><CircleCloseFilled /></el-icon>
            <div>
              <strong>取消原因</strong>
              <span>{{ order.cancelReason || '订单已取消' }}</span>
              <small v-if="order.cancelTime">取消时间：{{ formatDateTimeFull(order.cancelTime) }}</small>
            </div>
          </div>

          <div v-if="isCancelRejected && !isCancelRequest && order.status === 'PAID'" class="reject-note">
            <el-icon><WarningFilled /></el-icon>
            <div>
              <strong>取消申请未通过</strong>
              <span>{{ cancelBody || '如有疑问请联系门店店员' }}</span>
            </div>
          </div>

          <div class="hero-actions">
            <template v-if="order.status === 'PENDING_PAYMENT'">
              <el-button type="primary" size="large" round :disabled="isExpired" @click="openPay">
                <el-icon style="margin-right: 5px"><Wallet /></el-icon>立即支付
              </el-button>
              <el-button size="large" round :loading="cancelling" @click="cancelOrder">取消订单</el-button>
            </template>
            <template v-else-if="order.status === 'PAID'">
              <span v-if="isCancelRequest" class="chip chip-warning">取消申请待店员确认</span>
              <el-button v-else-if="!isCancelRejected" type="warning" plain round size="large" :loading="requesting" @click="requestCancel">
                申请取消
              </el-button>
            </template>
            <template v-else-if="order.status === 'CANCELLED'">
              <el-button type="primary" size="large" round @click="router.push('/customer/menu')">再来一单</el-button>
            </template>
            <span v-if="order.status === 'MAKING'" class="chip chip-primary">咖啡师正在制作，请稍候</span>
            <span v-if="order.status === 'COMPLETED' && order.called === 1" class="chip chip-success">已为您叫号</span>
          </div>

          <p v-if="order.status === 'PAID' && !isCancelRequest && !isCancelRejected" class="hero-tip">
            已支付订单在店员接单前可以申请取消，需等待店员确认。
          </p>
          <p v-if="order.status === 'PENDING_PAYMENT'" class="hero-tip">
            超过 15 分钟未支付，订单将自动取消并释放库存。
          </p>
        </div>

        <div v-if="order.pickupNo" class="hero-pickup">
          <small>取餐号</small>
          <strong class="num">{{ order.pickupNo }}</strong>
          <span>PICKUP NUMBER</span>
        </div>
        <div v-else class="hero-cup">
          <DrinkVisual name="latte" size="lg" />
        </div>
      </section>

      <!-- 订单进度 -->
      <section v-if="order.status !== 'CANCELLED'" class="panel progress-panel">
        <div class="progress-steps">
          <div
            v-for="(label, i) in STEPS"
            :key="label"
            class="progress-step"
            :class="{ done: i < activeStep || (order.status === 'COMPLETED' && i === activeStep), current: i === activeStep && order.status !== 'COMPLETED' }"
          >
            <div class="step-circle">
              <el-icon v-if="i < activeStep || (order.status === 'COMPLETED' && i === activeStep)"><Check /></el-icon>
              <span v-else class="num">{{ i + 1 }}</span>
            </div>
            <span class="step-label">{{ label }}</span>
            <i v-if="i < STEPS.length - 1" class="step-line" :class="{ active: i < activeStep }"></i>
          </div>
        </div>
      </section>

      <div class="detail-grid">
        <!-- 商品明细 -->
        <section class="panel items-panel">
          <div class="panel-header">
            <h2 class="panel-title">商品明细</h2>
            <span class="panel-desc">共 {{ itemCount }} 件</span>
          </div>
          <div class="item-list">
            <div v-for="item in detail.items" :key="item.id" class="detail-item">
              <div class="detail-thumb">
                <DrinkVisual :name="item.productName" :image-url="item.imageUrl" size="sm" />
              </div>
              <div class="detail-item-main">
                <div class="detail-item-name">{{ item.productName }}</div>
                <div v-if="item.specText" class="detail-item-spec">{{ item.specText }}</div>
                <div class="detail-item-price">
                  <span class="num">¥{{ formatMoney(item.unitPrice) }}</span>
                  <span class="qty num">× {{ item.quantity }}</span>
                </div>
              </div>
              <div class="detail-item-subtotal num">¥{{ formatMoney(item.subtotal) }}</div>
            </div>
          </div>
          <div class="amount-box">
            <div class="amount-row"><span>商品总额</span><span class="val">¥{{ formatMoney(order.totalAmount) }}</span></div>
            <div v-if="Number(order.discountAmount) > 0" class="amount-row">
              <span>优惠抵扣</span><span class="val discount-val">- ¥{{ formatMoney(order.discountAmount) }}</span>
            </div>
            <div class="amount-row total"><span>实付金额</span><span class="val num">¥{{ formatMoney(order.payAmount) }}</span></div>
          </div>
          <div v-if="detail.couponName" class="used-coupon">
            <el-icon><Ticket /></el-icon>已使用优惠券：{{ detail.couponName }}
          </div>
        </section>

        <!-- 订单信息 -->
        <aside class="side-col">
          <section class="panel info-panel">
            <div class="panel-header">
              <h2 class="panel-title">订单信息</h2>
            </div>
            <dl class="info-list">
              <div class="info-row"><dt>下单时间</dt><dd>{{ formatDateTimeFull(order.createdAt) }}</dd></div>
              <div class="info-row" v-if="order.payTime"><dt>支付时间</dt><dd>{{ formatDateTimeFull(order.payTime) }}</dd></div>
              <div class="info-row" v-if="order.acceptTime"><dt>接单时间</dt><dd>{{ formatDateTimeFull(order.acceptTime) }}</dd></div>
              <div class="info-row" v-if="order.completeTime"><dt>完成时间</dt><dd>{{ formatDateTimeFull(order.completeTime) }}</dd></div>
              <div class="info-row"><dt>订单备注</dt><dd>{{ order.remark || '无' }}</dd></div>
              <div class="info-row"><dt>取餐方式</dt><dd>到店自取</dd></div>
            </dl>
          </section>
          <div class="help-card">
            <el-icon><Service /></el-icon>
            <div>
              <strong>需要帮助？</strong>
              <p>如需修改订单或有任何疑问，请到吧台联系店员。</p>
            </div>
          </div>
        </aside>
      </div>
    </template>

    <!-- 模拟支付 -->
    <el-dialog v-model="payVisible" width="440px" :close-on-click-modal="!paying" :close-on-press-escape="!paying" :show-close="!paying">
      <template #header>
        <div class="pay-head">
          <div class="eyebrow">CHECKOUT</div>
          <h3>确认支付</h3>
        </div>
      </template>
      <div class="pay-amount">
        <small>本次应付</small>
        <div class="pay-number num"><small>¥</small>{{ formatMoney(order && order.payAmount) }}</div>
        <span class="pay-order-no num">{{ order && order.orderNo }}</span>
      </div>
      <div class="pay-label">选择支付方式</div>
      <div class="pay-methods">
        <button
          v-for="m in PAY_METHODS"
          :key="m.value"
          type="button"
          class="pay-method"
          :class="{ active: payMethod === m.value }"
          :aria-pressed="payMethod === m.value"
          @click="payMethod = m.value"
        >
          <span class="pay-icon" :style="{ background: m.bg, color: m.color }"><el-icon :size="20"><component :is="m.icon" /></el-icon></span>
          <span class="pay-name">{{ m.label }}</span>
          <el-icon v-if="payMethod === m.value" class="pay-check"><CircleCheckFilled /></el-icon>
        </button>
      </div>
      <p class="pay-note"><el-icon><InfoFilled /></el-icon>这是模拟支付，仅用于演示，不会产生真实扣款。</p>
      <template #footer>
        <div class="dialog-actions">
          <el-button size="large" :disabled="paying" @click="payVisible = false">取消</el-button>
          <el-button type="primary" size="large" :loading="paying" @click="doPay">确认支付 ¥{{ formatMoney(order && order.payAmount) }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 取餐叫号 -->
    <el-dialog v-model="callVisible" width="400px" align-center :close-on-click-modal="false" class="call-dialog" @closed="onCallClosed">
      <div class="call-content">
        <div class="call-ring">
          <el-icon><Bell /></el-icon>
        </div>
        <div class="eyebrow">NOW SERVING</div>
        <h3>您的咖啡好了</h3>
        <p>请凭取餐号到吧台取餐</p>
        <div class="call-pickup num">{{ order && order.pickupNo }}</div>
      </div>
      <template #footer>
        <el-button type="primary" size="large" round class="call-btn" @click="callVisible = false">我知道了，去取餐</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, DocumentDelete, Timer, CircleCloseFilled, WarningFilled, Wallet,
  Check, Ticket, Service, CircleCheckFilled, InfoFilled, Bell, ChatDotRound, CreditCard, Coin
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, formatDateTimeFull } from '@/utils/helpers'
import DrinkVisual from '@/components/DrinkVisual.vue'

const route = useRoute()
const router = useRouter()
const orderId = route.params.id

const STEPS = ['待支付', '已支付', '制作中', '已完成']
const PAY_METHODS = [
  { value: 'ALIPAY', label: '支付宝', icon: Wallet, bg: '#e8f2ff', color: '#1677ff' },
  { value: 'WECHAT', label: '微信支付', icon: ChatDotRound, bg: '#e6f7ee', color: '#07c160' },
  { value: 'BALANCE', label: '余额支付', icon: Coin, bg: '#faecd9', color: '#b4753d' }
]

const detail = ref(null)
const loading = ref(true)
const loadError = ref('')
const payVisible = ref(false)
const payMethod = ref('ALIPAY')
const paying = ref(false)
const cancelling = ref(false)
const requesting = ref(false)
const callVisible = ref(false)
const acknowledging = ref(false)
const now = ref(Date.now())
let timer = null
let tickTimer = null
let lastCalled = -1
let polling = false
let unmounted = false

const order = computed(() => (detail.value ? detail.value.order : null))
const activeStep = computed(() => {
  const map = { PENDING_PAYMENT: 0, PAID: 1, MAKING: 2, COMPLETED: 3 }
  return order.value ? (map[order.value.status] ?? 0) : 0
})
const isCancelRequest = computed(() =>
  !!(order.value && order.value.cancelReason && order.value.cancelReason.startsWith('【申请取消】'))
)
const isCancelRejected = computed(() =>
  !!(order.value && order.value.cancelReason && order.value.cancelReason.startsWith('【驳回取消】'))
)
const cancelBody = computed(() => {
  if (!order.value || !order.value.cancelReason) return ''
  return order.value.cancelReason.replace(/^【(驳回取消|申请取消)】/, '')
})
const itemCount = computed(() =>
  detail.value && detail.value.items ? detail.value.items.reduce((s, i) => s + (Number(i.quantity) || 0), 0) : 0
)

const headline = computed(() => {
  const map = {
    PENDING_PAYMENT: '等待支付',
    PAID: '已支付，等待接单',
    MAKING: '咖啡师正在制作',
    COMPLETED: '已完成，请取餐',
    CANCELLED: '订单已取消'
  }
  return (order.value && map[order.value.status]) || '订单详情'
})
const hint = computed(() => {
  const o = order.value
  if (!o) return ''
  if (o.status === 'PENDING_PAYMENT') return '完成支付后，店员会尽快为您接单制作。'
  if (o.status === 'PAID') return '门店已收到您的订单，请稍候，店员接单后开始制作。'
  if (o.status === 'MAKING') return (o.called === 1 ? `取餐号 ${o.pickupNo || ''} 已叫号，请前往吧台取餐。` : '请留意叫号提示，也可以凭取餐号到吧台询问。')
  if (o.status === 'COMPLETED') return '您的咖啡已完成，请凭取餐号取餐，祝您享用愉快。'
  if (o.status === 'CANCELLED') return '订单已取消，库存和优惠券已为您退回（如有）。'
  return ''
})

const parsedExpire = computed(() => {
  const raw = order.value && order.value.expireTime
  if (!raw) return NaN
  const t = new Date(String(raw).replace(' ', 'T')).getTime()
  return t
})
const isExpired = computed(() => order.value && order.value.status === 'PENDING_PAYMENT' && !Number.isNaN(parsedExpire.value) && now.value >= parsedExpire.value)
const countdownText = computed(() => {
  if (Number.isNaN(parsedExpire.value)) return ''
  const ms = parsedExpire.value - now.value
  if (ms <= 0) return '00:00'
  const total = Math.floor(ms / 1000)
  const m = String(Math.floor(total / 60)).padStart(2, '0')
  const s = String(total % 60).padStart(2, '0')
  return `${m}:${s}`
})

onMounted(async () => {
  await loadData(true)
  if (!unmounted && !loadError.value) {
    timer = setInterval(() => loadData(false), 5000)
  }
  tickTimer = setInterval(() => { now.value = Date.now() }, 1000)
})

onUnmounted(() => {
  unmounted = true
  if (timer) clearInterval(timer)
  if (tickTimer) clearInterval(tickTimer)
})

async function loadData(first = false) {
  if (polling) return
  polling = true
  if (first) loading.value = true
  try {
    const data = await request.get(`/orders/${orderId}`)
    detail.value = data
    if (first) loadError.value = ''
    checkCall()
  } catch (e) {
    if (first && !detail.value) loadError.value = (e && e.message) || '订单不存在，或者您无权查看该订单。'
  } finally {
    polling = false
    loading.value = false
  }
}

function checkCall() {
  const o = order.value
  if (!o) return
  if ((o.status === 'MAKING' || o.status === 'COMPLETED') && o.called === 1 && lastCalled !== 1) {
    lastCalled = 1
    callVisible.value = true
  } else if (o.called !== 1 && lastCalled === 1) {
    lastCalled = 0
  }
}

function openPay() {
  if (isExpired.value) {
    ElMessage.warning('订单已超过支付时限')
    return
  }
  payMethod.value = 'ALIPAY'
  payVisible.value = true
}

async function doPay() {
  if (paying.value) return
  paying.value = true
  try {
    await request.post('/payments/pay', { orderNo: order.value.orderNo, payMethod: payMethod.value })
    ElMessage.success('支付成功，已通知门店接单')
    payVisible.value = false
    await loadData(false)
  } finally {
    paying.value = false
  }
}

async function cancelOrder() {
  try {
    await ElMessageBox.confirm('取消后库存和优惠券会退回，确定取消这笔订单吗？', '取消订单', {
      type: 'warning', confirmButtonText: '确定取消', cancelButtonText: '再想想'
    })
  } catch (e) { return }
  cancelling.value = true
  try {
    await request.put(`/orders/${orderId}/cancel`, { reason: '顾客主动取消' })
    ElMessage.success('订单已取消')
    await loadData(false)
  } finally {
    cancelling.value = false
  }
}

async function requestCancel() {
  let value = ''
  try {
    const res = await ElMessageBox.prompt('请填写取消原因，店员会在看到申请后为您处理。', '申请取消', {
      confirmButtonText: '提交申请',
      cancelButtonText: '返回',
      inputPlaceholder: '例如：临时有事，无法到店取餐',
      inputValidator: (v) => !v || v.trim().length <= 100 || '取消原因最多 100 个字符'
    })
    value = res.value
  } catch (e) { return }
  requesting.value = true
  try {
    await request.put(`/orders/${orderId}/cancel`, { reason: (value || '').trim() || '顾客申请取消' })
    ElMessage.success('取消申请已提交，等待店员确认')
    await loadData(false)
  } finally {
    requesting.value = false
  }
}

async function acknowledgeCall() {
  if (acknowledging.value) return
  if (!order.value || order.value.called !== 1) return
  acknowledging.value = true
  try {
    await request.put(`/orders/${orderId}/call/ack`)
    lastCalled = 0
    if (detail.value && detail.value.order) detail.value.order.called = 0
  } catch (e) {
    // 失败时保持 lastCalled=1，避免反复弹窗；下次轮询/刷新后恢复
  } finally {
    acknowledging.value = false
  }
}

function onCallClosed() {
  if (order.value && order.value.called === 1) acknowledgeCall()
}
</script>

<style scoped>
.order-detail-page { max-width: 1120px; }
.back-link { display: inline-flex; align-items: center; gap: 5px; border: none; background: transparent; padding: 4px 0; margin-bottom: 14px; color: var(--muted); font-family: inherit; font-size: 13px; cursor: pointer; }
.back-link:hover { color: var(--coffee-700); }

.hero { display: flex; justify-content: space-between; align-items: center; gap: 24px; padding: 32px 36px; overflow: hidden; position: relative; }
.hero-skeleton { padding: 30px; }
.hero-PENDING_PAYMENT { background: linear-gradient(120deg, #fffaf1 0%, #fdf0dc 100%); border-color: #f1dfc6; }
.hero-PAID { background: linear-gradient(120deg, #f6f9fd 0%, #e9f1fa 100%); border-color: #d9e4f1; }
.hero-MAKING { background: linear-gradient(120deg, #fbf5ec 0%, #f4e2ca 100%); border-color: #ecd6ba; }
.hero-COMPLETED { background: linear-gradient(120deg, #f5faf5 0%, #e5f1e8 100%); border-color: #d5e6da; }
.hero-CANCELLED { background: linear-gradient(120deg, #faf8f6 0%, #f1ece7 100%); border-color: var(--line); }
.hero-main { flex: 1; min-width: 0; }
.hero-eyebrow { font-size: 11px; letter-spacing: 1.6px; color: var(--muted); font-weight: 600; }
.hero-eyebrow .sep { margin: 0 4px; opacity: 0.5; }
.hero-eyebrow .num { letter-spacing: 0.3px; }
.hero-title { margin: 13px 0 8px; font-family: var(--font-display); font-weight: 700; font-size: 34px; color: var(--coffee-900); line-height: 1.25; }
.hero-sub { margin: 0; color: var(--ink-soft); font-size: 13.5px; line-height: 1.7; max-width: 480px; }
.hero-actions { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-top: 20px; }
.hero-tip { margin: 14px 0 0; font-size: 11.5px; color: var(--muted); }
.countdown { display: inline-flex; align-items: center; flex-wrap: wrap; gap: 7px; margin-top: 15px; padding: 7px 14px; border-radius: 99px; background: rgba(255, 255, 255, 0.72); border: 1px solid rgba(189, 122, 39, 0.22); color: var(--warning); font-size: 12.5px; }
.countdown strong { font-size: 16px; letter-spacing: 1px; }
.countdown .expired-tip { color: var(--danger); font-size: 11.5px; }
.cancel-note, .reject-note { display: flex; gap: 9px; align-items: flex-start; margin-top: 15px; padding: 11px 14px; border-radius: 12px; background: rgba(255, 255, 255, 0.65); font-size: 12.5px; color: var(--ink-soft); max-width: 520px; }
.cancel-note > .el-icon { color: var(--muted); font-size: 17px; margin-top: 1px; flex-shrink: 0; }
.reject-note > .el-icon { color: var(--warning); font-size: 17px; margin-top: 1px; flex-shrink: 0; }
.cancel-note strong, .reject-note strong { display: block; color: var(--ink); font-size: 12px; margin-bottom: 2px; }
.cancel-note div, .reject-note div { display: flex; flex-direction: column; align-items: flex-start; }
.cancel-note small { margin-top: 3px; color: var(--muted); font-size: 11px; }
.hero-pickup { display: flex; flex-direction: column; align-items: center; justify-content: center; min-width: 168px; padding: 14px 22px; border-radius: 24px; background: rgba(255, 255, 255, 0.7); border: 1px dashed rgba(112, 69, 45, 0.24); flex-shrink: 0; }
.hero-pickup small { font-size: 11px; letter-spacing: 2px; color: var(--muted); }
.hero-pickup strong { font-family: var(--font-number); font-size: 52px; line-height: 1.15; color: var(--coffee-800); margin: 2px 0; letter-spacing: 1px; }
.hero-pickup > span { font-size: 9px; letter-spacing: 2.2px; color: var(--muted-light); }
.hero-cup { width: 176px; flex-shrink: 0; display: none; }
@media (min-width: 900px) { .hero-cup { display: block; } }

.progress-panel { margin-top: 16px; padding: 22px 28px 18px; }
.progress-steps { display: flex; justify-content: space-between; }
.progress-step { flex: 1; position: relative; display: flex; flex-direction: column; align-items: center; gap: 8px; }
.step-circle { width: 32px; height: 32px; border-radius: 50%; display: grid; place-items: center; background: var(--cream-100); color: var(--muted); font-size: 12.5px; font-weight: 600; border: 2px solid transparent; position: relative; z-index: 2; transition: all 0.3s; }
.progress-step.done .step-circle { background: var(--coffee-600); color: #fff; }
.progress-step.current .step-circle { background: var(--gold-100); color: var(--coffee-700); border-color: var(--caramel-500); box-shadow: 0 0 0 4px rgba(201, 138, 75, 0.15); }
.step-label { font-size: 12.5px; color: var(--muted); }
.progress-step.done .step-label { color: var(--ink-soft); }
.progress-step.current .step-label { color: var(--coffee-800); font-weight: 700; }
.step-line { position: absolute; top: 16px; left: 50%; width: 100%; height: 2px; background: var(--line); z-index: 1; }
.step-line.active { background: var(--coffee-400); }

.detail-grid { display: grid; grid-template-columns: minmax(0, 1.55fr) minmax(260px, 1fr); gap: 16px; margin-top: 16px; align-items: start; }
.items-panel { padding: 24px 26px; }
.item-list { margin-top: 4px; }
.detail-item { display: flex; align-items: center; gap: 14px; padding: 14px 0; border-bottom: 1px solid var(--line-soft); }
.detail-item:last-child { border-bottom: none; }
.detail-thumb { width: 58px; height: 58px; border-radius: 13px; overflow: hidden; flex-shrink: 0; }
.detail-thumb :deep(.drink) { height: 100%; aspect-ratio: auto; }
.detail-item-main { flex: 1; min-width: 0; }
.detail-item-name { font-weight: 600; color: var(--coffee-900); font-size: 14.5px; }
.detail-item-spec { font-size: 11.5px; color: var(--muted); margin-top: 2px; }
.detail-item-price { display: flex; gap: 8px; align-items: center; margin-top: 5px; font-size: 12px; color: var(--muted); }
.detail-item-price .qty { color: var(--ink-soft); font-weight: 600; }
.detail-item-subtotal { font-weight: 700; font-size: 15px; color: var(--coffee-800); }
.amount-box { margin-top: 12px; padding-top: 14px; border-top: 1px dashed var(--line); }
.amount-row.total { font-size: 15px; }
.amount-row.total .val { font-size: 26px; color: var(--caramel-600); }
.discount-val { color: var(--danger) !important; }
.used-coupon { display: flex; align-items: center; gap: 5px; margin-top: 10px; font-size: 12px; color: var(--caramel-600); background: var(--gold-100); border-radius: 10px; padding: 7px 10px; }

.side-col { display: flex; flex-direction: column; gap: 14px; }
.info-panel { padding: 24px 24px 16px; }
.info-list { margin: 0; padding: 0; }
.info-row { display: flex; gap: 12px; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed var(--line-soft); font-size: 12.5px; }
.info-row:last-child { border-bottom: none; }
.info-row dt { color: var(--muted); flex-shrink: 0; }
.info-row dd { margin: 0; color: var(--ink); text-align: right; overflow-wrap: anywhere; }
.help-card { display: flex; gap: 10px; padding: 16px 18px; border-radius: 16px; background: var(--coffee-800); color: #f3e6d7; }
.help-card > .el-icon { font-size: 20px; color: var(--caramel-300); margin-top: 2px; }
.help-card strong { font-size: 13px; }
.help-card p { margin: 3px 0 0; font-size: 11.5px; color: #d8c4b0; line-height: 1.7; }

.pay-head h3 { margin: 4px 0 0; font-family: var(--font-display); font-size: 20px; color: var(--coffee-900); }
.pay-head .eyebrow { font-size: 10px; }
.pay-amount { text-align: center; padding: 14px 0 18px; }
.pay-amount > small { font-size: 12px; color: var(--muted); letter-spacing: 1px; }
.pay-number { font-size: 44px; font-weight: 700; color: var(--coffee-900); line-height: 1.25; margin: 3px 0 4px; }
.pay-number small { font-size: 20px; margin-right: 3px; }
.pay-order-no { font-size: 11px; color: var(--muted-light); letter-spacing: 0.4px; }
.pay-label { font-size: 12px; color: var(--muted); margin-bottom: 8px; }
.pay-methods { display: flex; flex-direction: column; gap: 8px; }
.pay-method { display: flex; align-items: center; gap: 10px; width: 100%; padding: 10px 12px; border-radius: 13px; border: 1px solid var(--line); background: var(--white); cursor: pointer; font-family: inherit; text-align: left; transition: all 0.16s; }
.pay-method:hover { border-color: var(--caramel-400); }
.pay-method.active { border-color: var(--coffee-500); background: #fdf8f2; box-shadow: 0 0 0 2px rgba(138, 90, 59, 0.08); }
.pay-icon { width: 38px; height: 38px; border-radius: 11px; display: grid; place-items: center; flex-shrink: 0; }
.pay-name { flex: 1; font-size: 13.5px; font-weight: 600; color: var(--ink); }
.pay-check { color: var(--coffee-600); font-size: 19px; }
.pay-note { display: flex; align-items: center; gap: 5px; margin: 12px 0 0; font-size: 11px; color: var(--muted); line-height: 1.6; }
.dialog-actions { display: flex; justify-content: flex-end; gap: 10px; }

.call-content { text-align: center; padding: 4px 0 8px; }
.call-ring { width: 64px; height: 64px; border-radius: 50%; margin: 0 auto 14px; display: grid; place-items: center; background: var(--gold-100); color: var(--caramel-600); font-size: 29px; animation: ringPulse 2s infinite; }
@keyframes ringPulse { 0%, 100% { box-shadow: 0 0 0 0 rgba(201, 138, 75, 0.3); } 50% { box-shadow: 0 0 0 12px rgba(201, 138, 75, 0); } }
.call-content h3 { margin: 8px 0 4px; font-family: var(--font-display); font-size: 26px; color: var(--coffee-900); }
.call-content p { margin: 0; font-size: 12.5px; color: var(--muted); }
.call-pickup { margin-top: 12px; font-size: 62px; font-weight: 700; letter-spacing: 2px; color: var(--caramel-600); line-height: 1.15; }
.call-btn { width: 100%; }
:deep(.call-dialog .el-dialog__footer) { text-align: center; }

@media (max-width: 860px) {
  .detail-grid { grid-template-columns: 1fr; }
  .hero { padding: 24px 22px; }
  .hero-title { font-size: 28px; }
  .hero-pickup { min-width: 128px; padding: 10px 14px; border-radius: 18px; }
  .hero-pickup strong { font-size: 38px; }
}
@media (max-width: 600px) {
  .hero { flex-wrap: wrap; gap: 14px; padding: 20px 17px; }
  .hero-title { font-size: 25px; }
  .hero-pickup { flex-direction: row; gap: 8px; width: 100%; min-width: 0; padding: 9px 16px; justify-content: flex-start; }
  .hero-pickup strong { font-size: 28px; margin: 0; }
  .hero-pickup > span { margin-left: auto; }
  .hero-pickup small { letter-spacing: 1px; }
  .hero-actions .el-button { flex: 1; margin-left: 0; }
  .progress-panel { padding: 16px 12px 14px; }
  .step-label { font-size: 11px; }
  .items-panel, .info-panel { padding: 17px 15px; }
  .hero-title { font-size: 23px; }
  .dialog-actions .el-button { flex: 1; margin-left: 0; }
}
</style>
