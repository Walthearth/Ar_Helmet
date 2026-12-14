<template>
  <a-modal v-model:open="open" title="添加用户" :footer="false">
    <a-form
      :model="formState"
      v-bind="layout"
      name="nest-messages"
      @finish="addUser"
    >
      <a-form-item name="deviceType" v-show="false">
        <a-input v-model:value="formState.deviceType" disabled defaultValue="ANDROID"/>
      </a-form-item>

      <a-form-item name="userName" >
        <a-input v-model:value="formState.userName" placeholder="请输入用户名（用于登录）" />
      </a-form-item>

      <a-form-item
        name="password"
        :rules="[{ required: true, message: '输入密码不能为空，请输入密码' },{min: 6,message: '密码长度不能小于6位'}]"
      >
        <a-input-password v-model:value="formState.password" placeholder="请输入密码"/>
      </a-form-item>


      <a-form-item :wrapper-col="{ ...layout.wrapperCol, offset: 8 }">
        <a-button type="primary" html-type="submit" :loading="loading">添加用户</a-button>
      </a-form-item>
    </a-form>
  </a-modal>
</template>
<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { register } from '@/api/yonghuguanli.ts'
import { message } from 'ant-design-vue'
const layout = {
  labelCol: { span: 8 },
  wrapperCol: { span: 16 },
};
//获取从外界传入的参数定义从外界获取的参数
interface Props {
  isShow?: boolean;
}
//接收外界的参数
const  props = withDefaults(defineProps<Props>(), {
  isShow: false,
})
//（本地信息）收集用户信息。
const open = computed({
  get: () => props.isShow,
  set: (value) => emit('update:isShow', value),
})
// 表单数据 - 使用本地副本
const formState = ref<API.User>({})

//定义事件
//创建双向绑定事件事件（为父元素发送订阅）
interface Emits {
  (e:'update:isShow',value:boolean):void;
  (e:'success',value:string):void;
  (e:'error',value:string):void;
}
const emit = defineEmits<Emits>()


//独立的方法去控制显示和隐藏
const showModal = () => {
  open.value = true;
};
const closeModel = () => {
  open.value = false;
}

const loading = ref(false);
const addUser = async (values: any) => {
  loading.value = true;
  console.log('Success:', values);
  //当用户点击的了提交按钮的时候，进行数据的提交和验证，返回父组件数据成功提交的通知，关闭窗口，父亲收到信息之后刷新数据
  const res = await register(formState.value)
  if (res.data.code === 200 ) {
    message.success(res.data.message);
    //通知父组件事件调用
    emit('success',res.data.message+"注册信息提交成功");
    //关闭弹窗
    formState.value = {};
    closeModel()
  }else {
    message.error(res.data.message);
    emit("error","注册信息提交失败"+res.data.message);
    formState.value = {};
    closeModel()
  }
  loading.value = false;
};

</script>

