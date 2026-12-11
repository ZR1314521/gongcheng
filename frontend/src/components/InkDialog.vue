<template>
  <Teleport to="body">
    <Transition name="ink-modal" appear>
      <div v-if="modelValue" class="ink-modal" role="presentation" @mousedown.self="close">
        <section class="ink-modal__dialog" :class="{ 'ink-modal__dialog--tall': tall }" :style="{ '--dialog-width': width }" role="dialog" aria-modal="true" :aria-label="title">
          <header class="ink-modal__header"><h2>{{ title }}</h2><button type="button" aria-label="关闭弹窗" @click="close"><X/></button></header>
          <div class="ink-modal__body"><slot/></div>
          <footer v-if="$slots.footer" class="ink-modal__footer"><slot name="footer"/></footer>
        </section>
      </div>
    </Transition>
  </Teleport>
</template>
<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue'
import { X } from 'lucide-vue-next'
const props=withDefaults(defineProps<{modelValue:boolean;title:string;width?:string;tall?:boolean}>(),{width:'560px',tall:false})
const emit=defineEmits<{'update:modelValue':[value:boolean]}>()
const close=()=>emit('update:modelValue',false)
watch(()=>props.modelValue,value=>{document.body.style.overflow=value?'hidden':''},{immediate:true})
onBeforeUnmount(()=>{document.body.style.overflow=''})
</script>
<style scoped>
.ink-modal{--modal-space:clamp(12px,3vh,32px);position:fixed;inset:0;z-index:2000;display:grid;place-items:center;padding:var(--modal-space);background:rgba(20,25,21,.5);backdrop-filter:blur(3px);overflow:hidden}.ink-modal__dialog{width:min(var(--dialog-width),100%);max-height:100%;display:flex;flex-direction:column;overflow:hidden;background:#f9f6ed;border:1px solid #ddd4c2;border-radius:9px;box-shadow:0 24px 80px rgba(20,25,21,.28);animation:modal-shift .2s ease both}.ink-modal__dialog--tall{height:100%}.ink-modal__header{flex:none;display:flex;align-items:center;justify-content:space-between;padding:21px 26px 17px;border-bottom:1px solid #e0d8c8}.ink-modal__header h2{font-family:'Noto Serif SC',serif;font-size:18px;letter-spacing:1px;color:#29312b;margin:0}.ink-modal__header button{width:30px;height:30px;display:grid;place-items:center;border:0;border-radius:50%;background:transparent;color:#7f8178;transition:.18s}.ink-modal__header button:hover{background:#e9e2d4;color:#a64735;transform:rotate(5deg)}.ink-modal__header svg{font-size:18px}.ink-modal__body{flex:1 1 auto;min-height:0;overflow-y:auto;overscroll-behavior:contain;padding:24px 26px;scrollbar-gutter:stable}.ink-modal__footer{flex:none;display:flex;justify-content:flex-end;gap:10px;padding:15px 26px 19px;border-top:1px solid #e4ddcd;background:#f9f6ed}.ink-modal-enter-active,.ink-modal-leave-active{transition:background .18s}.ink-modal-enter-from,.ink-modal-leave-to{background:rgba(20,25,21,0)}@keyframes modal-shift{from{transform:translateY(12px)}to{transform:translateY(0)}}
@media(max-width:640px){.ink-modal{--modal-space:12px}.ink-modal__header{padding:17px 18px 14px}.ink-modal__body{padding:20px 18px}.ink-modal__footer{padding:13px 18px 16px}.ink-modal__dialog :deep(.el-col){flex:0 0 100%;max-width:100%}}
</style>
