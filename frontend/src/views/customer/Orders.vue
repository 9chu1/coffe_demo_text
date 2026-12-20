<template>
  <div class="page orders-page">
    <div class="page-header">
      <div>
        <div class="eyebrow">MY ORDERS</div>
        <h1 class="page-title">我的订单</h1>
        <p class="page-subtitle">每一杯，都在这里留下记录。点击订单可查看制作进度与取餐号。</p>
      </div>
      <el-button type="primary" round size="large" @click="router.push('/customer/menu')">
        <el-icon style="margin-right: 6px"><Coffee /></el-icon>再来一杯
      </el-button>
    </div>

    <!-- 状态筛选 -->
    <div class="order-tabs" role="tablist" aria-label="按订单状态筛选">
      <button
        v-for="tab in STATUS_TABS"
        :key="tab.value"
        type="button"
        role="tab"
        :aria-selected="status === tab.value"
        class="order-tab"
        :class="{ active: status === tab.value }"
        @click="selectStatus(tab.value)"
      >
        <span class="dot" :class="'dot-' + (tab.value || 'all')"></span>{{ tab.label }}
      </button>
    </div>

    <!-- 首次骨架 -->
    <div v-if="loading && !loaded" class="order-list">
      <div v-for="n in 3" :key="n" class="panel order-skeleton">
        <div class="skeleton" style="width: 76px; height: 76px; border-radius: 18px"></div>
        <div style="flex: 1">
          <div class="skeleton" style="height: 16px; width: 32%; margin-bottom: 12px"></div>
          <div class="skeleton" style="height: 12px; width: 52%; margin-bottom: 10px"></div>
          <div class="skeleton" style="height: 12px; width: 24%"></div>
        </div>
      </div>
    </div>

    <!-- 空态 -->
    <div v-else-if="!orders.length" class="empty-box panel">
      <div class="empty-icon"><el-icon><List /></el-icon></div>
      <p class="empty-title">{{ status ? '这个状态下还没有订单' : '还没有点过单' }}</p>
      <p class="empty-desc">{{ status ? '换一个状态看看，或者去菜单挑一杯喜欢的咖啡。' : '去菜单挑一杯喜欢的咖啡，开启今天的时光。' }}</p>
      <div class="empty-actions">
        <el-button v-if="status" round size="large" @click="selectStatus('')">查看全部订单</el-button>
        <el-button type="primary" round size="large" @click="router.push('/customer/menu')">去点单</el-button>
      </div>
    </div>

    <!-- 订单列表 -->
    <div v-else class="order-list" v-loading="loading && loaded">
      <article
        v-for="row in orders"
        :key="row.id"
        class="panel order-card"
        tabindex="0"
        role="button"
        @click="goDetail(row)"
        @keyup.enter="goDetail(row)"
      >
        <div class="order-pickup" :class="'pickup-' + row.status">
          <template v-if="row.pickupNo">
            <small>取餐号</small>
            <strong class="num">{{ row.pickupNo }}</strong>
          </template>
          <template v-else>
            <el-icon :size="26"><Coffee /></el-icon>
          </template>
        </div>
        <div class="order-main">
          <div class="order-top">
            <span class="order-no num">{{ row.orderNo }}</span>
            <span class="chip" :class="'chip-' + statusType(row.status)">{{ statusText(row.status) }}</span>
          </div>
          <div class="order-meta">
            <span class="meta-item">
              <el-icon><Clock /></el-icon>{{ formatDateTime(row.createdAt) }}
            </span>
            <span class="meta-item">
              <el-icon><Ticket /></el-icon>{{ orderHint(row) }}
            </span>
          </div>
        </div>
        <div class="order-side">
          <div class="order-amount">
            <small>实付金额</small>
            <strong class="num"><small>¥</small>{{ formatMoney(row.payAmount) }}</strong>
          </div>
          <el-button text class="detail-btn" @click.stop="goDetail(row)">
            查看详情<el-icon style="margin-left: 3px"><ArrowRight /></el-icon>
          </el-button>
        </div>
      </article>

      <div class="table-footer pagination-wrap">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="pageNum"
          @current-change="onPageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Coffee, Clock, Ticket, List, ArrowRight } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, formatDateTime, statusText, statusType } from '@/utils/helpers'

const router = useRouter()
const orders = ref([])
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const status = ref('')
const pageNum = ref(1)
const pageSize = ref(10)

const STATUS_TABS = [
  { value: '', label: '全部' },
  { value: 'PENDING_PAYMENT', label: '待支付' },
  { value: 'PAID', label: '已支付' },
  { value: 'MAKING', label: '制作中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' }
]

onMounted(loadData)

function selectStatus(value) {
  if (status.value === value) return
  status.value = value
  reload()
}

function reload() {
  pageNum.value = 1
  loadData()
}

function onPageChange(page) {
  pageNum.value = page
  loadData()
}

function orderHint(row) {
  switch (row.status) {
    case 'PENDING_PAYMENT': return '请在 15 分钟内完成支付'
    case 'PAID': return '等待店员接单'
    case 'MAKING': return '咖啡师正在制作，请稍候'
    case 'COMPLETED': return row.pickupNo ? `请凭取餐号 ${row.pickupNo} 取餐` : '已完成，可以取餐啦'
    case 'CANCELLED': return '订单已取消'
    default: return ''
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await request.get('/orders/page', {
      params: { pageNum: pageNum.value, pageSize: pageSize.value, status: status.value }
    })
    orders.value = (data && data.records) || []
    total.value = (data && data.total) || 0
    loaded.value = true
  } finally {
    loading.value = false
  }
}

function goDetail(row) {
  router.push(`/customer/orders/${row.id}`)
}
</script>

<style scoped>
.orders-page { max-width: 1040px; }
.order-tabs { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 20px; }
.order-tab {
  display: inline-flex; align-items: center; gap: 7px;
  padding: 9px 18px; border-radius: 99px; border: 1px solid transparent;
  background: rgba(255, 255, 255, 0.62); color: var(--ink-soft);
  font-family: inherit; font-size: 13px; cursor: pointer; transition: all 0.18s;
}
.order-tab:hover { background: var(--white); border-color: var(--line); }
.order-tab.active { background: var(--coffee-700); color: #fff7ee; box-shadow: 0 8px 18px rgba(63, 38, 25, 0.18); }
.order-tab .dot { width: 6px; height: 6px; border-radius: 50%; background: var(--muted-light); }
.order-tab.active .dot { background: var(--caramel-300); }
.dot-PENDING_PAYMENT { background: var(--warning) !important; }
.dot-PAID { background: #4a7fa8 !important; }
.dot-MAKING { background: var(--caramel-500) !important; }
.dot-COMPLETED { background: var(--success) !important; }
.dot-CANCELLED { background: #a99d92 !important; }
.order-tab.active .dot { background: var(--caramel-300) !important; }

.order-list { display: flex; flex-direction: column; gap: 14px; min-height: 180px; }
.order-skeleton { display: flex; gap: 18px; padding: 22px; align-items: center; }
.order-card {
  display: flex; align-items: center; gap: 20px; padding: 20px 24px;
  cursor: pointer; transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
}
.order-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); border-color: var(--caramel-300); }
.order-card:focus-visible { outline: 2px solid var(--caramel-500); outline-offset: 2px; }
.order-pickup {
  width: 82px; height: 82px; border-radius: 20px; flex-shrink: 0;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  background: var(--cream-100); color: var(--caramel-600); line-height: 1.15;
}
.order-pickup small { font-size: 10.5px; opacity: 0.8; letter-spacing: 1px; }
.order-pickup strong { font-size: 23px; margin-top: 3px; }
.order-pickup.pickup-MAKING { background: linear-gradient(140deg, #f6e4c8, #faecd9); color: var(--coffee-700); }
.order-pickup.pickup-COMPLETED { background: var(--success-soft); color: var(--success); }
.order-pickup.pickup-CANCELLED { background: var(--cream-100); color: var(--muted-light); }
.order-main { flex: 1; min-width: 0; }
.order-top { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.order-no { font-size: 14.5px; font-weight: 600; color: var(--coffee-900); letter-spacing: 0.2px; overflow-wrap: anywhere; }
.order-meta { display: flex; flex-wrap: wrap; gap: 6px 18px; margin-top: 10px; color: var(--muted); font-size: 12.5px; }
.meta-item { display: inline-flex; align-items: center; gap: 5px; }
.order-side { display: flex; flex-direction: column; align-items: flex-end; gap: 5px; flex-shrink: 0; }
.order-amount { display: flex; flex-direction: column; align-items: flex-end; line-height: 1.2; }
.order-amount > small { font-size: 10.5px; color: var(--muted); letter-spacing: 0.6px; }
.order-amount strong { font-size: 22px; color: var(--coffee-800); margin-top: 4px; }
.order-amount strong small { font-size: 13px; margin-right: 1px; }
.detail-btn { color: var(--caramel-600); padding: 2px 0 !important; font-size: 12.5px; }
.pagination-wrap { margin-top: 18px; }
.empty-actions { display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; }

@media (max-width: 640px) {
  .order-card { padding: 15px; gap: 12px; flex-wrap: wrap; }
  .order-pickup { width: 62px; height: 62px; border-radius: 16px; }
  .order-pickup strong { font-size: 19px; }
  .order-main { flex: 1 1 60%; }
  .order-no { font-size: 12.5px; }
  .order-side { flex-direction: row; width: 100%; align-items: center; justify-content: space-between; padding-top: 9px; border-top: 1px dashed var(--line-soft); }
  .order-amount { flex-direction: row; align-items: baseline; gap: 7px; }
  .order-tabs { gap: 6px; }
  .order-tab { padding: 7px 13px; font-size: 12px; }
}
</style>
