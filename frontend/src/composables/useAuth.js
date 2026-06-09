import { computed } from 'vue'
import { useAuthStore } from '../stores/authStore'
import { useRouter } from 'vue-router'

/**
 * Composable that wraps authStore for login, logout, and token refresh logic.
 */
export function useAuth() {
  const authStore = useAuthStore()
  const router = useRouter()

  const isLoggedIn = computed(() => authStore.isLoggedIn)
  const user = computed(() => authStore.user)
  const userName = computed(() => authStore.userName)
  const token = computed(() => authStore.token)

  /**
   * Login with username and password.
   * @param {string} username
   * @param {string} password
   */
  async function login(username, password) {
    await authStore.login(username, password)
    // Redirect to intended page or default to /chat
    const redirect = router.currentRoute.value.query.redirect || '/chat'
    router.push(redirect)
  }

  /**
   * Logout the user and redirect to login.
   */
  async function logout() {
    await authStore.logout()
    router.push('/login')
  }

  /**
   * Refresh the access token manually.
   */
  async function refreshToken() {
    return authStore.refreshAccessToken()
  }

  /**
   * Fetch the current user's profile.
   */
  async function fetchProfile() {
    return authStore.fetchMe()
  }

  /**
   * Initialize auth state from storage.
   */
  function init() {
    authStore.initAuth()
  }

  return {
    isLoggedIn,
    user,
    userName,
    token,
    login,
    logout,
    refreshToken,
    fetchProfile,
    init
  }
}