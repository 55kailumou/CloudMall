import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import AdminLayout from '@/views/AdminLayout.vue'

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
  // 成员 B 前台路由预留：/cart, /checkout, /orders, /coupons
  {
    path: '/admin',
    name: 'admin',
    component: AdminLayout,
    children: [
      // 成员 A 后台子路由预留：users, categories, products, tickets
      // 成员 B 后台子路由预留：orders, coupons, dashboard
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
