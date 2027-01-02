<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import DIcon from '@/components/base/DIcon.vue'
import { USE_MOCK, authApi } from '@/api'

const router = useRouter()
const username = ref(USE_MOCK ? 'zhangsan' : 'admin')
const password = ref(USE_MOCK ? '123456' : 'itxinfei-im@2026')
const loading = ref(false)
const error = ref('')

async function submit() {
  const u = username.value.trim()
  if (!u || !password.value) {
    error.value = '请输入账号和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    await authApi.login(u, password.value)
    await router.replace('/chat')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败，请检查后端服务'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <div class="card">
      <div class="brand">
        <span class="logo"><DIcon name="message" :size="20" /></span>
        <div class="brand-text">
          <h1>心飞 IM</h1>
          <p>让协作回到事情本身</p>
        </div>
      </div>

      <form class="form" @submit.prevent="submit">
        <label class="field">
          <span class="label">账号</span>
          <input v-model="username" type="text" autocomplete="username" placeholder="请输入账号" aria-label="账号" />
        </label>
        <label class="field">
          <span class="label">密码</span>
          <input
            v-model="password"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
            aria-label="密码"
          />
        </label>

        <p v-if="error" class="error">{{ error }}</p>

        <button class="submit" type="submit" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="hint">
        {{ USE_MOCK ? '演示模式：默认账号 zhangsan / 123456' : '默认账号 admin / itxinfei-im@2026' }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.login {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100vh;
  background: var(--dt-bg-body);
}

.card {
  width: 360px;
  padding: var(--dt-space-6);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-xl);
  box-shadow: var(--dt-shadow-1);
}

.brand {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  margin-bottom: var(--dt-space-6);
}

.logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  color: var(--dt-text-inverse);
  background: var(--dt-brand);
  border-radius: var(--dt-radius-lg);
}

.brand-text h1 {
  margin: 0;
  font-size: var(--dt-fs-lg);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
  line-height: var(--dt-lh-tight);
}

.brand-text p {
  margin: var(--dt-space-1) 0 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.form {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
}

.field {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-2);
}

.label {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
}

input {
  height: var(--dt-control-h);
  padding: 0 var(--dt-space-3);
  font-size: var(--dt-fs-base);
  color: var(--dt-text-primary);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  outline: none;
}

input:focus {
  border-color: var(--dt-brand);
}

.error {
  margin: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-danger);
}

.submit {
  height: var(--dt-control-h);
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-inverse);
  cursor: pointer;
  background: var(--dt-brand);
  border: 0;
  border-radius: var(--dt-radius-md);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.submit:hover:not(:disabled) {
  background: var(--dt-brand-hover);
}

.submit:disabled {
  cursor: default;
  opacity: 0.7;
}

.hint {
  margin: var(--dt-space-5) 0 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  text-align: center;
}
</style>
