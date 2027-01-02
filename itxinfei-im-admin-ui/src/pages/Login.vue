<template>
  <div class="login">
    <section class="brand-side">
      <div class="brand-side__grid" />
      <div class="halo halo--a" />
      <div class="halo halo--b" />

      <header class="logo">
        <span class="logo__mark">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" class="logo__svg">
            <path d="M4 5h16v10H9l-4 3v-3H4z" />
            <path d="M8.5 10h.01M12 10h.01M15.5 10h.01" />
          </svg>
        </span>
        <span class="logo__txt"><b>心飞 IM</b><i>XINFEI MESSENGER</i></span>
      </header>

      <div class="brand-side__body">
        <span class="eyebrow">企业即时通讯 · 管理后台</span>
        <h1>让沟通回到<br />工作本身</h1>
        <p>聊天、DING、云盘、审批都在这一套里跑。这个后台管会话、消息、组织和监控。</p>

        <ul class="points">
          <li v-for="p in points" :key="p.t">
            <span class="points__ic"><XIcon :name="p.icon" :size="15" color="var(--xf-text-inverse)" /></span>
            <div><b>{{ p.t }}</b><i>{{ p.d }}</i></div>
          </li>
        </ul>
      </div>

      <footer class="brand-side__foot">
        <span>© 2026 心飞科技</span>
        <span class="sep" />
        <span>v1.4.2 · 私有化部署</span>
      </footer>
    </section>

    <section class="form-side">
      <div class="form">
        <h2>登录管理后台</h2>
        <p class="form__sub">使用管理员账号登录，支持企业统一身份（SSO）接入。</p>

        <div class="field-wrap">
          <label class="lbl" for="login-account">账号</label>
          <el-input
            id="login-account"
            v-model.trim="form.account"
            class="inp-el"
            :class="{ 'is-err': err && !form.account }"
            placeholder="请输入账号 / 工号"
            @keyup.enter="submit"
          >
            <template #prefix><XIcon name="user" :size="16" color="var(--t-4)" /></template>
          </el-input>
        </div>

        <div class="field-wrap">
          <label class="lbl" for="login-password">密码</label>
          <el-input
            id="login-password"
            v-model.trim="form.password"
            class="inp-el"
            :class="{ 'is-err': err && !form.password }"
            type="password"
            show-password
            placeholder="请输入密码"
            @keyup.enter="submit"
          >
            <template #prefix><XIcon name="lock" :size="16" color="var(--t-4)" /></template>
          </el-input>
        </div>

        <div class="row">
          <el-checkbox v-model="remember" class="check-el">记住账号</el-checkbox>
          <el-button link type="primary" @click="toast('找管理员重置，或点登录页的找回入口', 'info')">忘记密码？</el-button>
        </div>

        <p v-if="err" class="err"><XIcon name="alert" :size="14" color="var(--c-danger)" /> {{ err }}</p>

        <el-button class="submit-el" type="primary" :loading="loading" :disabled="loading" @click="submit">
          {{ loading ? '正在登录…' : '登 录' }}
        </el-button>

        <div class="divider"><span>或</span></div>

        <div class="alt">
          <el-button plain class="alt__btn" @click="toast('正在跳转企业统一身份', 'info')"><XIcon name="globe" :size="15" /> 企业 SSO 登录</el-button>
          <el-button plain class="alt__btn" @click="fillDemo">填入体验账号</el-button>
        </div>

        <p class="foot">登录即表示同意《服务条款》与《隐私政策》。如遇账号异常请联系 IT 服务台。</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import XIcon from '@/components/XIcon.vue'
import { toast } from '@/components/toast'
import { authApi, setToken } from '@/api'

const router = useRouter()
const route = useRoute()
/* 默认空表单：体验账号只在点「填入体验账号」时写入，真实模式不预填任何凭据 */
const form = reactive({ account: '', password: '' })
const remember = ref(true)
const loading = ref(false)
const err = ref('')

const points = [
  { t: '消息留痕 180 天', d: '撤回的也留档，命中敏感词能回看前后几条', icon: 'list' },
  { t: '权限卡到部门', d: '部门、角色、数据范围三层，谁能看哪批会话逐级定', icon: 'shield' },
  { t: '运维看得见', d: '谁在线、服务什么状态、有没有告警，都在监控页', icon: 'activity' },
]

function fillDemo() {
  form.account = 'admin'
  form.password = 'itxinfei-im@2026'
  err.value = ''
}

async function submit() {
  if (!form.account || !form.password) {
    err.value = '账号与密码不能为空'
    return
  }
  err.value = ''
  loading.value = true
  try {
    const res = await authApi.login(form.account, form.password)
    setToken(res.token)
    // 守卫把原目标带在 query 上，登录后跳回；只接受站内绝对路径，避免开放重定向
    const redirect = route.query.redirect
    router.push(typeof redirect === 'string' && redirect.startsWith('/') ? redirect : '/dashboard')
  } catch (e) {
    // mock 或真实后端抛出来的业务错误，直接显示在表单下方
    err.value = (e as Error).message || '登录没成功'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login {
  display: grid;
  grid-template-columns: minmax(0, 1.06fr) minmax(420px, 0.94fr);
  min-height: 100vh;
  background: var(--bg-app);
}

/* ---------- 左侧品牌 ---------- */
.brand-side {
  position: relative;
  overflow: hidden;
  padding: 40px 56px;
  display: flex;
  flex-direction: column;
  /* 纯色主视觉：原来 150deg 三段渐变 + 两团彩色光晕糊在一起，右下泛紫、右上泛蓝，跟全站纯色体系不是一路 */
  background: var(--hero-bg);
  color: var(--xf-text-inverse);
}

.brand-side__grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(var(--hero-grid) 1px, transparent 1px),
    linear-gradient(90deg, var(--hero-grid) 1px, transparent 1px);
  background-size: 46px 46px;
  /* 网格不再用径向遮罩收边，均匀铺满才像工程底纹；四角用一层很淡的暗角压住视线 */
  box-shadow: inset 0 0 180px 40px var(--hero-vignette);
  pointer-events: none;
}

.logo__svg {
  stroke: var(--xf-text-inverse);
}

/* 光晕整块删掉，左侧只留纯色底 + 工程网格；模板里的 .halo 节点保留但不再绘制，方便以后要回退 */
.halo {
  display: none;
}

.logo {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  z-index: 2;
}

.logo__mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--grad-brand-logo);
  box-shadow: 0 8px 22px -8px color-mix(in srgb, var(--xf-brand) 95%, transparent);
}

.logo__txt {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.logo__txt b {
  font-size: 15px;
  letter-spacing: 0.3px;
}

.logo__txt i {
  font-style: normal;
  font-size: 9.5px;
  letter-spacing: 1.6px;
  color: color-mix(in srgb, var(--xf-text-inverse) 52%, transparent);
}

.brand-side__body {
  position: relative;
  z-index: 2;
  margin: auto 0;
  max-width: 500px;
  padding: 40px 0;
}

.eyebrow {
  display: inline-block;
  padding: 5px 12px;
  border-radius: 999px;
  font-size: 11.5px;
  letter-spacing: 1.2px;
  color: var(--hero-accent);
  background: color-mix(in srgb, var(--xf-brand-300) 16%, transparent);
  border: 1px solid color-mix(in srgb, var(--xf-brand-300) 28%, transparent);
}

h1 {
  margin-top: 22px;
  font-size: 44px;
  line-height: 1.22;
  font-weight: 650;
  letter-spacing: -1px;
  background: var(--hero-title-grad);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.brand-side__body > p {
  margin-top: 16px;
  font-size: 14px;
  line-height: 1.85;
  color: color-mix(in srgb, var(--hero-text) 74%, transparent);
  max-width: 420px;
}

.points {
  margin-top: 30px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.points li {
  display: flex;
  align-items: flex-start;
  gap: 11px;
}

.points__ic {
  width: 28px;
  height: 28px;
  flex: none;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: color-mix(in srgb, var(--xf-text-inverse) 10%, transparent);
  border: 1px solid color-mix(in srgb, var(--xf-text-inverse) 16%, transparent);
  backdrop-filter: blur(6px);
}

.points b {
  display: block;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--xf-text-inverse);
}

.points i {
  font-style: normal;
  font-size: 12px;
  color: color-mix(in srgb, var(--hero-label) 62%, transparent);
}

.brand-side__foot {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 11.5px;
  color: color-mix(in srgb, var(--xf-text-inverse) 40%, transparent);
}

.sep {
  width: 1px;
  height: 12px;
  background: color-mix(in srgb, var(--xf-text-inverse) 22%, transparent);
}

/* ---------- 右侧表单 ---------- */
.form-side {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 40px;
}

.form {
  width: 100%;
  max-width: 372px;
}

.form h2 {
  font-size: var(--fs-5);
  font-weight: 650;
  letter-spacing: -0.4px;
  color: var(--t-1);
}

.form__sub {
  margin-top: 8px;
  font-size: var(--fs-2);
  line-height: 1.7;
  color: var(--t-3);
}

.field-wrap {
  margin-top: 20px;
}

.lbl {
  display: block;
  margin-bottom: 7px;
  font-size: var(--fs-1);
  color: var(--t-3);
  letter-spacing: 0.2px;
}

.inp {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 44px;
  padding: 0 12px;
  border-radius: var(--r-2);
  background: var(--xf-bg-card);
  border: 1px solid var(--bd-1);
  transition: border-color 0.2s, box-shadow 0.2s;
}

.inp:focus-within {
  border-color: color-mix(in srgb, var(--xf-brand) 50%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-brand) 12%, transparent);
}

.inp.is-err {
  border-color: color-mix(in srgb, var(--xf-danger) 50%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-danger) 10%, transparent);
}

.inp input {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-3);
  color: var(--t-1);
  background: transparent;
}

.inp input::placeholder {
  color: var(--t-4);
}

.eye {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.eye:hover {
  background: var(--bg-soft);
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
}

.check {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: var(--fs-2);
  color: var(--t-2);
  cursor: pointer;
}

.check input {
  width: 14px;
  height: 14px;
  accent-color: var(--c-brand);
  cursor: pointer;
}

.linkbtn {
  font-size: var(--fs-2);
  color: var(--c-brand);
  cursor: pointer;
  background: none;
}

.linkbtn:hover {
  color: var(--c-brand-600);
}

.err {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  font-size: var(--fs-2);
  color: var(--c-danger);
}

.submit {
  width: 100%;
  height: 44px;
  margin-top: 18px;
  border-radius: var(--r-2);
  font-size: 14.5px;
  font-weight: 600;
  letter-spacing: 1px;
  color: var(--xf-text-inverse);
  background: var(--grad-brand-logo);
  box-shadow: var(--sd-brand);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  transition: transform 0.16s, box-shadow 0.2s, filter 0.2s;
}

.submit:hover:not(:disabled) {
  filter: brightness(1.04);
  transform: translateY(-1px);
}

.submit:active:not(:disabled) {
  transform: translateY(0);
}

.submit:disabled {
  opacity: 0.72;
  cursor: wait;
}

.spin {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 2px solid color-mix(in srgb, var(--xf-text-inverse) 45%, transparent);
  border-top-color: var(--xf-text-inverse);
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 22px 0 16px;
  font-size: 11px;
  color: var(--t-4);
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--bd-1);
}

.alt {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.alt__btn {
  height: 40px;
  justify-content: center;
  font-size: var(--fs-2);
}

.foot {
  margin-top: 26px;
  font-size: 11.5px;
  line-height: 1.8;
  color: var(--t-4);
}

@media (max-width: 960px) {
  .login {
    grid-template-columns: minmax(0, 1fr);
  }
  .brand-side {
    display: none;
  }
}
</style>
