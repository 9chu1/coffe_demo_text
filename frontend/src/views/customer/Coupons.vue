<template>
  <div class="page coupons-page">
    <div class="page-header">
      <div>
        <div class="eyebrow">COUPON WALL</div>
        <h1 class="page-title">优惠券</h1>
        <p class="page-subtitle">领取属于你的小确幸，结算时自动抵扣。优惠券请在有效期内使用。</p>
      </div>
    </div>

    <div class="coupon-tabs" role="tablist">
      <button type="button" role="tab" :aria-selected="activeTab === 'available'" class="coupon-tab" :class="{ active: activeTab === 'available' }" @click="activeTab = 'available'">
        <el-icon><Present /></el-icon>可领取优惠券
        <span class="tab-count num">{{ available.length }}</span>
      </button>
      <button type="button" role="tab" :aria-selected="activeTab === 'mine'" class="coupon-tab" :class="{ active: activeTab === 'mine' }" @click="activeTab = 'mine'">
        <el-icon><Ticket /></el-icon>我的优惠券
        <span class="tab-count num">{{ my.length }}</span>
      </button>
    </div>

    <!-- 可领取 -->
    <template v-if="activeTab === 'available'">
      <div v-if="loading && !loaded" class="ticket-grid">
        <div v-for="n in 3" :key="n" class="panel ticket-skeleton"><div class="skeleton" style="height: 140px; border-radius: 16px"></div></div>
      </div>
      <div v-else-if="!available.length" class="empty-box panel">
        <div class="empty-icon"><el-icon><Present /></el-icon></div>
        <p class="empty-title">暂时没有可领取的优惠券</p>
        <p class="empty-desc">门店会不定期发放新优惠，记得常来看看。</p>
        <el-button round size="large" @click="router.push('/customer/menu')">去逛逛菜单</el-button>
      </div>
      <div v-else class="ticket-grid" v-loading="loading && loaded">
        <article v-for="c in available" :key="c.id" class="ticket">
          <div class="ticket-left">
            <div class="ticket-value num">
              <small v-if="c.type === 'FULL_REDUCE'">¥</small>{{ valueMain(c) }}<small v-if="c.type === 'DISCOUNT'">折</small>
            </div>
            <span class="ticket-type">{{ COUPON_TYPE_MAP[c.type] || '优惠券' }}</span>
          </div>
          <div class="ticket-right">
            <div class="ticket-head">
              <h3 class="ticket-name">{{ c.name }}</h3>
            </div>
            <div class="ticket-rule">{{ couponThresholdText(c) }}</div>
            <div class="ticket-date">
              <el-icon><Clock /></el-icon>{{ formatDate(c.startTime) }} 至 {{ formatDate(c.endTime) }}
            </div>
            <div class="ticket-foot">
              <span class="ticket-stock">
                <template v-if="Number(c.totalCount) > 0">剩余 {{ Math.max(0, Number(c.totalCount) - Number(c.receivedCount || 0)) }} 张</template>
                <template v-else>不限量</template>
              </span>
              <el-button type="primary" round :loading="receivingId === c.id" :disabled="receivingId !== null && receivingId !== c.id" @click="receive(c)">立即领取</el-button>
            </div>
          </div>
        </article>
      </div>
    </template>

    <!-- 我的优惠券 -->
    <template v-else>
      <div class="mine-filters">
        <button v-for="f in MINE_FILTERS" :key="f.value" type="button" class="mine-filter" :class="{ active: mineFilter === f.value }" @click="mineFilter = f.value">
          {{ f.label }} <span class="num">{{ mineCounts[f.value] || 0 }}</span>
        </button>
      </div>
      <div v-if="loading && !loaded" class="ticket-grid">
        <div v-for="n in 3" :key="n" class="panel ticket-skeleton"><div class="skeleton" style="height: 140px; border-radius: 16px"></div></div>
      </div>
      <div v-else-if="!filteredMine.length" class="empty-box panel">
        <div class="empty-icon"><el-icon><Ticket /></el-icon></div>
        <p class="empty-title">{{ mineFilter === 'ALL' ? '还没有优惠券' : '这个分类下暂无优惠券' }}</p>
        <p class="empty-desc">{{ mineFilter === 'ALL' ? '去可领取优惠券里看看，领一张再下单更划算。' : '切换其他状态看看。' }}</p>
        <el-button v-if="mineFilter === 'ALL' || available.length" type="primary" round size="large" @click="activeTab = 'available'">去领取优惠券</el-button>
      </div>
      <div v-else class="ticket-grid" v-loading="loading && loaded">
        <article v-for="item in filteredMine" :key="item.userCouponId" class="ticket ticket-mine" :class="{ inactive: effectiveStatus(item) !== 'UNUSED' }">
          <div class="ticket-left">
            <div class="ticket-value num">
              <small v-if="item.coupon && item.coupon.type === 'FULL_REDUCE'">¥</small>{{ valueMain(item.coupon) }}<small v-if="item.coupon && item.coupon.type === 'DISCOUNT'">折</small>
            </div>
            <span class="ticket-type">{{ COUPON_TYPE_MAP[item.coupon && item.coupon.type] || '优惠券' }}</span>
          </div>
          <div class="ticket-right">
            <div class="ticket-head">
              <h3 class="ticket-name">{{ (item.coupon && item.coupon.name) || '优惠券' }}</h3>
              <span class="chip" :class="'chip-' + statusChipType(effectiveStatus(item))">{{ statusLabel(effectiveStatus(item)) }}</span>
            </div>
            <div class="ticket-rule">{{ couponThresholdText(item.coupon) }}</div>
            <div class="ticket-date">
              <el-icon><Clock /></el-icon>有效期至 {{ formatDate(item.coupon && item.coupon.endTime) }}
            </div>
            <div class="ticket-foot">
              <span class="ticket-stock">领取于 {{ formatDateTime(item.receivedAt) }}</span>
              <el-button v-if="effectiveStatus(item) === 'UNUSED'" type="primary" plain round @click="router.push('/customer/menu')">去使用</el-button>
            </div>
          </div>
        </article>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Present, Ticket, Clock } from '@element-plus/icons-vue'
import request from '@/utils/request'
import {
  COUPON_TYPE_MAP, couponThresholdText, isUserCouponUsable, formatMoney, formatDateTime
} from '@/utils/helpers'

const router = useRouter()
const available = ref([])
const my = ref([])
const loading = ref(false)
const loaded = ref(false)
const activeTab = ref('available')
const mineFilter = ref('ALL')
const receivingId = ref(null)
const now = new Date()

const MINE_FILTERS = [
  { value: 'ALL', label: '全部' },
  { value: 'UNUSED', label: '未使用' },
  { value: 'USED', label: '已使用' },
  { value: 'EXPIRED', label: '已过期' }
]

onMounted(loadData)

function valueMain(coupon) {
  if (!coupon) return '—'
  if (coupon.type === 'DISCOUNT') {
    return String(Math.round(Number(coupon.discountValue) * 100) / 10)
  }
  return formatMoney(coupon.discountValue)
}

// formatDate 只保留日期部分
function formatDate(t) {
  if (!t) return '—'
  return String(t).replace('T', ' ').slice(0, 10)
}

function effectiveStatus(item) {
  if (!item) return 'EXPIRED'
  const raw = item.status
  if (raw === 'USED') return 'USED'
  if (raw === 'EXPIRED') return 'EXPIRED'
  if (raw !== 'UNUSED') return 'EXPIRED'
  if (!isUserCouponUsable(item, now)) return 'EXPIRED'
  return 'UNUSED'
}

function statusLabel(s) {
  return { UNUSED: '未使用', USED: '已使用', EXPIRED: '已过期' }[s] || '已失效'
}
function statusChipType(s) {
  return { UNUSED: 'success', USED: 'info', EXPIRED: 'info' }[s] || 'info'
}

const mineCounts = computed(() => {
  const counts = { ALL: my.value.length, UNUSED: 0, USED: 0, EXPIRED: 0 }
  for (const item of my.value) {
    const s = effectiveStatus(item)
    if (counts[s] !== undefined) counts[s] += 1
  }
  return counts
})

const filteredMine = computed(() => {
  if (mineFilter.value === 'ALL') return my.value
  return my.value.filter(item => effectiveStatus(item) === mineFilter.value)
})

async function loadData() {
  loading.value = true
  try {
    const [availableData, myData] = await Promise.all([
      request.get('/coupons/available'),
      request.get('/coupons/my')
    ])
    available.value = Array.isArray(availableData) ? availableData : []
    my.value = Array.isArray(myData) ? myData : []
    loaded.value = true
  } finally {
    loading.value = false
  }
}

async function receive(c) {
  if (receivingId.value !== null) return
  receivingId.value = c.id
  try {
    await request.post(`/coupons/receive/${c.id}`)
    ElMessage.success(`已领取「${c.name}」，可在我的优惠券中查看`)
    activeTab.value = 'mine'
    await loadData()
  } finally {
    receivingId.value = null
  }
}
</script>

<style scoped>
.coupons-page { max-width: 1120px; }
.coupon-tabs { display: inline-flex; gap: 4px; padding: 5px; border-radius: 99px; background: rgba(255, 255, 255, 0.68); border: 1px solid var(--line-soft); margin-bottom: 18px; }
.coupon-tab { display: inline-flex; align-items: center; gap: 6px; padding: 9px 20px; border: none; border-radius: 99px; background: transparent; color: var(--ink-soft); font-family: inherit; font-size: 13px; font-weight: 500; cursor: pointer; transition: all 0.18s; }
.coupon-tab:hover { color: var(--coffee-700); }
.coupon-tab.active { background: var(--coffee-700); color: #fff7ee; box-shadow: 0 8px 18px rgba(63, 38, 25, 0.18); }
.tab-count { display: inline-flex; align-items: center; justify-content: center; min-width: 19px; height: 19px; padding: 0 5px; border-radius: 99px; background: rgba(112, 69, 45, 0.1); color: var(--coffee-700); font-size: 10.5px; font-weight: 700; }
.coupon-tab.active .tab-count { background: rgba(255, 247, 238, 0.2); color: #fff7ee; }

.mine-filters { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 16px; }
.mine-filter { padding: 6px 14px; border-radius: 99px; border: 1px solid transparent; background: transparent; color: var(--muted); font-family: inherit; font-size: 12.5px; cursor: pointer; transition: all 0.16s; }
.mine-filter .num { margin-left: 3px; opacity: 0.75; }
.mine-filter:hover { background: rgba(255, 255, 255, 0.55); color: var(--ink-soft); }
.mine-filter.active { background: var(--white); border-color: var(--line); color: var(--coffee-700); font-weight: 600; box-shadow: var(--shadow-sm); }

.ticket-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 16px; align-items: stretch; min-height: 140px; }
.ticket-skeleton { padding: 16px; }
.ticket { display: flex; border-radius: 18px; overflow: hidden; background: #fffdfb; border: 1px solid #efe4d7; box-shadow: var(--shadow-sm); min-height: 150px; position: relative; transition: transform 0.2s, box-shadow 0.2s; }
.ticket:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); }
.ticket-left { width: 116px; flex-shrink: 0; background: linear-gradient(150deg, #7a4e33 0%, #3e2619 100%); color: #fff4e6; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px; padding: 16px 8px; position: relative; }
.ticket-left::after { content: ''; position: absolute; right: -6px; top: 0; bottom: 0; width: 12px; background: radial-gradient(circle at 6px 6px, transparent 5px, #fffdfb 5.5px) 0 0 / 12px 13px repeat-y; }
.ticket-value { font-size: 32px; font-weight: 700; line-height: 1.1; letter-spacing: -0.5px; white-space: nowrap; }
.ticket-value small { font-size: 15px; font-weight: 600; margin: 0 1px; }
.ticket-type { font-size: 10.5px; color: var(--caramel-300); letter-spacing: 1px; padding: 2px 8px; border: 1px solid rgba(240, 199, 149, 0.32); border-radius: 99px; }
.ticket-right { flex: 1; min-width: 0; padding: 15px 17px 13px 18px; display: flex; flex-direction: column; }
.ticket-head { display: flex; align-items: flex-start; justify-content: space-between; flex-wrap: wrap; gap: 6px 8px; }
.ticket-head .chip { margin-left: auto; }
.ticket-name { margin: 0; font-family: var(--font-display); font-weight: 700; color: var(--coffee-900); font-size: 16.5px; line-height: 1.35; overflow-wrap: anywhere; }
.ticket-rule { margin-top: 4px; font-size: 12px; color: var(--ink-soft); font-weight: 500; }
.ticket-date { display: flex; align-items: center; gap: 4px; margin-top: 5px; font-size: 11px; color: var(--muted); line-height: 1.5; }
.ticket-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: auto; padding-top: 10px; }
.ticket-stock { font-size: 11px; color: var(--muted-light); }
.ticket-foot .el-button { height: 31px; padding: 0 16px; font-size: 12px; }
.ticket.inactive { opacity: 0.64; filter: saturate(0.55); }
.ticket.inactive:hover { transform: none; box-shadow: var(--shadow-sm); }
.ticket.inactive .ticket-left { background: linear-gradient(150deg, #9d9189, #6d635c); }

@media (max-width: 600px) {
  .ticket-grid { grid-template-columns: 1fr; gap: 12px; }
  .ticket-left { width: 96px; }
  .ticket-value { font-size: 27px; }
  .ticket-right { padding: 13px 13px 11px 14px; }
  .coupon-tab { padding: 8px 14px; font-size: 12px; }
}
</style>
