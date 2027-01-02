<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav :title="doc.title" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="meta">
        <text class="meta__line">更新日期：2026 年 11 月 20 日</text>
        <text class="meta__line">生效日期：2026 年 11 月 21 日</text>
      </view>

      <view v-for="s in doc.sections" :key="s.h" class="sec">
        <text class="sec__h">{{ s.h }}</text>
        <text class="sec__p">{{ s.p }}</text>
      </view>

      <view class="body__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { isDark } from '@/store/theme'
import XNav from '@/components/XNav.vue'

type Doc = { title: string; sections: { h: string; p: string }[] }

const AGREEMENT: Doc = {
  title: '用户协议',
  sections: [
    {
      h: '一、协议的接受',
      p: '本协议是你与心飞科技之间关于使用心飞IM（含移动客户端、网页端及开放接口）所订立的约定。你首次登录、注册或继续使用本服务，即表示已阅读并同意本协议全部条款。若你不同意其中任何内容，请停止使用并卸载客户端。',
    },
    {
      h: '二、账号与安全',
      p: '你需要使用企业分配的账号或经实名的手机号注册。账号仅限本人使用，不得出借、转让或与他人共用。请妥善保管登录凭证；因你保管不当导致的泄露、冒用或数据损失，由你自行承担。发现账号异常应立即通过「账号与安全」冻结，并联系管理员。',
    },
    {
      h: '三、服务内容',
      p: '本服务提供即时消息、群组协作、音视频通话、日程待办、审批与文件云盘等功能。部分能力依赖企业管理员开通。我们可能根据产品迭代调整功能形态，重大变更会提前在客户端内公告。',
    },
    {
      h: '四、使用规范',
      p: '你不得利用本服务发布违反法律法规的内容，不得传播恶意软件、实施欺诈、骚扰他人、批量发送广告，或以任何方式干扰服务正常运行。对涉嫌违规的账号，我们有权采取限制功能、暂停服务直至终止账号的措施，并保留追究责任的权利。',
    },
    {
      h: '五、知识产权',
      p: '客户端、服务端程序、界面设计、图标与文档的著作权归心飞科技所有。你仅获得为使用本服务所必需的非独占、不可转让的许可。你在本服务中上传的文件与消息内容仍归你或原权利人所有，我们仅在为你提供服务所必需的范围内处理。',
    },
    {
      h: '六、协议变更与终止',
      p: '协议修订后会在客户端内公示，若你继续使用则视为接受修订内容。你可以随时停止使用并申请注销账号；注销后除法律另有规定外，我们将在 15 个工作日内删除或匿名化你的个人信息。',
    },
  ],
}

const PRIVACY: Doc = {
  title: '隐私政策',
  sections: [
    {
      h: '一、我们收集哪些信息',
      p: '为完成账号登录与消息投递，我们收集你的手机号、姓名、所属部门与设备标识；为展示通讯录与组织架构，收集你的职位、汇报关系与常用联系方式；为保障服务安全，记录登录设备、IP 地址与操作日志。',
    },
    {
      h: '二、信息的使用',
      p: '上述信息仅用于账号认证、消息路由、音视频通话建立、组织架构展示、安全风控与服务改进。我们不会将你的聊天内容用于广告投放，也不会向无关第三方提供你的通讯录。',
    },
    {
      h: '三、消息与文件的存储',
      p: '文字消息、文件与图片存储于企业指定的服务器，默认保存期限为 5 年，管理员可在管理后台调整。端到端传输全程加密，静态存储采用分片加密与访问控制。',
    },
    {
      h: '四、权限调用',
      p: '相机与麦克风仅在发起拍摄、通话或语音消息时调用；相册仅在发送图片或选择头像时访问；通讯录权限用于匹配同事关系，可随时在系统设置中关闭，关闭后不影响已有会话。',
    },
    {
      h: '五、信息共享',
      p: '除下列情形外，我们不会共享你的个人信息：取得你的明确同意；为完成你主动选择的服务而必须共享给合作方；依据法律法规或监管机关的强制要求。',
    },
    {
      h: '六、你的权利',
      p: '你可以查询、更正、导出自己的资料，可以撤回单条消息，可以申请删除历史会话与文件。对处理结果有异议的，可通过「帮助与反馈」提交申诉，我们将在 15 个工作日内答复。',
    },
    {
      h: '七、未成年人保护',
      p: '本服务面向企业办公场景，不向未成年人提供注册。若发现未成年人使用，我们将立即停用相关账号并通知监护人。',
    },
  ],
}

const OSS: Doc = {
  title: '开源许可',
  sections: [
    {
      h: '一、使用的开源项目',
      p: '心飞IM 客户端基于 uni-app 与 Vue 3 构建，使用了 Vite、Pinia、TypeScript 等开源项目；服务端使用 Spring Boot、Netty 与 MyBatis-Plus。上述项目分别遵循 MIT、Apache-2.0 与 BSD-3-Clause 许可协议。',
    },
    {
      h: '二、许可协议说明',
      p: 'MIT 与 BSD 协议允许商业使用、修改与再分发，需保留原始版权声明；Apache-2.0 额外要求对修改过的文件作出说明，并提供专利授权条款。我们在代码仓库中完整保留了各项目的 LICENSE 文件。',
    },
    {
      h: '三、图标与字体',
      p: '界面图标为团队自行绘制的线性图标，未使用第三方图标库的商用素材；正文字体使用系统默认字体，避免引入需要额外授权的商业字体。',
    },
    {
      h: '四、我们的开源回馈',
      p: '我们将通用能力（规则同步脚本、需求统计工具、原型验收用例）以 MIT 协议开源在 Gitee，欢迎同行取用与提交改进。',
    },
    {
      h: '五、如何获取完整清单',
      p: '完整的第三方依赖清单随安装包一同发布，也可向管理员索取 SBOM 文件。若你认为本项目侵犯了你的著作权，请邮件联系 legal@itxinfei-im.cn，我们会立即核查并处理。',
    },
  ],
}

const type = ref<'agreement' | 'privacy' | 'oss'>('agreement')
const doc = computed(() =>
  type.value === 'privacy' ? PRIVACY : type.value === 'oss' ? OSS : AGREEMENT,
)

onLoad((q) => {
  const t = String(q?.type ?? '')
  type.value = t === 'privacy' ? 'privacy' : t === 'oss' ? 'oss' : 'agreement'
})
</script>

<style scoped>
.status {
  flex: none;
  height: var(--h-status);
  background: var(--bg-card);
}

.body {
  flex: 1;
  min-height: 0;
  padding: var(--sp-4);
}

.meta {
  margin-bottom: var(--sp-4);
}

.meta__line {
  display: block;
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 34rpx;
}

.sec {
  margin-bottom: var(--sp-4);
}

.sec__h {
  display: block;
  margin-bottom: var(--sp-2);
  font-size: var(--fs-15);
  font-weight: 600;
  color: var(--t-1);
  line-height: 44rpx;
}

.sec__p {
  display: block;
  font-size: var(--fs-13);
  color: var(--t-2);
  /* 条款是连续阅读的，行距要比列表松一档 */
  line-height: 46rpx;
}

.body__foot {
  height: 40rpx;
}
</style>
