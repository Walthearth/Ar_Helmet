<template>
  <div id="picture-upload">
    <a-upload
      name="avatar"
      list-type="picture-card"
      :show-upload-list="false"
      :before-upload="beforeUpload"
      :custom-request="handleRequest"
    >
      <img v-if="pictureUrl" :src="pictureUrl" alt="avatar" />
      <div v-else>
        <loading-outlined v-if="loading"></loading-outlined>
        <plus-outlined v-else></plus-outlined>
        <div class="ant-upload-text">上传图片</div>
      </div>
    </a-upload>
  </div>
</template>
<script lang="ts" setup>
//@ts-nocheck
import { ref } from 'vue'
import { LoadingOutlined, PlusOutlined } from '@ant-design/icons-vue'
import type { UploadFile } from 'ant-design-vue'
import { message } from 'ant-design-vue'
import { localUpload } from '@/api/osSwenjianshangchuanjiekou.ts'

const loading = ref<boolean>(false)
interface Props {
  onSuccess?: (url: string) => void
}
//中声明组件接收的 props。
const props = defineProps<Props>()

//上传前的校验函数
const beforeUpload = (file: UploadFile) => {
  // 或者更精确的
  const isJpgOrPng = ['image/jpeg', 'image/png'].includes(file.type as string)
  if (!isJpgOrPng) {
    message.error('不支持上传该类型的格式，推荐jpg或者png格式')
  }
  const isLt2M = (file as UploadFile).size! / 1024 / 1024 < 2

  if (!isLt2M) {
    message.error('图片最大体积只能为2M')
  }
  return isJpgOrPng && isLt2M
}

//上传之后展示图片
const pictureUrl = ref<string>('')
//自定义上传函数
const handleRequest = async ({ file }: { file: File | any }) => {
  loading.value = true
  try {
    const { data } = await localUpload({}, file)
    if (data?.code === 200 && typeof data.data === 'string' && data.data.trim()) {
      pictureUrl.value = data.data
      message.success('图片上传成功')
      props.onSuccess?.(data.data)
    } else {
      message.error(data?.message || '图片上传失败')
    }
  } catch (error: unknown) {
    console.error('图片上传失败', error);
    if (error instanceof Error) {
      message.error('图片上传失败: ' + error.message);
    } else if (typeof error === 'string') {
      message.error('图片上传失败: ' + error);
    } else {
      message.error('图片上传失败: 未知错误');
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
#picture-upload :deep(.ant-upload) {
  width: 100% !important;
  height: 100% !important;
  min-width: 152px;
  min-height: 152px;
}
#picture-upload img {
  max-width: 100%;
  max-height: 480px;
}

.avatar-uploader > .ant-upload {
  width: 128px;
  height: 128px;
}
.ant-upload-select-picture-card i {
  font-size: 32px;
  color: #999;
}

.ant-upload-select-picture-card .ant-upload-text {
  margin-top: 8px;
  color: #666;
}
</style>
