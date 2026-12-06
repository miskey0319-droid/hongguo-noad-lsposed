# 红果去广告 · LSPosed 模块

给**红果免费短剧**和**红果免费漫剧**去掉播放链路里的广告位。

- 目标包：`com.phoenix.read`（红果免费短剧）、`com.kylin.read`（红果免费漫剧，同一套代码）
- 适配版本：7.4.x（实测 7.4.2.32 / 7.4.3.32）
- 当前版本：**v3.2**
- 作者：**小满 & miskey0319**

> 下载：见 [Releases](../../releases) 里的 `hongguo-noad-v3.2.apk`

---

## 它做什么

不碰广告 SDK，只把红果自家业务层的「广告决策 / 免广告权益」层做重定向：所有判定函数
在 `beforeHookedMethod` 里直接改写返回值，让业务层认为「这里没有广告 / 用户已免广告」。

| 通道 | 拦截内容 | 说明 |
|---|---|---|
| `adfree` | 免广告权益（`PrivilegeManager` 等 12 处） | 把 `hasNoAd*` / `isNoAd` / `isForeverNoAd` 全部强制为 true |
| `midroll` | 短剧中插、贴片、漫画贴片 | `StoryAdController`、`MotionComicPatchAdImpl`、`PatchExperimentImpl` |
| `splash` | 开屏广告 | `OpeningScreenADActivity` 的 4 个 show 方法空转 |
| `pause` | 暂停广告 | `SeriesPauseAdImpl` |
| `banner` | 横幅 / 阅读器 banner | `BannerAdConfigUtil`、`ReaderBannerRequestManager` 等 12 处 |
| `readflow` | 阅读流广告（小说 / 漫画） | `needReadFlowAdLine` 等 |
| `audio` | 听书贴片 | `AudioAdManager` 6 处 |
| `topview` | 品牌 TopView / 首刷 | `checkCanShowTopView*` |
| `inspire` | 激励视频入口（看广告得金币） | **默认关闭**，会动到收益链路 |
| `hard` | 深度兜底：混淆后的展示判定器 | 跨版本可能失效，默认开 |

所有 hook 都是 `findClassIfExists` + `try/catch`：类不存在、方法改名都只是跳过，不会让红果崩溃。

### 关于 hook API

LSPosed 2.1.0 把 legacy API 重写进了随机包名 dex，直接调
`XposedHelpers.hookAllMethods` 可能抛 `NoSuchMethodError`。所以模块内部走反射，
按 `XposedHelpers.hookAllMethods` → `XposedBridge.hookAllMethods` → `XposedBridge.hookMethod`
三级降级，哪条通就用哪条，结果打在日志第一行。

---

## 安装

1. 手机需要 **root + LSPosed**（Magisk / KernelSU 都行）。
   ⚠️ **不要用 LSPatch 重打包红果**：它有 `libttmverify` / `libvcnverify` 签名校验，改包直接打不开。
2. 安装 `hongguo-noad-v3.2.apk`。
3. LSPosed 管理器 → 模块 → 启用「红果去广告」。
4. 作用域勾选 **红果免费短剧** 和 **红果免费漫剧**（模块自带 `xposed_scope`，正常会自动勾上）。
5. 强制停止红果，重新打开。桌面上有个「红果去广告 @miskey0319」图标，点开是开关页。

### 设置页

| 开关 | 默认 |
|---|---|
| ① 伪造免广告权益（总闸） | 开 |
| ② 短剧中插 / 贴片 | 开 |
| ③ 开屏 | 开 |
| ④ 暂停 | 开 |
| ⑤ 横幅 / 阅读器 banner | 开 |
| ⑥ 阅读流（小说 / 漫画） | 开 |
| ⑦ 听书贴片 | 开 |
| ⑧ 品牌 TopView / 首刷 | 开 |
| ⑨ 隐藏激励视频入口 | 关 |
| ⑩ 深度兜底（展示判定器） | 开 |

改完要**重新打开红果**才生效（`XSharedPreferences` 是进程启动时读的）。

---

## 日志

LSPosed 日志里搜 `[红果去广告]`，同时会落盘到：

```
/sdcard/Android/data/<红果包名>/files/hgnoad.log
```

启动时第一行会打印 `v3.2 hook 生效 N / 类缺失 M / 失败 K / 通道 xxx`，
以及可用 hook API 的反射签名 dump。排查问题先看这一行。

---

## 构建

### Android Studio

直接用 Android Studio 打开本目录，Gradle Sync 后 `Build → Build APK`，
产物 `app/build/outputs/apk/debug/app-debug.apk`。Xposed API 走 mavenCentral 自动下载。

### 手机 Termux（无 Gradle）

`tools/build_phone.sh` 是纯命令行构建（javac + d8 + aapt2 + uber-apk-signer），
仓库内自带 `tools/xposed-stub/`（编译期用的 xposed API 桩，签名与真 API 一致），
只需要外部提供 `android.jar`、`r8.jar`、`uber-apk-signer`：

```bash
export TOOLS=/sdcard/Download/hgmod-build          # 放了 android.jar / r8.jar
export SIGNER=/path/to/uber-apk-signer-1.3.0.jar
bash tools/build_phone.sh
# 产物 out/*-debugSigned.apk
```

---

## 已知限制

- 只覆盖**播放链路**的广告位；信息流里的商品卡、开屏以外的运营弹窗不在范围内。
- `hard` 通道 hook 的是混淆后的类名（`d03.a` / `Qg6g6.Q9G6`），红果一升级就会换名字，
  失效属正常，关掉它不影响其它通道。
- `adfree` 是伪造本地权益，服务端下发的会员状态不会变；如果某天出现「权益校验失败」的提示，先关掉①。
- 该 App 带 MetaSec 风控 + Npth 运行时监控 + ART hook 检测。**别在正式场景跑 Frida**；
  环境隔离建议 Zygisk + Shamiko，在 LSPosed 里对红果开「隐藏」。

---

## 免责

仅供学习与个人使用，请勿用于商业用途。使用本模块产生的任何后果由使用者自行承担。
如果喜欢红果的内容，请支持正版会员。

联系：Telegram [@miskey0319](https://t.me/miskey0319) · miskey0319@gmail.com
