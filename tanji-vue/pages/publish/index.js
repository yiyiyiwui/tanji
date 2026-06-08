// pages/publish/index.js
const { request, uploadFile } = require('../../utils/request')
const { compressIfNeeded } = require('../../utils/image')

Page({
  data: {
    form: {
      title: '', description: '', location: '', address: '',
      difficulty: 1, points: 100, physicalReward: '',
      coverImage: '', referenceImages: [], category: 'park'
    },
    difficulties: [
      { v: 1, label: '⭐ 简单' },
      { v: 2, label: '⭐⭐ 中等' },
      { v: 3, label: '⭐⭐⭐ 困难' }
    ],
    categories: [
      { id: 'park',     name: '🌳 公园'   },
      { id: 'museum',   name: '🏛️ 博物馆' },
      { id: 'heritage', name: '🏯 古迹'   },
      { id: 'mall',     name: '🛍️ 商圈'   },
      { id: 'other',    name: '✨ 其他'   }
    ]
  },

  goBack() { wx.navigateBack() },

  onFieldInput(e) {
    const key = e.currentTarget.dataset.key
    this.setData({ [`form.${key}`]: e.detail.value })
  },

  setDiff(e) { this.setData({ 'form.difficulty': e.currentTarget.dataset.v }) },
  setCat(e)  { this.setData({ 'form.category': e.currentTarget.dataset.id }) },
  onPtsChange(e) { this.setData({ 'form.points': e.detail.value }) },

  pickCover() {
    wx.chooseMedia({ count: 1, mediaType: ['image'], sizeType: ['compressed'], sourceType: ['album', 'camera'],
      success: async (res) => {
        wx.showLoading({ title: '上传封面...' })
        try {
          const path = await compressIfNeeded(res.tempFiles[0].tempFilePath)
          const url = await uploadFile(path)
          this.setData({ 'form.coverImage': url })
        } finally { wx.hideLoading() }
      }
    })
  },

  pickRef() {
    const remain = 5 - this.data.form.referenceImages.length
    wx.chooseMedia({ count: remain, mediaType: ['image'], sizeType: ['compressed'], sourceType: ['album', 'camera'],
      success: async (res) => {
        wx.showLoading({ title: '上传中...' })
        try {
          const paths = await Promise.all(res.tempFiles.map(f => compressIfNeeded(f.tempFilePath)))
          const urls = await Promise.all(paths.map(p => uploadFile(p)))
          this.setData({ 'form.referenceImages': [...this.data.form.referenceImages, ...urls] })
        } finally { wx.hideLoading() }
      }
    })
  },

  removeRef(e) {
    const list = [...this.data.form.referenceImages]
    list.splice(e.currentTarget.dataset.index, 1)
    this.setData({ 'form.referenceImages': list })
  },

  async doSubmit() {
    const { form } = this.data
    if (!form.title.trim())            { wx.showToast({ title: '请填写任务标题', icon: 'none' }); return }
    if (!form.description.trim())      { wx.showToast({ title: '请填写任务描述', icon: 'none' }); return }
    if (!form.location.trim())         { wx.showToast({ title: '请填写地点名称', icon: 'none' }); return }
    if (!form.coverImage)              { wx.showToast({ title: '请上传封面图', icon: 'none' }); return }
    if (!form.referenceImages.length)  { wx.showToast({ title: '请上传参考图片', icon: 'none' }); return }

    wx.showLoading({ title: '发布中...' })
    try {
      await request({ url: '/task/publish', method: 'POST', data: form })
      wx.hideLoading()
      wx.showModal({
        title: '🎉 发布成功！',
        content: '任务已提交审核，通常1-24小时内完成，通过后出现在任务广场。',
        showCancel: false,
        success: () => wx.navigateBack()
      })
    } catch (e) {
      wx.hideLoading()
    }
  }
})
