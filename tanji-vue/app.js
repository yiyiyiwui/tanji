// app.js
const { request } = require('./utils/request')

App({
  globalData: {
    userInfo: null,
    token: ''
  },

  onLaunch() {
    const token = wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo')
    if (token) {
      this.globalData.token = token
      this.globalData.userInfo = userInfo
    }
  }
})
