// pages/my-tasks/index.js
const { request } = require('../../utils/request')

Page({
  data: {
    activeTab: 'accepted',
    acceptedList: [],
    publishedList: [],
    pendingCount: 0,
    loading: false
  },

  onLoad(options) {
    if (options.tab) this.setData({ activeTab: options.tab })
    this.checkLoginAndLoad()
  },

  onShow() {
    this.checkLoginAndLoad()
  },

  checkLoginAndLoad() {
    const token = wx.getStorageSync('token')
    if (!token) { wx.navigateTo({ url: '/pages/login/index' }); return }
    this.loadAll()
  },

  async loadAll() {
    this.setData({ loading: true })
    try {
      const [accepted, published, badge] = await Promise.all([
        request({ url: '/task/myAccepted' }),
        request({ url: '/task/myPublished' }),
        request({ url: '/stat/badge' }).catch(() => ({ pendingReviewCount: 0 }))
      ])
      this.setData({
        acceptedList:  accepted  || [],
        publishedList: published || [],
        pendingCount:  (badge && badge.pendingReviewCount) || 0,
        loading: false
      })
    } catch (e) {
      this.setData({ loading: false })
    }
  },

  switchTab(e) {
    this.setData({ activeTab: e.currentTarget.dataset.tab })
  },

  goDetail(e) {
    wx.navigateTo({ url: `/pages/task-detail/index?id=${e.currentTarget.dataset.id}` })
  },

  // 跳到该任务的审核页
  goReviewTask(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/review/index?taskId=${id}` })
  },

  // 跳到所有任务的审核中心
  goReviewAll() {
    wx.navigateTo({ url: '/pages/review/index' })
  },

  goIndex()   { wx.switchTab({ url: '/pages/index/index' }) },
  goPublish() { wx.navigateTo({ url: '/pages/publish/index' }) }
})
