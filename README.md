# 云屿音乐 · CloudIsle Music

一个完全独立运行的网易云音乐 Android 车机 / 平板客户端。加密、扫码登录、Cookie、歌曲地址解析全部在 App 内完成，不需要电脑、NAS、局域网或本地 API 服务。

> 非官方客户端，仅用于个人学习与自用。请遵守网易云音乐用户协议与当地著作权法律，不要用于传播版权内容、商业用途或绕过会员/付费限制。

![云屿音乐](docs/logo-options/A-refined.png)

## 功能

- 仅扫码登录，Cookie 保存在 App 私有 DataStore
- 首页每日推荐、推荐歌单、个人歌单
- 单曲 / 歌单搜索
- 歌手页与多歌手选择
- 完整播放队列、后台播放、通知栏 / 蓝牙媒体控制
- 超长歌单分批加载
- 歌词、翻译、音译、逐字高亮、沉浸式歌词
- 音质选择：最高 / 最低 / 超清母带 / 沉浸环绕声 / 高清环绕声 / Hi-Res / 无损 / 极高 / 较高 / 标准
- 当前歌曲整曲缓存，并按设置预缓存后续歌曲
- 预缓存同时缓存封面与歌词
- 缓存任务面板显示大小、速度、进度
- 播放结束 1 分钟后清理该歌曲缓存
- 沉浸式低频律动
- 横屏 / 竖屏自适应布局

## 系统要求

- Android 8.0（API 26）及以上
- 推荐横屏 1280×720 或更高
- 不需要 Google 服务

## 安装

从 GitHub Releases 下载 APK，在车机或平板上允许安装未知来源应用后安装。

也可以使用 adb：

```bash
adb install -r cloudisle-pad-release.apk
```

## 从源码构建

要求 JDK 17、Android SDK 35、Gradle 8.9。

```bash
./gradlew assembleRelease
```

输出：

```text
app/build/outputs/apk/release/app-release.apk
```

说明：GitHub Actions 使用仓库 Secrets 中的固定签名证书构建，后续版本可直接覆盖安装。

## 技术栈

- Kotlin + Jetpack Compose Material3
- Media3 ExoPlayer / MediaSessionService
- OkHttp、kotlinx.serialization、DataStore
- Coil 图片缓存
- ZXing 二维码

## 实现说明

- `weapi`：AES-CBC 两次 + 1024 位 RSA NoPadding
- `eapi`：AES-ECB + MD5 签名
- 播放 URI 使用 `cloudisle://track/{songId}`，实际播放时由 `ResolvingDataSource` 换取临时地址
- 音频缓存使用 Media3 `SimpleCache` + LRU，按歌曲清理
- 扫码通过网易云二维码接口完成，账号密码不会进入本项目代码

## 更新日志

### 1.8.12
- 播放页封面使用 1080px 高清封面，修复横屏退出沉浸式后封面发糊
- 接入网易云 clientlog 播放上报：startplay + 实际播放满阈值后的 play
- 接入账号最近播放与听歌记录同步（需联网并使用账号 Cookie）
- 修复 192kHz FLAC 的 Playback stuck buffering 恢复判断，连续失败自动降级
- 增加无网络登录提示、重试连接与取消登录


### 1.8.10
- 高亮行放大效果可调，最低 0% 只高亮不放大
- 沉浸式律动改为 5 个频段、多个随机漂移的柔光区域
- 封面提取多组主色，分别对应不同频段
- 新增扩散范围调节，和律动增益放在同一设置面板
- 偏好文件自动备份，损坏时自动恢复

### 1.8.4
- 固定 GitHub Release 签名证书，后续版本可直接覆盖安装
- 继续保留 v1 + v2 双签名

### 1.8.3
- APK 改为 v1 + v2 双签名，修复部分车机安装时报“解析软件包时出现问题”

### 1.8.2
- 歌词字号范围扩至 60%–320%
- 修复切换页面后歌曲信息与当前播放不一致
- 新增「启动自动进入播放页」
- 播放页新增低频律动增益调节
- 待播歌曲改为当前歌曲播放 10 秒后才预缓存
- 修复律动增益滑块拖动闪烁

## 已知限制

- 非官方客户端，接口来自社区逆向成果；网易云风控或加密变化时可能需要更新
- 不支持 MV、云盘、动态、签到、一起听
- 游客模式不能同步歌单或获得会员音质
- 192kHz 等高解析音频能否播放取决于设备解码器；失败时会尝试恢复，仍失败则降级音质
- Cookie 保存在 App 私有目录，未额外加密

## 合规

本项目不包含任何音乐内容，不提供版权内容下载，也不绕过会员权益。所有播放地址均由网易云接口按当前账号权限返回。
