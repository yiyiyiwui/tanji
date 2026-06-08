// pages/task-detail/index.js
const { request, uploadFile } = require('../../utils/request')
const { compressIfNeeded } = require('../../utils/image')

Page({
  data: {
    task: {},
    accepted: false,
    submission: null,
    uploadedPhotos: [],
    gotLocation: false,
    note: '',
    submitting: false,
    uploading: false
  },

  latitude: null,
  longitude: null,

  onLoad({ id }) {
    this.taskId = id
    this.loadAll()
  },

  async loadAll() {
    wx.showLoading({ title: '加载中...' })
    try {
      const token = wx.getStorageSync('token')
      const [task, status] = await Promise.all([
        request({ url: `/task/detail?id=${this.taskId}`, needAuth: false }),
        token
          ? request({ url: `/task/myStatus?taskId=${this.taskId}` })
          : Promise.resolve({ accepted: false, submission: null })
      ])

      // 格式化截止时间
      let deadlineStr = ''
      if (task.deadline) {
        deadlineStr = task.deadline.replace('T', ' ').substring(0, 16)
      }

      this.setData({
        task: { ...task, deadlineStr },
        accepted: status.accepted,
        submission: status.submission
      })
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  },

  goBack() { wx.navigateBack() },

  onShare() {
    wx.showShareMenu({ menus: ['shareAppMessage', 'shareTimeline'] })
  },

  onShareAppMessage() {
    return {
      title: `来探迹完成任务：${this.data.task.title}`,
      path: `/pages/task-detail/index?id=${this.taskId}`
    }
  },

  previewImage(e) {
    const index = e.currentTarget.dataset.index
    wx.previewImage({
      current: this.data.task.referenceImages[index],
      urls: this.data.task.referenceImages
    })
  },

  async acceptTask() {
    const token = wx.getStorageSync('token')
    if (!token) { wx.navigateTo({ url: '/pages/login/index' }); return }
    try {
      await request({ url: '/task/accept', method: 'POST', data: { taskId: Number(this.taskId) } })
      this.setData({ accepted: true })
      wx.showToast({ title: '✅ 任务已接受！', icon: 'none' })
    } catch (e) {}
  },

  choosePhoto() {
    if (this.data.uploading) return
    const remain = 5 - this.data.uploadedPhotos.length
    wx.chooseMedia({
      count: remain,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      sizeType: ['compressed'],
      success: async (res) => {
        this.setData({ uploading: true })
        wx.showLoading({ title: '上传中...' })
        try {
          const paths = await Promise.all(
            res.tempFiles.map(f => compressIfNeeded(f.tempFilePath))
          )
          const urls = await Promise.all(paths.map(p => uploadFile(p)))
          this.setData({ uploadedPhotos: [...this.data.uploadedPhotos, ...urls] })
        } catch (e) {
          wx.showToast({ title: '上传失败，请重试', icon: 'none' })
        } finally {
          wx.hideLoading()
          this.setData({ uploading: false })
        }
      }
    })
  },

  removePhoto(e) {
    const list = [...this.data.uploadedPhotos]
    list.splice(e.currentTarget.dataset.index, 1)
    this.setData({ uploadedPhotos: list })
  },

  getLocation() {
    wx.getLocation({
      type: 'gcj02',
      success: (res) => {
        this.latitude = res.latitude
        this.longitude = res.longitude
        this.setData({ gotLocation: true })
        wx.showToast({ title: '定位成功', icon: 'success' })
      },
      fail: () => {
        wx.showModal({
          title: '需要位置权限',
          content: '请在设置中开启位置权限',
          confirmText: '去设置',
          success: (r) => { if (r.confirm) wx.openSetting() }
        })
      }
    })
  },

  async submitTask() {
    if (this.data.uploadedPhotos.length === 0) {
      wx.showToast({ title: '请至少上传一张照片', icon: 'none' })
      return
    }
    if (this.data.submitting) return
    this.setData({ submitting: true })
    try {
      await request({
        url: '/submission/submit',
        method: 'POST',
        data: {
          taskId: Number(this.taskId),
          photos: this.data.uploadedPhotos,
          note: this.data.note,
          latitude: this.latitude,
          longitude: this.longitude
        }
      })
      this.setData({ submission: { status: 0, statusLabel: 'pending' } })
      wx.showToast({ title: '提交成功！等待审核🎉', icon: 'none' })
    } catch (e) {
    } finally {
      this.setData({ submitting: false })
    }
  }
})
