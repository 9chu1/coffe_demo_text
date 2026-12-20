<template>
  <div class="page admin-order-detail">
    <div class="top-line">
      <el-button text class="back-btn" @click="goBack"><el-icon><ArrowLeft /></el-icon>返回订单列表</el-button>
      <span class="order-stamp num" v-if="detail">ORDER #{{ detail.order.orderNo?.slice(-6) }}</span>
    </div>

    <div v-if="loading && !detail" class="panel detail-skeleton">
      <div class="skeleton" style="height: 18px; width: 30%; margin-bottom: 16px"></div>
      <div class="skeleton" style="height: 124px; width: 100%; margin-bottom: 16px"></div>
      <div class="skeleton" style="height: 190px; width: 100%"></div>
    </div>
    <div v-else-if="!detail" class="panel empty-box">
      <div class="empty-icon"><el-icon><Document /></el-icon></div>
      <p class="empty-title">没有找到这笔订单</p>
      <p class="empty-desc">订单可能不存在，或已被删除。</p>
      <el-button type="primary" round @click="goBack">返回订单列表</el-button>
    </div>

    <template v-else>
      <section class="hero-card" :class="'hero-' + order.status">
        <div class="hero-left">
          <span class="hero-chip">{{ statusText(order.status) }}</span>
          <p class="hero-eyebrow">ORDER DETAIL</p>
          <h1 class="hero-title">{{ heroTitle }}</h1>
          <div class="hero-meta">
            <span><el-icon><Document /></el-icon>订单号 <b class="num">{{ order.orderNo }}</b></span>
            <span><el-icon><Clock /></el-icon>下单时间 <b class="num">{{ formatDateTime(order.createdAt) }}</b></span>
          </div>
        </div>
        <div class="hero-pickup">
          <small>取餐号</small>
          <strong class="num">{{ order.pickupNo || '—' }}</strong>
          <span>{{ order.pickupNo ? '支付成功后生成' : '尚未支付，暂无取餐号' }}</span>
        </div>
      </section>

      <section v-if="order.status === 'CANCELLED' || order.cancelReason" class="cancel-banner">
        <el-icon><WarningFilled /></el-icon>
        <div>
          <strong>取消 / 申请记录</strong>
          <span>{{ order.cancelReason || '未填写取消原因' }}<template v-if="order.cancelTime"> · {{ formatDateTime(order.cancelTime) }}</template></span>
        </div>
      </section>

      <div class="detail-grid">
        <div class="col-main">
          <section class="panel items-panel">
            <div class="panel-header">
              <h3 class="panel-title">商品明细</h3>
              <span class="panel-desc">共 {{ totalQuantity }} 件 · {{ detail.items?.length || 0 }} 种商品</span>
            </div>
            <ul class="order-items">
              <li v-for="(item, idx) in detail.items || []" :key="idx" class="order-item">
                <DrinkVisual :name="item.productName" :image-url="item.imageUrl" size="sm" class="item-thumb" />
                <div class="item-info">
                  <strong>{{ item.productName }}</strong>
                  <span class="spec">{{ item.specText || '默认规格' }}</span>
                  <small class="num">¥{{ formatMoney(item.unitPrice) }} × {{ item.quantity }}</small>
                </div>
                <strong class="item-subtotal num">¥{{ formatMoney(item.subtotal) }}</strong>
              </li>
            </ul>
            <div class="amount-box">
              <div class="amount-row"><span>商品总额</span><span class="num">¥{{ formatMoney(order.totalAmount) }}</span></div>
              <div class="amount-row discount"><span>优惠金额{{ detail.couponName ? ' · ' + detail.couponName : '' }}</span><span class="num">-¥{{ formatMoney(order.discountAmount || 0) }}</span></div>
              <div class="amount-row total"><span>实付金额</span><strong class="num">¥{{ formatMoney(order.payAmount) }}</strong></div>
            </div>
          </section>
        </div>

        <aside class="col-side">
          <section class="panel customer-panel">
            <div class="panel-header"><h3 class="panel-title">顾客信息</h3></div>
            <div class="customer-row">
              <span class="avatar-letter">{{ (detail.customerName || detail.username || '客').slice(0, 1).toUpperCase() }}</span>
              <div class="customer-name"><strong>{{ detail.customerName || detail.username || '顾客' }}</strong><span>@{{ detail.username || '—' }}</span></div>
            </div>
            <dl class="info-list">
              <div><dt>顾客账号</dt><dd>{{ detail.username || '—' }}</dd></div>
              <div><dt>顾客姓名</dt><dd>{{ detail.customerName || '未填写' }}</dd></div>
              <div><dt>手机号</dt><dd class="num">{{ detail.customerPhone || '未填写' }}</dd></div>
              <div><dt>使用优惠券</dt><dd>{{ detail.couponName || '未使用' }}</dd></div>
              <div><dt>订单备注</dt><dd :class="{ empty: !order.remark }">{{ order.remark || '无' }}</dd></div>
            </dl>
          </section>

          <section class="panel timeline-panel">
            <div class="panel-header"><h3 class="panel-title">订单时间线</h3></div>
            <ol class="timeline">
              <li v-for="node in timeline" :key="node.label" class="timeline-node" :class="{ current: node.key === currentNodeKey }">
                <i class="node-dot"></i>
                <div class="node-body"><strong>{{ node.label }}</strong><span class="num">{{ node.time ? formatDateTime(node.time) : '未发生' }}</span></div>
              </li>
            </ol>
            <p class="timeline-note"><el-icon><InfoFilled /></el-icon>只展示实际发生的订单节点，时间以后端记录为准。</p>
          </section>
        </aside>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Document, Clock, WarningFilled, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { statusText, formatMoney, formatDateTime } from '@/utils/helpers'
import DrinkVisual from '@/components/DrinkVisual.vue'

const route = useRoute()
const router = useRouter()
const detail = ref(null)
const loading = ref(true)

const order = computed(() => detail.value?.order || {})
const totalQuantity = computed(() => (detail.value?.items || []).reduce((s, i) => s + (Number(i.quantity) || 0), 0))

const heroTitle = computed(() => {
  switch (order.value.status) {
    case 'PENDING_PAYMENT': return '等待顾客完成支付'
    case 'PAID': return '已支付，等待店员接单'
    case 'MAKING': return '店员正在制作这份订单'
    case 'COMPLETED': return '订单已完成'
    case 'CANCELLED': return '这笔订单已取消'
    default: return '订单详情'
  }
})

const timeline = computed(() => {
  const o = order.value
  const nodes = [
    { key: 'createdAt', label: '提交订单', time: o.createdAt },
    { key: 'payTime', label: '支付成功', time: o.payTime },
    { key: 'acceptTime', label: '店员接单', time: o.acceptTime },
    { key: 'completeTime', label: '制作完成', time: o.completeTime }
  ]
  if (o.cancelTime) nodes.push({ key: 'cancelTime', label: '订单取消', time: o.cancelTime })
  return nodes.filter(n => n.time)
})
const currentNodeKey = computed(() => {
  const tl = timeline.value
  return tl.length ? tl[tl.length - 1].key : ''
})

async function loadData() {
  loading.value = true
  try {
    detail.value = await request.get(`/admin/orders/${route.params.id}`)
  } catch (e) {
    detail.value = null
  } finally {
    loading.value = false
  }
}

function goBack() { router.push('/admin/orders') }

onMounted(loadData)
</script>

<style scoped>
.admin-order-detail { max-width: 1200px; }
.top-line { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.back-btn { padding-left: 0; color: var(--muted); font-size: 12.5px; }
.back-btn:hover { color: var(--coffee-700); }
.order-stamp { font-size: 10.5px; letter-spacing: 1.2px; color: var(--muted-light); }
.detail-skeleton { padding: 24px; }

.hero-card { display: flex; align-items: stretch; justify-content: space-between; gap: 20px; padding: 28px 32px; border-radius: 24px; margin-bottom: 15px; background: linear-gradient(125deg, #2e1e15, #593725 55%, #8f5d3b); color: #fff5e9; box-shadow: var(--shadow-lg); position: relative; overflow: hidden; }
.hero-card::after { content: ''; position: absolute; right: 18%; top: -80px; width: 240px; height: 240px; border-radius: 50%; background: radial-gradient(circle, rgba(224, 166, 106, 0.2), transparent 68%); }
.hero-left { position: relative; z-index: 1; min-width: 0; }
.hero-chip { display: inline-block; padding: 3px 11px; border-radius: 99px; font-size: 11px; background: rgba(255, 255, 255, 0.16); color: #ffeed8; }
.hero-eyebrow { margin: 12px 0 4px; font-size: 10px; letter-spacing: 2.2px; color: #d8b998; }
.hero-title { margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 3vw, 30px); line-height: 1.35; }
.hero-meta { display: flex; flex-wrap: wrap; gap: 6px 18px; margin-top: 15px; font-size: 11.5px; color: #d9c2ad; }
.hero-meta span { display: inline-flex; align-items: center; gap: 5px; }
.hero-meta b { font-weight: 500; color: #fff4e6; }
.hero-pickup { position: relative; z-index: 1; flex-shrink: 0; align-self: center; min-width: 150px; padding: 12px 20px; border-radius: 18px; background: rgba(255, 248, 237, 0.96); color: var(--coffee-800); text-align: center; transform: rotate(-2deg); box-shadow: 0 14px 30px rgba(0, 0, 0, 0.18); display: flex; flex-direction: column; align-items: center; }
.hero-pickup small { font-size: 9.5px; letter-spacing: 2.4px; color: var(--muted); }
.hero-pickup strong { font-size: 42px; line-height: 1.15; letter-spacing: 0.8px; }
.hero-pickup span { font-size: 9.5px; color: var(--muted-light); }
.hero-completed { background: linear-gradient(125deg, #2c3e33, #4b7058 58%, #7b9a80); }
.hero-cancelled { background: linear-gradient(125deg, #342e2a, #665b52 60%, #8b7e70); }
.hero-paid { background: linear-gradient(125deg, #2b332e, #445d4e 58%, #6d8b78); }
.hero-cancelled .hero-pickup, .hero-paid .hero-pickup { display: none; }
.hero-making { background: linear-gradient(125deg, #342417, #6c4426 58%, #a06c40); }

.cancel-banner { display: flex; gap: 9px; align-items: flex-start; padding: 12px 15px; margin-bottom: 15px; border-radius: 14px; background: #f8ede1; border: 1px solid #edd9c4; color: #7f5b3d; }
.cancel-banner > .el-icon { margin-top: 2px; font-size: 16px; }
.cancel-banner div { display: flex; flex-direction: column; gap: 1px; line-height: 1.55; }
.cancel-banner strong { font-size: 12px; }
.cancel-banner span { font-size: 12px; opacity: 0.85; overflow-wrap: anywhere; }

.detail-grid { display: grid; grid-template-columns: minmax(0, 1.45fr) minmax(280px, 0.9fr); gap: 16px; align-items: start; }
.col-main, .col-side { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.col-main .panel, .col-side .panel { padding: 20px 21px; }
.order-items { list-style: none; margin: 14px 0 0; padding: 0; display: flex; flex-direction: column; }
.order-item { display: flex; align-items: center; gap: 12px; padding: 11px 0; border-bottom: 1px dashed var(--line-soft); }
.order-item:first-child { padding-top: 2px; }
.item-thumb { width: 60px; height: 54px; border-radius: 12px; overflow: hidden; flex-shrink: 0; }
.item-info { display: flex; flex-direction: column; gap: 2px; flex: 1; min-width: 0; }
.item-info strong { font-size: 13.5px; font-weight: 600; color: var(--coffee-900); }
.item-info .spec { font-size: 11.5px; color: var(--muted); overflow-wrap: anywhere; }
.item-info small { font-size: 11px; color: var(--muted-light); }
.item-subtotal { font-size: 14px; color: var(--coffee-900); flex-shrink: 0; }
.amount-box { margin-top: 14px; padding-top: 13px; display: flex; flex-direction: column; gap: 8px; }
.amount-row { display: flex; justify-content: space-between; align-items: baseline; font-size: 12.5px; color: var(--muted); }
.amount-row.discount .num { color: var(--danger); }
.amount-row.total { margin-top: 4px; padding-top: 11px; border-top: 1px dashed var(--line); align-items: center; color: var(--ink); font-size: 13px; }
.amount-row.total strong { font-size: 24px; color: var(--caramel-600); }

.customer-row { display: flex; align-items: center; gap: 10px; margin: 14px 0 12px; }
.avatar-letter { width: 42px; height: 42px; border-radius: 14px; display: grid; place-items: center; background: var(--coffee-700); color: var(--gold-100); font-family: var(--font-display); font-size: 19px; flex-shrink: 0; }
.customer-name { display: flex; flex-direction: column; line-height: 1.4; min-width: 0; }
.customer-name strong { font-size: 13.5px; color: var(--coffee-900); }
.customer-name span { font-size: 11px; color: var(--muted); }
.info-list { margin: 0; padding-top: 12px; border-top: 1px dashed var(--line-soft); display: flex; flex-direction: column; gap: 10px; }
.info-list > div { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; font-size: 12px; }
.info-list dt { color: var(--muted); flex-shrink: 0; }
.info-list dd { margin: 0; text-align: right; color: var(--ink-soft); line-height: 1.55; overflow-wrap: anywhere; }
.info-list dd.empty { color: var(--muted-light); }

.timeline { list-style: none; margin: 16px 0 0 3px; padding: 0 0 0 19px; border-left: 1px dashed var(--line); display: flex; flex-direction: column; gap: 15px; }
.timeline-node { position: relative; }
.node-dot { position: absolute; left: -24px; top: 4px; width: 10px; height: 10px; border-radius: 50%; background: var(--caramel-500); border: 2px solid var(--white); box-shadow: 0 0 0 1px var(--caramel-300); }
.timeline-node.current .node-dot { background: var(--coffee-800); box-shadow: 0 0 0 4px rgba(112, 69, 45, 0.15); }
.node-body { display: flex; flex-direction: column; gap: 1px; line-height: 1.45; }
.node-body strong { font-size: 12px; font-weight: 500; color: var(--ink-soft); }
.timeline-node.current .node-body strong { color: var(--coffee-900); font-weight: 600; }
.node-body span { font-size: 10.5px; color: var(--muted-light); }
.timeline-note { display: flex; gap: 5px; align-items: flex-start; margin: 15px 0 0; padding-top: 11px; border-top: 1px dashed var(--line-soft); font-size: 10.5px; color: var(--muted-light); line-height: 1.6; }
.timeline-note .el-icon { margin-top: 2px; flex-shrink: 0; }

@media (max-width: 900px) {
  .detail-grid { grid-template-columns: 1fr; }
  .hero-card { padding: 23px 22px; flex-wrap: wrap; }
  .hero-pickup { min-width: 128px; padding: 10px 15px; }
  .hero-pickup strong { font-size: 34px; }
}
@media (max-width: 560px) {
  .hero-card { padding: 20px 16px; gap: 12px; border-radius: 20px; }
  .hero-meta { font-size: 10.5px; }
  .col-main .panel, .col-side .panel { padding: 16px 14px; }
}
</style>
