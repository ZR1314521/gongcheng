<template>
  <div>
    <PageHeader title="科研项目" description="以项目为卷，串联经费、周期与论文成果。">
      <InkButton variant="ghost" @click="exportData"><template #icon><Download /></template>导出</InkButton>
      <InkButton v-if="auth.has('project:add')" @click="openForm()"><template #icon><Plus /></template>新增项目</InkButton>
    </PageHeader>
    <section class="filter-card ink-card">
      <div class="filter-label"><Search />检索项目</div><el-input v-model="query.keyword" placeholder="项目名称关键词" clearable @keyup.enter="search" /><el-select v-model="query.category" placeholder="项目类别" clearable><el-option v-for="x in categories" :label="x" :value="x" /></el-select><el-select v-model="query.status" placeholder="项目状态" clearable><el-option v-for="x in statuses" :label="x" :value="x" /></el-select><el-select v-model="query.sortOrder" style="width:130px"><el-option label="日期从新到旧" value="desc" /><el-option label="日期从旧到新" value="asc" /></el-select><InkButton @click="search"><template #icon><Search /></template>查询</InkButton><InkButton variant="text" @click="reset">重置</InkButton>
    </section>
    <section class="table-card ink-card">
      <div class="table-card__top"><div><strong>项目长卷</strong><span>共 {{ total }} 项</span></div><span class="table-note">项目与论文一对多关联</span></div>
      <el-table :data="records" v-loading="loading">
        <el-table-column label="项目编号" width="140"><template #default="{row}"><span class="project-code">{{ row.project_id }}</span></template></el-table-column>
        <el-table-column label="项目名称" min-width="260"><template #default="{row}"><div class="title-cell"><button @click="openDetail(row.project_id)">{{ row.project_name }}</button><small>{{ row.leader_name }} 负责 · 关联 {{ row.paper_count }} 篇论文</small></div></template></el-table-column>
        <el-table-column label="类别" width="90"><template #default="{row}"><el-tag effect="plain" :type="categoryType(row.category)">{{ row.category }}</el-tag></template></el-table-column>
        <el-table-column label="项目周期" width="190"><template #default="{row}"><span class="date-range">{{ row.start_date }}<i>→</i>{{ row.end_date }}</span></template></el-table-column>
        <el-table-column label="预算（万元）" width="115" align="right"><template #default="{row}"><span class="money-cell">{{ Number(row.budget).toFixed(2) }}</span></template></el-table-column>
        <el-table-column label="状态" width="90"><template #default="{row}"><span class="status-mark" :class="`status-${row.status}`"><i></i>{{ row.status }}</span></template></el-table-column>
        <el-table-column label="操作" width="190" fixed="right"><template #default="{row}"><div class="row-actions"><el-button link type="primary" @click="openDetail(row.project_id)">详情</el-button><el-button v-if="auth.has('project:update')" link type="primary" @click="openForm(row)">编辑</el-button><el-button v-if="auth.has('project:delete')" link type="danger" @click="remove(row)">删除</el-button></div></template></el-table-column>
        <template #empty><el-empty description="未寻得匹配的项目记录" /></template>
      </el-table>
      <div class="pagination-wrap"><el-pagination background layout="total, sizes, prev, pager, next, jumper" :total="total" v-model:current-page="query.page" v-model:page-size="query.size" :page-sizes="[10,20,50]" @change="fetchData" /></div>
    </section>

    <InkDialog tall v-model="formVisible" :title="editing?'编辑科研项目':'新增科研项目'" width="720px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-row :gutter="18"><el-col :span="12"><el-form-item label="项目编号" prop="projectId"><el-input v-model="form.projectId" :disabled="editing" placeholder="KY-2026-001" /></el-form-item></el-col><el-col :span="12"><el-form-item label="项目负责人" prop="leaderId"><el-select v-model="form.leaderId" filterable style="width:100%"><el-option v-for="u in users" :label="`${u.real_name}（${u.username}）`" :value="u.id" /></el-select></el-form-item></el-col></el-row>
        <el-form-item label="项目名称" prop="projectName"><el-input v-model="form.projectName" maxlength="100" show-word-limit placeholder="请输入科研项目名称" /></el-form-item>
        <el-row :gutter="18"><el-col :span="12"><el-form-item label="项目类别" prop="category"><el-select v-model="form.category" style="width:100%"><el-option v-for="x in categories" :label="x" :value="x" /></el-select></el-form-item></el-col><el-col :span="12"><el-form-item label="项目状态" prop="status"><el-select v-model="form.status" style="width:100%"><el-option v-for="x in statuses" :label="x" :value="x" /></el-select></el-form-item></el-col></el-row>
        <el-row :gutter="18"><el-col :span="12"><el-form-item label="开始日期" prop="startDate"><el-date-picker v-model="form.startDate" value-format="YYYY-MM-DD" placeholder="选择开始日期" /></el-form-item></el-col><el-col :span="12"><el-form-item label="结束日期" prop="endDate"><el-date-picker v-model="form.endDate" value-format="YYYY-MM-DD" placeholder="选择结束日期" /></el-form-item></el-col></el-row>
        <el-form-item label="经费预算（万元）" prop="budget"><el-input-number v-model="form.budget" :min="0" :precision="2" :step="1" style="width:100%" /></el-form-item>
        <el-form-item label="项目附件"><div class="upload-zone" style="width:100%"><div class="upload-zone__top"><div class="upload-zone__name"><Paperclip />{{ selectedFile?.name || form.attachment_name || '选择 PDF、DOC 或 DOCX 文件' }}</div><el-upload :auto-upload="false" :show-file-list="false" :on-change="fileChanged" accept=".pdf,.doc,.docx"><InkButton variant="ghost"><template #icon><Upload /></template>选择文件</InkButton></el-upload></div><div class="upload-zone__hint">文件不超过 50MB，保存项目后自动上传</div></div></el-form-item>
      </el-form>
      <template #footer><InkButton variant="ghost" @click="formVisible=false">取消</InkButton><InkButton :loading="saving" @click="save"><template #icon><Check /></template>保存项目</InkButton></template>
    </InkDialog>

    <el-drawer v-model="detailVisible" size="650px" title="科研项目档案">
      <div v-loading="detailLoading" v-if="detail"><div class="detail-hero"><span class="detail-hero__code">{{ detail.project_id }}</span><h2>{{ detail.project_name }}</h2><div class="detail-hero__meta"><el-tag :type="categoryType(detail.category)" effect="plain">{{ detail.category }}</el-tag><span class="status-mark" :class="`status-${detail.status}`"><i></i>{{ detail.status }}</span></div></div>
        <section class="detail-section"><h3 class="detail-section__title">项目全貌</h3><div class="detail-grid"><div class="detail-item"><label>项目负责人</label><div>{{ detail.leader_name }}</div></div><div class="detail-item"><label>经费预算</label><div>{{ Number(detail.budget).toFixed(2) }} 万元</div></div><div class="detail-item"><label>开始日期</label><div>{{ detail.start_date }}</div></div><div class="detail-item"><label>结束日期</label><div>{{ detail.end_date }}</div></div><div class="detail-item"><label>项目附件</label><div>{{ detail.attachment_name || '尚未上传' }}</div></div><div class="detail-item"><label>创建时间</label><div>{{ formatTime(detail.create_time) }}</div></div></div></section>
        <div class="detail-actions"><InkButton v-if="detail.attachment" variant="ghost" @click="downloadAttachment"><template #icon><Download /></template>下载项目附件</InkButton><InkButton v-if="auth.has('paper:add')" @click="addPaper"><template #icon><Plus /></template>添加关联论文</InkButton></div>
        <section class="detail-section"><h3 class="detail-section__title">关联论文 · {{ projectPapers.length }} 篇</h3><div class="detail-paper-list"><div v-for="p in projectPapers" :key="p.paper_id" class="detail-paper-item" @click="router.push({path:'/papers',query:{open:p.paper_id}})"><h4>{{ p.title }} <el-tag v-if="p.is_representative" size="small" type="danger" effect="plain">代表作</el-tag></h4><p>{{ p.authors }} · {{ p.journal }} · {{ p.publication_year }}</p></div><div v-if="!projectPapers.length" class="empty-inline">此项目尚未关联论文成果</div></div></section>
      </div>
    </el-drawer>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Plus, Download, Search, Paperclip, Upload, Check } from 'lucide-vue-next'
import { ElMessage, ElMessageBox, type FormInstance, type UploadFile } from 'element-plus'
import http, { download } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PageHeader from '@/components/PageHeader.vue'
import InkButton from '@/components/InkButton.vue'
import InkDialog from '@/components/InkDialog.vue'
const auth=useAuthStore();const router=useRouter();const route=useRoute()
const categories=['国家级','省部级','横向','校级'];const statuses=['进行中','已结题','延期','终止']
const query=reactive({keyword:'',category:'',status:'',sortBy:'start_date',sortOrder:'desc',page:1,size:10})
const records=ref<any[]>([]);const total=ref(0);const loading=ref(false);const users=ref<any[]>([])
const formVisible=ref(false);const editing=ref(false);const saving=ref(false);const formRef=ref<FormInstance>();const selectedFile=ref<File|null>(null)
const emptyForm=()=>({projectId:`KY-${new Date().getFullYear()}-${String(total.value+1).padStart(3,'0')}`,projectName:'',category:'国家级',leaderId:'',startDate:'',endDate:'',budget:0,status:'进行中',attachment_name:''})
const form=reactive<any>(emptyForm());const rules={projectId:[{required:true,message:'请输入项目编号',trigger:'blur'},{pattern:/^KY-\d{4}-\d{3}$/,message:'格式如 KY-2026-001',trigger:'blur'}],projectName:[{required:true,message:'请输入项目名称',trigger:'blur'}],leaderId:[{required:true,message:'请选择负责人',trigger:'change'}],category:[{required:true,message:'请选择类别',trigger:'change'}],status:[{required:true,message:'请选择状态',trigger:'change'}],startDate:[{required:true,message:'请选择开始日期',trigger:'change'}],endDate:[{required:true,message:'请选择结束日期',trigger:'change'}],budget:[{required:true,message:'请输入预算',trigger:'blur'}]}
const detailVisible=ref(false);const detailLoading=ref(false);const detail=ref<any>(null);const projectPapers=ref<any[]>([])
const fetchData=async()=>{loading.value=true;try{const data=await http.post('/project/page',query) as unknown as any;records.value=data.records;total.value=data.total}finally{loading.value=false}}
const search=()=>{query.page=1;fetchData()};const reset=()=>{Object.assign(query,{keyword:'',category:'',status:'',sortOrder:'desc',page:1});fetchData()}
const openForm=(row?:any)=>{editing.value=!!row;selectedFile.value=null;Object.assign(form,emptyForm());if(row)Object.assign(form,{projectId:row.project_id,projectName:row.project_name,category:row.category,leaderId:row.leader_id,startDate:row.start_date,endDate:row.end_date,budget:Number(row.budget),status:row.status,attachment_name:row.attachment_name});formVisible.value=true}
const fileChanged=(file:UploadFile)=>{if(file.size&&file.size>50*1024*1024){ElMessage.warning('文件不能超过 50MB');return}selectedFile.value=file.raw||null}
const save=async()=>{await formRef.value?.validate();if(form.endDate<form.startDate){ElMessage.warning('结束日期不能早于开始日期');return}saving.value=true;try{if(editing.value)await http.put('/project/update',form);else await http.post('/project/add',form);if(selectedFile.value){const fd=new FormData();fd.append('projectId',form.projectId);fd.append('file',selectedFile.value);await http.post('/project/attachment',fd)}ElMessage.success(editing.value?'项目资料已更新':'科研项目已录入');formVisible.value=false;fetchData()}finally{saving.value=false}}
const openDetail=async(id:string)=>{detailVisible.value=true;detailLoading.value=true;detail.value=null;try{const [d,p]=await Promise.all([http.get(`/project/detail/${id}`),http.get(`/project/${id}/papers`)]);detail.value=d;projectPapers.value=p as unknown as any[]}finally{detailLoading.value=false}}
const remove=async(row:any)=>{await ElMessageBox.confirm(`确定删除项目“${row.project_name}”吗？若有关联论文将无法删除。`,'删除确认',{type:'warning',confirmButtonText:'确认删除',cancelButtonText:'取消'});await http.delete(`/project/delete/${row.project_id}`);ElMessage.success('项目已删除');fetchData()}
const downloadAttachment=async()=>{const response=await http.get(`/project/attachment/download/${detail.value.project_id}`,{responseType:'blob'}) as unknown as any;const url=URL.createObjectURL(response.data);const a=document.createElement('a');a.href=url;a.download=detail.value.attachment_name||'项目附件';a.click();URL.revokeObjectURL(url)}
const addPaper=()=>router.push({path:'/papers',query:{add:'1',projectId:detail.value.project_id}})
const exportData=async()=>{await download('/project/export',query,'科研项目.xlsx');ElMessage.success('项目数据已导出')}
const categoryType=(c:string)=>({'国家级':'danger','省部级':'warning','横向':'success','校级':'info'} as any)[c]
const formatTime=(t:string)=>String(t).replace('T',' ').slice(0,19)
onMounted(async()=>{await fetchData();users.value=await http.get('/user/options') as unknown as any[];if(route.query.add==='1')openForm();if(route.query.open)openDetail(String(route.query.open))})
</script>
<style scoped>
.date-range{display:flex;align-items:center;gap:6px;font-size:10px;color:#777b71;white-space:nowrap}.date-range i{font-style:normal;color:#aaa494}.status-mark{display:inline-flex;align-items:center;gap:6px;font-size:11px;white-space:nowrap}.status-mark i{width:6px;height:6px;border-radius:50%;background:currentColor}.status-进行中{color:#3d674c}.status-已结题{color:#757970}.status-延期{color:#a47837}.status-终止{color:#a74a39}.detail-paper-item{cursor:pointer}
</style>
