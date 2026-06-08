// pages/rank/index.js
const { request } = require('../../utils/request')

// 城市备选（可在后端 /dict/cities 拉取，这里先有个静态兜底）
const FALLBACK_CITIES = ['北京', '上海', '广州', '深圳', '成都', '杭州', '武汉', '西安', '南京', '重庆']

Page({
  data: {
    city: '北京',
    cities: FALLBACK_CITIES,
    periods: [
      { id: 'total', name: '总榜' },
      { id: 'month', name: '本月' }
    ],
    activePeriod: 'total',
    rankList: [],
    myRank: null,
    myPoints: 0,
    loading: false
  },

  onLoad() {
    const info = wx.getStorageSync('userInfo')
    if (info && info.city) this.setData({ city: info.city })
    this.loadCities()
    this.loadRank()
  },

  onShow() {
    this.loadRank()
  },

  async loadCities() {
    try {
      const list = await request({ url: '/dict/cities', needAuth: false })
      if (Array.isArray(list) && list.length) this.setData({ cities: list })
    } catch (e) {}
  },

  async loadRank() {
    this.setData({ loading: true })
    try {
      const token = wx.getStorageSync('token')
      const reqs = [
        request({
          url: `/rank/list?city=${this.data.city}&period=${this.data.activePeriod}&top=50`,
          needAuth: false
        })
      ]
      if (token) reqs.push(request({ url: '/rank/myRank' }))
      const results = await Promise.all(reqs)
      const rankList = results[0] || []
      const myInfo   = results[1] || null

      this.setData({
        rankList,
        myRank:   myInfo ? myInfo.rank   : null,
        myPoints: myInfo ? myInfo.points : 0,
        loading: false
      })
    } catch (e) {
      this.setData({ loading: false })
    }
  },

  switchPeriod(e) {
    const id = e.currentTarget.dataset.id
    if (id === this.data.activePeriod) return
    this.setData({ activePeriod: id })
    this.loadRank()
  },

  switchCity() {
    wx.showActionSheet({
      itemList: this.data.cities,
      success: (res) => {
        const city = this.data.cities[res.tapIndex]
        if (city === this.data.city) return
        this.setData({ city, rankList: [] })
        this.loadRank()
      }
    })
  }
})
