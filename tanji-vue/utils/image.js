// utils/image.js
// 上传前压缩：> 200KB 的 jpg/png 走 wx.compressImage 二次压缩。
// 调用：const path = await compressIfNeeded(tempFile)

const SIZE_THRESHOLD = 200 * 1024  // 200KB
const QUALITY = 70                  // 0-100

function getInfo(filePath) {
  return new Promise((resolve, reject) => {
    wx.getFileInfo({ filePath, success: resolve, fail: reject })
  })
}

function compress(filePath) {
  return new Promise((resolve, reject) => {
    wx.compressImage({
      src: filePath,
      quality: QUALITY,
      success: (res) => resolve(res.tempFilePath),
      fail: reject
    })
  })
}

/** 拿到一个临时文件，必要时压缩，返回最终用于上传的临时路径 */
async function compressIfNeeded(filePath) {
  if (!filePath) return filePath
  // gif/webp 不能压缩，跳过
  const lower = filePath.toLowerCase()
  if (lower.endsWith('.gif') || lower.endsWith('.webp')) return filePath
  try {
    const info = await getInfo(filePath)
    if (!info || !info.size || info.size <= SIZE_THRESHOLD) return filePath
    const out = await compress(filePath)
    return out || filePath
  } catch (e) {
    // 压缩失败就用原图，不阻塞上传
    return filePath
  }
}

module.exports = { compressIfNeeded }
