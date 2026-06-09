import request from '../utils/request'

/**
 * Login with username and password.
 * @param {string} username
 * @param {string} password
 * @returns {Promise}
 */
export function login(username, password) {
  return request.post('/auth/login', { username, password })
}

/**
 * Register a new account.
 * @param {string} username
 * @param {string} password
 * @param {string} name
 * @returns {Promise}
 */
export function register(username, password, name) {
  return request.post('/auth/register', { username, password, name })
}

/**
 * Refresh the access token.
 * @param {string} refreshToken
 * @returns {Promise}
 */
export function refreshToken(refreshToken) {
  return request.post('/auth/refresh', {
    refresh_token: refreshToken
  })
}

/**
 * Get the currently authenticated user's profile.
 * @returns {Promise}
 */
export function getMe() {
  return request.get('/auth/me')
}

/**
 * Logout the current user.
 * @returns {Promise}
 */
export function logout() {
  return request.delete('/auth/logout')
}