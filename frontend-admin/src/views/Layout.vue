<template>
  <el-container class="layout">
    <!-- Mobile overlay -->
    <div v-if="mobileOpen && isMobile" class="sidebar-overlay" @click="mobileOpen = false" />

    <el-aside
      :width="sidebarWidth"
      class="sidebar"
      :class="{ collapsed: isCollapsed, 'mobile-open': mobileOpen && isMobile, 'mobile-hidden': !mobileOpen && isMobile }"
    >
      <div class="logo">
        <span v-if="!isCollapsed" class="logo-text">
          <el-icon class="logo-icon"><Reading /></el-icon>
          图书管理
        </span>
        <el-icon v-else class="logo-icon-only"><Reading /></el-icon>
      </div>
      <el-menu
        :default-active="$route.path"
        :collapse="isCollapsed"
        router
        class="sidebar-menu"
        @select="onMenuSelect"
      >
        <el-menu-item v-if="userStore.isAdmin" index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <template #title><span>首页概览</span></template>
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/books">
          <el-icon><Reading /></el-icon>
          <template #title><span>图书管理</span></template>
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/categories">
          <el-icon><Collection /></el-icon>
          <template #title><span>分类管理</span></template>
        </el-menu-item>
        <el-menu-item index="/borrows">
          <el-icon><Document /></el-icon>
          <template #title><span>{{ userStore.isAdmin ? '借阅管理' : '我的借阅' }}</span></template>
        </el-menu-item>
        <el-menu-item index="/reservations">
          <el-icon><Tickets /></el-icon>
          <template #title><span>{{ userStore.isAdmin ? '预约管理' : '我的预约' }}</span></template>
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/users">
          <el-icon><User /></el-icon>
          <template #title><span>用户管理</span></template>
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/logs">
          <el-icon><List /></el-icon>
          <template #title><span>操作日志</span></template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="main-wrap">
      <header class="page-header">
        <div class="header-left">
          <button class="collapse-btn" @click="toggleSidebar">
            <el-icon :size="20"><Fold v-if="!isCollapsed && !isMobile" /><Expand v-else /></el-icon>
          </button>
          <span class="header-title">{{ $route.meta?.title || '图书管理系统' }}</span>
        </div>
        <div class="header-right">
          <el-dropdown trigger="hover" @command="onDropdownCommand">
            <div class="user-dropdown-trigger">
              <div class="avatar">{{ avatarText }}</div>
              <span class="username">{{ displayName }}</span>
              <el-icon class="dropdown-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  <el-icon><User /></el-icon>
                  {{ displayName }}
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="page-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { DataAnalysis, Reading, Collection, Document, Tickets, User, List, Fold, Expand, SwitchButton, ArrowDown } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { getNotifications, markNotificationRead } from '@/api/reservation'

const router = useRouter()
const userStore = useUserStore()

const isCollapsed = ref(false)
const isMobile = ref(false)
const mobileOpen = ref(false)
let notificationTimer = null

const sidebarWidth = computed(() => {
  if (isMobile.value) return '260px'
  return isCollapsed.value ? '72px' : '240px'
})

const displayName = computed(() => userStore.userInfo?.nickname || userStore.userInfo?.username || '')
const avatarText = computed(() => displayName.value?.charAt(0)?.toUpperCase() || 'U')

function checkScreen() {
  const wasMobile = isMobile.value
  isMobile.value = window.innerWidth < 992
  if (isMobile.value && !wasMobile) {
    mobileOpen.value = false
    isCollapsed.value = false
  }
  if (!isMobile.value) {
    mobileOpen.value = false
    isCollapsed.value = window.innerWidth < 1200
  }
}

function toggleSidebar() {
  if (isMobile.value) {
    mobileOpen.value = !mobileOpen.value
  } else {
    isCollapsed.value = !isCollapsed.value
  }
}

async function checkNotifications() {
  if (!userStore.token || !userStore.userInfo || userStore.isAdmin) return
  try {
    const res = await getNotifications()
    const notifications = res.data || []
    if (notifications.length > 0) {
      showNotificationDialog(notifications)
    }
  } catch (e) {
    console.error('检查通知失败', e)
  }
}

function showNotificationDialog(notifications) {
  if (notifications.length === 0) return
  const first = notifications[0]
  ElMessageBox.confirm(
    `🎉 好消息！您预约的《${first.bookTitle}》${first.bookAuthor ? '（' + first.bookAuthor + '）' : ''}已有库存，请尽快前往借阅！`,
    '图书预约通知',
    {
      confirmButtonText: '马上去借阅',
      cancelButtonText: '稍后再说',
      type: 'success',
      closeOnClickModal: false
    }
  ).then(async () => {
    await markNotificationRead(first.id)
    router.push('/borrows')
  }).catch(async () => {
    await markNotificationRead(first.id)
  })
}

function startNotificationPolling() {
  if (notificationTimer) return
  notificationTimer = setInterval(() => {
    checkNotifications()
  }, 10000)
  checkNotifications()
}

function stopNotificationPolling() {
  if (notificationTimer) {
    clearInterval(notificationTimer)
    notificationTimer = null
  }
}

function onMenuSelect() {
  if (isMobile.value) mobileOpen.value = false
}

onMounted(async () => {
  if (userStore.token && !userStore.userInfo) {
    await userStore.fetchUserInfo()
  }
  checkScreen()
  window.addEventListener('resize', checkScreen)
  if (userStore.token && !userStore.isAdmin) {
    startNotificationPolling()
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', checkScreen)
  stopNotificationPolling()
})

function onLogout() {
  userStore.clearToken()
  router.push('/login')
}

function onDropdownCommand(command) {
  if (command === 'logout') {
    onLogout()
  }
}
</script>

<style lang="scss" scoped>
.layout {
  min-height: 100vh;
  overflow-x: hidden;
  background: var(--bg);
}

/* ===== Sidebar ===== */
.sidebar {
  background: linear-gradient(180deg, #1E1B4B 0%, #312E81 100%);
  transition: width 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  flex-shrink: 0;
  overflow: hidden;
  position: relative;
  z-index: 200;

  .logo {
    height: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);
    padding: 0 16px;
  }
  .logo-text {
    display: flex;
    align-items: center;
    gap: 10px;
    color: #fff;
    font-size: 18px;
    font-weight: 700;
    letter-spacing: 0.02em;
    white-space: nowrap;
  }
  .logo-icon {
    font-size: 22px;
    color: var(--primary-lighter);
  }
  .logo-icon-only {
    font-size: 26px;
    color: var(--primary-lighter);
  }

  .sidebar-menu {
    border-right: none;
    background: transparent;
    padding: 8px;

    &.el-menu--collapse {
      width: 72px;
      padding: 8px 6px;
    }

    :deep(.el-menu-item) {
      height: 44px;
      line-height: 44px;
      margin-bottom: 4px;
      border-radius: 8px;
      color: rgba(255, 255, 255, 0.65);
      font-weight: 500;
      transition: all 0.15s ease;

      &:hover {
        background: rgba(255, 255, 255, 0.08);
        color: #fff;
      }
      &.is-active {
        background: var(--primary);
        color: #fff;
        box-shadow: 0 2px 8px rgba(79, 70, 229, 0.4);
      }

      .el-icon {
        font-size: 18px;
      }
    }
  }
}

/* Mobile sidebar */
.sidebar-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  z-index: 199;
  backdrop-filter: blur(2px);
}

@media (max-width: 991px) {
  .sidebar {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    transform: translateX(-100%);
    transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    box-shadow: none;

    &.mobile-open {
      transform: translateX(0);
      box-shadow: var(--shadow-lg);
    }
    &.mobile-hidden {
      transform: translateX(-100%);
    }
  }
}

/* ===== Main ===== */
.main-wrap {
  min-width: 0;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
}

/* ===== Header ===== */
.page-header {
  height: 64px;
  background: var(--bg-card);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  border-bottom: 1px solid var(--border);
  flex-shrink: 0;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.collapse-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: none;
  background: var(--bg);
  border-radius: 8px;
  cursor: pointer;
  color: var(--text-secondary);
  transition: all var(--transition);
  &:hover {
    background: var(--primary-bg);
    color: var(--primary);
  }
}
.header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}
.header-right {
  display: flex;
  align-items: center;
}
.user-dropdown-trigger {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: all var(--transition);
  &:hover {
    background: var(--bg);
  }
}
.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--primary), var(--primary-light));
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  flex-shrink: 0;
}
.username {
  font-size: 14px;
  color: var(--text-secondary);
  font-weight: 500;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.dropdown-arrow {
  font-size: 12px;
  color: var(--text-secondary);
  transition: transform 0.2s;
}

/* ===== Content ===== */
.page-content {
  padding: 24px;
  min-height: calc(100vh - 64px);
  flex: 1;
}

/* ===== Transitions ===== */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

/* ===== Responsive ===== */
@media (max-width: 768px) {
  .page-header {
    padding: 0 16px;
    height: 56px;
  }
  .page-content {
    padding: 16px;
    min-height: calc(100vh - 56px);
  }
  .header-title {
    font-size: 14px;
  }
  .username {
    display: none;
  }
  .dropdown-arrow {
    display: none;
  }
}
</style>
