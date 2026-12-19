<template>
  <div class="login">
    <header>
      <RouterLink to="/" class="brand">AR<span>〈列控巡检〉</span></RouterLink
      ><button @click="help = true">登录帮助</button
      ><RouterLink class="back" to="/">返回首页</RouterLink>
    </header>
    <main>
      <section class="art">
        <svg viewBox="0 0 480 420" role="img" aria-label="点阵绘制的 AR 巡检安全帽">
          <defs>
            <pattern id="dots" width="8" height="8" patternUnits="userSpaceOnUse">
              <circle cx="4" cy="4" r="3.1" />
            </pattern>
            <pattern id="tri" width="8" height="8" patternUnits="userSpaceOnUse">
              <path d="M1 7L4 1 7 7Z" />
            </pattern>
            <pattern id="cross" width="8" height="8" patternUnits="userSpaceOnUse">
              <path d="M1 4H7M4 1V7" stroke="black" stroke-width="1.5" />
            </pattern>
          </defs>
          <g fill="url(#dots)" transform="rotate(-9 240 210)">
            <path fill="url(#tri)" d="M59 225Q62 81 196 58Q113 100 121 216Z" />
            <path d="M130 214Q121 75 225 50L264 55Q181 81 186 210Z" />
            <path
              fill="url(#cross)"
              d="M197 208Q186 76 277 60Q396 92 398 217L289 208 265 180H209Z"
            />
            <path
              d="M49 235L191 218 204 193H262L282 219 410 228 451 258Q393 270 299 258L268 239H199L172 263 46 257Z"
            />
            <path
              fill-rule="evenodd"
              d="M67 269H173L198 251H261L286 272H399L384 342Q374 373 309 357L268 316H230L201 352H143L117 306H77ZM290 285L385 286 371 333Q360 354 319 343L288 311ZM144 280A25 25 0 1 0 194 280A25 25 0 1 0 144 280Z"
            />
            <circle cx="169" cy="280" r="15" />
            <path fill="url(#tri)" d="M310 294H350L316 328H306Z M359 294H370L334 334H320Z" />
            <path d="M38 184H96V189H38ZM14 201H82V206H14ZM23 281H92V287H23ZM53 304H113V310H53Z" />
          </g>
        </svg>
        <p>面向列控设备的 AR 智能巡检平台</p>
        <div class="strip">
          <div v-for="n in 2" :key="n" :aria-hidden="n === 2">
            <span v-for="[icon, label] in features" :key="label"
              ><component :is="icon" />{{ label }}</span
            >
          </div>
        </div>
      </section>
      <section class="panel">
        <div class="box">
          <span class="badge">管理员登录</span>
          <h1 class="brand">AR<span>〈列控巡检〉</span></h1>
          <h2>账号密码</h2>
          <a-form :model="formState" @finish="onFinish" name="rail-login">
            <a-form-item
              name="userName"
              :rules="[
                { required: true, whitespace: true, message: '请输入管理员账号' },
                { min: 5, message: '账号至少为 5 位' },
              ]"
              ><a-input
                aria-label="管理员账号"
                autocomplete="username"
                v-model:value="formState.userName"
                placeholder="输入管理员账号"
                allow-clear
            /></a-form-item>
            <a-form-item
              name="password"
              :rules="[
                { required: true, message: '请输入密码' },
                { min: 6, message: '密码至少为 6 位' },
              ]"
              ><a-input-password
                aria-label="密码"
                autocomplete="current-password"
                v-model:value="formState.password"
                placeholder="输入密码"
            /></a-form-item>
            <a-form-item name="deviceType" hidden
              ><a-input v-model:value="formState.deviceType" type="hidden"
            /></a-form-item>
            <a-button
              block
              html-type="submit"
              :loading="busy"
              :disabled="!formState.userName?.trim() || !formState.password"
              >登录</a-button
            >
          </a-form>
          <p>仅限已授权的管理员使用。忘记密码？<button @click="help = true">查看帮助</button></p>
        </div>
      </section>
    </main>
    <a-modal v-model:open="help" title="登录帮助" :footer="null"
      ><p>请使用巡检平台管理员账号登录。现场作业人员账号无法进入管理端。</p>
      <p>若忘记密码或尚未开通权限，请联系本单位的系统管理员。</p></a-modal
    >
  </div>
</template>
<script lang="ts" setup>
import { reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import { login } from '@/api/yonghuguanli.ts'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore.ts'

import {
  ScanOutlined,
  VideoCameraOutlined,
  RobotOutlined,
  ReadOutlined,
  BarChartOutlined,
} from '@ant-design/icons-vue'
const features = [
  [ScanOutlined, '现场巡检'],
  [VideoCameraOutlined, '远程协助'],
  [RobotOutlined, '列控助手'],
  [ReadOutlined, '作业指导'],
  [BarChartOutlined, '数据看板'],
] as const
const busy = ref(false),
  help = ref(false)
const router = useRouter()
const authStore = useAuthStore()

// 收集用户填写的登录信息
const formState = reactive<API.LoginDTO>({
  userName: '',
  password: '',
  deviceType: 'WEB',
})

//点击登录的时候进行跳转
const onFinish = async (values: any) => {
  if (busy.value) return
  busy.value = true
  try {
    const res = await login(values)

    // 登录成功
    if (res.data.code === 200 && res.data.data && res.data.data.identity === 1) {
      message.success('登录成功')
      // 将用户token信息存储到网页中
      authStore.setAuth(res.data.data)
      await router.replace({
        path:
          typeof router.currentRoute.value.query.next === 'string' &&
          router
            .getRoutes()
            .some((r) => r.meta.requiresAuth && r.path === router.currentRoute.value.query.next)
            ? String(router.currentRoute.value.query.next)
            : '/',
        replace: true,
      })
    } else {
      message.error('登录失败')
    }
  } catch (e: any) {
    message.error('登录失败' + e.message)
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.login {
  background: white;
  color: #161616;
  min-height: 100dvh;
  font-size: 16px;
}
header {
  display: flex;
  align-items: center;
  height: 72px;
  padding: 0 24px;
  gap: 24px;
}
.brand {
  font:
    bold 27px Arial,
    sans-serif;
  letter-spacing: -1px;
  color: #080808;
  margin-right: auto;
}
.brand span {
  font: 600 0.82em system-ui;
  color: #1688f7;
  letter-spacing: 2px;
}
.back {
  background: #191919;
  color: white;
  padding: 5px 16px;
  border-radius: 8px;
}
button:not(.ant-btn) {
  border: 0;
  background: none;
  color: #686868;
  cursor: pointer;
  padding: 0;
}
button:not(.ant-btn):hover {
  color: #1688f7;
}
main {
  display: grid;
  grid-template-columns: 1fr 1fr;
  padding: 0 16px 12px;
  min-height: calc(100dvh - 72px);
}
.art {
  background: #faf9f7;
  border-radius: 12px;
  display: grid;
  grid-template-rows: 1fr auto auto;
  min-width: 0;
  overflow: hidden;
  padding-bottom: 32px;
}
.art svg {
  width: 85%;
  height: clamp(360px, 65vh, 740px);
  margin: auto;
  animation: float 7s ease-in-out infinite;
}
.art p {
  color: #666;
  margin: 12px 32px 32px;
}
.strip {
  display: flex;
  mask-image: linear-gradient(90deg, transparent, #000 9% 91%, transparent);
}
.strip div {
  display: flex;
  gap: 70px;
  padding-right: 70px;
  animation: slide 28s linear infinite;
  flex: none;
}
.strip:hover div {
  animation-play-state: paused;
}
.strip span {
  display: flex;
  gap: 9px;
  align-items: center;
  font-size: 22px;
  font-weight: 650;
  white-space: nowrap;
}
.strip .anticon {
  font-size: 27px;
}
@keyframes slide {
  to {
    transform: translateX(-100%);
  }
}
@keyframes float {
  50% {
    transform: translateY(-10px);
  }
}
.panel {
  display: grid;
  place-items: center;
  padding: 36px 22px;
}
.box {
  width: min(360px, 100%);
  text-align: center;
}
.badge {
  display: inline-block;
  color: #1685ee;
  background: #e9f4ff;
  border-radius: 20px;
  padding: 6px 13px;
  font-size: 14px;
}
h1.brand {
  font-size: 36px;
  margin: 32px 0 36px;
}
h2 {
  font-size: 16px;
  font-weight: 500;
  margin: 0 0 40px;
}
h2:after {
  display: block;
  content: '';
  background: #191919;
  width: 40px;
  height: 2px;
  margin: 6px auto;
}
.box :deep(.ant-form-item) {
  margin-bottom: 35px;
  text-align: left;
}
.box :deep(.ant-input-affix-wrapper) {
  background: #f7f7f7;
  border: 1px solid transparent;
  border-radius: 11px;
  padding: 0 16px;
  height: 44px;
}
.box :deep(.ant-input-affix-wrapper-focused) {
  border-color: #1688f7;
}
.box :deep(input) {
  background: transparent;
  font-size: 16px;
}
.box :deep(input::placeholder) {
  color: #999;
}
.box .ant-btn {
  height: 44px;
  margin-top: 8px;
  border-radius: 11px;
  font-size: 16px;
  background: #181818;
  color: white;
  border: none;
}
.box .ant-btn:hover:enabled {
  background: #333;
}
.box .ant-btn:disabled {
  background: #dadada;
  color: #888;
}
.box p {
  font-size: 13px;
  color: #777;
  margin: 38px 0 0;
}
@media (max-width: 800px) {
  main {
    display: block;
  }
  .art {
    display: none;
  }
  header {
    padding: 0 16px;
    font-size: 14px;
    gap: 12px;
  }
  .brand {
    font-size: 21px;
  }
  .back {
    padding: 5px 9px;
  }
  .panel {
    padding: 9vh 6px 32px;
  }
  h1.brand {
    font-size: 30px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .strip div,
  .art svg {
    animation: none;
  }
}
</style>
