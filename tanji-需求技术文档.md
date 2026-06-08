# 探迹（TanJi）需求与技术文档 v1.0

> 草稿日期：2026-04-29
> 后端目录：`D:\code\tanji`（Spring Boot 3.2 + MyBatis-Plus + MySQL + Redis）
> 前端目录：`D:\code\tanji-vue`（原生微信小程序）
> 生产服务器：`136.39.68.18`
> 当前阶段：本地联调通过，准备上线

---

## 1. 产品定位

### 1.1 一句话
**让毕业即"宅"的年轻人，因为一张照片而走出门。**

### 1.2 核心场景
- A 用户去过北京某公园，看到一棵奇怪的树，拍下来发布任务："谁能找到这棵树并拍到它？奖励 50 积分。"
- B 用户在小程序广场看到这个任务，周末去那个公园，按图索骥找到树，拍照提交。
- A 收到通知，审核照片，确认是同一棵树 → 通过 → B 拿到 50 积分。
- 积分能兑换实物（A 自己买的小礼品 / 平台奖品 / 优惠券），也能上排行榜。

### 1.3 三类核心用户
| 角色 | 画像 | 主要诉求 |
|---|---|---|
| 任务发布者 | 已经去过某地、想分享发现 / 想让朋友替自己跑腿 | 简单上传、能验证、能社交炫耀 |
| 任务接受者 | 想出门又不知道去哪 / 想薅积分 / 想玩 | 任务有趣、奖励直接、定位准确 |
| 运营/平台方 | 你 | 内容安全、用户活跃、留存、可商业化 |

---

## 2. 功能范围

### 2.1 已落地（一期 MVP，已完成）
| 模块 | 后端 | 前端 |
|---|---|---|
| 微信登录（code2session + JWT） | ✅ | ✅ |
| 任务发布（标题/封面/参考图/积分/定位/分类/难度/截止时间） | ✅ | ✅ |
| 任务广场（分页、城市筛选、分类筛选、下拉刷新） | ✅ | ✅ |
| 任务详情 + 接受 | ✅ | ✅ |
| 提交照片 + 定位校验（Haversine, 10km） | ✅ | ✅ |
| 提交审核（通过/拒绝 + 积分发放） | ✅ | ❌ **前端缺审核页** |
| 我的任务（已接受/已发布） | ✅ | ✅ |
| 城市排行榜 + 我的排名 | ✅ | ⚠️ 缺城市切换 UI |
| 个人中心（积分/等级/统计） | ✅ | ✅ |
| 图片上传（本地磁盘） | ✅ | ✅ |

### 2.2 一期必须补齐（上线阻塞项）

**后端：**
1. **配置外置**：appid / appsecret / DB 密码 / Redis 密码 / 文件 URL 前缀全部走环境变量或 `application-prod.yml`，不进 Git。
2. **`schema.sql` 建表脚本**（含索引）；放 `src/main/resources/sql/`。
3. **审核权限校验**：`/submission/review` 必须校验 `currentUserId == task.publisherId`，否则越权。
4. **积分发放事务化 + 乐观锁**：`user` 表加 `version` 字段，`UPDATE ... WHERE id=? AND version=?`。
5. **文件 URL 前缀走配置**：`upload.url-prefix: ${APP_BASE_URL}/api/files/`。
6. **统一响应体已经有了**，再补全局错误码表（见 §6.4）。
7. **关键索引**：
   - `task(city, status, created_at)`
   - `task(publisher_id)`
   - `task_submission(task_id, status)`
   - `task_submission(user_id, status)`
   - `points_log(user_id, created_at)`
   - `user(total_points)`（排行榜）

**前端：**
1. **`BASE_URL` 走环境配置**：`utils/config.js` 区分 dev/prod，`miniprogram-ci` 上传时切换；或前端始终用相对路径 `/api`，由 Nginx 代理。
2. **审核页**：`pages/review/index`，列表 + 单条审核（看用户提交的图、备注、定位，对比参考图，按"通过/拒绝(填理由)"按钮）。
3. **排行榜城市切换 UI**：复用首页的 city-picker 组件。
4. **订阅消息**：审核结果（通过/拒绝）、新提交（提醒发布者审核）。
5. **登录回跳**：401 时记下当前页 path，登录成功后 `redirectTo` 回去。
6. **图片二次压缩**：`chooseMedia` 后 canvas 压到 1080p / 200KB 以内再传。

### 2.3 二期建议（玩法增强，按价值排序）
| 优先级 | 玩法 | 简介 |
|---|---|---|
| ⭐⭐⭐ | **任务地图** | 地图模式按 GPS 显示附近任务（替代列表浏览），出门主动发现 |
| ⭐⭐⭐ | **积分商城** | 实物 / 优惠券 / 头像框，积分有"花的地方"才有动力 |
| ⭐⭐⭐ | **审核结果带评论** | 拒绝时发布者写理由，提交者可二次提交（最多 3 次） |
| ⭐⭐ | **任务点评 / 星级** | 完成者给任务打星（趣味度、难度、定位准确度），影响热门排序 |
| ⭐⭐ | **成就徽章** | "首次任务""城市拓荒者""博物馆达人""连续 7 天"……展示在个人主页 |
| ⭐⭐ | **任务系列（关卡）** | "故宫寻宝十景"，按顺序解锁，全通额外大奖 |
| ⭐⭐ | **限时/双倍积分活动** | 周末双倍、雨天上调、节日彩蛋 |
| ⭐ | **任务收藏 / 想去清单** | 私人列表，开始接受前先收藏 |
| ⭐ | **双人组队任务** | 两人都要在定位+图片匹配才算完成，强社交 |
| ⭐ | **隐藏任务** | 完成 N 个公园任务后解锁"隐藏地图"，制造稀缺 |
| ⭐ | **公益任务** | 完成任务后可把积分捐出去（与公益机构合作） |
| ⭐ | **分享奖励** | 任务卡片分享给好友，好友首次完成后双方加分 |

### 2.4 三期愿景
- UGC 任务质量分级（机器审核 + 人工抽审）
- 商家入驻发布"探店任务"（轻量 LBS 营销）
- 短视频提交（10s 内）替代多图
- AI 辅助审核：对比两张图相似度，先做初筛

---

## 3. 技术架构

### 3.1 拓扑
```
微信小程序（tanji-vue）
        │  HTTPS  (合法域名 https://api.yourdomain.com)
        ▼
   Nginx（136.39.68.18:443）
        │  反代 + 静态文件
        ▼
   Spring Boot（127.0.0.1:8080）
        ├─► MySQL 8.0（127.0.0.1:3306）
        ├─► Redis 7（127.0.0.1:6379，排行榜 ZSET）
        └─► 对象存储 COS/OSS（图片）  ← 二期升级
            或本地 ./tanji-uploads/    ← 一期先用
```

### 3.2 技术栈定版
| 层 | 选型 | 理由 |
|---|---|---|
| 小程序 | 原生 | 已选定，无需切换 |
| 后端 | Spring Boot 3.2 + Java 21 | 已选定 |
| ORM | MyBatis-Plus 3.5.7 | 已选定 |
| DB | MySQL 8.0 | 通用 |
| 缓存 | Redis 7 | 排行榜 ZSET / token 黑名单 / 限流 |
| 文件 | 一期本地 + Nginx 静态 / 二期腾讯 COS | 渐进式 |
| 反代 | Nginx 1.24+ | HTTPS 终结、静态、限流 |
| 证书 | Let's Encrypt（acme.sh） | 免费 |
| 监控 | 一期 Spring Boot Actuator + 日志 / 二期 Prometheus | 渐进式 |

### 3.3 关于服务器 IP `136.39.68.18`
**微信小程序合法域名只接受域名 + HTTPS，不能配 IP。** 上线步骤：
1. 注册一个域名（推荐 `.com / .cn`，约 ¥55/年），解析 A 记录到 `136.39.68.18`。
2. Let's Encrypt 申请证书。
3. 微信公众平台 → 开发管理 → 服务器域名 → request 合法域名 / uploadFile 合法域名 都填 `https://api.yourdomain.com`。
4. 备案：境内服务器跑公网必须 ICP 备案；如果服务器在境外则不用，但小程序面向国内用户访问境外 API 体验差。

---

## 4. 数据模型

### 4.1 已存在的表（保持，仅补字段）
- **`user`**：建议加 `version INT DEFAULT 0`（乐观锁）、`status TINYINT`（封禁）。
- **`task`**：字段齐全，建议加 `view_count INT`、`like_count INT`（二期）。
- **`task_submission`**：齐全。
- **`user_task`**：齐全。
- **`points_log`**：齐全。

### 4.2 一期需新增的表
| 表 | 用途 |
|---|---|
| `subscribe_template` | 微信订阅消息模板 ID 配置 |
| `notification` | 站内消息（审核结果、积分变动） |
| `report` | 用户举报（任务/提交内容违规） |
| `dict_city` | 城市字典（避免前端写死） |

### 4.3 二期新增的表
| 表 | 用途 |
|---|---|
| `achievement` | 成就定义 |
| `user_achievement` | 用户成就解锁 |
| `point_product` | 积分商品 |
| `point_exchange` | 兑换记录 |
| `task_review` | 任务点评（接受者打分） |
| `task_series` | 任务系列（关卡） |
| `task_favorite` | 任务收藏 |

### 4.4 Redis Key 规范
```
rank:total:{city}        ZSET  member=userId, score=points
rank:month:{city}:{ym}   ZSET
task:hot:{city}          ZSET  member=taskId, score=热度
token:bl:{jti}           STRING  TTL=token 剩余有效期（黑名单）
limit:submit:{userId}    STRING INCR + EXPIRE 60s（每分钟限提交次数）
```

---

## 5. 接口规范

### 5.1 已有 14 个接口（见后端审阅报告，不重复）
保持路径不变。

### 5.2 一期需新增
| 模块 | 方法 | 路径 | 说明 |
|---|---|---|---|
| Submission | GET | `/submission/byTask?taskId=` | 发布者看某任务下所有提交（审核页用） |
| Notification | GET | `/notification/list` | 站内消息列表 |
| Notification | POST | `/notification/read` | 标记已读 |
| Subscribe | POST | `/subscribe/save` | 保存用户授权的订阅消息模板 |
| Report | POST | `/report/submit` | 举报任务/提交 |
| Dict | GET | `/dict/cities` | 城市列表 |
| Stat | GET | `/stat/badge` | 用户角标数（待审核数+未读消息数） |

### 5.3 二期需新增
- `/achievement/list`、`/achievement/myUnlocked`
- `/point/product/list`、`/point/exchange`、`/point/exchange/myList`
- `/task/review/submit`、`/task/review/listByTask`
- `/task/series/list`、`/task/series/detail`
- `/task/favorite/toggle`、`/task/favorite/myList`

### 5.4 全局规范
**响应体：**
```json
{ "code": 0, "msg": "ok", "data": {...} }
```
**错误码段：**
- `0` 成功
- `1xxx` 通用（参数、token、限流）
- `2xxx` 用户
- `3xxx` 任务
- `4xxx` 提交
- `5xxx` 积分
- `9xxx` 系统

**分页：** `?page=1&size=20`，返回 `{ list, total, page, size, hasMore }`。

---

## 6. 关键业务流程

### 6.1 微信登录（已实现，确认即可）
```
小程序 wx.login() → code
小程序 → 后端 /auth/login {code, nickname, avatar, city}
后端 → 微信 jscode2session → openid
后端：upsert user → 签 JWT → 返回
小程序保存 token + userInfo
```

### 6.2 发布任务（已实现）
图片上传 → 拿到 URL → POST /task/publish。**注意：** 一期任务发布后状态默认 `1` 上线（无人工审核），后期上量后改为 `0` 待审，加运营后台。

### 6.3 接受+提交+审核（核心闭环，需补审核页）
```
B: 任务详情 → 接受     → POST /task/accept
B: 拍照+GPS → 提交     → POST /submission/submit
   后端校验：距离、是否已提交、状态
   订阅消息：通知 A "有新提交"
A: 通知点进 → 审核页   → GET  /submission/byTask?taskId=
A: 通过/拒绝          → POST /submission/review
   通过：发积分（事务+乐观锁）+ 写 points_log
   订阅消息：通知 B "审核结果"
```

### 6.4 积分一致性（重点修）
```java
@Transactional
public void review(...) {
    // 1. 改 submission 状态（乐观锁可选）
    // 2. UPDATE user SET total_points = total_points + ?,
    //                  available_points = available_points + ?,
    //                  finished_tasks = finished_tasks + 1,
    //                  version = version + 1
    //    WHERE id = ? AND version = ?    ← 关键
    //    若影响行数 = 0 → 抛异常回滚
    // 3. INSERT points_log
    // 4. UPDATE task.finish_count
    // 5. 异步：刷新 Redis ZSET 排行榜
}
```

### 6.5 排行榜（建议改造）
**现状：** 直接 SQL `ORDER BY total_points DESC`，数据量上来会慢。
**建议：** 写积分时同步 `ZINCRBY rank:total:{city} pts userId`；查询走 `ZREVRANGE`。我的排名走 `ZREVRANK`。

---

## 7. 部署方案（136.39.68.18）

### 7.1 一次性准备
- [ ] 注册域名 + 备案
- [ ] 服务器装：JDK 21、MySQL 8、Redis 7、Nginx
- [ ] 域名 A 记录 → `136.39.68.18`
- [ ] Let's Encrypt 证书（`certbot` 或 `acme.sh`）
- [ ] 防火墙：开放 80、443，关闭 8080/3306/6379 对外

### 7.2 Nginx 关键配置（示意）
```
server {
    listen 443 ssl http2;
    server_name api.yourdomain.com;
    ssl_certificate     /etc/letsencrypt/.../fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/.../privkey.pem;

    client_max_body_size 12m;          # 与后端 10MB 对齐 + 余量

    location /api/ {
        proxy_pass         http://127.0.0.1:8080;
        proxy_set_header   Host $host;
        proxy_set_header   X-Real-IP $remote_addr;
        proxy_set_header   X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto https;
    }

    # 一期：本地图片直接走 Nginx，不经过 Boot
    location /api/files/ {
        alias /var/tanji/tanji-uploads/;
        expires 7d;
        add_header Cache-Control "public";
    }
}
```

### 7.3 Spring Boot 配置外置
`application-prod.yml`（不入库）：
```yaml
spring:
  datasource:
    password: ${DB_PWD}
  data:
    redis:
      password: ${REDIS_PWD}
wechat:
  appid: ${WX_APPID}
  secret: ${WX_SECRET}
upload:
  path: /var/tanji/tanji-uploads/
  url-prefix: https://api.yourdomain.com/api/files/
```
启动：`java -jar tanji.jar --spring.profiles.active=prod`，环境变量通过 systemd 注入。

### 7.4 systemd 服务（推荐）
单独写一个 `tanji.service`，开机自启 + 失败重启。

### 7.5 备份
- MySQL 每日 `mysqldump` → 异地存储。
- 上传图片每周打包一次（二期上 COS 后免管）。

---

## 8. 安全 / 合规

| 项 | 措施 |
|---|---|
| 密码/密钥 | 全部环境变量，仓库提交前 `git secrets` 扫描 |
| HTTPS | 强制 443，HTTP 301 跳转 |
| JWT | 30 天太长，建议改 7 天 + refresh token；登出走黑名单 |
| 越权 | 所有"操作我的资源"接口都要校验所有权（审核、删除、修改） |
| 限流 | Redis 计数器：登录 IP 5次/分钟、提交 10次/分钟 |
| 内容审核 | 接微信小程序 `msgSecCheck` / `imgSecCheck`（违规内容自动驳回） |
| 隐私 | 用户协议 + 隐私政策两份文档，登录前弹出同意 |
| 定位 | `wx.getLocation` 需在 app.json 声明用途说明 |
| 个人信息 | 头像/昵称走"小程序头像昵称填写"新规（已实现） |
| 备案 | ICP 备案 + 公安备案（域名上线后 30 天内） |

---

## 9. 性能 / 可观测

- 所有列表接口必须分页，禁止 `select *` 不带 limit。
- 关键接口加 `@Cacheable` 或 Redis 手动缓存（任务详情、城市字典、排行榜 Top100）。
- 日志：`logback` 按天滚动 + ERROR 单独文件；接口出入参 INFO 级。
- 监控：Spring Boot Actuator 暴露 `/actuator/health`，外加阿里云/腾讯云监控宝。
- 告警：DB 慢 SQL > 1s 报警；接口 5xx 比例 > 1% 报警。

---

## 10. 测试

- 一期最低要求：核心 service 写 5-10 个单元测试（积分发放、距离校验、状态机）。
- 接口测试用 Postman / Apifox 集合，回归脚本化。
- 小程序端用真机预览体验测试（iOS / Android 各一台）。

---

## 11. 实施路线图

| 期 | 周期 | 内容 |
|---|---|---|
| **一期 a（上线阻塞修复）** | 1 周 | 配置外置 / schema.sql / 越权修复 / 乐观锁 / baseURL 改造 / 审核页 / 域名 + HTTPS 部署 |
| **一期 b（体验补齐）** | 1 周 | 订阅消息 / 排行榜城市切换 / 图片压缩 / 索引 / 限流 / 内容审核接入 |
| **二期（玩法增强）** | 2-3 周 | 地图模式 / 积分商城 / 二次提交 / 评论审核理由 / 成就徽章 / 任务点评 |
| **三期（增长 + 商业化）** | 持续 | 任务系列 / 双人任务 / 商家入驻 / AI 辅助审核 |

---

## 12. 待你拍板的问题

1. **域名**：你打算注册哪个域名？需不需要我帮你列推荐？
2. **对象存储**：一期用本地磁盘（省钱省事）还是直接上腾讯 COS（约 ¥0.099/GB/月，免运维）？
3. **审核策略**：任务发布要不要先过运营审核（避免上线就出违规内容）？还是先信任用户、出问题再下架？
4. **积分价值锚定**：1 积分 = 多少钱？这决定兑换商城和奖励池预算。
5. **首批种子任务**：上线前你或朋友能造多少个真实任务？冷启动很关键。
6. **二期玩法优先级**：上面的 ⭐⭐⭐ 三个（地图 / 商城 / 二次提交）你最想先上哪个？

---

> 评审通过后，我会按"一期 a"清单进入编码环节。
