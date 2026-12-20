// 图片地址解析：后端上传文件在 /api 下，前端 public 资源直接访问
export function resolveImage(url) {
  if (!url) {
    return '/images/coffee.svg'
  }
  if (url.startsWith('/uploads')) {
    return `/api${url}`
  }
  return url
}

// 金额格式化
export function formatMoney(value) {
  const num = Number(value || 0)
  return (Math.round((num + Number.EPSILON) * 100) / 100).toFixed(2)
}

// 本地日期 yyyy-MM-dd（不能用 toISOString，那是 UTC 日期，凌晨会错一天）
export function localDateString(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

// 后端 LocalDateTime 字符串 → 2026-12-20 16:30
export function formatDateTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatDateTimeFull(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}

// 订单状态映射
export const ORDER_STATUS_MAP = {
  PENDING_PAYMENT: { text: '待支付', type: 'warning' },
  PAID: { text: '已支付', type: 'primary' },
  MAKING: { text: '制作中', type: '' },
  COMPLETED: { text: '已完成', type: 'success' },
  CANCELLED: { text: '已取消', type: 'info' }
}

export function statusText(status) {
  return ORDER_STATUS_MAP[status] ? ORDER_STATUS_MAP[status].text : status
}

export function statusType(status) {
  return ORDER_STATUS_MAP[status] ? ORDER_STATUS_MAP[status].type : ''
}

// 角色映射
export const ROLE_MAP = {
  CUSTOMER: '顾客',
  STAFF: '店员',
  ADMIN: '管理员'
}

// 优惠券类型映射
export const COUPON_TYPE_MAP = {
  FULL_REDUCE: '满减券',
  DISCOUNT: '折扣券'
}

// 支付方式映射
export const PAY_METHOD_MAP = {
  ALIPAY: '支付宝',
  WECHAT: '微信',
  BALANCE: '余额'
}

// 优惠券「优惠值」展示：折扣券数据库存 0.8 表示八折
export function couponValueText(coupon) {
  if (!coupon) return '—'
  if (coupon.type === 'DISCOUNT') {
    const zhe = Number(coupon.discountValue) * 10
    return `${Math.round(zhe * 10) / 10} 折`
  }
  return `¥${formatMoney(coupon.discountValue)}`
}

export function couponThresholdText(coupon) {
  if (!coupon) return ''
  const threshold = Number(coupon.threshold || 0)
  return threshold > 0 ? `满 ¥${formatMoney(threshold)} 可用` : '无门槛'
}

// 当前时间是否在券的有效期内（前端展示用，最终以后端校验为准）
export function isCouponInTime(coupon, now = new Date()) {
  if (!coupon || coupon.status !== 1) return false
  const start = coupon.startTime ? new Date(String(coupon.startTime).replace(' ', 'T')).getTime() : NaN
  const end = coupon.endTime ? new Date(String(coupon.endTime).replace(' ', 'T')).getTime() : NaN
  const t = now.getTime()
  if (!Number.isNaN(start) && t < start) return false
  if (!Number.isNaN(end) && t > end) return false
  return true
}

// 用户券是否可用（状态 UNUSED、券模板启用且在有效期内）
export function isUserCouponUsable(userCoupon, now = new Date()) {
  return (
    !!userCoupon &&
    userCoupon.status === 'UNUSED' &&
    !!userCoupon.coupon &&
    isCouponInTime(userCoupon.coupon, now)
  )
}

// 简单手机号/固话格式校验（选填字段为空时通过）
export function isValidPhone(value) {
  if (!value) return true
  return /^[0-9+\-\s]{6,20}$/.test(String(value).trim())
}
