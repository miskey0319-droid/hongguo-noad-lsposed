# 更新记录

## v3.2 (2026-11-16)

- 重写为「规则表 + 按通道分组」的结构，`RULES` 一行一条 hook，好扩展也好关。
- 目标从单一 `com.dragon.read` 扩到 **`com.phoenix.read` + `com.kylin.read`**（短剧 / 漫剧两个包）。
- 新增通道：`adfree`（免广告权益，12 处）、`banner`、`readflow`、`audio`、`topview`、`hard`。
- 新增 10 项设置页开关（`XSharedPreferences`），默认值按风险分级。
- hook API 改走反射三级降级，兼容 LSPosed 2.1.0 被重写进随机包名 dex 的 legacy API。
- 启动日志新增命中统计与 API dump，日志落盘 `Android/data/<包名>/files/hgnoad.log`。

## v3.1 (2026-11-16)

- 精简版：只保留中插 / 开屏 / 暂停 / 剧尾 / 全局免广告 5 个通道，无设置页。

## v3.0 / v1.0 (2026-10-27)

- 首个版本：`com.dragon.read` 中插、开屏、暂停、剧尾倒计时；带设置页版本同批发布。
