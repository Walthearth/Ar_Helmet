<template>
  <div class="component-container">
    <div id="login-page">
      <div class="title">管理员登录</div>
      <div class="description">AR智能巡检后台管理系统</div>
      <a-form
        :model="formState"
        name="basic"
        autocomplete="off"
        @finish="onFinish"
        class="login-form"
      >
        <a-form-item
          name="userName"
          :rules="[
            { required: true, message: '输入用户名不能为空' },
            { min: 5, message: '账号长度不能小于5位' },
          ]"
        >
          <a-input v-model:value="formState.userName" placeholder="请输入账号" allow-clear />
        </a-form-item>

        <a-form-item
          name="password"
          :rules="[
            { required: true, message: '输入密码不能为空，请输入密码' },
            { min: 6, message: '密码长度不能小于6位' },
          ]"
        >
          <a-input-password
            v-model:value="formState.password"
            placeholder="请输入密码"
            style="height: 50px"
          />
        </a-form-item>

        <a-form-item name="deviceType" v-show="false">
          <a-input-password v-model:value="formState.deviceType" />
        </a-form-item>

        <div class="link-register">
          <!--          <RouterLink to="/user/register" class="register-text">未注册？去注册</RouterLink>-->
          <a class="register-text" @click="registerClick">未注册？去注册</a>
        </div>
        <a-form-item class="submit-button">
          <a-button type="primary" html-type="submit" class="login-btn">登录</a-button>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { reactive } from 'vue'
import { message } from 'ant-design-vue'
import { login } from '@/api/yonghuguanli.ts'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore.ts'

const router = useRouter()
const authStore = useAuthStore()

// 收集用户填写的登录信息
const formState = reactive<API.LoginDTO>({
  userName: '',
  password: '',
  deviceType: 'WEB',
})

//点击注册
const registerClick = () => {
  message.warn("该功能暂未开放，敬请期待！")
}

//点击登录的时候进行跳转
const onFinish = async (values: any) => {
  try {
    console.log('登录信息填写', values)
    const res = await login(values)
    console.log(res.data)
    // 登录成功
    if (res.data.code === 200 && res.data.data && res.data.data.identity===1) {
      message.success('登录成功')
      // 将用户token信息存储到网页中
      authStore.setAuth(res.data.data)
      await router.replace({
        path: '/',
        replace: true,
      })
    } else {
      message.error('登录失败')
    }
  } catch (e: any) {
    message.error('登录失败' + e.message)
  }
}
</script>

<style scoped>
/* 注意：请确保您上传的背景图片已保存为 assets 目录下的 background.jpg
   或者修改下方的 url 路径
*/
.component-container {
  overflow: hidden;
  background-image: url('@/assets/background.jpg');
  height: 92.15vh; /* 改为100vh以铺满全屏 */
  width: 100%;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  position: relative;
  display: flex;
  align-items: center; /* 垂直居中备用，虽然使用了绝对定位 */
}

#login-page {
  padding: 30px 25px;
  box-sizing: border-box;
  width: 360px; /*稍微加宽一点，显得大气*/
  height: auto; /* 高度自适应 */
  min-height: 420px;
  position: absolute;

  /* 位置调整：保留在左侧暗部区域 */
  top: 15%;
  left: 10%;

  /* 核心样式修改：科技感半透明面板 */
  background: rgba(13, 25, 48, 0.75); /* 深蓝黑色半透明 */
  backdrop-filter: blur(8px); /* 毛玻璃效果 */
  border: 1px solid rgba(64, 158, 255, 0.3); /* 淡蓝色边框 */
  border-radius: 8px;

  /* 蓝色呼吸光晕效果 */
  box-shadow:
    0 0 20px rgba(0, 0, 0, 0.5),
    inset 0 0 10px rgba(64, 158, 255, 0.1);
  transition: all 0.3s ease;
}

#login-page:hover {
  box-shadow:
    0 0 30px rgba(64, 158, 255, 0.2),
    inset 0 0 20px rgba(64, 158, 255, 0.15);
  border-color: rgba(64, 158, 255, 0.6);
}

#login-page .title {
  font-weight: 700;
  font-size: 28px;
  text-align: center;
  margin-bottom: 10px;
  color: #fff;
  letter-spacing: 2px;
  /* 文字发光效果 */
  text-shadow: 0 0 10px rgba(64, 158, 255, 0.8);
}

#login-page .description {
  font-size: 14px;
  color: #a6c1e6; /* 浅蓝灰色 */
  text-align: center;
  margin-bottom: 35px;
  letter-spacing: 1px;
}

#login-page .link-register {
  width: 100%;
  text-align: right;
  margin-bottom: 20px;
}

.register-text {
  color: #40a9ff;
  font-size: 13px;
  transition: color 0.3s;
}

.register-text:hover {
  color: #fff;
  text-shadow: 0 0 5px #40a9ff;
}

#login-page .submit-button {
  width: 100%;
  margin: 0;
  margin-top: 10px;
}

.login-btn {
  width: 100%;
  height: 40px;
  font-size: 16px;
  background: linear-gradient(90deg, #1890ff, #0050b3);
  border: none;
  box-shadow: 0 4px 15px rgba(24, 144, 255, 0.4);
}

.login-btn:hover {
  background: linear-gradient(90deg, #40a9ff, #1890ff);
  box-shadow: 0 4px 20px rgba(24, 144, 255, 0.6);
}

/* --- Ant Design 样式深度覆盖 (Dark Theme适配) --- */

/* 输入框背景改为深色半透明 */
:deep(.ant-input),
:deep(.ant-input-password) {
  background-color: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.15);
  color: #fff; /* 输入文字白色 */
  height: 40px;
}

/* 输入框悬停/聚焦效果 */
:deep(.ant-input):hover,
:deep(.ant-input-password):hover,
:deep(.ant-input):focus,
:deep(.ant-input-password):focus {
  border-color: #40a9ff;
  background-color: rgba(255, 255, 255, 0.1);
  box-shadow: 0 0 0 2px rgba(24, 144, 255, 0.2);
}

/* 密码图标颜色 */
:deep(.ant-input-password-icon) {
  color: rgba(255, 255, 255, 0.6) !important;
}

/* 输入框占位符颜色 */
:deep(input::placeholder) {
  color: rgba(255, 255, 255, 0.3);
}

/* 修复密码框内部input的背景 */
:deep(.ant-input-affix-wrapper) {
  background-color: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.15);
}

:deep(.ant-input-affix-wrapper:hover),
:deep(.ant-input-affix-wrapper:focus) {
  border-color: #40a9ff;
}

:deep(.ant-input-affix-wrapper > input.ant-input) {
  background-color: transparent;
  border: none;
}

:deep(input:-webkit-autofill),
:deep(input:-webkit-autofill:hover),
:deep(input:-webkit-autofill:focus),
:deep(input:-webkit-autofill:active) {
  /* 关键点：让背景色的改变延迟 99999秒 执行 */
  /* 这样浏览器就不会立刻把背景变成白色（或任何颜色），而是保持你原本的深色透明样式 */
  transition:
    background-color 99999s ease-in-out 0s,
    color 99999s ease-in-out 0s;

  /* 强制文字颜色为白色（通过 -webkit-text-fill-color 单独控制文字） */
  -webkit-text-fill-color: #ffffff !important;

  /* 确保光标是白色的 */
  caret-color: #ffffff;
}
</style>
