<template>
  <div class="page cart-page">
    <div class="page-header">
      <div>
        <div class="eyebrow">SHOPPING BAG</div>
        <h1 class="page-title">我的购物车</h1>
        <p class="page-subtitle">挑好的咖啡都在这里，确认数量后就可以下单啦。</p>
      </div>
      <el-button v-if="items.length" plain round :disabled="loading" @click="clearCart">
        <el-icon style="margin-right: 4px"><Delete /></el-icon> 清空购物车
      </el-button>
    </div>

    <!-- 首次加载骨架 -->
    <div v-if="loading && items.length === 0" class="cart-layout">
      <div class="panel cart-list">
        <div v-for="n in 2" :key="n" class="item-row">
          <div class="skeleton" style="width: 86px; height: 86px; border-radius: 16px"></div>
          <div style="flex: 1">
            <div class="skeleton" style="height: 18px; width: 35%; margin-bottom: 10px"></div>
            <div class="skeleton" style="height: 12px; width: 55%; margin-bottom: 16px"></div>
            <div class="skeleton" style="height: 30px; width: 110px"></div>
          </div>
        </div>
      </div>
      <div class="panel summary-panel"><div class="skeleton" style="height: 160px"></div></div>
    </div>

    <!-- 空购物车 -->
    <div v-else-if="items.length === 0" class="empty-box panel">
      <div class="empty-icon"><el-icon><ShoppingCart /></el-icon></div>
      <p class="empty-title">购物车还是空的</p>
      <p class="empty-desc">去菜单里挑一杯喜欢的咖啡吧，现点现做。</p>
      <el-button type="primary" round size="large" @click="router.push('/customer/menu')">
        <el-icon style="margin-right: 5px"><Coffee /></el-icon>去点单
      </el-button>
    </div>

    <div v-else class="cart-layout">
      <!-- 左侧清单 -->
      <section class="panel cart-list">
        <div class="list-head">
          <span class="panel-title">已选商品 <span class="count num">{{ items.length }}</span></span>
          <span class="head-hint">共 <span class="num">{{ totalQuantity }}</span> 件</span>
        </div>
        <div v-for="row in items" :key="row.id" class="item-row" :class="{ invalid: row.available === false }">
          <div class="item-thumb">
            <DrinkVisual :name="row.productName" :image-url="row.imageUrl" size="sm" />
          </div>
          <div class="item-main">
            <div class="item-top">
              <h3 class="item-name">{{ row.productName }}</h3>
              <span v-if="row.available === false" class="chip chip-danger">不可结算</span>
            </div>
            <div v-if="row.specText" class="item-spec">
              <el-icon :size="13"><SetUp /></el-icon>{{ row.specText }}
            </div>
            <div v-if="row.available === false" class="item-warn">
              <el-icon><WarningFilled /></el-icon>{{ row.unavailableReason || '该商品已失效，请移除后重新选购' }}
            </div>
            <div class="item-bottom">
              <span class="item-unit">单价 <span class="num">¥{{ formatMoney(row.unitPrice) }}</span></span>
              <div class="item-controls">
                <el-input-number
                  :model-value="row.quantity"
                  :min="1"
                  :max="999"
                  size="small"
                  :disabled="row.available === false"
                  @change="(val) => changeQuantity(row, val)"
                />
                <button class="remove-btn" title="删除该商品" @click="removeItem(row)">
                  <el-icon><Delete /></el-icon>
                </button>
              </div>
              <span class="item-subtotal num">¥{{ formatMoney(row.subtotal) }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 右侧摘要 -->
      <aside class="summary-wrap">
        <section class="panel summary-panel">
          <div class="summary-title">订单摘要</div>
          <div class="summary-row"><span>商品件数</span><span class="num">{{ totalQuantity }} 件</span></div>
          <div class="summary-row"><span>商品金额</span><span class="num">¥{{ formatMoney(totalAmount) }}</span></div>
          <div class="summary-row discount" v-if="unavailableCount > 0">
            <span>失效商品</span><span>{{ unavailableCount }} 件（不计入结算）</span>
          </div>
          <div class="summary-divider"></div>
          <div class="summary-total">
            <span>合计</span>
            <span class="total-amount num"><small>¥</small>{{ formatMoney(totalAmount) }}</span>
          </div>
          <div v-if="unavailableCount > 0" class="summary-warn">
            <el-icon><WarningFilled /></el-icon>请先移除失效商品，再提交订单
          </div>
          <el-button type="primary" size="large" class="checkout-btn" :disabled="availableCount === 0 || loading" @click="openCheckout">
            去结算
            <el-icon style="margin-left: 5px"><ArrowRight /></el-icon>
          </el-button>
          <el-button text class="continue-btn" @click="router.push('/customer/menu')">继续逛逛菜单</el-button>
          <div class="summary-tip">
            <el-icon><CircleCheckFilled /></el-icon>
            <span>下单后 15 分钟内完成支付，超时订单会自动取消。</span>
          </div>
        </section>
      </aside>
    </div>

    <!-- 确认订单 -->
    <el-dialog v-model="checkoutVisible" title="确认订单" width="540px">
      <div class="checkout-body">
        <div class="checkout-goods">
          <div class="co-label">商品明细</div>
          <div v-for="row in items.filter(i => i.available !== false)" :key="row.id" class="co-goods-line">
            <span class="co-goods-name">{{ row.productName }} <small>{{ row.specText }}</small></span>
            <span class="co-goods-qty num">× {{ row.quantity }}</span>
            <span class="co-goods-amt num">¥{{ formatMoney(row.subtotal) }}</span>
          </div>
        </div>

        <div class="co-block">
          <div class="co-label">选择优惠券 <span v-if="usableCoupons.length" class="co-count">{{ usableCoupons.length }} 张可用</span></div>
          <div v-if="loadingCoupons" class="skeleton" style="height: 54px; border-radius: 12px"></div>
          <template v-else>
            <div class="coupon-list" v-if="usableCoupons.length">
              <button type="button" class="coupon-option" :class="{ active: userCouponId === null }" @click="userCouponId = null">
                <span class="coupon-empty-icon"><el-icon><Ticket /></el-icon></span>
                <span class="coupon-text"><strong>不使用优惠券</strong><small>保留优惠券下次使用</small></span>
                <el-icon v-if="userCouponId === null" class="coupon-check"><CircleCheckFilled /></el-icon>
              </button>
              <button
                v-for="c in usableCoupons"
                :key="c.userCouponId"
                type="button"
                class="coupon-option"
                :class="{ active: userCouponId === c.userCouponId }"
                @click="userCouponId = c.userCouponId"
              >
                <span class="coupon-value num">{{ couponShort(c.coupon) }}</span>
                <span class="coupon-text"><strong>{{ c.coupon.name }}</strong><small>{{ couponThresholdText(c.coupon) }} · 有效期至 {{ formatDateTime(c.coupon.endTime) }}</small></span>
                <el-icon v-if="userCouponId === c.userCouponId" class="coupon-check"><CircleCheckFilled /></el-icon>
              </button>
            </div>
            <div v-else class="coupon-none">
              <el-icon><Ticket /></el-icon> 当前没有满足条件的可用优惠券
              <router-link to="/customer/coupons" @click="checkoutVisible = false">去领券</router-link>
            </div>
          </template>
        </div>

        <div class="co-block">
          <div class="co-label">备注 <span class="co-optional">选填</span></div>
          <el-input v-model="remark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="例如：少冰、少糖、到店自取时间等" />
        </div>

        <div class="co-amounts">
          <div class="amount-row"><span>商品金额</span><span class="val">¥{{ formatMoney(totalAmount) }}</span></div>
          <div class="amount-row" v-if="discountAmount > 0"><span>优惠抵扣</span><span class="val discount-val">- ¥{{ formatMoney(discountAmount) }}</span></div>
          <div class="amount-row total"><span>应付金额</span><span class="val num">¥{{ formatMoney(finalPay) }}</span></div>
        </div>
      </div>
      <template #footer>
        <div class="dialog-actions">
          <el-button size="large" @click="checkoutVisible = false">再想想</el-button>
          <el-button type="primary" size="large" :loading="submitting" :disabled="availableCount === 0" @click="submitOrder">
            提交订单 · ¥{{ formatMoney(finalPay) }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, ShoppingCart, Coffee, SetUp, WarningFilled, ArrowRight, CircleCheckFilled, Ticket } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, formatDateTime, couponValueText, couponThresholdText, isUserCouponUsable } from '@/utils/helpers'
import { useCartStore } from '@/stores/cart'
import DrinkVisual from '@/components/DrinkVisual.vue'

const router = useRouter()
const cartStore = useCartStore()
const items = ref([])
const loading = ref(false)
const checkoutVisible = ref(false)
const userCouponId = ref(null)
const remark = ref('')
const submitting = ref(false)
const myCoupons = ref([])
const loadingCoupons = ref(false)

const availableItems = computed(() => items.value.filter(i => i.available !== false))
const availableCount = computed(() => availableItems.value.length)
const unavailableCount = computed(() => items.value.filter(i => i.available === false).length)
const totalQuantity = computed(() => availableItems.value.reduce((s, i) => s + (Number(i.quantity) || 0), 0))
// 只把可用商品计入应付金额
const totalAmount = computed(() => {
  const sum = availableItems.value.reduce((s, i) => s + Number(i.subtotal || 0), 0)
  return Math.round((sum + Number.EPSILON) * 100) / 100
})

const usableCoupons = computed(() => {
  const now = new Date()
  return myCoupons.value.filter(
    c => isUserCouponUsable(c, now) && totalAmount.value >= Number(c.coupon.threshold || 0)
  )
})
const selectedCoupon = computed(() => usableCoupons.value.find(c => c.userCouponId === userCouponId.value))

const discountAmount = computed(() => {
  const c = selectedCoupon.value
  if (!c) return 0
  const coupon = c.coupon
  let discount = 0
  if (coupon.type === 'FULL_REDUCE') {
    discount = Number(coupon.discountValue)
  } else if (coupon.type === 'DISCOUNT') {
    discount = totalAmount.value * (1 - Number(coupon.discountValue))
  }
  discount = Math.round((discount + Number.EPSILON) * 100) / 100
  return Math.min(Math.max(0, discount), totalAmount.value)
})
const finalPay = computed(() => Math.round((Math.max(0, totalAmount.value - discountAmount.value) + Number.EPSILON) * 100) / 100)

// 券不再可用/金额不足时自动取消选择，避免提交到后端才发现
watch(usableCoupons, (list) => {
  if (userCouponId.value !== null && !list.some(c => c.userCouponId === userCouponId.value)) {
    userCouponId.value = null
  }
})

onMounted(loadData)

async function loadCoupons() {
  loadingCoupons.value = true
  try {
    const data = await request.get('/coupons/my', { params: { status: 'UNUSED' } })
    myCoupons.value = Array.isArray(data) ? data : []
  } finally {
    loadingCoupons.value = false
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await request.get('/cart')
    items.value = (data && data.items) || []
    await loadCoupons()
    cartStore.setCount(items.value.reduce((s, i) => s + (Number(i.quantity) || 0), 0))
  } finally {
    loading.value = false
  }
}

function couponLabel(c) {
  const coupon = c.coupon
  return `${coupon.name}（${couponThresholdText(coupon)}，${couponValueText(coupon)}）`
}

function couponShort(coupon) {
  if (coupon.type === 'DISCOUNT') return `${Math.round(Number(coupon.discountValue) * 100) / 10}折`
  return `¥${formatMoney(coupon.discountValue)}`
}

async function openCheckout() {
  if (availableCount.value === 0) return
  await loadCoupons()
  checkoutVisible.value = true
}

async function changeQuantity(row, val) {
  if (!val || val === row.quantity) return
  userCouponId.value = null
  try {
    await request.put(`/cart/${row.id}`, { quantity: val })
  } finally {
    await loadData()
  }
}

async function removeItem(row) {
  try {
    await ElMessageBox.confirm(`确定从购物车移除「${row.productName}」吗？`, '移除商品', {
      type: 'warning', confirmButtonText: '移除', cancelButtonText: '再想想'
    })
  } catch (e) { return }
  await request.delete(`/cart/${row.id}`)
  userCouponId.value = null
  ElMessage.success('已从购物车移除')
  await loadData()
}

async function clearCart() {
  try {
    await ElMessageBox.confirm('确定要清空购物车里的全部商品吗？', '清空购物车', {
      type: 'warning', confirmButtonText: '清空', cancelButtonText: '再想想'
    })
  } catch (e) { return }
  await request.delete('/cart/clear')
  userCouponId.value = null
  ElMessage.success('购物车已清空')
  await loadData()
}

async function submitOrder() {
  if (submitting.value) return
  if (availableCount.value === 0) {
    ElMessage.warning('购物车中没有可结算的商品')
    return
  }
  submitting.value = true
  try {
    const order = await request.post('/orders/create', {
      remark: (remark.value || '').trim(),
      userCouponId: userCouponId.value
    })
    checkoutVisible.value = false
    cartStore.setCount(0)
    ElMessage.success('订单已创建，请在 15 分钟内完成支付')
    router.push(`/customer/orders/${order.id}`)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.cart-page { max-width: 1200px; }
.cart-layout { display: grid; grid-template-columns: minmax(0, 1fr) 330px; gap: 20px; align-items: start; }
.cart-list { overflow: hidden; }
.list-head { display: flex; align-items: center; justify-content: space-between; padding: 20px 24px 14px; }
.count { display: inline-flex; margin-left: 4px; padding: 1px 9px; border-radius: 99px; font-size: 12px; background: var(--gold-100); color: var(--caramel-600); }
.head-hint { font-size: 12.5px; color: var(--muted); }
.item-row { display: flex; gap: 16px; padding: 20px 24px; border-top: 1px solid var(--line-soft); transition: background 0.2s; }
.item-row:hover { background: #fdfaf6; }
.item-row.invalid { background: #fffaf8; }
.item-thumb { width: 86px; height: 86px; border-radius: 16px; overflow: hidden; flex-shrink: 0; box-shadow: var(--shadow-sm); }
.item-thumb :deep(.drink) { height: 100%; aspect-ratio: auto; }
.item-row.invalid .item-thumb { filter: grayscale(0.75); opacity: 0.7; }
.item-main { flex: 1; min-width: 0; }
.item-top { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.item-name { margin: 0; font-family: var(--font-display); font-weight: 700; font-size: 17px; color: var(--coffee-900); }
.item-spec { display: inline-flex; align-items: center; gap: 4px; margin-top: 4px; padding: 2px 9px; border-radius: 99px; background: var(--cream-100); color: var(--ink-soft); font-size: 11.5px; }
.item-warn { display: flex; align-items: center; gap: 5px; margin-top: 7px; padding: 6px 10px; border-radius: 9px; background: var(--danger-soft); color: var(--danger); font-size: 12px; }
.item-bottom { display: flex; align-items: center; gap: 12px; margin-top: 12px; flex-wrap: wrap; }
.item-unit { font-size: 12px; color: var(--muted); }
.item-unit .num { color: var(--ink-soft); font-weight: 600; }
.item-controls { display: flex; align-items: center; gap: 6px; }
.item-controls :deep(.el-input-number) { width: 108px; }
.remove-btn { display: inline-flex; width: 28px; height: 28px; border-radius: 8px; border: none; background: transparent; color: var(--muted); cursor: pointer; align-items: center; justify-content: center; transition: all 0.18s; }
.remove-btn:hover { background: var(--danger-soft); color: var(--danger); }
.item-subtotal { margin-left: auto; font-size: 17px; font-weight: 700; color: var(--coffee-800); }

.summary-wrap { position: sticky; top: 98px; }
.summary-panel { padding: 24px 22px 20px; }
.summary-title { font-family: var(--font-display); font-size: 19px; font-weight: 700; color: var(--coffee-900); margin-bottom: 14px; }
.summary-row { display: flex; justify-content: space-between; font-size: 13.5px; color: var(--ink-soft); padding: 6px 0; }
.summary-row.discount { color: var(--danger); font-size: 12.5px; }
.summary-divider { border-top: 1px dashed var(--line); margin: 12px 0; }
.summary-total { display: flex; align-items: baseline; justify-content: space-between; }
.summary-total > span:first-child { font-weight: 700; color: var(--coffee-900); }
.total-amount { font-size: 34px; font-weight: 700; color: var(--caramel-600); line-height: 1.1; }
.total-amount small { font-size: 16px; margin-right: 2px; }
.summary-warn { display: flex; gap: 5px; align-items: center; margin-top: 10px; padding: 8px 10px; background: var(--danger-soft); border-radius: 10px; color: var(--danger); font-size: 12px; }
.checkout-btn { width: 100%; margin-top: 18px; height: 48px; border-radius: 14px; font-size: 15px; letter-spacing: 1px; }
.continue-btn { width: 100%; margin: 6px 0 0 !important; color: var(--muted); }
.summary-tip { display: flex; gap: 6px; margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--line-soft); font-size: 11.5px; line-height: 1.65; color: var(--muted); }
.summary-tip .el-icon { color: var(--success); flex-shrink: 0; margin-top: 2px; }

.checkout-body { display: flex; flex-direction: column; gap: 15px; }
.co-label { font-size: 12.5px; font-weight: 700; color: var(--ink); margin-bottom: 8px; display: flex; align-items: center; gap: 6px; }
.co-count { font-size: 11px; font-weight: 600; color: var(--caramel-600); background: var(--gold-100); border-radius: 99px; padding: 1px 8px; }
.co-optional { font-weight: 400; color: var(--muted-light); }
.checkout-goods { background: var(--cream-50); border: 1px solid var(--line-soft); border-radius: 14px; padding: 12px 14px; }
.co-goods-line { display: flex; align-items: baseline; gap: 10px; padding: 4px 0; font-size: 12.5px; color: var(--ink-soft); }
.co-goods-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.co-goods-name small { color: var(--muted); font-size: 11px; margin-left: 4px; }
.co-goods-qty { color: var(--muted); font-size: 12px; }
.co-goods-amt { width: 62px; text-align: right; color: var(--ink); font-weight: 600; }
.coupon-list { display: flex; flex-direction: column; gap: 7px; }
.coupon-option { display: flex; align-items: center; gap: 10px; width: 100%; padding: 9px 12px; border-radius: 12px; border: 1px solid var(--line); background: var(--white); cursor: pointer; text-align: left; font-family: inherit; transition: all 0.16s; }
.coupon-option:hover { border-color: var(--caramel-400); }
.coupon-option.active { border-color: var(--coffee-500); background: #fdf7ef; box-shadow: 0 0 0 2px rgba(138, 90, 59, 0.08); }
.coupon-empty-icon { width: 38px; height: 38px; border-radius: 10px; background: var(--cream-100); color: var(--muted); display: grid; place-items: center; flex-shrink: 0; }
.coupon-value { min-width: 54px; text-align: center; color: var(--caramel-600); font-weight: 700; font-size: 17px; }
.coupon-text { flex: 1; display: flex; flex-direction: column; line-height: 1.4; min-width: 0; }
.coupon-text strong { font-size: 12.5px; color: var(--ink); font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.coupon-text small { font-size: 10.5px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.coupon-check { color: var(--coffee-600); font-size: 18px; }
.coupon-none { padding: 11px 12px; border-radius: 11px; background: var(--cream-50); font-size: 12px; color: var(--muted); display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.coupon-none a { color: var(--caramel-600); font-weight: 600; margin-left: auto; }
.co-amounts { background: var(--cream-50); border-radius: 14px; padding: 8px 14px; }
.discount-val { color: var(--danger) !important; }
.dialog-actions { display: flex; justify-content: flex-end; gap: 10px; }

@media (max-width: 960px) {
  .cart-layout { grid-template-columns: 1fr; }
  .summary-wrap { position: static; }
  .summary-panel { padding: 20px 18px; }
}
@media (max-width: 600px) {
  .item-row { padding: 15px 14px; gap: 11px; }
  .list-head { padding: 16px 14px 10px; }
  .item-thumb { width: 66px; height: 66px; border-radius: 13px; }
  .item-name { font-size: 15.5px; }
  .item-bottom { gap: 8px; }
  .item-subtotal { font-size: 15px; }
  .item-unit { width: 100%; }
  .dialog-actions .el-button { flex: 1; margin-left: 0; }
}
</style>
