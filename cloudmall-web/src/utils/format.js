export function formatDateTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 19)
}

export function formatMoney(value) {
  const number = Number(value ?? 0)
  return `¥${number.toFixed(2)}`
}

export const ORDER_STATUS = {
  0: { text: '待支付', type: 'warning' },
  1: { text: '已支付待发货', type: 'primary' },
  2: { text: '已发货', type: 'info' },
  3: { text: '已完成', type: 'success' },
  4: { text: '已取消', type: 'danger' }
}

export const COUPON_RECORD_STATUS = {
  0: { text: '未使用', type: 'success' },
  1: { text: '已使用', type: 'info' },
  2: { text: '已过期', type: 'danger' }
}
