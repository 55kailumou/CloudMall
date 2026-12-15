import request from '@/utils/request'

export function login(data) {
  return request.post('/user/auth/login', data)
}

export function register(data) {
  return request.post('/user/auth/register', data)
}

export function getProfile() {
  return request.get('/user/profile')
}

export function updateProfile(data) {
  return request.put('/user/profile', data)
}

export function getProfileOverview() {
  return request.get('/user/profile/overview')
}

export function listAddresses() {
  return request.get('/user/addresses')
}

export function createAddress(data) {
  return request.post('/user/addresses', data)
}

export function updateAddress(id, data) {
  return request.put(`/user/addresses/${id}`, data)
}

export function setDefaultAddress(id) {
  return request.put(`/user/addresses/${id}/default`)
}

export function deleteAddress(id) {
  return request.delete(`/user/addresses/${id}`)
}

export function pageMyTickets(params) {
  return request.get('/user/tickets', { params })
}

export function getTicketDetail(id) {
  return request.get(`/user/tickets/${id}`)
}

export function createTicket(data) {
  return request.post('/user/tickets', data)
}

export function closeMyTicket(id) {
  return request.put(`/user/tickets/${id}/close`)
}

export function adminPageUsers(params) {
  return request.get('/user/admin/users', { params })
}

export function adminUpdateUserStatus(id, status) {
  return request.put(`/user/admin/users/${id}/status`, { status })
}

export function adminPageTickets(params) {
  return request.get('/user/admin/tickets', { params })
}

export function adminAcceptTicket(id) {
  return request.put(`/user/admin/tickets/${id}/accept`)
}

export function adminResolveTicket(id, replyContent) {
  return request.put(`/user/admin/tickets/${id}/resolve`, { replyContent })
}

export function adminCloseTicket(id) {
  return request.put(`/user/admin/tickets/${id}/close`)
}
