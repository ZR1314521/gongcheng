<template>
  <div class="admin-shell" :class="{ 'sidebar-collapsed': collapsed, 'mobile-open': mobileOpen }">
    <div class="mobile-mask" @click="mobileOpen=false"></div>
    <aside class="admin-sidebar">
      <div class="brand"><div class="brand__seal">墨</div><div class="brand__text"><strong>墨衡</strong><span>INKFLOW</span></div></div>
      <div class="sidebar-caption">科研管理 · 山水之间</div>
      <nav class="sidebar-nav">
        <template v-for="item in rootMenus" :key="item.id">
          <div v-if="item.type==='DIRECTORY'" class="nav-group">
            <div class="nav-group__title"><component :is="icon(item.icon)" /><span>{{ item.name }}</span><ChevronDown class="nav-group__arrow" /></div>
            <div class="nav-group__children"><RouterLink v-for="child in children(item.id)" :key="child.id" :to="child.path" class="nav-link nav-link--child" @click="mobileOpen=false"><component :is="icon(child.icon)" /><span>{{ child.name }}</span><i /></RouterLink></div>
          </div>
          <RouterLink v-else :to="item.path" class="nav-link" @click="mobileOpen=false"><component :is="icon(item.icon)" /><span>{{ item.name }}</span><i /></RouterLink>
        </template>
      </nav>
      <div class="sidebar-bottom"><div class="sidebar-poem">知所来，明所往<br>让每一份成果有迹可循</div><div class="sidebar-version">INKFLOW · V1.0</div></div>
    </aside>
    <div class="admin-workspace">
      <header class="admin-topbar">
        <div class="topbar-left"><button class="icon-button menu-trigger" @click="toggleMenu"><Menu /></button><div class="topbar-breadcrumb"><span>墨衡</span><b>/</b><strong>{{ route.meta.title }}</strong></div></div>
        <div class="topbar-right"><div class="topbar-date"><CalendarDays /><span>{{ dateText }}</span></div><el-dropdown trigger="click"><button class="user-chip"><span class="user-chip__avatar">{{ auth.user?.realName?.slice(-2) }}</span><span class="user-chip__name">{{ auth.user?.realName }}<small>{{ roleText }}</small></span><ChevronDown /></button><template #dropdown><el-dropdown-menu><el-dropdown-item @click="router.push('/profile')"><UserRound />个人中心</el-dropdown-item><el-dropdown-item divided @click="logout"><LogOut />退出登录</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div>
      </header>
      <main class="admin-main">
        <div class="paper-landscape" aria-hidden="true"><svg viewBox="0 0 1440 260" preserveAspectRatio="none"><path d="M0 220L100 195L180 210L280 130L350 175L440 105L520 165L610 120L700 190L800 150L900 180L1030 85L1120 155L1220 120L1320 180L1440 140V260H0Z"/><path d="M0 235L140 215L250 230L380 185L470 220L590 175L700 225L820 195L930 230L1060 175L1160 220L1280 190L1440 220V260H0Z"/></svg></div>
        <router-view v-slot="{ Component }"><component :is="Component" :key="route.path" class="route-page" /></router-view>
      </main>
    </div>
  </div>
</template>
<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { LayoutDashboard, FolderKanban, ScrollText, Settings, Users, ShieldCheck, ListTree, History, Circle, ChevronDown, Menu, CalendarDays, UserRound, LogOut } from 'lucide-vue-next'
const icons: Record<string, any> = { LayoutDashboard, FolderKanban, ScrollText, Settings, Users, ShieldCheck, ListTree, History }
const auth = useAuthStore(); const route = useRoute(); const router = useRouter(); const collapsed = ref(false); const mobileOpen = ref(false)
const rootMenus = computed(() => auth.user?.menus.filter(m => m.parent_id===0) || [])
const children = (id:number) => auth.user?.menus.filter(m => m.parent_id===id) || []
const icon = (name:string) => icons[name] || Circle
const roleText = computed(() => auth.user?.roles.includes('ADMIN') ? '系统管理员' : '科研用户')
const dateText = new Intl.DateTimeFormat('zh-CN',{month:'long',day:'numeric',weekday:'long'}).format(new Date())
const toggleMenu = () => { if(window.innerWidth<860) mobileOpen.value=!mobileOpen.value; else collapsed.value=!collapsed.value }
const logout = async () => { await auth.logout(); router.push('/login') }
</script>
