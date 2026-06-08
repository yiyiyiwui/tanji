// pages/review/index.js
// 审核中心：发布者审核别人提交到自己任务的照片。
// 进入方式：
//   - 不带参数：列出"我所有任务下"全部待审核（按提交时间正序，先到先审）
//   - 带 ?taskId=xxx：列出"该任务下全部提交"（含已审核，正序待审 + 倒序已审）

const { request } = require('../../utils/request')

Page({
  data: {
    mode: 'all',         // 'all' | 'task'
    taskId: null,
    list: [],
    loading: false,
    activeIndex: -1,     // 当前展开的索引
    rejectInputIdx: -1,  // 哪个卡片正在写拒绝理由
    rejectReason: ''
  },

  onLoad(options) {
    if (options && options.taskId) {
      this.setData({ mode: 'task', taskId: options.taskId })
    }
    this.loadList()
  },

  onPullDownRefresh() {
    this.loadList().finally(() => wx.stopPullDownRefresh())
  },

  async loadList() {
    if (this.data.loading) return
    this.setData({ loading: true })
    try {
      const url = this.data.mode === 'task'
        ? `/submission/byTask?taskId=${this.data.taskId}`
        : '/submission/myPending'
      const list = await request({ url })
      this.setData({ list: list || [], loading: false, activeIndex: -1 })
    } catch (e) {
      this.setData({ loading: false })
    }
  },

  toggleCard(e) {
    const idx = e.currentTarget.dataset.idx
    this.setData({
      activeIndex: this.data.activeIndex === idx ? -1 : idx,
      rejectInputIdx: -1,
      rejectReason: ''
    })
  },

  previewPhotos(e) {
    const { urls, current } = e.currentTarget.dataset
    wx.previewImage({ urls, current })
  },

  async approve(e) {
    const id = e.currentTarget.dataset.id
    const ok = await this.confirm('确定通过这条提交？通过后将自动发放积分。')
    if (!ok) return
    wx.showLoading({ title: '处理中...' })
    try {
      await request({
        url: '/submission/review',
        method: 'POST',
        data: { submissionId: id, approved: true }
      })
      wx.showToast({ title: '已通过 🎉', icon: 'none' })
      this.loadList()
    } finally {
      wx.hideLoading()
    }
  },

  startReject(e) {
    this.setData({ rejectInputIdx: e.currentTarget.dataset.idx, rejectReason: '' })
  },

  cancelReject() {
    this.setData({ rejectInputIdx: -1, rejectReason: '' })
  },

  onReasonInput(e) {
    this.setData({ rejectReason: e.detail.value })
  },

  async submitReject(e) {
    const id = e.currentTarget.dataset.id
    const reason = (this.data.rejectReason || '').trim()
    if (reason.length < 2) {
      wx.showToast({ title: '请填写拒绝理由', icon: 'none' })
      return
    }
    wx.showLoading({ title: '处理中...' })
    try {
      await request({
        url: '/submission/review',
        method: 'POST',
        data: { submissionId: id, approved: false, rejectReason: reason }
      })
      wx.showToast({ title: '已拒绝', icon: 'none' })
      this.setData({ rejectInputIdx: -1, rejectReason: '' })
      this.loadList()
    } finally {
      wx.hideLoading()
    }
  },

  confirm(content) {
    return new Promise(resolve => {
      wx.showModal({
        title: '提示',
        content,
        success: (r) => resolve(r.confirm)
      })
    })
  }
})
