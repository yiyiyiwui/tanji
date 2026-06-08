// utils/config.js
// 根据小程序版本（开发版/体验版/正式版）自动切换接口域名
// 微信会通过 wx.getAccountInfoSync().miniProgram.envVersion 返回当前版本：
//   - 'develop'  开发版（开发者工具 + 真机调试）
//   - 'trial'    体验版
//   - 'release'  正式版

const ENV_MAP = {
  // 本地开发：用电脑内网 IP，让真机调试也能访问。改成你电脑的局域网 IP。
  develop: 'http://192.168.1.8:8080/api',

  // 体验版：和正式版同一个 https 域名（建议）
  trial: 'https://api.yourdomain.com/api',

  // 正式版：必须 https + 已在小程序后台「服务器域名」白名单里
  release: 'https://api.yourdomain.com/api'
}

function detectEnv() {
  try {
    const info = wx.getAccountInfoSync()
    return info && info.miniProgram && info.miniProgram.envVersion
  } catch (e) {
    return 'develop'
  }
}

const envVersion = detectEnv()
const BASE_URL = ENV_MAP[envVersion] || ENV_MAP.develop

module.exports = {
  envVersion,
  BASE_URL,
  // 如果未来要把图片域名拆出去，可以在这里再加一个 IMAGE_BASE
}
