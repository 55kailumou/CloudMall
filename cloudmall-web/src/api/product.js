import request from '@/utils/request'

export function listCategories() {
  return request.get('/product/categories')
}

export function searchProducts(params) {
  return request.get('/product/products', { params })
}

export function getProductDetail(id) {
  return request.get(`/product/products/${id}`)
}

export function adminListCategories() {
  return request.get('/product/admin/categories')
}

export function adminCreateCategory(data) {
  return request.post('/product/admin/categories', data)
}

export function adminUpdateCategory(id, data) {
  return request.put(`/product/admin/categories/${id}`, data)
}

export function adminUpdateCategoryStatus(id, status) {
  return request.put(`/product/admin/categories/${id}/status`, { status })
}

export function adminDeleteCategory(id) {
  return request.delete(`/product/admin/categories/${id}`)
}

export function adminPageProducts(params) {
  return request.get('/product/admin/products', { params })
}

export function adminCreateProduct(data) {
  return request.post('/product/admin/products', data)
}

export function adminUpdateProduct(id, data) {
  return request.put(`/product/admin/products/${id}`, data)
}

export function adminUpdateProductStatus(id, status) {
  return request.put(`/product/admin/products/${id}/status`, { status })
}

export function adminDeleteProduct(id) {
  return request.delete(`/product/admin/products/${id}`)
}
