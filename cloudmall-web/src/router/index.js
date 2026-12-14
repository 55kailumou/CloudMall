import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import AdminLayout from '@/views/AdminLayout.vue'
import CartView from '@/views/CartView.vue'
import CheckoutView from '@/views/CheckoutView.vue'
import OrdersView from '@/views/OrdersView.vue'
import CouponsView from '@/views/CouponsView.vue'
import AdminOrdersView from '@/views/admin/AdminOrdersView.vue'
import AdminCouponsView from '@/views/admin/AdminCouponsView.vue'
import AdminDashboardView from '@/views/admin/AdminDashboardView.vue'

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView
  },
  {
    path: '/login',
    name: 'login',
    component: LoginView
  },
  // 成员 A 前台路由预留：/product/:id, /profile, /tickets
  // 成员 B 前台路由
  {
    path: '/cart',
    name: 'cart',
    component: CartView
  },
  {
    path: '/checkout',
    name: 'checkout',
    component: CheckoutView
  },
  {
    path: '/orders',
    name: 'orders',
    component: OrdersView
  },
  {
    path: '/coupons',
    name: 'coupons',
    component: CouponsView
  },
  {
    path: '/admin',
    name: 'admin',
    component: AdminLayout,
    redirect: '/admin/dashboard',
    children: [
      // 成员 A 后台子路由预留：users, categories, products, tickets
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        component: AdminDashboardView,
        meta: { title: '数据看板', admin: true }
      },
      {
        path: 'orders',
        name: 'admin-orders',
        component: AdminOrdersView,
        meta: { title: '订单管理', admin: true }
      },
      {
        path: 'coupons',
        name: 'admin-coupons',
        component: AdminCouponsView,
        meta: { title: '优惠券管理', admin: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
