<template>
  <div id="users">


    <a-flex justify="flex-end"  align="center" style="margin-bottom: 10px" >
      <a-space>
        <a-button type="primary"  style="min-width: 130px" @click="addUser">+ 添加用户</a-button>
      </a-space>
    </a-flex>


    <a-table :scroll="{ x: 760 }" :columns="columns" :data-source="dataList"   >
      <!--表头 -->
      <template #headerCell="{ column }" >
        <template v-if="column.key === 'id'">
          <KeyOutlined />
          ID
        </template>
      </template>

      <template #bodyCell="{ column, record }">

        <template v-if="column.key ==='userName'">
          <div style="color: #1677ff">{{record.userName}}</div>
        </template>

        <template v-if="column.key === 'identity'">
          <div v-if="record.identity === 0 ">
            <a-tag color="blue">普通用户</a-tag>
          </div>
          <div v-else>
            <a-tag color="red">管理员</a-tag>
          </div>
        </template>

        <template v-else-if="column.key === 'action'">
         <a-space>
           <a-button danger type="primary" @click="doDelete(record.id)"> 删除</a-button>
           <a-button type="primary"  @click="doChange(record)"> 修改</a-button>
           <a-button type="primary"  @click="doChangePassword(record)"> 重置密码</a-button>
         </a-space>
        </template>
      </template>
    </a-table>
  </div>

  <!--模态框 -->
  <a-modal v-model:open="open" title="Basic Modal" cancelText="取消" okText="确认" @ok="handleOk">
    <p>是否要删除id为{{currentDeleteId}}的用户</p>
  </a-modal>

  <!--数据更新的弹框  -->
  <UpdateUser  @success="updateInform" v-model:is-show="isShow" v-model:model-value="userInfo" />

  <!--注册新用户弹窗-->
  <AddUser v-model:is-show="showAddUser" @success="successAddUser" />


  <!--模态框，用户的密码修改 -->
  <a-modal v-model:open="isShowUpdatePsw" title="修改密码" @ok="handleUpdatePsw" cancelText="取消" okText="确认重置">
    <a-form
      :model="updatePasswordData"
      name="basic"
    >
      <a-form-item
        name="password"
        :rules="[{ required: true, message: '请输入你的新密码' }, { min: 6, message: '密码长度不能小于6位' }]"
      >
        <a-input-password v-model:value="updatePasswordData.password"   placeholder="请输入你的新密码" />
      </a-form-item>

      <a-form-item
        name="checkPassword"
        :rules="[{ required: true, message: '请再次输入你的新密码' }, { min: 6, message: '密码长度不能小于6位' }]"
      >
        <a-input-password v-model:value="updatePasswordData.checkPassword" placeholder="请再次输入你的新密码"/>
      </a-form-item>
    </a-form>
  </a-modal>


</template>
<script lang="ts" setup>
import { KeyOutlined } from '@ant-design/icons-vue';
import { onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { deleteUser, getUserList, updatePassword } from '@/api/yonghuguanli.ts'
import UpdateUser from '@/components/UpdateUser.vue'
import AddUser from '@/components/AddUser.vue'
//展示列
const columns = [
  {
    align:'center',
    title: 'ID',
    dataIndex: 'id',
    key: 'id',
  },
  {
    align:'center',
    title: '用户名',
    dataIndex: 'userName',
    key: 'userName',
  },
  {
    align:'center',
    title: '身份',
    dataIndex: 'identity',
    key: 'identity',
  },
  {
    align:'center',
    title: '用户昵称',
    key: 'displayName',
    dataIndex: 'displayName',
  },
  {
    align:'center',
    title: '创建时间',
    dataIndex: 'createTime',
    key: 'createTime',
  },
  {
    align:'center',
    title: '操作',
    key: 'action',
    dataIndex: 'action',
  },
];
onMounted(()=>{
  getUserListData()
})
//定义数据
const dataList = ref<API.User[]>([])
//查询方法
const  getUserListData = async () => {
  const res  =  await getUserList()
  if (res.data.code === 200 && res.data.data) {
    dataList.value = (res.data.data as API.User[]) ?? [];
  }else {
    message.error("数据获取失败"+res.data.message)
  }
}


const open = ref<boolean>(false);
const showModal = () => {
  open.value = true;
};
const currentDeleteId = ref<number>();

const doDelete =async (id: number)=>{
  if (!id){
    return
  }
  currentDeleteId.value = id;
  //打开弹出窗
  showModal()
}
const handleOk = async (e: MouseEvent) => {
  console.log("我点击了确认");
  const userId = currentDeleteId.value;
  if (userId === undefined) {
    console.error('userId is undefined');
    return;
  }
  const res = await deleteUser({userId})
  if (res.data.code === 200) {
    message.success("删除数据成功")
    await getUserListData()
  }else {
    message.error("数据删除失败")
  }
  open.value = false;
};

const isShow = ref<boolean>(false);
const userInfo = ref<API.User>({})
const doChange =async (value:any) =>{
   userInfo.value = value;
   isShow.value = true;
}

const updateInform = () => {
  getUserListData()
}


const showAddUser = ref<boolean>(false)
const addUser = () => {
  showAddUser.value = true;
}

const successAddUser = () => {
   getUserListData()
}


interface UpdatePasswordData {
   checkPassword: string,
   password: string;
}

const updatePasswordData =ref<UpdatePasswordData>({
  checkPassword: '',
  password: '',
})
//重置密码
const isShowUpdatePsw = ref<boolean>(false)

//打开模态框
const doChangePassword = (value:any)=>{
  userInfo.value = value;
  isShowUpdatePsw.value = true;
}

//重置密码
const handleUpdatePsw = async () => {
    if (updatePasswordData.value.checkPassword !== updatePasswordData.value.password) {
       message.warn("两次输入的密码不一致")
    } else {
      //进行密码更新
      const user: API.User = {
        id: userInfo.value.id,
        password: updatePasswordData.value.password
      };
      try {
        const res  =  await updatePassword(user)
        // 如果数据请求成功
        if (res.data.code === 200) {
          message.success("密码修改成功")
        }else {
          message.error(res.data.message)
        }
      }catch (error) {
        message.error('密码修改失败:', error)
      }finally {
        getUserListData()
        isShowUpdatePsw.value = false
      }
    }
}

</script>

<style scoped>
#users .search-panel{
  display: flex;
  flex-flow: row nowrap;
  justify-content: center;
}

</style>
