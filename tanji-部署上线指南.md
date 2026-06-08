# 探迹 TanJi 部署上线指南

> 服务器 IP：`136.39.68.18`
> 后端：D:\code\tanji（Spring Boot 3.2 + JDK 21）
> 前端：D:\code\tanji-vue（微信原生小程序）

本文档分两部分：
- **A. 后端上传到服务器**（域名 → 环境 → 数据库 → JAR → Nginx → systemd）
- **B. 小程序上传到微信**（开发者工具 → 上传 → 提交审核 → 发布）

⚠️ **关键前置：微信小程序"服务器域名"白名单只接受 https 域名，不接受 IP**。所以必须先做完域名 + HTTPS 那几步，否则小程序连不上后端。

---

## A. 后端部署到 136.39.68.18

### A.0 你需要先准备

| 项 | 说明 | 哪里获取 |
|---|---|---|
| 域名 | 一个 .com/.cn/.cn 域名 | 阿里云、腾讯云、Namesilo 等，约 ¥55-80/年 |
| ICP 备案 | 中国大陆服务器跑公网必须备案 | 腾讯云/阿里云控制台，10-20 工作日 |
| SSL 证书 | https 用，免费 | Let's Encrypt（acme.sh） 或 云厂商免费版 |
| 服务器登录 | SSH 用户名 + 密码 / 私钥 | 你买服务器时设置的 |
| 微信小程序 AppID + AppSecret | 登录用 | 微信公众平台 → 开发管理 → 开发设置 |

> 假设你买到了域名 `tanji.example.com`（替换成你自己的），下面所有命令以这个为例。

---

### A.1 安装基础环境（在服务器上）

SSH 登录服务器：
```bash
ssh root@136.39.68.18
```

#### A.1.1 JDK 21
```bash
# Ubuntu/Debian
apt update && apt install -y openjdk-21-jdk
# 验证
java -version    # 应显示 openjdk version "21.x"
```

#### A.1.2 MySQL 8
```bash
apt install -y mysql-server
mysql_secure_installation     # 一路 y，设置一个强密码

# 进入 mysql 命令行
mysql -uroot -p
```
在 mysql 中执行：
```sql
CREATE DATABASE tanji DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'tanji'@'127.0.0.1' IDENTIFIED BY '把这里替换成强密码';
GRANT ALL PRIVILEGES ON tanji.* TO 'tanji'@'127.0.0.1';
FLUSH PRIVILEGES;
EXIT;
```
导入建表脚本（先把 `D:\code\tanji\src\main\resources\sql\schema.sql` 上传到服务器，比如用 scp）：
```bash
# 在你本机 PowerShell：
scp D:\code\tanji\src\main\resources\sql\schema.sql root@136.39.68.18:/root/

# 服务器上：
mysql -utanji -p tanji < /root/schema.sql
```

#### A.1.3 Redis 7
```bash
apt install -y redis-server
# 修改 /etc/redis/redis.conf：
#   bind 127.0.0.1
#   requirepass 把这里替换成强密码
systemctl restart redis-server
systemctl enable redis-server
```

#### A.1.4 Nginx
```bash
apt install -y nginx
systemctl enable nginx
```

#### A.1.5 防火墙
```bash
# 只对外开 80、443、22；MySQL/Redis/Boot 都只开本机回环
ufw allow 22/tcp
ufw allow 80/tcp
ufw allow 443/tcp
ufw enable
```

---

### A.2 域名 + HTTPS

#### A.2.1 域名解析
登录你的域名服务商控制台，加一条 A 记录：
```
主机记录: api    （或 @，看你想用 api.example.com 还是裸域）
记录类型: A
记录值:   136.39.68.18
TTL:      600
```
等几分钟生效，本机测试：
```bash
ping api.tanji.example.com   # 应回 136.39.68.18
```

#### A.2.2 申请 SSL 证书（acme.sh）
```bash
curl https://get.acme.sh | sh -s email=你的邮箱
source ~/.bashrc

# 用 webroot 模式（先建一个临时 nginx 配置占位）
mkdir -p /var/www/acme
cat >/etc/nginx/conf.d/00-acme.conf <<'EOF'
server {
    listen 80;
    server_name api.tanji.example.com;
    location /.well-known/acme-challenge/ {
        root /var/www/acme;
    }
    location / { return 200 "ok"; }
}
EOF
nginx -t && systemctl reload nginx

~/.acme.sh/acme.sh --issue -d api.tanji.example.com --webroot /var/www/acme

# 安装证书到固定目录
mkdir -p /etc/nginx/ssl
~/.acme.sh/acme.sh --install-cert -d api.tanji.example.com \
  --key-file       /etc/nginx/ssl/api.key \
  --fullchain-file /etc/nginx/ssl/api.crt \
  --reloadcmd      "systemctl reload nginx"
```

> 如果你用云厂商提供的免费证书也可以，下载 `.crt` 和 `.key` 放到 `/etc/nginx/ssl/` 即可。

---

### A.3 上传后端代码 + 打包

#### A.3.1 本机打包（Windows 上）
```powershell
cd D:\code\tanji
.\mvnw.cmd clean package -DskipTests
# 产出：D:\code\tanji\target\tanji-server-1.0.0.jar
```

#### A.3.2 上传到服务器
```powershell
# 创建目录
ssh root@136.39.68.18 "mkdir -p /opt/tanji /var/tanji/tanji-uploads /var/log/tanji"

# 上传 jar
scp D:\code\tanji\target\tanji-server-1.0.0.jar root@136.39.68.18:/opt/tanji/tanji.jar
```

> 以后每次更新只需重打 jar、scp 覆盖、`systemctl restart tanji` 即可。

---

### A.4 systemd 服务

服务器上创建 `/etc/systemd/system/tanji.service`：
```ini
[Unit]
Description=TanJi Backend
After=network.target mysql.service redis-server.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/tanji
ExecStart=/usr/bin/java -Xms512m -Xmx1024m -jar /opt/tanji/tanji.jar --spring.profiles.active=prod
Restart=always
RestartSec=5

# ====== 把敏感配置以环境变量注入 ======
Environment="DB_URL=jdbc:mysql://127.0.0.1:3306/tanji?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"
Environment="DB_USER=tanji"
Environment="DB_PWD=你刚刚为 mysql tanji 用户设的密码"
Environment="REDIS_HOST=127.0.0.1"
Environment="REDIS_PORT=6379"
Environment="REDIS_PWD=你刚刚为 redis 设的密码"
Environment="WX_APPID=wx80fee265d9ba8419"
Environment="WX_SECRET=你的小程序 AppSecret"
Environment="JWT_SECRET=随机生成一段64位以上的字符串放这里"
Environment="APP_BASE_URL=https://api.tanji.example.com"
Environment="UPLOAD_PATH=/var/tanji/tanji-uploads/"
Environment="LOG_FILE=/var/log/tanji/tanji.log"

[Install]
WantedBy=multi-user.target
```

启用并启动：
```bash
systemctl daemon-reload
systemctl enable tanji
systemctl start tanji

# 看启动日志
journalctl -u tanji -f
# 看应用日志
tail -f /var/log/tanji/tanji.log
```

✅ 看到 `Tomcat started on port 8080` 就成功了。

---

### A.5 Nginx 反代

替换之前那个临时配置 `/etc/nginx/conf.d/00-acme.conf` 为完整版：
```nginx
# /etc/nginx/conf.d/tanji.conf
server {
    listen 80;
    server_name api.tanji.example.com;
    # ACME 续签留通道
    location /.well-known/acme-challenge/ { root /var/www/acme; }
    # 其他全部 301 到 https
    location / { return 301 https://$host$request_uri; }
}

server {
    listen 443 ssl http2;
    server_name api.tanji.example.com;

    ssl_certificate     /etc/nginx/ssl/api.crt;
    ssl_certificate_key /etc/nginx/ssl/api.key;
    ssl_protocols       TLSv1.2 TLSv1.3;
    ssl_ciphers         HIGH:!aNULL:!MD5;

    client_max_body_size 12m;        # 与后端 10MB 上传保持余量

    # 业务接口反代
    location /api/ {
        proxy_pass         http://127.0.0.1:8080;
        proxy_set_header   Host $host;
        proxy_set_header   X-Real-IP $remote_addr;
        proxy_set_header   X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto https;
        proxy_read_timeout 60s;
    }

    # 静态图片：直接由 nginx 服务，不必再走 Boot
    location /api/files/ {
        alias /var/tanji/tanji-uploads/;
        expires 7d;
        add_header Cache-Control "public";
    }
}
```

```bash
# 删除/重命名临时配置
rm /etc/nginx/conf.d/00-acme.conf
nginx -t && systemctl reload nginx
```

#### A.5.1 验证
本机浏览器访问：
```
https://api.tanji.example.com/api/task/list?city=北京
```
应返回 `{"code":200,...}`。

---

### A.6 微信小程序后台配置

登录 [微信公众平台](https://mp.weixin.qq.com/) → 你的小程序 → **开发 → 开发管理 → 开发设置**：

1. **服务器域名**（重点）：
   - request 合法域名：`https://api.tanji.example.com`
   - uploadFile 合法域名：`https://api.tanji.example.com`
   - downloadFile 合法域名：`https://api.tanji.example.com`

2. **业务域名**（可选）：用于 web-view 跳转，现在用不到。

3. 这些配置每月只能改 5 次，慎重。

---

## B. 小程序代码上传到微信

> 你说"我已经有小程序了"——意思是你已经在微信公众平台注册过一个小程序、拿到了 AppID。下面是把代码上传上去的流程。

### B.1 工具准备
1. 下载安装 [微信开发者工具](https://developers.weixin.qq.com/miniprogram/dev/devtools/download.html)（稳定版即可）。
2. 用扫码登录开发者工具（用注册小程序的微信号）。

### B.2 改 baseURL 为线上域名

打开 `D:\code\tanji-vue\utils\config.js`，把里面的 `yourdomain.com` 替换为你的真实域名：
```js
const ENV_MAP = {
  develop: 'http://192.168.1.8:8080/api',          // 本地开发不用动
  trial:   'https://api.tanji.example.com/api',    // 改成你的真实域名
  release: 'https://api.tanji.example.com/api'     // 改成你的真实域名
}
```
> 注意：`develop` 那行的 `192.168.1.8:8080` 仍然是你**本机电脑的局域网 IP**，方便真机调试连本机。如果你只用模拟器调试，可以保留 localhost 也行。

### B.3 在开发者工具里打开项目
1. 启动微信开发者工具。
2. 顶部"项目" → "导入项目"。
3. 项目目录选 `D:\code\tanji-vue`。
4. AppID 填你的小程序 AppID（应该和后端 `WX_APPID` 一致）。
5. 项目名称随便。

### B.4 本地真机预览（可选但建议）
- 切换"开发版"。
- 顶部菜单"预览"→ 弹出二维码 → 手机微信扫码体验。
- 真机调试时小程序会用 `develop` 那条 baseURL。
- 如果只用工具内的模拟器：直接在工具左侧操作即可。

### B.5 上传代码到微信
1. 微信开发者工具顶部菜单 → **"上传"** 按钮（云朵向上箭头图标）。
2. 弹窗填写：
   - **版本号**：例如 `1.0.0`，每次上传必须比上一次大（递增）。
   - **项目备注**：例如 `首次上线 - 一期 a 完成`。
3. 点确定，等待上传完成（一般几秒~1 分钟）。
4. 上传成功后会提示"开发版已上传"。

### B.6 设置体验版（让自己和测试人员先试）
1. 浏览器登录 [微信公众平台](https://mp.weixin.qq.com/) → 进你的小程序。
2. 左侧 **"管理 → 版本管理"**。
3. 在 **"开发版本"** tab 下找到刚刚上传的版本，点 **"选为体验版"**。
4. 体验版会用 `trial` 那条 baseURL（即生产域名）。
5. 添加体验成员：**"管理 → 成员管理 → 体验成员"**（最多 90 个微信号）。
6. 体验成员就可以在微信"我 → 设置 → 关于微信 → 体验"里扫码或在小程序搜索栏看到。

### B.7 提交审核 → 发布正式版
1. **"管理 → 版本管理 → 开发版本"** tab。
2. 点上传的那个版本右侧 **"提交审核"**。
3. 第一次提交需要填：
   - 服务类目（按你的实际业务选；探迹这种 LBS+UGC 一般落在 "工具/效率" 或 "出行 → 周边推荐"）
   - 标签
   - 介绍
   - 隐私协议（必须，详见下文 B.8）
4. 提交后微信审核 1~3 天。审核通过后会进入"审核版本"。
5. 在 **"审核版本"** 点 **"发布"** → 正式上线。
6. 发布后任何微信用户都能搜到、扫码进入。

### B.8 隐私协议（必做，否则审核驳回）
微信现在强制要求小程序有隐私协议：
1. 微信公众平台 → **设置 → 服务内容声明 → 用户隐私保护指引**。
2. 按模板填写：会用到的权限（位置 / 相册 / 摄像头 / 微信用户信息 = 头像昵称）。
3. 同时在小程序内首次启动时弹出隐私协议同意弹窗。

---

## C. 上线后冒烟测试清单

按这个顺序点一遍，全过就算上线成功：

- [ ] 微信扫体验版二维码进入小程序
- [ ] 进入后看到任务广场（无任务也算成功，关键是不报"网络异常"）
- [ ] 点登录 → 授权头像昵称 → 跳到广场（说明登录链路通）
- [ ] 切换到"我的"tab，能看到你的昵称、积分 0、等级"新手"
- [ ] 切换到"排行榜"tab，能正常加载（即使列表空）；点城市切换能弹出列表
- [ ] 发布一个任务（图片能上传成功 = 文件链路通）
- [ ] 用另一个体验成员的微信扫码登录 → 接受任务 → 提交照片
- [ ] 你这边切到"我的任务 → 已发布 → 审核提交"按钮 → 看到提交 → 点通过
- [ ] 对方"我的"页面积分变化、排行榜出现自己

任何一步报错就先看 `journalctl -u tanji -n 200` 和 `tail -200 /var/log/tanji/tanji.log`。

---

## D. 常用运维命令速查

```bash
# 看后端状态
systemctl status tanji
# 看日志
journalctl -u tanji -f
tail -f /var/log/tanji/tanji.log

# 重启后端（更新 jar 后）
systemctl restart tanji

# 看 nginx 错误日志
tail -f /var/log/nginx/error.log

# 备份数据库
mysqldump -utanji -p tanji > /root/backup/tanji-$(date +%F).sql

# 看 redis 排行榜键
redis-cli -a 你的密码 KEYS 'rank:*'
```

---

## E. 还需要你做的几件事（在我编码完成的基础上）

1. ✏️ **替换 `tanji.example.com` 为你的真实域名**
   - `application-prod.yaml` 的 `APP_BASE_URL` 是通过环境变量注入，所以只改 systemd unit 的 `Environment="APP_BASE_URL=..."`
   - 前端 `utils/config.js` 的 `trial` / `release` 两行
   - Nginx 配置文件的 `server_name` 和 `ssl_certificate*` 路径
2. 🔑 **替换所有占位密码**
   - MySQL `tanji` 用户密码
   - Redis 密码
   - JWT_SECRET（生成方法：`openssl rand -base64 64`）
3. 📋 **微信公众平台**
   - 配置服务器域名（A.6）
   - 提交隐私协议
   - 添加体验成员
4. 🧪 **冒烟测试**（上面 C 节）

完成这些之后，整个流程就跑通了。

---

> 有任何一步报错卡住，把报错信息（最好附 `journalctl -u tanji -n 100` 或 `nginx -t` 的输出）贴回来，我帮你诊断。
