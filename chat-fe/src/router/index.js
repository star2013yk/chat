import { createRouter, createWebHistory } from 'vue-router'
import ChatView from '../views/ChatView.vue'
import TalkView from '../views/TalkView.vue'
import AdminLayout from '../layouts/AdminLayout.vue'
import ModelView from '../views/ModelView.vue'
import ModelConfigView from '../views/ModelConfigView.vue'
import ModelPromptView from '../views/ModelPromptView.vue'
import RedisCacheView from '../views/RedisCacheView.vue'
import FileParseView from '../views/FileParseView.vue'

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
      path: '/talk',
      name: 'talk',
      component: TalkView
    },
    {
      path: '/parse',
      name: 'parse',
      component: FileParseView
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
          meta: { title: '模型信息' },
          component: ModelView
        },
        {
          path: 'model-configs',
          name: 'model-configs',
          meta: { title: '模型配置' },
          component: ModelConfigView
        },
        {
          path: 'model-prompts',
          name: 'model-prompts',
          meta: { title: '系统提示词' },
          component: ModelPromptView
        },
        {
          path: 'redis-cache',
          name: 'redis-cache',
          meta: { title: 'Redis缓存配置' },
          component: RedisCacheView
        }
      ]
    }
  ]
})

export default router
