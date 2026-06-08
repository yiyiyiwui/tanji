// pages/index/index.js
const { request } = require('../../utils/request')
const app = getApp()

const CITIES = ['北京', '上海', '广州', '深圳', '成都', '杭州', '武汉', '西安', '南京', '重庆']

Page({
  data: {
    city: '北京',
    todayNew: 0,
    categories: [
      { id: 'all',      icon: '🗺️', name: '全部'   },
      { id: 'park',     icon: '🌳', name: '公园'   },
      { id: 'museum',   icon: '🏛️', name: '博物馆' },
      { id: 'heritage', icon: '🏯', name: '古迹'   },
      { id: 'mall',     icon: '🛍️', name: '商圈'   },
      { id: 'other',    icon: '✨', name: '其他'   }
    ],
    activeCategory: 'all',
    tasks: [],
    page: 1,
    hasMore: true,
    loading: false,
    refreshing: false
  },

  onLoad() {
    const info = wx.getStorageSync('userInfo')
    if (info && info.city) this.setData({ city: info.city })
    this.loadTasks(true)
  },

  onShow() {},

  async loadTasks(reset = false) {
    if (this.data.loading) return
    if (!reset && !this.data.hasMore) return
    this.setData({ loading: true })
    const page = reset ? 1 : this.data.page
    try {
      const res = await request({
        url: '/task/list',
        needAuth: false,
        data: {
          category: this.data.activeCategory,
          city: this.data.city,
          page,
          pageSize: 10
        }
      })
      this.setData({
        tasks: reset ? res.list : [...this.data.tasks, ...res.list],
        hasMore: res.hasMore,
        page: page + 1,
        todayNew: res.todayNewCount || 0,
        refreshing: false,
        loading: false
      })
    } catch (e) {
      this.setData({ loading: false, refreshing: false })
    }
  },

  onRefresh() {
    this.setData({ refreshing: true })
    this.loadTasks(true)
  },

  loadMore() {
    this.loadTasks(false)
  },

  switchCategory(e) {
    const id = e.currentTarget.dataset.id
    if (id === this.data.activeCategory) return
    this.setData({ activeCategory: id, tasks: [], page: 1, hasMore: true })
    this.loadTasks(true)
  },

  switchCity() {
    wx.showActionSheet({
      itemList: CITIES,
      success: (res) => {
        const city = CITIES[res.tapIndex]
        this.setData({ city, tasks: [], page: 1, hasMore: true })
        this.loadTasks(true)
      }
    })
  },

  goDetail(e) {
    wx.navigateTo({ url: `/pages/task-detail/index?id=${e.currentTarget.dataset.id}` })
  },

  async quickAccept(e) {
    const token = wx.getStorageSync('token')
    if (!token) { wx.navigateTo({ url: '/pages/login/index' }); return }
    const taskId = e.currentTarget.dataset.id
    try {
      await request({ url: '/task/accept', method: 'POST', data: { taskId } })
      wx.showToast({ title: '任务已接受！出发吧🎯', icon: 'none' })
      wx.navigateTo({ url: `/pages/task-detail/index?id=${taskId}` })
    } catch (e) {}
  },

  goPublish() {
    const token = wx.getStorageSync('token')
    if (!token) { wx.navigateTo({ url: '/pages/login/index' }); return }
    wx.navigateTo({ url: '/pages/publish/index' })
  },

  goSearch() {
    wx.showToast({ title: '搜索功能即将上线', icon: 'none' })
  }
})
