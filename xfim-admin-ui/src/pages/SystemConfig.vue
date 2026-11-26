<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>系统配置</h1>
        <p class="pg-head__sub">平台级参数与开关，保存后即时下发全部端</p>
      </div>
      <div class="pg-head__act">
        <button class="btn btn--ghost" type="button" :disabled="!dirty || saving" @click="askDiscard">
          <XIcon name="refresh" :size="15" />
          放弃更改
        </button>
        <button
          class="btn btn--primary"
          type="button"
          :disabled="!dirty || errors.length > 0 || saving"
          @click="save"
        >
          <XIcon name="check" :size="15" color="var(--xf-text-inverse)" />
          {{ saving ? '保存中…' : dirty ? `保存更改（${dirtyCount}）` : '保存更改' }}
        </button>
      </div>
    </header>

    <section class="meta card">
      <div class="meta__item">
        <span>当前版本</span>
        <b class="mono">{{ cfg.meta.version }}</b>
      </div>
      <div class="meta__item">
        <span>最后修改</span>
        <b>{{ cfg.meta.updatedBy }} · {{ cfg.meta.updatedAt }}</b>
      </div>
      <div class="meta__item">
        <span>配置分组</span>
        <b>{{ TABS.length }} 组 / 全部可编辑</b>
      </div>
      <p class="meta__note">
        <XIcon name="alert" :size="15" color="var(--text-warn)" />
        <span>后端当前只接受 6 个数值项，文件格式、配额、群组权限、功能开关、AI 与公告保存时仅留存在前端。</span>
      </p>
    </section>

    <div v-if="loading" class="card card--pad state">
      <span class="spinner" aria-hidden="true" />
      <div>
        <b>正在读取系统配置</b>
        <span>约 1 秒，读取完成后才能编辑</span>
      </div>
    </div>

    <div v-else-if="loadError" class="card card--pad state is-error" role="alert">
      <XIcon name="alert" :size="22" color="var(--c-danger)" />
      <div>
        <b>配置读取失败</b>
        <span>{{ loadError }}</span>
      </div>
      <button class="btn btn--ghost" type="button" @click="load">
        <XIcon name="refresh" :size="15" /> 重试
      </button>
    </div>

    <div v-else class="cfg">
      <nav class="cfg__nav card" aria-label="配置分组">
        <button
          v-for="t in TABS"
          :key="t.key"
          class="nav"
          :class="{ 'is-on': tab === t.key }"
          type="button"
          :aria-current="tab === t.key ? 'page' : undefined"
          @click="tab = t.key"
        >
          <span class="nav__ic"><XIcon :name="t.icon" :size="16" /></span>
          <span class="nav__tx">
            <b>{{ t.label }}</b>
            <small>{{ t.desc }}</small>
          </span>
          <i v-if="dirtyKeys.includes(t.key)" class="nav__dot" title="有未保存改动" />
        </button>
      </nav>

      <div class="cfg__main">
        <div v-if="errors.length" class="errbar" role="alert">
          <XIcon name="alert" :size="16" color="var(--c-danger)" />
          <div>
            <b>{{ errors.length }} 项需要修正，修正后才能保存</b>
            <span>{{ errors[0].text }}</span>
          </div>
        </div>

        <!-- AD-SC-001 安全策略 -->
        <section v-show="tab === 'security'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>安全策略</h2>
              <p>登录、密码与后台会话的准入规则</p>
            </div>
            <span class="tag tag--brand">AD-SC-001</span>
          </header>

          <div class="row">
            <div class="row__lb">
              <b>密码复杂度</b>
              <span>新注册与改密时校验，存量用户在下次改密时生效</span>
            </div>
            <div class="row__ct">
              <div class="tabs" role="group" aria-label="密码复杂度">
                <button
                  v-for="o in PWD_LEVELS"
                  :key="o.v"
                  type="button"
                  :class="{ 'is-on': cfg.security.passwordLevel === o.v }"
                  @click="cfg.security.passwordLevel = o.v"
                >
                  {{ o.label }}
                </button>
              </div>
              <p class="hint">{{ pwdHint }}</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>登录失败锁定</b>
              <span>同一账号连续失败达到阈值后锁定 30 分钟</span>
            </div>
            <div class="row__ct">
              <div class="num">
                <button type="button" aria-label="减少" @click="stepLogin(-1)">−</button>
                <input v-model.number="cfg.security.loginFailLimit" type="number" min="3" max="10" />
                <button type="button" aria-label="增加" @click="stepLogin(1)">+</button>
                <span class="unit">次</span>
              </div>
              <p class="hint">可设 3–10 次，低于 3 次容易误锁正常用户</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>后台会话有效期</b>
              <span>超时后需要重新登录，移动端不受此限制</span>
            </div>
            <div class="row__ct">
              <div class="chips" role="group" aria-label="会话有效期">
                <button
                  v-for="o in SESSION_OPTS"
                  :key="o.v"
                  type="button"
                  :class="{ 'is-on': cfg.security.sessionMinutes === o.v }"
                  @click="cfg.security.sessionMinutes = o.v"
                >
                  {{ o.label }}
                </button>
              </div>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>强制二次验证</b>
              <span>管理员异地登录时额外校验手机号后四位</span>
            </div>
            <div class="row__ct row__ct--sw">
              <button
                class="sw"
                :class="{ 'is-on': cfg.security.require2fa }"
                type="button"
                role="switch"
                :aria-checked="cfg.security.require2fa"
                @click="cfg.security.require2fa = !cfg.security.require2fa"
              >
                <i />
              </button>
              <span class="swtx">{{ cfg.security.require2fa ? '已开启' : '已关闭' }}</span>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>后台水印</b>
              <span>页面平铺当前登录人姓名与工号，截图可溯源</span>
            </div>
            <div class="row__ct row__ct--sw">
              <button
                class="sw"
                :class="{ 'is-on': cfg.security.watermark }"
                type="button"
                role="switch"
                :aria-checked="cfg.security.watermark"
                @click="cfg.security.watermark = !cfg.security.watermark"
              >
                <i />
              </button>
              <span class="swtx">{{ cfg.security.watermark ? '已开启' : '已关闭' }}</span>
            </div>
          </div>
        </section>

        <!-- AD-SC-002 文件与存储 -->
        <section v-show="tab === 'file'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>文件与存储</h2>
              <p>云盘、聊天附件与邮件的统一上传约束</p>
            </div>
            <span class="tag tag--brand">AD-SC-002</span>
          </header>

          <div class="row">
            <div class="row__lb">
              <b>单文件上限</b>
              <span>超出后客户端在上传前直接拦截，不再浪费流量</span>
            </div>
            <div class="row__ct">
              <label class="inp">
                <input v-model.number="cfg.file.maxMb" type="number" min="1" max="2048" />
                <span class="unit">MB</span>
              </label>
              <p class="hint">建议 100 MB；超过 500 MB 时移动端弱网失败率明显上升</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>允许的文件格式</b>
              <span>未勾选的格式一律拒绝，大小写不敏感</span>
            </div>
            <div class="row__ct">
              <div class="chips" role="group" aria-label="允许的文件格式">
                <button
                  v-for="f in FORMAT_OPTS"
                  :key="f"
                  type="button"
                  :class="{ 'is-on': cfg.file.formats.includes(f) }"
                  @click="toggleFormat(f)"
                >
                  {{ f.toUpperCase() }}
                </button>
              </div>
              <p class="hint">已选 {{ cfg.file.formats.length }} 种；可执行文件与脚本永久禁止</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>文件保留天数</b>
              <span>到期后进入回收站，再由清理任务物理删除</span>
            </div>
            <div class="row__ct">
              <label class="inp">
                <input v-model.number="cfg.file.keepDays" type="number" min="7" max="3650" />
                <span class="unit">天</span>
              </label>
              <p class="hint">审计要求至少 90 天，设为 0 会导致合规检查不通过</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>组织存储配额</b>
              <span>全部用户文件总量上限，按组织汇总计算</span>
            </div>
            <div class="row__ct">
              <label class="inp">
                <input v-model.number="cfg.file.quotaGb" type="number" min="10" max="5000" />
                <span class="unit">GB</span>
              </label>
              <p class="hint">当前已用 62.4 GB，占用 {{ quotaPct }}%</p>
            </div>
          </div>
        </section>

        <!-- AD-SC-003 消息 -->
        <section v-show="tab === 'message'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>消息</h2>
              <p>发送长度、撤回时限与图片压缩的边界</p>
            </div>
            <span class="tag tag--brand">AD-SC-003</span>
          </header>

          <div class="row">
            <div class="row__lb">
              <b>单条消息长度</b>
              <span>纯文本字符数，含表情与换行</span>
            </div>
            <div class="row__ct">
              <label class="inp">
                <input v-model.number="cfg.message.maxLength" type="number" min="1" max="10000" />
                <span class="unit">字符</span>
              </label>
              <p class="hint">超过 5000 字符建议改用文件发送，避免长消息阻塞会话列表</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>消息撤回时限</b>
              <span>超过时限只能由管理员在审计页强制撤回</span>
            </div>
            <div class="row__ct">
              <div class="chips" role="group" aria-label="消息撤回时限">
                <button
                  v-for="o in RECALL_OPTS"
                  :key="o.v"
                  type="button"
                  :class="{ 'is-on': cfg.message.recallMinutes === o.v }"
                  @click="cfg.message.recallMinutes = o.v"
                >
                  {{ o.label }}
                </button>
              </div>
              <p class="hint">当前 {{ cfg.message.recallMinutes }} 分钟；0 表示仅发送后 30 秒内可撤回</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>聊天图片上限</b>
              <span>原图超过上限时客户端自动压缩再发送</span>
            </div>
            <div class="row__ct">
              <label class="inp">
                <input v-model.number="cfg.message.imageMb" type="number" min="1" max="50" />
                <span class="unit">MB</span>
              </label>
              <p class="hint">聊天图片不计入文件配额，单独按会话留存 30 天</p>
            </div>
          </div>
        </section>

        <!-- AD-SC-004 群组 -->
        <section v-show="tab === 'group'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>群组</h2>
              <p>建群权限、成员规模与外部联系人策略</p>
            </div>
            <span class="tag tag--brand">AD-SC-004</span>
          </header>

          <div class="row">
            <div class="row__lb">
              <b>单群成员上限</b>
              <span>含群主与管理员，达到上限后只能新建群</span>
            </div>
            <div class="row__ct">
              <label class="inp">
                <input v-model.number="cfg.group.maxMembers" type="number" min="10" max="2000" />
                <span class="unit">人</span>
              </label>
              <p class="hint">超过 500 人的群建议开启「仅管理员发言」</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>谁可以建群</b>
              <span>关闭全员建群后，普通成员只能加入已有群</span>
            </div>
            <div class="row__ct">
              <div class="tabs" role="group" aria-label="建群权限">
                <button
                  type="button"
                  :class="{ 'is-on': cfg.group.createPolicy === 'all' }"
                  @click="cfg.group.createPolicy = 'all'"
                >
                  全员可建
                </button>
                <button
                  type="button"
                  :class="{ 'is-on': cfg.group.createPolicy === 'admin' }"
                  @click="cfg.group.createPolicy = 'admin'"
                >
                  仅管理员
                </button>
              </div>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>群公告</b>
              <span>允许群主发布公告，并置顶在会话顶部</span>
            </div>
            <div class="row__ct row__ct--sw">
              <button
                class="sw"
                :class="{ 'is-on': cfg.group.allowAnnouncement }"
                type="button"
                role="switch"
                :aria-checked="cfg.group.allowAnnouncement"
                @click="cfg.group.allowAnnouncement = !cfg.group.allowAnnouncement"
              >
                <i />
              </button>
              <span class="swtx">{{ cfg.group.allowAnnouncement ? '已开启' : '已关闭' }}</span>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>允许外部联系人入群</b>
              <span>关闭后，企业外账号无法被邀请，已在外部的成员保留只读</span>
            </div>
            <div class="row__ct row__ct--sw">
              <button
                class="sw"
                :class="{ 'is-on': cfg.group.allowExternal }"
                type="button"
                role="switch"
                :aria-checked="cfg.group.allowExternal"
                @click="cfg.group.allowExternal = !cfg.group.allowExternal"
              >
                <i />
              </button>
              <span class="swtx">{{ cfg.group.allowExternal ? '已开启' : '已关闭' }}</span>
            </div>
          </div>
        </section>

        <!-- AD-SC-005 功能开关 -->
        <section v-show="tab === 'features'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>功能开关</h2>
              <p>关闭后入口从全部客户端隐藏，数据保留可随时恢复</p>
            </div>
            <span class="tag tag--brand">AD-SC-005</span>
          </header>

          <div class="feats">
            <div v-for="f in FEATURES" :key="f.key" class="feat" :class="{ 'is-off': !cfg.features[f.key] }">
              <span class="feat__ic"><XIcon :name="f.icon" :size="18" /></span>
              <div class="feat__tx">
                <b>{{ f.label }}</b>
                <span>{{ f.desc }}</span>
              </div>
              <button
                class="sw"
                :class="{ 'is-on': cfg.features[f.key] }"
                type="button"
                role="switch"
                :aria-checked="cfg.features[f.key]"
                :aria-label="f.label"
                @click="toggleFeature(f.key)"
              >
                <i />
              </button>
            </div>
          </div>

          <p class="hint hint--foot">已开启 {{ onCount }} / {{ FEATURES.length }} 项；关闭视频会议后，进行中的会议不会被强制中断。</p>
        </section>

        <!-- AD-SC-006 AI 助手 -->
        <section v-show="tab === 'ai'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>AI 助手</h2>
              <p>会话摘要、智能搜索与 DING 文案润色共用这套模型</p>
            </div>
            <span class="tag tag--brand">AD-SC-006</span>
          </header>

          <div class="row">
            <div class="row__lb">
              <b>启用 AI 能力</b>
              <span>关闭后全部客户端隐藏 AI 入口，已有会话摘要仍可查看</span>
            </div>
            <div class="row__ct row__ct--sw">
              <button
                class="sw"
                :class="{ 'is-on': cfg.ai.enabled }"
                type="button"
                role="switch"
                :aria-checked="cfg.ai.enabled"
                @click="cfg.ai.enabled = !cfg.ai.enabled"
              >
                <i />
              </button>
              <span class="swtx">{{ cfg.ai.enabled ? '已开启' : '已关闭' }}</span>
            </div>
          </div>

          <div class="ai" :class="{ 'is-off': !cfg.ai.enabled }">
            <div class="row">
              <div class="row__lb">
                <b>服务地址</b>
                <span>OpenAI 兼容协议，内网地址不要带末尾斜杠</span>
              </div>
              <div class="row__ct">
                <input
                  v-model.trim="cfg.ai.baseUrl"
                  class="field w-full"
                  type="url"
                  placeholder="http://ai.internal:8000/v1"
                />
              </div>
            </div>

            <div class="row">
              <div class="row__lb">
                <b>模型名称</b>
                <span>与推理服务注册名一致，切换后新会话生效</span>
              </div>
              <div class="row__ct">
                <input v-model.trim="cfg.ai.model" class="field w-full" type="text" placeholder="qwen2.5-72b-instruct" />
              </div>
            </div>

            <div class="row">
              <div class="row__lb">
                <b>访问密钥</b>
                <span>只写不读，后端加密存储，页面上始终脱敏</span>
              </div>
              <div class="row__ct">
                <div class="key">
                  <input
                    v-model="cfg.ai.apiKey"
                    class="field w-full"
                    :type="keyShown ? 'text' : 'password'"
                    autocomplete="off"
                    placeholder="sk-…"
                  />
                  <button class="btn btn--ghost key__eye" type="button" @click="keyShown = !keyShown">
                    <XIcon :name="keyShown ? 'eyeOff' : 'eye'" :size="15" />
                    {{ keyShown ? '隐藏' : '显示' }}
                  </button>
                </div>
              </div>
            </div>

            <div class="row">
              <div class="row__lb">
                <b>回答温度</b>
                <span>越低越稳定，越高越发散；摘要类任务建议 0.3</span>
              </div>
              <div class="row__ct">
                <div class="chips" role="group" aria-label="回答温度">
                  <button
                    v-for="o in TEMP_OPTS"
                    :key="o.v"
                    type="button"
                    :class="{ 'is-on': cfg.ai.temperature === o.v }"
                    @click="cfg.ai.temperature = o.v"
                  >
                    {{ o.label }}
                  </button>
                </div>
              </div>
            </div>
          </div>

          <p class="hint hint--foot">AI 调用会计入组织 token 配额，用量在「数据概览」单独统计。</p>
        </section>

        <!-- AD-SC-007 系统公告 -->
        <section v-show="tab === 'notice'" class="card card--pad panel">
          <header class="panel__head">
            <div>
              <h2>系统公告</h2>
              <p>发布后在全部端的工作台顶部展示，可按范围下发</p>
            </div>
            <span class="tag tag--brand">AD-SC-007</span>
          </header>

          <div class="row">
            <div class="row__lb">
              <b>公告标题</b>
              <span>最多 40 字，列表里超长会截断</span>
            </div>
            <div class="row__ct">
              <input v-model.trim="cfg.notice.title" class="field w-full" type="text" maxlength="40" placeholder="例如：11 月版本升级维护通知" />
              <p class="hint">{{ cfg.notice.title.length }} / 40</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>公告正文</b>
              <span>纯文本，换行保留；不支持富文本与外链</span>
            </div>
            <div class="row__ct">
              <textarea
                v-model="cfg.notice.content"
                class="field field--area"
                rows="5"
                maxlength="500"
                placeholder="写清楚时间、影响范围与需要用户做什么"
              />
              <p class="hint">{{ cfg.notice.content.length }} / 500</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>下发范围</b>
              <span>按角色过滤，普通成员看不到仅管理员的公告</span>
            </div>
            <div class="row__ct">
              <div class="tabs" role="group" aria-label="公告下发范围">
                <button
                  v-for="s in SCOPES"
                  :key="s.v"
                  type="button"
                  :class="{ 'is-on': cfg.notice.scope === s.v }"
                  @click="cfg.notice.scope = s.v"
                >
                  {{ s.label }}
                </button>
              </div>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>定时发布</b>
              <span>留空则发布后立即推送，到点自动下线</span>
            </div>
            <div class="row__ct">
              <input v-model="cfg.notice.publishAt" class="field" type="datetime-local" />
              <p class="hint">展示时长固定 24 小时，可随时手动下线</p>
            </div>
          </div>

          <div class="row">
            <div class="row__lb">
              <b>立即发布</b>
              <span>开关只控制是否上线，草稿仍保留在当前页面</span>
            </div>
            <div class="row__ct row__ct--sw">
              <button
                class="sw"
                :class="{ 'is-on': cfg.notice.active }"
                type="button"
                role="switch"
                :aria-checked="cfg.notice.active"
                @click="cfg.notice.active = !cfg.notice.active"
              >
                <i />
              </button>
              <span class="swtx">{{ cfg.notice.active ? '已发布' : '草稿' }}</span>
            </div>
          </div>

          <div class="preview">
            <span class="preview__cap">客户端预览</span>
            <div class="preview__box">
              <div class="preview__hd">
                <XIcon name="bell" :size="16" color="var(--c-brand)" />
                <b>{{ cfg.notice.title || '未填写标题' }}</b>
                <span class="tag tag--brand">{{ scopeLabel }}</span>
              </div>
              <p>{{ cfg.notice.content || '未填写正文，客户端将展示为空公告。' }}</p>
            </div>
          </div>
        </section>
      </div>
    </div>

    <div v-if="dirty && !loading && !loadError" class="savebar">
      <div class="savebar__tx">
        <b>{{ dirtyCount }} 个分组有未保存改动</b>
        <span>{{ dirtyLabels }}</span>
      </div>
      <button class="btn btn--ghost" type="button" :disabled="saving" @click="askDiscard">放弃</button>
      <button class="btn btn--primary" type="button" :disabled="errors.length > 0 || saving" @click="save">
        <XIcon name="check" :size="15" color="var(--xf-text-inverse)" />
        {{ saving ? '保存中…' : '保存并下发' }}
      </button>
    </div>

    <XDialog
      v-model="discardOpen"
      title="放弃未保存的改动？"
      :desc="`将恢复到 ${cfg.meta.updatedAt} 保存的版本，${dirtyCount} 个分组的改动会丢失。`"
      confirm-text="放弃更改"
      @confirm="doDiscard"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import XDialog from '@/components/XDialog.vue'
import XIcon from '@/components/XIcon.vue'
import { toast } from '@/components/toast'
import { configApi } from '@/api'
import { DEFAULT_SYSTEM_CONFIG } from '@/api/types'
import type { SystemConfigData } from '@/api/types'

type SectionKey = 'security' | 'file' | 'message' | 'group' | 'features' | 'ai' | 'notice'
type ErrorItem = { key: SectionKey; text: string }

const TABS: Array<{ key: SectionKey; label: string; desc: string; icon: string }> = [
  { key: 'security', label: '安全策略', desc: '密码 / 登录 / 会话', icon: 'shield' },
  { key: 'file', label: '文件与存储', desc: '格式 / 大小 / 配额', icon: 'folder' },
  { key: 'message', label: '消息', desc: '长度 / 撤回 / 图片', icon: 'chat' },
  { key: 'group', label: '群组', desc: '规模 / 建群 / 外部', icon: 'users' },
  { key: 'features', label: '功能开关', desc: '模块级灰度', icon: 'sliders' },
  { key: 'ai', label: 'AI 助手', desc: '模型与密钥', icon: 'sparkle' },
  { key: 'notice', label: '系统公告', desc: '草稿与发布', icon: 'bell' },
]

const PWD_LEVELS = [
  { v: 1, label: '简单', note: '6 位以上，字母数字即可' },
  { v: 2, label: '中等', note: '8 位以上，需含大小写或符号' },
  { v: 3, label: '复杂', note: '10 位以上，大小写 + 数字 + 符号' },
]
const SESSION_OPTS = [
  { v: 60, label: '1 小时' },
  { v: 720, label: '12 小时' },
  { v: 1440, label: '1 天' },
  { v: 10080, label: '7 天' },
]
const RECALL_OPTS = [
  { v: 0, label: '30 秒' },
  { v: 2, label: '2 分钟' },
  { v: 5, label: '5 分钟' },
  { v: 30, label: '30 分钟' },
]
const FORMAT_OPTS = ['pdf', 'png', 'jpg', 'gif', 'docx', 'xlsx', 'pptx', 'zip', 'txt', 'mp4']
const TEMP_OPTS = [
  { v: 0.3, label: '0.3 稳定' },
  { v: 0.7, label: '0.7 均衡' },
  { v: 1, label: '1.0 发散' },
]
const SCOPES: Array<{ v: SystemConfigData['notice']['scope']; label: string }> = [
  { v: 'all', label: '全体员工' },
  { v: 'admin', label: '仅管理员' },
  { v: 'dept', label: '本部门' },
]
const FEATURES: Array<{ key: keyof SystemConfigData['features']; label: string; desc: string; icon: string }> = [
  { key: 'secretChat', label: '密聊', desc: '端到端加密会话，不留服务端明文', icon: 'lock' },
  { key: 'readReceipt', label: '已读回执', desc: '单聊展示已读 / 未读状态', icon: 'checkCircle' },
  { key: 'cloud', label: '企业云盘', desc: '文件在线预览、分享与配额管理', icon: 'folder' },
  { key: 'mail', label: '企业邮箱', desc: '后台统一收发与归档', icon: 'mail' },
  { key: 'ai', label: 'AI 助手', desc: '摘要、搜索、文案润色入口', icon: 'sparkle' },
  { key: 'video', label: '视频会议', desc: '群内发起多人音视频会议', icon: 'video' },
]

const tab = ref<SectionKey>('security')
const cfg = reactive<SystemConfigData>(JSON.parse(JSON.stringify(DEFAULT_SYSTEM_CONFIG)) as SystemConfigData)
const baseline = ref(JSON.stringify(cfg))
const loading = ref(true)
const loadError = ref('')
const saving = ref(false)
const discardOpen = ref(false)
const keyShown = ref(false)

function snapshot(): string {
  return JSON.stringify(cfg)
}

function load(): Promise<void> {
  loading.value = true
  loadError.value = ''
  return configApi
    .get()
    .then((data) => {
      Object.assign(cfg, data)
      baseline.value = snapshot()
    })
    .catch((e: unknown) => {
      loadError.value = (e as Error).message || '网络异常，请检查后端服务'
    })
    .finally(() => {
      loading.value = false
    })
}

onMounted(load)

const dirty = computed(() => snapshot() !== baseline.value)
const baseCfg = computed<SystemConfigData | null>(() =>
  baseline.value ? (JSON.parse(baseline.value) as SystemConfigData) : null,
)
const dirtyKeys = computed<SectionKey[]>(() => {
  const b = baseCfg.value
  return b ? TABS.filter((t) => JSON.stringify(cfg[t.key]) !== JSON.stringify(b[t.key])).map((t) => t.key) : []
})
const dirtyCount = computed(() => dirtyKeys.value.length)
const dirtyLabels = computed(() =>
  TABS.filter((t) => dirtyKeys.value.includes(t.key))
    .map((t) => t.label)
    .join(' · '),
)

const pwdHint = computed(() => PWD_LEVELS.find((p) => p.v === cfg.security.passwordLevel)?.note ?? '')
const quotaPct = computed(() => {
  const used = 62.4
  const total = Math.max(1, Number(cfg.file.quotaGb) || 1)
  return Math.min(100, Math.round((used / total) * 100))
})
const onCount = computed(() => FEATURES.filter((f) => cfg.features[f.key]).length)
const scopeLabel = computed(() => SCOPES.find((s) => s.v === cfg.notice.scope)?.label ?? '全体员工')

const errors = computed<ErrorItem[]>(() => {
  const out: ErrorItem[] = []
  const s = cfg.security
  if (s.loginFailLimit < 3 || s.loginFailLimit > 10)
    out.push({ key: 'security', text: '登录失败锁定需在 3–10 次之间' })
  if (s.sessionMinutes < 30 || s.sessionMinutes > 10080)
    out.push({ key: 'security', text: '会话有效期需在 30 分钟–7 天之间' })

  if (cfg.file.maxMb < 1 || cfg.file.maxMb > 2048)
    out.push({ key: 'file', text: '单文件上限需在 1–2048 MB 之间' })
  if (cfg.file.formats.length === 0) out.push({ key: 'file', text: '至少保留一种允许上传的文件格式' })
  if (cfg.file.keepDays < 7 || cfg.file.keepDays > 3650)
    out.push({ key: 'file', text: '文件保留天数需在 7–3650 天之间' })
  if (cfg.file.quotaGb < 10) out.push({ key: 'file', text: '存储配额不能低于 10 GB' })

  if (cfg.message.maxLength < 1 || cfg.message.maxLength > 10000)
    out.push({ key: 'message', text: '单条消息长度需在 1–10000 字符之间' })
  if (cfg.message.imageMb < 1 || cfg.message.imageMb > 50)
    out.push({ key: 'message', text: '聊天图片上限需在 1–50 MB 之间' })

  if (cfg.group.maxMembers < 10 || cfg.group.maxMembers > 2000)
    out.push({ key: 'group', text: '单群成员上限需在 10–2000 人之间' })

  if (cfg.ai.enabled && !/^https?:\/\/.+/.test(cfg.ai.baseUrl))
    out.push({ key: 'ai', text: 'AI 服务地址必须以 http:// 或 https:// 开头' })
  if (cfg.ai.enabled && !cfg.ai.model.trim())
    out.push({ key: 'ai', text: '启用 AI 时必须填写模型名称' })

  if (cfg.notice.active && !cfg.notice.title.trim())
    out.push({ key: 'notice', text: '发布公告时必须填写标题' })
  if (cfg.notice.active && !cfg.notice.content.trim())
    out.push({ key: 'notice', text: '发布公告时必须填写正文' })
  return out
})

function stepLogin(delta: number) {
  cfg.security.loginFailLimit = Math.min(10, Math.max(3, Number(cfg.security.loginFailLimit || 5) + delta))
}

function toggleFormat(f: string) {
  const i = cfg.file.formats.indexOf(f)
  if (i >= 0) cfg.file.formats.splice(i, 1)
  else cfg.file.formats.push(f)
}

function toggleFeature(key: keyof SystemConfigData['features']) {
  cfg.features[key] = !cfg.features[key]
}

function nowStamp(): string {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

function nextVersion(v: string): string {
  const m = v.match(/(\d+)\.(\d+)/)
  return m ? `v${m[1]}.${Number(m[2]) + 1}` : 'v1.0'
}

function askDiscard() {
  if (!dirty.value) return
  discardOpen.value = true
}

function doDiscard() {
  Object.assign(cfg, JSON.parse(baseline.value) as SystemConfigData)
  discardOpen.value = false
  toast('已恢复到上次保存的版本', 'info')
}

async function save() {
  if (errors.value.length) {
    tab.value = errors.value[0].key
    toast(errors.value[0].text, 'warn')
    return
  }
  saving.value = true
  try {
    const payload = JSON.parse(snapshot()) as SystemConfigData
    const r = await configApi.save(payload)
    cfg.meta.updatedBy = '张启明'
    cfg.meta.updatedAt = nowStamp()
    cfg.meta.version = nextVersion(cfg.meta.version)
    baseline.value = snapshot()
    if (r.skipped.length) {
      toast(`已提交 ${r.saved.length} 项，${r.skipped.length} 项待后端接口：${r.skipped.join('、')}`, 'warn', 4200)
    } else {
      toast('配置已保存并下发全部端', 'success')
    }
  } catch (e) {
    toast((e as Error).message || '保存失败，稍后重试', 'danger', 3600)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.pg-head__sub {
  margin-top: var(--sp-1);
  font-size: var(--fs-2);
  color: var(--t-3);
}

.meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--sp-2) var(--sp-5);
  padding: var(--sp-2) var(--sp-3);
  margin-bottom: var(--sp-3);
}

.meta__item {
  display: flex;
  align-items: baseline;
  gap: var(--sp-1);
  font-size: var(--fs-2);
  color: var(--t-3);
}

.meta__item b {
  color: var(--t-1);
  font-weight: 600;
}

.meta__note {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex: 1 1 100%;
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-3);
  padding-top: var(--sp-2);
  border-top: 1px solid var(--bd-2);
}

.state {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  min-height: 120px;
}

.state > div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.state b {
  font-size: var(--fs-3);
  color: var(--t-1);
}

.state span {
  font-size: var(--fs-2);
  color: var(--t-3);
}

.state.is-error {
  border-color: var(--line-danger);
}

.state.is-error > div {
  flex: 1;
}

.spinner {
  width: 18px;
  height: 18px;
  flex: none;
  border-radius: var(--r-full);
  border: 2px solid var(--bd-1);
  border-top-color: var(--c-brand);
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.cfg {
  display: grid;
  grid-template-columns: 236px minmax(0, 1fr);
  gap: var(--sp-3);
  align-items: start;
}

.cfg__nav {
  position: sticky;
  top: var(--sp-3);
  padding: var(--sp-1);
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  width: 100%;
  padding: 10px;
  border-radius: var(--r-2);
  text-align: left;
  cursor: pointer;
  transition: background 0.16s;
}

.nav:hover {
  background: var(--bg-soft);
}

.nav.is-on {
  background: var(--c-brand-50);
}

.nav__ic {
  width: 28px;
  height: 28px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: var(--bg-soft);
  color: var(--t-3);
}

.nav.is-on .nav__ic {
  background: var(--bg-card);
  color: var(--c-brand);
}

.nav__tx {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.nav__tx b {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.nav.is-on .nav__tx b {
  color: var(--c-brand-600);
}

.nav__tx small {
  font-size: var(--fs-1);
  color: var(--t-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav__dot {
  width: 6px;
  height: 6px;
  flex: none;
  margin: 11px 0 0 auto;
  border-radius: var(--r-full);
  background: var(--c-warn);
}

.cfg__main {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  min-width: 0;
}

.errbar {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: var(--sp-2) var(--sp-3);
  border: 1px solid var(--line-danger);
  border-radius: var(--r-2);
  background: var(--c-danger-50);
}

.errbar > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.errbar b {
  font-size: var(--fs-2);
  color: var(--text-danger);
}

.errbar span {
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-2);
}

.panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  padding-bottom: var(--sp-3);
  border-bottom: 1px solid var(--bd-2);
}

.panel__head h2 {
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
}

.panel__head p {
  margin-top: 4px;
  font-size: var(--fs-2);
  color: var(--t-3);
}

.row {
  display: grid;
  grid-template-columns: minmax(200px, 260px) minmax(0, 1fr);
  gap: var(--sp-4);
  padding: var(--sp-3) 0;
  border-bottom: 1px solid var(--bd-2);
}

.row:last-of-type {
  border-bottom: 0;
}

.row__lb {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.row__lb b {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.row__lb span {
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-3);
}

.row__ct {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--sp-1);
  min-width: 0;
}

.row__ct--sw {
  flex-direction: row;
  align-items: center;
  gap: 10px;
  padding-top: 2px;
}

.swtx {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.hint {
  margin: 0;
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-4);
}

.hint--foot {
  margin-top: var(--sp-3);
  padding-top: var(--sp-2);
  border-top: 1px solid var(--bd-2);
}

.num {
  display: inline-flex;
  align-items: center;
  height: 36px;
  border: 1px solid var(--bd-1);
  border-radius: var(--r-2);
  background: var(--bg-card);
  overflow: hidden;
}

.num button {
  width: 34px;
  height: 100%;
  font-size: var(--fs-3);
  color: var(--t-3);
  cursor: pointer;
}

.num button:hover {
  background: var(--bg-soft);
  color: var(--t-1);
}

.num input {
  width: 56px;
  height: 100%;
  text-align: center;
  font-size: var(--fs-2);
  color: var(--t-1);
  border-left: 1px solid var(--bd-2);
  border-right: 1px solid var(--bd-2);
  font-variant-numeric: tabular-nums;
  appearance: textfield;
  -moz-appearance: textfield;
}

.num input::-webkit-outer-spin-button,
.num input::-webkit-inner-spin-button {
  appearance: none;
  margin: 0;
}

.num .unit {
  padding: 0 10px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.inp {
  display: inline-flex;
  align-items: center;
  height: 36px;
  padding: 0 var(--sp-2);
  border: 1px solid var(--bd-1);
  border-radius: var(--r-2);
  background: var(--bg-card);
  gap: 6px;
}

.inp:focus-within {
  border-color: color-mix(in srgb, var(--xf-brand) 40%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-brand) 10%, transparent);
}

.inp input {
  width: 84px;
  font-size: var(--fs-2);
  color: var(--t-1);
  font-variant-numeric: tabular-nums;
  appearance: textfield;
  -moz-appearance: textfield;
}

.inp input::-webkit-outer-spin-button,
.inp input::-webkit-inner-spin-button {
  appearance: none;
  margin: 0;
}

.inp .unit {
  font-size: var(--fs-1);
  color: var(--t-4);
}

.w-full {
  width: 100%;
  max-width: 440px;
}

.field--area {
  width: 100%;
  height: auto;
  min-height: 108px;
  max-width: 560px;
  padding: var(--sp-2);
  line-height: 1.7;
  resize: vertical;
  font-family: inherit;
}

.feats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--sp-2);
  padding-top: var(--sp-3);
}

.feat {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: var(--sp-2);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  transition: border-color 0.16s, background 0.16s;
}

.feat.is-off {
  background: var(--bg-soft);
  border-color: transparent;
}

.feat__ic {
  width: 34px;
  height: 34px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: var(--c-brand-50);
  color: var(--c-brand);
}

.feat.is-off .feat__ic {
  background: var(--bg-card);
  color: var(--t-4);
}

.feat__tx {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.feat__tx b {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.feat__tx span {
  font-size: var(--fs-1);
  color: var(--t-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.feat .sw {
  margin-left: auto;
}

.ai.is-off {
  opacity: 0.55;
  pointer-events: none;
}

.key {
  position: relative;
  width: 100%;
  max-width: 440px;
}

.key .field {
  padding-right: 92px;
}

.key__eye {
  position: absolute;
  right: 4px;
  top: 3px;
  height: 30px;
  padding: 0 8px;
  font-size: var(--fs-1);
}

.preview {
  margin-top: var(--sp-3);
  padding-top: var(--sp-3);
  border-top: 1px dashed var(--bd-2);
}

.preview__cap {
  font-size: var(--fs-1);
  color: var(--t-4);
}

.preview__box {
  margin-top: var(--sp-1);
  padding: var(--sp-2) var(--sp-3);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  background: var(--bg-soft);
}

.preview__hd {
  display: flex;
  align-items: center;
  gap: 6px;
}

.preview__hd b {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview__box p {
  margin: var(--sp-1) 0 0;
  font-size: var(--fs-2);
  line-height: 1.7;
  color: var(--t-2);
  white-space: pre-wrap;
}

.savebar {
  position: sticky;
  bottom: var(--sp-2);
  z-index: 6;
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  margin-top: var(--sp-3);
  padding: 10px var(--sp-3);
  border: 1px solid var(--line-brand);
  border-radius: var(--r-2);
  background: var(--bg-card);
  box-shadow: var(--sd-2);
}

.savebar__tx {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}

.savebar__tx b {
  font-size: var(--fs-2);
  color: var(--t-1);
}

.savebar__tx span {
  font-size: var(--fs-1);
  color: var(--t-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

@media (max-width: 1100px) {
  .cfg {
    grid-template-columns: 1fr;
  }

  .cfg__nav {
    position: static;
    flex-direction: row;
    flex-wrap: wrap;
  }

  .nav {
    width: auto;
    flex: 1 1 150px;
  }

  .nav__dot {
    margin-left: auto;
  }
}

@media (max-width: 820px) {
  .row {
    grid-template-columns: 1fr;
    gap: var(--sp-2);
  }

  .feats {
    grid-template-columns: 1fr;
  }

  .meta__item {
    flex: 1 1 100%;
  }

  .savebar {
    flex-wrap: wrap;
  }
}
</style>

