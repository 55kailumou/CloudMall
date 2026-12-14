import request from '@/utils/request'

const CART_BASE = '/order/cart'
const ORDER_BASE = '/order/orders'
const ADMIN_ORDER_BASE = '/order/admin/orders'

export const cartApi = {
  list: () => request.get(CART_BASE),
  count: () => request.get(`${CART_BASE}/count`),
  add: (data) => request.post(CART_BASE, data),
  updateQuantity: (cartItemId, quantity) =>
    request.put(`${CART_BASE}/${cartItemId}/quantity`, null, { params: { quantity } }),
  setChecked: (cartItemId, checked) => request.put(`${CART_BASE}/${cartItemId}/checked`, { checked }),
  setAllChecked: (checked) => request.put(`${CART_BASE}/checked`, { checked }),
  remove: (cartItemId) => request.delete(`${CART_BASE}/${cartItemId}`)
}

export const orderApi = {
  preview: (addressId, cartItemIds) =>
    request.get(`${ORDER_BASE}/preview`, {
      params: { addressId, cartItemIds },
      paramsSerializer: { indexes: null }
    }),
  create: (data) => request.post(ORDER_BASE, data),
  page: (params) => request.get(ORDER_BASE, { params }),
  detail: (orderNo) => request.get(`${ORDER_BASE}/${orderNo}`),
  pay: (orderNo) => request.post(`${ORDER_BASE}/${orderNo}/pay`),
  cancel: (orderNo) => request.post(`${ORDER_BASE}/${orderNo}/cancel`),
  receive: (orderNo) => request.post(`${ORDER_BASE}/${orderNo}/receive`)
}

export const adminOrderApi = {
  page: (params) => request.get(ADMIN_ORDER_BASE, { params }),
  detail: (orderNo) => request.get(`${ADMIN_ORDER_BASE}/${orderNo}`),
  ship: (orderNo) => request.post(`${ADMIN_ORDER_BASE}/${orderNo}/ship`),
  cancelTimeout: () => request.post(`${ADMIN_ORDER_BASE}/cancel-timeout`),
  statusDistribution: () => request.get(`${ADMIN_ORDER_BASE}/stats/status-distribution`),
  daily: (date) => request.get(`${ADMIN_ORDER_BASE}/stats/daily`, { params: { date } })
}
