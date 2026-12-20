<template>
  <div class="page admin-orders">
    <div class="page-header">
      <div>
        <div class="eyebrow">ORDER ARCHIVE</div>
        <h1 class="page-title">订单管理</h1>
        <p class="page-subtitle">按状态、下单日期和顾客信息查找订单，查看每一笔订单的完整流转记录。</p>
      </div>
    </div>

    <section class="panel filter-panel">
      <div class="filter-row">
        <el-select v-model="filters.status" placeholder="全部状态" clearable class="status-select" @change="search">
          <el-option v-for="(label, key) in STATUS_OPTIONS" :key="key" :label="label" :value="key" />
        </el-select>
        <el-date-picker v-model="filters.dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" class="date-range" @change="search" />
        <el-input v-model="filters.customerKeyword" placeholder="顾客账号 / 姓名 / 手机号" clearable class="keyword-input" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" round @click="search"><el-icon style="margin-right: 4px"><Search /></el-icon>查询</el-button>
        <el-button text round @click="resetFilter">重置</el-button>
      </div>
    </section>

    <section class="panel table-panel">
      <div class="list-head">
        <span>共找到 <b class="num">{{ total }}</b> 笔订单</span>
        <span v-if="filters.dateRange?.length" class="range-chip"><el-icon><Calendar /></el-icon>{{ filters.dateRange[0] }} 至 {{ filters.dateRange[1] }}</span>
      </div>
      <div v-if="loading && list.length === 0" class="table-skeleton">
        <div v-for="n in 6" :key="n" class="skeleton" style="height: 48px; border-radius: 12px; margin-bottom: 8px"></div>
      </div>
      <div v-else-if="!loading && list.length === 0" class="empty-box">
        <div class="empty-icon"><el-icon><Document /></el-icon></div>
        <p class="empty-title">没有找到符合条件的订单</p>
        <p class="empty-desc">可以试试调整状态、日期范围或顾客关键词。</p>
        <el-button round @click="resetFilter">清空筛选条件</el-button>
      </div>
      <template v-else>
        <el-table :data="list" row-key="id" class="coffee-table" v-loading="loading && list.length > 0" element-loading-background="rgba(255,255,255,.6)" @row-click="(row) => goDetail(row)">
          <el-table-column label="订单号" min-width="195">
            <template #default="{ row }">
              <span class="order-no num">{{ row.orderNo }}</span>
              <small v-if="row.remark" class="remark-line">备注：{{ row.remark }}</small>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="104">
            <template #default="{ row }"><span class="chip" :class="'st-' + row.status.toLowerCase()">{{ statusText(row.status) }}</span></template>
          </el-table-column>
          <el-table-column label="取餐号" width="88" align="center">
            <template #default="{ row }"><strong v-if="row.pickupNo" class="pickup num">{{ row.pickupNo }}</strong><span v-else class="dash">—</span></template>
          </el-table-column>
          <el-table-column label="实付金额" width="110" align="right">
            <template #default="{ row }"><strong class="amount num">¥{{ formatMoney(row.payAmount) }}</strong></template>
          </el-table-column>
          <el-table-column label="下单时间" width="152">
            <template #default="{ row }"><span class="time num">{{ formatDateTime(row.createdAt) }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="right">
            <template #default="{ row }"><el-button link type="primary" @click.stop="goDetail(row)">查看详情<el-icon style="margin-left: 2px"><ArrowRight /></el-icon></el-button></template>
          </el-table-column>
        </el-table>
        <div v-if="total > pageSize" class="table-footer">
          <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="onPageChange" />
        </div>
      </template>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Calendar, Document, ArrowRight } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, formatDateTime, statusText } from '@/utils/helpers'

const router = useRouter()
const STATUS_OPTIONS = { PENDING_PAYMENT: '待支付', PAID: '已支付', MAKING: '制作中', COMPLETED: '已完成', CANCELLED: '已取消' }
const list = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const filters = reactive({ status: '', dateRange: [], customerKeyword: '' })

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: pageNum.value, pageSize }
    if (filters.status) params.status = filters.status
    if (filters.customerKeyword.trim()) params.customerKeyword = filters.customerKeyword.trim()
    if (filters.dateRange && filters.dateRange.length === 2) {
      params.startDate = filters.dateRange[0]
      params.endDate = filters.dateRange[1]
    }
    const data = await request.get('/admin/orders/page', { params })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() { pageNum.value = 1; loadData() }
function resetFilter() {
  filters.status = ''
  filters.dateRange = []
  filters.customerKeyword = ''
  search()
}
function onPageChange(p) { pageNum.value = p; loadData() }
function goDetail(row) { router.push(`/admin/orders/${row.id}`) }

onMounted(loadData)
</script>

<style scoped>
.admin-orders { max-width: 1320px; }
.filter-panel { padding: 13px 16px; margin-bottom: 14px; }
.filter-row { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; }
.filter-row .el-button { margin-left: 0; }
.filter-row :deep(.el-date-editor) { --el-date-editor-daterange-width: 250px; }
.status-select { width: 130px; }
.date-range { width: 250px !important; }
.keyword-input { width: 220px; }
.table-panel { padding: 14px 16px 10px; overflow: hidden; }
.list-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 2px 4px 8px; font-size: 11.5px; color: var(--muted); flex-wrap: wrap; }
.list-head b { color: var(--coffee-900); font-weight: 600; }
.range-chip { display: inline-flex; align-items: center; gap: 4px; font-size: 10.5px; color: var(--muted); background: var(--cream-100); border-radius: 99px; padding: 4px 9px; }
.table-skeleton { padding: 4px 2px; }
.order-no { font-size: 12px; color: var(--coffee-900); font-weight: 600; letter-spacing: 0.2px; }
.remark-line { display: block; margin-top: 2px; font-size: 10.5px; color: var(--muted-light); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 210px; }
.pickup { display: inline-block; padding: 3px 8px; border-radius: 8px; background: var(--gold-100); color: var(--coffee-800); font-size: 12.5px; letter-spacing: 0.3px; }
.dash { color: var(--muted-light); }
.amount { font-size: 13.5px; color: var(--coffee-900); font-weight: 600; }
.time { font-size: 11.5px; color: var(--muted); }
.st-pending_payment { background: #fdf2dc; color: #a46e1f; }
.st-paid { background: #e7f0e7; color: #3f7352; }
.st-making { background: #faebd9; color: #ac6e2a; }
.st-completed { background: #e1ede4; color: #37664a; }
.st-cancelled { background: #edeae6; color: #857a70; }
:deep(.el-table__row) { cursor: pointer; }
:deep(.el-table td.el-table__cell) { padding: 10px 0; }
@media (max-width: 760px) {
  .filter-row .status-select { width: calc(50% - 5px); }
  .filter-row .date-range { width: 100% !important; }
  .filter-row .keyword-input { width: 100%; }
  .table-panel { padding: 10px 8px 8px; }
}
</style>
