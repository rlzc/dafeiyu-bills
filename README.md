# 大肥鱼账单（DaFeiYu Bills）

Android 个人工具：在手机 / 平板上查看和管理 **OpenCode Go** 与 **DeepSeek** 控制台的数据（额度、余额、用量、模型、公告），少跑官网。

## 特性

- **双外观风格**：iOS 风格（Apple HIG + Liquid Glass 玻璃控件）与 Miuix 风格（HyperOS / Miuix 组件库），亮色 / 深色 / 跟随系统可切换。
- **OpenCode Go**：5 小时 / 本周 / 本月三档额度、重置倒计时、余额、本期消费、用量趋势、模型消耗、模型列表与价格、公告。
- **DeepSeek**：余额、充值余额、累计消费、近 30 天 / 近 7 天用量趋势、模型用量、公告。
- **账单明细**：汇总两个平台的充值、订阅、退款、额度流水、赠金与发票 / 收据记录，支持平台筛选并按时间倒序显示。
- **控制台操作**：OpenCode 自动充值开关、触发余额与充值金额设置（需输入确认）；DeepSeek API Key 查看、创建（密钥只显示一次）、重命名与删除（需输入 Key 名称确认）。
- **公告中文**：英文公告自动翻译为中文，可查看原文。
- **后台检查与提醒**：低余额、低额度、登录失效、额度重置、用量突增提醒；间隔支持 1 / 3 / 6 / 12 小时与自定义（60–1440 分钟），联网且电量不低时才执行。
- **ColorOS 流体云即时提醒**：提醒触发时先弹悬浮横幅，再收进流体云胶囊，约 1 分钟后自动消失，不常驻。
- **账号与安全**：OpenCode（GitHub 授权）与 DeepSeek（手机号验证码）登录；应用锁（系统生物识别）；加密备份与恢复（PBKDF2 + AES-256-GCM）。
- **自适应**：手机 / 平板 / 折叠屏，适配不同 DPI 与底部手势横条。
- **GitHub 应用内更新**：直接检查本仓库的 GitHub Releases，在应用内下载并安装新版 APK。

## 下载与更新

- 前往 Releases 页面下载最新 APK；Release 资源文件名格式为 `dafeiyu-bills-v<版本号>.apk`。
- 安装后在「我的 → GitHub 应用内更新」可检查、下载并安装新版（公开仓库，无需 Token）。

## 构建

环境：JDK 21、Android SDK（compileSdk 37 / build-tools 37.0.0）。

```powershell
.\gradlew.bat :app:assembleDebug
```

产物：`app\build\outputs\apk\debug\app-debug.apk`。

## 说明

- 本项目为个人学习 / 自用工具，与 OpenCode、DeepSeek 官方无关。
- 仓库中不包含任何账号 Cookie、Token 或个人信息；登录会话只保存在设备本机（应用私有存储），备份文件使用独立密码本地加密。
- 数据来自 OpenCode Console 与 DeepSeek 平台的网页接口，接口变动可能导致部分数据暂时不可用。
