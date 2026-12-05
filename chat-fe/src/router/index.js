import { createRouter, createWebHistory } from 'vue-router'
import ChatView from '../views/ChatView.vue'
import DecomposeView from '../views/DecomposeView.vue'
import AdminLayout from '../layouts/AdminLayout.vue'
import ModelView from '../views/ModelView.vue'
import ModelConfigView from '../views/ModelConfigView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'chat',
      component: ChatView
    },
    {
      path: '/stream',
      name: 'stream',
      component: ChatView
    },
    {
      path: '/decompose',
      name: 'decompose',
      component: DecomposeView
    },
    {
      path: '/admin',
      component: AdminLayout,
      children: [
        {
          path: '',
          redirect: { name: 'models' }
        },
        {
          path: 'models',
          name: 'models',
          meta: { title: '模型管理' },
          component: ModelView
        },
        {
          path: 'model-configs',
          name: 'model-configs',
          meta: { title: '模型配置' },
          component: ModelConfigView
        }
      ]
    }
  ]
})

export default router
