# 探迹 TanJi — Docker 部署指南

> 服务器 IP：`136.39.68.18`
> 后端目录：`D:\code\tanji`
> 部署目录：`D:\code\tanji-deploy`（已包含全部 Docker 文件）

本文档替代上一份"传统部署指南"。整个系统跑在 4 个容器里，服务器只装 Docker。

---

## 0. 域名问题（必看）

| 想做什么 | 要域名吗 | 备注 |
|---|---|---|
| 微信开发者工具里写代码、看效果 | 不要 | 工具里勾"不校验合法域名" |
| 体验版（自己手机扫码用） | **要** | 微信硬规则 |
| 提交审核、发布 | **要** | 同上 |

域名 ¥10-50 / 年。**境外服务器不需要 ICP 备案**，A 记录解析过去就能用。

下文假设你买了域名 `api.tanji.example.com`（替换成你自己的）。**如果你暂时不想买域名，跳到本文 §8 看"无域名速通方案"**。

---

## 1. 文件清单（已经为你写好）

```
D:\code\
├── tanji\                                # 后端项目
│   ├── Dockerfile                        ← 新增：多阶段构建
│   └── .dockerignore                     ← 新增
└── tanji-deploy\                         ← 全新目录，部署相关全在这
    ├── docker-compose.yml                # 编排 4 个服务
    ├── .env.example                      # 环境变量模板
    ├── .gitignore                        # 屏蔽密钥、证书
    ├── sql\
    │   └── 01-schema.sql                 # 首次启动自动建表
    └── nginx\
        ├── conf.d\
        │   └── tanji.conf                # nginx 反代配置
        ├── ssl\.gitkeep                  # SSL 证书放这里
        └── acme\.gitkeep                 # Let's Encrypt 续签目录
```

---

## 2. 服务器只装两样

SSH 登录 `136.39.68.18`：
```bash
# Docker（官方一键脚本，国内可用 daocloud 镜像）
curl -fsSL https://get.docker.com | bash
systemctl enable --now docker

# Compose 插件（Docker 20.10+ 已自带 v2 子命令，部分系统要单独装）
apt install -y docker-compose-plugin || yum install -y docker-compose-plugin

# 验证
docker version
docker compose version

# 防火墙放行 80/443
ufw allow 22/tcp
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable    # 不需要 ufw 也可以跳过，但务必让 80/443 开放
```

**就这么多**，不用装 JDK / MySQL / Redis / Nginx，全在容器里。

---

## 3. 上传代码到服务器

```powershell
# 在你 Windows PowerShell 执行
ssh root@136.39.68.18 "mkdir -p /opt/tanji-app"

# 把后端整个项目和部署目录都传上去
# （第一次比较慢，以后用 rsync 或 git pull 增量同步）
scp -r D:\code\tanji          root@136.39.68.18:/opt/tanji-app/
scp -r D:\code\tanji-deploy   root@136.39.68.18:/opt/tanji-app/
```

服务器上确认：
```bash
ls /opt/tanji-app/
# 应有：tanji  tanji-deploy
```

---

## 4. 申请 SSL 证书（acme.sh，10 分钟）

> 如果你不买域名，跳到 §8。

#### 4.1 域名解析
登录域名服务商控制台，加 A 记录：`api  →  136.39.68.18`，等 5 分钟生效。

#### 4.2 临时启 nginx 监听 80（用于 acme 验证）
```bash
cd /opt/tanji-app/tanji-deploy

# 先用一个临时简化版 nginx 单独跑
docker run -d --name tanji-acme \
  -p 80:80 \
  -v $(pwd)/nginx/acme:/usr/share/nginx/html \
  nginx:1.25-alpine
```

#### 4.3 装 acme.sh 并申请证书
```bash
curl https://get.acme.sh | sh -s email=你的邮箱
source ~/.bashrc

~/.acme.sh/acme.sh --issue \
  -d api.tanji.example.com \
  --webroot /opt/tanji-app/tanji-deploy/nginx/acme

# 安装到 nginx 目录
~/.acme.sh/acme.sh --install-cert -d api.tanji.example.com \
  --key-file       /opt/tanji-app/tanji-deploy/nginx/ssl/api.key \
  --fullchain-file /opt/tanji-app/tanji-deploy/nginx/ssl/api.crt
```

#### 4.4 关掉临时容器
```bash
docker rm -f tanji-acme
```

#### 4.5 修改 nginx 配置里的域名（默认是 `_` 任意主机，最好改为你的真实域名）
```bash
sed -i 's/server_name _;/server_name api.tanji.example.com;/' \
  /opt/tanji-app/tanji-deploy/nginx/conf.d/tanji.conf
```

> ⚠️ 默认那个 `server_name _;` 也能跑通，但改成实际域名更规范。

---

## 5. 配置环境变量

```bash
cd /opt/tanji-app/tanji-deploy
cp .env.example .env
vim .env       # 或 nano .env
```

把这些项填好（每行 `=` 后面替换为真实值）：
```
APP_BASE_URL=https://api.tanji.example.com
MYSQL_ROOT_PWD=...
DB_PWD=...
REDIS_PWD=...
WX_APPID=wx80fee265d9ba8419
WX_SECRET=（小程序后台复制）
JWT_SECRET=（运行 openssl rand -base64 64 复制结果）
```

强密码生成小工具：
```bash
openssl rand -base64 24    # 数据库 / Redis 密码
openssl rand -base64 64    # JWT_SECRET
```

> ⚠️ `.env` 不要提交到 git（`.gitignore` 已配好）。

---

## 6. 一键拉起所有容器

```bash
cd /opt/tanji-app/tanji-deploy

# 第一次：构建镜像 + 拉起 4 个服务
docker compose up -d --build

# 看启动状态
docker compose ps

# 看后端日志（最有信息量）
docker compose logs -f backend
```

正常的启动顺序：
1. mysql 拉起 → 健康检查通过（约 30s）
2. redis 拉起 → 健康检查通过
3. backend 镜像构建（首次约 2-5 分钟） → 启动 → `Tomcat started on port 8080`
4. nginx 拉起 → 监听 80/443

#### 6.1 验证
```bash
# 服务器内部测
curl http://127.0.0.1/api/task/list?city=北京
# 期望：301 跳转到 https

curl -k https://127.0.0.1/api/task/list?city=北京
# 期望：{"code":200,...}

# 外网测（你电脑浏览器打开）
https://api.tanji.example.com/api/task/list?city=北京
```

---

## 7. 微信小程序端配置 + 上传

#### 7.1 微信公众平台后台
登录 https://mp.weixin.qq.com → 你的小程序 → **开发管理 → 开发设置 → 服务器域名**：

| 类型 | 域名 |
|---|---|
| request 合法域名 | `https://api.tanji.example.com` |
| uploadFile 合法域名 | `https://api.tanji.example.com` |
| downloadFile 合法域名 | `https://api.tanji.example.com` |

#### 7.2 改前端 baseURL
打开 `D:\code\tanji-vue\utils\config.js`，把 `yourdomain.com` 替换成你的真实域名：
```js
trial:   'https://api.tanji.example.com/api',
release: 'https://api.tanji.example.com/api'
```

#### 7.3 微信开发者工具上传
1. 打开微信开发者工具（[下载稳定版](https://developers.weixin.qq.com/miniprogram/dev/devtools/download.html)）
2. 导入项目：`D:\code\tanji-vue`，AppID 填你的小程序 AppID
3. 顶部 **"上传"** → 版本号 `1.0.0`，备注 `首次上线` → 确定
4. 浏览器登录公众平台 → 管理 → 版本管理 → 开发版本 → 点 **"选为体验版"**
5. 添加体验成员 → 你自己的微信号 → 在微信里就能扫码体验了

发布正式版：体验通过后回到"版本管理 → 开发版本"点 **"提交审核"** → 等 1-3 天 → 通过后点 **"发布"**。

---

## 8. 没有域名的临时玩法

如果你只想先在自己电脑里玩，**完全不用域名也能跑**：

#### 8.1 改 compose 让 backend 直接对外
编辑 `docker-compose.yml`，给 backend 服务加：
```yaml
  backend:
    ...
    ports:
      - "8080:8080"        # 加这行，直接暴露
```
同时可以暂时把 nginx 整个 service 注释掉。

#### 8.2 跑起来
```bash
docker compose up -d --build
```

#### 8.3 微信开发者工具
- 项目 → 详情 → 本地设置 → **勾选「不校验合法域名、TLS 版本以及 HTTPS 证书」**
- `utils/config.js` 的 `develop` 改为 `http://136.39.68.18:8080/api`
- 工具里就能调通

**但是！** 这个状态下：
- ❌ 你的手机扫码体验**不会通**（除非也勾"不校验"，但只能开发者本人才能勾）
- ❌ 提交审核会被驳回
- ❌ 发布给别人用 → 完全不行

所以这个方案就是给你**临时验证后端能不能跑**，真要上线还是得域名。

---

## 9. 日常运维命令

```bash
cd /opt/tanji-app/tanji-deploy

# 查看所有容器状态
docker compose ps

# 看某个服务日志
docker compose logs -f backend
docker compose logs -f nginx
docker compose logs --tail=200 mysql

# 重启某个服务（不影响其它）
docker compose restart backend

# 全部停 / 全部起
docker compose stop
docker compose start

# 进入数据库
docker compose exec mysql mysql -utanji -p tanji

# 进入 redis
docker compose exec redis redis-cli -a $REDIS_PWD

# 进入后端容器排查
docker compose exec backend sh

# 备份数据库（每天跑一次）
docker compose exec -T mysql mysqldump -uroot -p$MYSQL_ROOT_PWD tanji \
  | gzip > /opt/tanji-app/backup/tanji-$(date +%F).sql.gz
```

---

## 10. 后端代码更新流程

后端改了代码，要重发：
```powershell
# 1. 在你 Windows 本机：把改动后的 D:\code\tanji 同步到服务器
scp -r D:\code\tanji root@136.39.68.18:/opt/tanji-app/

# 2. 服务器上：重建镜像并替换运行中的容器
ssh root@136.39.68.18
cd /opt/tanji-app/tanji-deploy
docker compose up -d --build backend
docker compose logs -f backend
```

整个过程约 1-2 分钟。MySQL/Redis 不会重启，数据安全。

---

## 11. 数据持久化说明

下面这些数据放在 **Docker 命名 volume** 里，容器重建不丢：

| Volume | 内容 |
|---|---|
| `mysql_data` | 数据库全部数据 |
| `redis_data` | Redis 持久化（appendonly） |
| `tanji_uploads` | 用户上传的图片 |
| `tanji_logs` | 后端日志 |

**真正危险的是 `docker compose down -v`**：`-v` 会把 volume 也删掉。日常停机用 `docker compose stop`，删容器用 `docker compose down`（不带 `-v`），别手滑。

备份建议：每天 mysqldump + 把 `tanji_uploads` 打包到外部存储。

---

## 12. 常见问题

#### Q1：`docker compose up` 卡在 backend 拉起，日志里 mysql 连接失败
**原因：** mysql 还在初始化，backend 抢跑。
**做法：** compose 已经配了 healthcheck，会自动等 mysql 就绪。如果还有问题，重跑：
```bash
docker compose restart backend
```

#### Q2：图片上传成功但访问 404
- 看 nginx 容器是不是和 backend 共享了 `tanji_uploads` volume（在 compose.yml 里已经配好）
- 访问 URL 必须是 `https://api.xxx.com/api/files/2026/04/29/uuid.jpg`
- `.env` 里的 `APP_BASE_URL` 必须和小程序后台白名单一致

#### Q3：小程序 request 报错 `不在以下 request 合法域名列表中`
你忘了到微信公众平台配服务器域名。回到 §7.1。

#### Q4：证书过期
acme.sh 默认 60 天自动续签，会自动写入 `nginx/ssl/`，但 nginx 容器需要重载：
```bash
docker compose exec nginx nginx -s reload
```
建议加 cron：每月 1 号自动 reload。

---

## 13. 最终检查清单

部署完成后过一遍：

- [ ] `docker compose ps` 4 个服务都是 `running`，且 mysql/redis 是 `healthy`
- [ ] 浏览器开 `https://api.你的域名/api/task/list?city=北京`，返回 `{"code":200,...}`
- [ ] 浏览器开 `https://api.你的域名/`，显示 `tanji api ok`
- [ ] 微信公众平台已配三类合法域名
- [ ] `utils/config.js` 已替换为真实域名
- [ ] 微信开发者工具上传 → 设为体验版
- [ ] 真机扫码：登录 → 发布任务（图能传） → 接受 → 提交 → 审核通过 → 排行榜出现自己

---

## 你现在要做的事（精简版）

1. **决定要不要域名** — 强烈建议买（¥10-50/年），否则只能开发者工具里玩
2. **服务器装 Docker**（§2，5 分钟）
3. **上传项目目录**（§3）
4. **域名解析 + 申请证书**（§4，10 分钟）
5. **填 `.env`**（§5）
6. **`docker compose up -d --build`**（§6）
7. **微信后台配域名 + 改 `config.js` + 上传小程序**（§7）

任何一步卡壳，把报错和 `docker compose logs` 输出贴回来，我帮你看。
