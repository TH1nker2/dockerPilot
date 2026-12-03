import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/Login.vue')
    },
    {
      path: '/',
      component: () => import('../layouts/MainLayout.vue'),
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue') },
        { path: 'containers', component: () => import('../views/ContainerList.vue') },
        { path: 'images', component: () => import('../views/ImageList.vue') },
        { path: 'compose', component: () => import('../views/ComposeList.vue') },
        { path: 'compose/:id', component: () => import('../views/ComposeDetail.vue') },
        { path: 'networks', component: () => import('../views/Placeholder.vue') },
        { path: 'volumes', component: () => import('../views/Placeholder.vue') },
        { path: 'monitor', component: () => import('../views/Placeholder.vue') },
        { path: 'tasks', component: () => import('../views/TaskList.vue') },
        { path: 'logs', component: () => import('../views/Placeholder.vue') },
        { path: 'settings', component: () => import('../views/Placeholder.vue') }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.name !== 'login' && !auth.token) {
    return { name: 'login' }
  }
  if (to.name === 'login' && auth.token) {
    return { name: 'dashboard' }
  }
  return true
})

export default router
