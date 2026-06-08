// pages/login/index.js
const { request } = require('../../utils/request')
const app = getApp()

Page({
  data: { loading: false },

  async doLogin() {
    if (this.data.loading) return
    this.setData({ loading: true })
    try {
      // 第一步：获取code
      const loginRes = await new Promise((resolve, reject) => {
        wx.login({ success: resolve, fail: reject })
      })

      // 第二步：获取用户昵称头像（小程序新规，需用户主动授权）
      let nickname = '探迹用户'
      let avatarUrl = ''
      try {
        const profileRes = await new Promise((resolve, reject) => {
          wx.getUserProfile({ desc: '用于完善探迹账号信息', success: resolve, fail: reject })
        })
        nickname = profileRes.userInfo.nickName
        avatarUrl = profileRes.userInfo.avatarUrl
      } catch (e) {
        // 用户拒绝授权，使用默认昵称
      }

      // 第三步：请求后端登录
      const data = await request({
        url: '/auth/login',
        method: 'POST',
        needAuth: false,
        data: { code: loginRes.code, nickname, avatarUrl }
      })

      // 保存登录信息
      wx.setStorageSync('token', data.token)
      wx.setStorageSync('userInfo', data.user)
      app.globalData.token = data.token
      app.globalData.userInfo = data.user

      // 登录后回跳：如果有缓存的来源页就跳回去，否则去广场
      const redirect = wx.getStorageSync('redirectAfterLogin')
      if (redirect) {
        wx.removeStorageSync('redirectAfterLogin')
        // tabBar 页要用 switchTab，普通页用 redirectTo
        const isTab = ['/pages/index/index', '/pages/my-tasks/index', '/pages/rank/index', '/pages/profile/index']
          .some(p => redirect.startsWith(p))
        if (isTab) {
          wx.switchTab({ url: redirect.split('?')[0] })
        } else {
          wx.redirectTo({ url: redirect })
        }
      } else {
        wx.switchTab({ url: '/pages/index/index' })
      }
    } catch (e) {
      console.error('登录失败', e)
      wx.showToast({ title: '登录失败，请重试', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  }
})
