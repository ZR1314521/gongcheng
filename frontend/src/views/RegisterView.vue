<template>
  <div class="register-page">
    <RouterLink to="/login" class="back-link"><ArrowLeft/>返回登录</RouterLink>
    <main class="register-shell">
      <section class="register-art">
        <div class="register-brand"><span>墨</span><strong>墨衡<small>INKFLOW</small></strong></div>
        <div class="register-art__copy"><p>JOIN INKFLOW</p><h1>执笔入山，<br>共赴学海。</h1><span>注册科研账户，收录项目与论文成果。</span></div>
        <svg viewBox="0 0 500 300" aria-hidden="true"><circle cx="370" cy="70" r="38"/><path d="M0 260L70 190L120 220L200 105L250 165L310 130L380 205L450 145L500 190V300H0Z"/><path d="M0 280L100 235L170 265L255 205L335 260L420 220L500 255V300H0Z"/></svg>
        <div class="register-art__note"><ShieldCheck/>公开注册仅开通科研用户权限</div>
      </section>
      <section class="register-form-wrap">
        <div class="register-heading"><span>CREATE ACCOUNT</span><h2>注册科研账户</h2><p>填写基本信息，注册后即可登录。</p></div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="姓名" prop="realName"><el-input v-model="form.realName" size="large" maxlength="50" placeholder="请输入真实姓名"/></el-form-item>
          <el-form-item label="用户名" prop="username"><el-input v-model="form.username" size="large" maxlength="20" placeholder="3～20 位字母、数字或下划线"/></el-form-item>
          <el-form-item label="密码" prop="password"><el-input v-model="form.password" size="large" type="password" show-password placeholder="8～32 位密码"/></el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword"><el-input v-model="form.confirmPassword" size="large" type="password" show-password placeholder="再次输入密码" @keyup.enter="submit"/></el-form-item>
          <InkButton class="register-submit" :loading="loading" @click="submit"><template #icon><UserPlus/></template>注册账户</InkButton>
        </el-form>
        <p class="login-entry">已有账户？<RouterLink to="/login">直接登录<ArrowUpRight/></RouterLink></p>
      </section>
    </main>
  </div>
</template>
<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, ArrowUpRight, ShieldCheck, UserPlus } from 'lucide-vue-next'
import { ElMessage, type FormInstance } from 'element-plus'
import http from '@/api/http'
import InkButton from '@/components/InkButton.vue'
const router=useRouter();const formRef=ref<FormInstance>();const loading=ref(false)
const form=reactive({realName:'',username:'',password:'',confirmPassword:''})
const rules={realName:[{required:true,message:'请输入姓名',trigger:'blur'}],username:[{required:true,message:'请输入用户名',trigger:'blur'},{pattern:/^[a-zA-Z0-9_]{3,20}$/,message:'3～20 位字母、数字或下划线',trigger:'blur'}],password:[{required:true,message:'请输入密码',trigger:'blur'},{min:8,max:32,message:'密码长度须为 8～32 位',trigger:'blur'}],confirmPassword:[{required:true,message:'请再次输入密码',trigger:'blur'},{validator:(_r:any,v:string,cb:any)=>v===form.password?cb():cb(new Error('两次输入的密码不一致')),trigger:'blur'}]}
const submit=async()=>{await formRef.value?.validate();loading.value=true;try{await http.post('/auth/register',form);ElMessage.success('注册成功，请使用新账户登录');router.push({path:'/login',query:{username:form.username}})}finally{loading.value=false}}
</script>
<style scoped>
.register-page{min-height:100vh;display:grid;place-items:center;padding:50px 24px;background:#f3efe4;position:relative}.back-link{position:absolute;left:32px;top:26px;display:flex;align-items:center;gap:7px;font-size:12px;color:#667065}.back-link:hover{color:#ae4937}.register-shell{width:min(920px,100%);min-height:610px;display:grid;grid-template-columns:.9fr 1.1fr;background:#faf7ee;border:1px solid #d9d1bf;border-radius:10px;overflow:hidden;box-shadow:0 25px 70px rgba(35,39,31,.12)}.register-art{position:relative;overflow:hidden;background:#202a23;color:#f2edde;padding:38px}.register-art:before{content:'';position:absolute;inset:0;opacity:.1;background-image:url("data:image/svg+xml,%3Csvg viewBox='0 0 160 160' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.7' numOctaves='4'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E")}.register-brand{display:flex;align-items:center;gap:12px;position:relative;z-index:2}.register-brand>span{width:42px;height:42px;display:grid;place-items:center;background:#ad4b38;font-family:'Noto Serif SC',serif;font-size:24px;border-radius:4px;transform:rotate(-3deg)}.register-brand strong{font-family:'Noto Serif SC',serif;font-size:22px;letter-spacing:4px;display:flex;flex-direction:column}.register-brand small{font-family:'Noto Sans SC',sans-serif;font-size:8px;letter-spacing:3px;color:#9fa99e;margin-top:4px}.register-art__copy{position:relative;z-index:2;margin-top:90px}.register-art__copy p{font-size:9px;letter-spacing:3px;color:#b28a69}.register-art__copy h1{font-family:'Noto Serif SC',serif;font-size:36px;line-height:1.6;letter-spacing:4px;margin:15px 0 20px}.register-art__copy>span{font-size:11px;color:#a5afa3;letter-spacing:1px}.register-art svg{position:absolute;left:0;right:0;bottom:25px;width:100%;opacity:.45}.register-art svg circle{fill:#b35640}.register-art svg path:first-of-type{fill:#738173}.register-art svg path:last-of-type{fill:#405744}.register-art__note{position:absolute;z-index:2;left:38px;bottom:24px;display:flex;gap:7px;align-items:center;color:#d0d4c8;font-size:9px}.register-form-wrap{padding:48px 52px;align-self:center}.register-heading>span{font-size:8px;letter-spacing:2.5px;color:#a47e5c}.register-heading h2{font-family:'Noto Serif SC',serif;font-size:26px;letter-spacing:2px;margin:10px 0}.register-heading p{font-size:11px;color:#999487;margin:0 0 28px}.register-form-wrap :deep(.el-form-item){margin-bottom:18px}.register-form-wrap :deep(.el-input__wrapper){height:43px}.register-submit{width:100%;height:44px;margin-top:8px}.login-entry{text-align:center;font-size:11px;color:#999487;margin:24px 0 0}.login-entry a{display:inline-flex;align-items:center;gap:4px;color:#a64735;margin-left:5px}
@media(max-width:720px){.register-page{padding:70px 14px 20px}.back-link{left:20px;top:20px}.register-shell{grid-template-columns:1fr;min-height:0}.register-art{display:none}.register-form-wrap{padding:32px 24px}}
</style>
