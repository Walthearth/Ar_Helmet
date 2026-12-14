<template>
  <a-modal v-model:open="open" title="数据更新" :footer="false">
    <a-form
      :model="formState"
      v-bind="layout"
      name="nest-messages"
      @finish="onFinish"
    >
      <a-form-item name="id" label="用户id" >
        <a-input-number v-model:value="formState.id" disabled />
      </a-form-item>

      <a-form-item name="deviceType" label="设备类型" v-show="false">
        <a-input v-model:value="formState.deviceType" disabled/>
      </a-form-item>

      <a-form-item name="displayName" label="昵称">
        <a-input v-model:value="formState.displayName" />
      </a-form-item>

      <a-form-item name="userName" label="用户名">
        <a-input v-model:value="formState.userName" />
      </a-form-item>

      <a-form-item name="identity" label="身份" v-show="false">
        <a-input v-model:value="formState.identity" disabled/>
      </a-form-item>

      <a-form-item name="password" label="密码" v-show="false">
        <a-input v-model:value="formState.password" disabled/>
      </a-form-item>

      <a-form-item :wrapper-col="{ ...layout.wrapperCol, offset: 8 }">
        <a-button type="primary" html-type="submit" :loading="loading">提交更新</a-button>
      </a-form-item>
    </a-form>
  </a-modal>
</template>
<script lang="ts" setup>
import { computed, ref, watch } from 'vue'
import { updateUser } from '@/api/yonghuguanli.ts'
import { message } from 'ant-design-vue'
const layout = {
  labelCol: { span: 8 },
  wrapperCol: { span: 16 },
};
//获取从外界传入的参数定义从外界获取的参数
interface Props {
   isShow?: boolean;
   modelValue?:API.User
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
// 监听 modelValue 变化，只在打开弹窗时更新表单数据
watch(() => props.isShow, (newValue) => {
  if (newValue && props.modelValue) {
    // 弹窗打开时，用父组件的数据初始化表单
    formState.value = { ...props.modelValue }
  }
})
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
const onFinish = async (values: any) => {
  loading.value = true;
  console.log('Success:', values);
  //当用户点击的了提交按钮的时候，进行数据的提交和验证，返回父组件数据成功提交的通知，关闭窗口，父亲收到信息之后刷新数据
  const res = await updateUser(formState.value)
  if (res.data.code === 200 ) {
    message.success(res.data.message);
    //通知父组件事件调用
    emit('success',res.data.message+"数据提交成功");
    //关闭弹窗
    closeModel()
  }else {
    message.error(res.data.message);
    emit("error","数据提交失败"+res.data.message);
    closeModel()
  }
  loading.value = false;
};

</script>

