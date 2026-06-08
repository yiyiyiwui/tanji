// utils/request.js
const { BASE_URL } = require('./config')

/**
 * 401 时把当前页路径暂存，登录页登录后跳回
 */
function rememberAndGoLogin() {
  try {
    const pages = getCurrentPages()
    const cur = pages[pages.length - 1]
    if (cur && cur.route && cur.route !== 'pages/login/index') {
      const opts = cur.options || {}
      const qs = Object.keys(opts).map(k => `${k}=${encodeURIComponent(opts[k])}`).join('&')
      const fullPath = '/' + cur.route + (qs ? '?' + qs : '')
      wx.setStorageSync('redirectAfterLogin', fullPath)
    }
  } catch (e) {}
  wx.removeStorageSync('token')
  wx.removeStorageSync('userInfo')
  wx.reLaunch({ url: '/pages/login/index' })
}

const request = (options) => {
  const { url, method = 'GET', data = {}, needAuth = true } = options
  const token = wx.getStorageSync('token') || ''

  return new Promise((resolve, reject) => {
    wx.request({
      url: BASE_URL + url,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        'Authorization': needAuth && token ? `Bearer ${token}` : ''
      },
      success: (res) => {
        const body = res.data || {}
        if (body.code === 200) {
          resolve(body.data)
        } else if (body.code === 401) {
          rememberAndGoLogin()
          reject(new Error('未登录'))
        } else {
          wx.showToast({ title: body.message || '请求失败', icon: 'none', duration: 2000 })
          reject(new Error(body.message || 'request fail'))
        }
      },
      fail: () => {
        wx.showToast({ title: '网络异常，请检查连接', icon: 'none' })
        reject(new Error('网络异常'))
      }
    })
  })
}

const uploadFile = (filePath) => {
  const token = wx.getStorageSync('token') || ''
  return new Promise((resolve, reject) => {
    wx.uploadFile({
      url: BASE_URL + '/upload/image',
      filePath,
      name: 'file',
      header: { 'Authorization': `Bearer ${token}` },
      success: (res) => {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200) {
            resolve(data.data.url)
          } else if (data.code === 401) {
            rememberAndGoLogin()
            reject(new Error('未登录'))
          } else {
            wx.showToast({ title: data.message || '上传失败', icon: 'none' })
            reject(new Error(data.message))
          }
        } catch (e) {
          reject(new Error('解析响应失败'))
        }
      },
      fail: () => {
        wx.showToast({ title: '上传失败，请重试', icon: 'none' })
        reject(new Error('上传失败'))
      }
    })
  })
}

module.exports = { request, uploadFile, BASE_URL }
