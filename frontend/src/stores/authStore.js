import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  getToken,
  setToken,
  removeToken,
  getRefreshToken,
  setRefreshToken,
  removeRefreshToken,
  getUser,
  setUser,
  removeUser
} from '../utils/token'
import * as authApi from '../api/auth'

export const useAuthStore = defineStore('auth', () => {
  // ─── State ────────────────────────────────────────────────────────
  const token = ref(getToken() || '')
  const refreshToken = ref(getRefreshToken() || '')
  const user = ref(getUser())

  // ─── Getters ──────────────────────────────────────────────────────
  const isLoggedIn = computed(() => !!token.value)
  const userName = computed(() => {
    if (!user.value) return ''
    return user.value.nickname || user.value.username || user.value.name || ''
  })

  // ─── Actions ──────────────────────────────────────────────────────

  /**
   * Login with username and password.
   * @param {string} username
   * @param {string} password
   */
  async function login(username, password) {
    const response = await authApi.login(username, password)
    const { token: accessToken, refresh_token: refreshTokenValue, user: userData } = response.data

    token.value = accessToken
    setToken(accessToken)

    if (refreshTokenValue) {
      refreshToken.value = refreshTokenValue
      setRefreshToken(refreshTokenValue)
    }

    if (userData) {
      user.value = userData
      setUser(userData)
    }

    // Fetch full user profile if not included in login response
    if (!userData) {
      await fetchMe()
    }
  }

  /**
   * Refresh the access token using the stored refresh token.
   */
  async function refreshAccessToken() {
    try {
      const response = await authApi.refreshToken(refreshToken.value)
      const { token: newToken, refresh_token: newRefreshToken } = response.data

      token.value = newToken
      setToken(newToken)

      if (newRefreshToken) {
        refreshToken.value = newRefreshToken
        setRefreshToken(newRefreshToken)
      }

      return newToken
    } catch (error) {
      // Refresh failed — force logout
      await _clearAuth()
      throw error
    }
  }

  /**
   * Fetch the current user's profile from the server.
   */
  async function fetchMe() {
    try {
      const response = await authApi.getMe()
      user.value = response.data
      setUser(response.data)
    } catch (error) {
      user.value = null
      removeUser()
      throw error
    }
  }

  /**
   * Logout the current user.
   */
  async function logout() {
    try {
      await authApi.logout()
    } catch {
      // Ignore logout API errors — clear local state anyway
    } finally {
      await _clearAuth()
    }
  }

  /**
   * Initialize auth state from localStorage on app startup.
   */
  function initAuth() {
    const storedToken = getToken()
    const storedRefreshToken = getRefreshToken()
    const storedUser = getUser()

    if (storedToken) {
      token.value = storedToken
    }
    if (storedRefreshToken) {
      refreshToken.value = storedRefreshToken
    }
    if (storedUser) {
      user.value = storedUser
    }
  }

  // ─── Internal ─────────────────────────────────────────────────────

  async function _clearAuth() {
    token.value = ''
    refreshToken.value = ''
    user.value = null

    removeToken()
    removeRefreshToken()
    removeUser()
  }

  return {
    // State
    token,
    refreshToken,
    user,
    // Getters
    isLoggedIn,
    userName,
    // Actions
    login,
    refreshAccessToken,
    fetchMe,
    logout,
    initAuth
  }
})