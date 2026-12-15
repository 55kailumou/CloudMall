import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import ShopLayout from '@/layouts/ShopLayout.vue'
import AdminLayout from '@/views/AdminLayout.vue'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    component: ShopLayout,
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '商城首页' }
      },
      {
        path: 'product/:id',
        name: 'product-detail',
        component: () => import('@/views/product/ProductDetailView.vue'),
        meta: { title: '商品详情' }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/user/ProfileView.vue'),
        meta: { requiresAuth: true, title: '个人中心' }
      },
      {
        path: 'addresses',
        name: 'addresses',
        component: () => import('@/views/user/AddressBookView.vue'),
        meta: { requiresAuth: true, title: '收货地址' }
      },
      {
        path: 'tickets',
        name: 'tickets',
        component: () => import('@/views/user/MyTicketsView.vue'),
        meta: { requiresAuth: true, title: '我的工单' }
      }
      // 成员 B 前台子路由预留：cart, checkout, orders, coupons
    ]
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录 / 注册' }
  },
  {
    path: '/admin',
    name: 'admin',
    component: AdminLayout,
    redirect: '/admin/products',
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: 'users',
        name: 'admin-users',
        component: () => import('@/views/admin/AdminUsersView.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'categories',
        name: 'admin-categories',
        component: () => import('@/views/admin/AdminCategoriesView.vue'),
        meta: { title: '分类管理' }
      },
      {
        path: 'products',
        name: 'admin-products',
        component: () => import('@/views/admin/AdminProductsView.vue'),
        meta: { title: '商品管理' }
      },
      {
        path: 'tickets',
        name: 'admin-tickets',
        component: () => import('@/views/admin/AdminTicketsView.vue'),
        meta: { title: '工单处理' }
      }
      // 成员 B 后台子路由预留：orders, coupons, dashboard
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(_to, _from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  const requiresAuth = to.matched.some((record) => record.meta?.requiresAuth)
  const requiresAdmin = to.matched.some((record) => record.meta?.requiresAdmin)

  if (to.path === '/login' && userStore.isLoggedIn) {
    return '/'
  }

  if (requiresAuth && !userStore.isLoggedIn) {
    return {
      path: '/login',
      query: { redirect: to.fullPath }
    }
  }

  if (requiresAdmin && !userStore.isAdmin) {
    ElMessage.warning('需要管理员权限')
    return '/'
  }

  return true
})

router.afterEach((to) => {
  const pageTitle = to.meta?.title
  document.title = pageTitle ? `${pageTitle} | CloudMall 云购` : 'CloudMall 云购微服务电商平台'
})

export default router
