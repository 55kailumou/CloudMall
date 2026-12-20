import request from '@/utils/request'

const COUPON_BASE = '/operation/coupons'
const ADMIN_COUPON_BASE = '/operation/admin/coupons'
const ADMIN_STATS_BASE = '/operation/admin/stats'

export const couponApi = {
  available: () => request.get(`${COUPON_BASE}/available`),
  receive: (couponId) => request.post(`${COUPON_BASE}/${couponId}/receive`),
  mine: (status) => request.get(`${COUPON_BASE}/mine`, { params: { status } }),
  count: () => request.get(`${COUPON_BASE}/count`)
}

export const adminCouponApi = {
  page: (params) => request.get(ADMIN_COUPON_BASE, { params }),
  create: (data) => request.post(ADMIN_COUPON_BASE, data),
  updateStatus: (couponId, status) =>
    request.put(`${ADMIN_COUPON_BASE}/${couponId}/status`, null, { params: { status } }),
  records: (couponId, params) =>
    request.get(`${ADMIN_COUPON_BASE}/records`, { params: { couponId, ...(params || {}) } })
}

export const adminStatsApi = {
  dashboard: () => request.get(`${ADMIN_STATS_BASE}/dashboard`),
  recent: (days = 7) => request.get(`${ADMIN_STATS_BASE}/recent`, { params: { days } }),
  daily: (date) => request.get(`${ADMIN_STATS_BASE}/daily`, { params: { date } }),
  aggregate: (date) => request.post(`${ADMIN_STATS_BASE}/aggregate`, null, { params: { date } })
}
