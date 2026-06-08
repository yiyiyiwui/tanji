// pages/profile/index.js
const { request } = require('../../utils/request')

// 等级阈值
const LEVELS = [
  { name: '新手',      min: 0    },
  { name: '城市新人',  min: 200  },
  { name: '行者',      min: 800  },
  { name: '探索家',    min: 2000 },
  { name: '传说探索者', min: 5000 }
]

Page({
  data: {
    userInfo: {},
    cityRank: null,
    isLoggedIn: false,
    progressPct: 0,
    nextLevelName: '城市新人',
    nextLevelDiff: 200
  },

  onShow() {
    const token = wx.getStorageSync('token')
    const cached = wx.getStorageSync('userInfo') || {}
    this.setData({ isLoggedIn: !!token, userInfo: cached })
    this.calcLevel(cached.totalPoints || 0)
    if (token) this.loadProfile()
  },

  async loadProfile() {
    try {
      const data = await request({ url: '/auth/profile' })
      wx.setStorageSync('userInfo', data)
      this.setData({ userInfo: data, cityRank: data.cityRank })
      this.calcLevel(data.totalPoints || 0)
    } catch (e) {}
  },

  calcLevel(pts) {
    let curIdx = 0
    for (let i = 0; i < LEVELS.length; i++) {
      if (pts >= LEVELS[i].min) curIdx = i
    }
    const cur  = LEVELS[curIdx]
    const next = LEVELS[curIdx + 1]
    if (!next) {
      this.setData({ progressPct: 100, nextLevelName: '已满级', nextLevelDiff: 0 })
      return
    }
    const pct  = Math.min(100, Math.round((pts - cur.min) / (next.min - cur.min) * 100))
    this.setData({
      progressPct:   pct,
      nextLevelName: next.name,
      nextLevelDiff: next.min - pts
    })
  },

  goMyAccepted()  { wx.switchTab({ url: '/pages/my-tasks/index' }) },
  goMyPublished() { wx.navigateTo({ url: '/pages/my-tasks/index?tab=published' }) },
  goPublish()     { wx.navigateTo({ url: '/pages/publish/index' }) },
  goShop()        { wx.showToast({ title: '积分商城即将上线', icon: 'none' }) },
  goLogin()       { wx.navigateTo({ url: '/pages/login/index' }) },

  showAgreement() {
    wx.showModal({ title: '用户协议', content: '完整用户协议请在小程序关于页面查看', showCancel: false })
  },
  showPrivacy() {
    wx.showModal({ title: '隐私政策', content: '完整隐私政策请在小程序关于页面查看', showCancel: false })
  },

  logout() {
    wx.showModal({
      title: '确认退出登录？',
      confirmText: '退出',
      confirmColor: '#e24b4a',
      success: (res) => {
        if (!res.confirm) return
        wx.removeStorageSync('token')
        wx.removeStorageSync('userInfo')
        const app = getApp()
        app.globalData.token = ''
        app.globalData.userInfo = null
        this.setData({ isLoggedIn: false, userInfo: {} })
        wx.reLaunch({ url: '/pages/login/index' })
      }
    })
  }
})
