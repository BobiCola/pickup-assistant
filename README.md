# 取件助手

把散落在短信和应用通知里的取件码整理成一张清单。到驿站时，下拉通知栏就能报取件码；拿到包裹后，点卡片上的「已取件」，剩余件数随之更新。

**[下载最新版 APK](https://github.com/BobiCola/pickup-assistant/releases/latest)** · Android 9 及以上 · 无需账号 · 离线识别

<table>
  <tr>
    <td width="33%"><img src="docs/images/home.png" alt="待取卡片和累计已取件数"></td>
    <td width="33%"><img src="docs/images/paste.png" alt="粘贴多条快递短信"></td>
    <td width="33%"><img src="docs/images/import.png" alt="勾选准备导入的取件码"></td>
  </tr>
  <tr><th>待取清单</th><th>粘贴短信</th><th>确认导入</th></tr>
</table>

## 从第一件包裹开始

- **不想授权**：点「＋ 添加」，填写取件码，快递名称和备注可留空。也可以点「粘贴短信」，多条短信分行粘贴，勾选后导入。
- **接收新消息**：在「设置」里按需开启新短信识别或应用通知识别。两者相互独立。收到的短信不需要在应用前台才能处理。
- **补录历史短信**：选今天、近 7 天、近 30 天，或点起止时间精确到分钟。导入前请取消勾选已经取走的包裹。程序无法仅凭到件短信判断包裹是否已取。
- **取件和纠错**：点卡片，再点「已取件」。误点后可到「已取件」恢复；长按删除则无法撤销，记录也不再计入统计。

<table>
  <tr>
    <td width="33%"><img src="docs/images/dates.png" alt="历史短信扫描范围"></td>
    <td width="33%"><img src="docs/images/wheel.png" alt="日期和时间滚轮"></td>
    <td width="33%"><img src="docs/images/delete.png" alt="删除前确认包裹及取件码"></td>
  </tr>
  <tr><th>历史扫描</th><th>精确选择时间</th><th>删除确认</th></tr>
</table>

## 通知栏取件码

在「设置 → 开启通知栏取件码」中允许发送通知。只发送一条通知，单件时左边是大号取件码、右边是站点，多件时每个取件码下方直接显示站点，未识别出站点时显示快递名称或「未注明站点」。每页最多 3 件，超过 3 件可点「翻页」。展开后按数量调整高度并显示更多站点信息，点通知可查看全部。标记已取、恢复或删除后会更新；全部取完后自动撤下。

<table>
  <tr><th>收起 · 不用长按</th><th>展开 · 查看站点</th></tr>
  <tr>
    <td width="50%"><img src="docs/images/notification-single.png" alt="单件左右排列"><br><img src="docs/images/notification.png" alt="三个取件码横排"><br><img src="docs/images/notification-many.png" alt="七件包裹分页显示"></td>
    <td width="50%"><img src="docs/images/notification-expanded.png" alt="展开后每个取件码下方显示站点"></td>
  </tr>
</table>

这是应用**主动发送**的通知，与**读取其他应用通知**的权限无关。通知默认关闭，开启后会向系统请求在锁屏隐藏内容。解锁后的通知栏会显示明文取件码，已授权的通知读取应用也可能看到，请按需开启。

## 小米背屏

<img src="rear-17pro.png" width="520" alt="小米 17 Pro 背屏，取件卡片避开左侧摄像头区域">

在小米 17 Pro 上验证过 [MiRearScreenSwitcher（MRSS）](https://github.com/AntiOblivionis/MiRearScreenSwitcher) 转屏。先按 MRSS 的说明配置并开启服务，再点「背屏 → 用 MRSS 显示到背屏」。左右滑动可切换包裹。取件助手只向 MRSS 传递应用包名，不直接请求 Shizuku 权限。

背屏是可选功能。其他机型和系统版本未逐一验证，不影响常规取件。以上界面和通知预览使用虚构的取件码及站点，实际布局会随字体、系统和屏幕尺寸变化。

## 权限与隐私

| 用途 | 按需授权 | 不授权时 |
| --- | --- | --- |
| 新短信识别 | 接收短信 | 仍可手动添加和粘贴 |
| 历史扫描 | 读取短信 | 无法读取收件箱 |
| 应用通知识别 | 系统通知使用权 | 不从其他应用通知导入 |
| 通知栏取件码 | 发送通知 | 仍可打开应用查看 |

应用没有申请联网权限。短信、通知由本机规则解析，不保存消息原文；卡片保存取件码、名称、站点或备注、来源、时间、取件状态和标记已取的时间。去重时会在本机保存收件箱记录 ID、时间及消息指纹，删除卡片也会清除对应的去重标识。开启新短信识别后还会记录最近一次接收时间、匹配数量及新增数量，便于排查漏收。

- **通知被收进「更多通知」**：应用使用普通提醒级别。在小米 17 Pro 上，打开「更多通知」，长按取件助手的通知，选「不收纳」并确认。其他系统可从「设置 → 管理取件提醒」检查通知分类。
- **误收外卖**：自动识别会过滤常见外卖应用和取餐、骑手等关键词。规则不能覆盖所有消息，已有误收记录可长按删除。
- **能收到短信但扫描结果为空**：小米手机请检查是否同时允许读取「通知类短信」。
- **新短信没生成卡片**：查看设置里的最近接收时间。没有更新时检查接收短信权限、自启动和省电限制；若已更新但匹配数为零，可手动补录。系统强制停止应用后，请重新打开。

## 同码包裹如何处理

- 手动添加不去重。同一条短信包含多个不同的码时，按码分别记录。
- 扫描过的同一条收件箱记录不会因为包裹已取而重新出现。删除卡片后可重新扫描导入。
- 不同消息在前后 24 小时内（含边界）才会按码、快递名称和站点合并。两边都识别出站点且站点不同，不合并。只知道一边的快递名称时，必须有相同的明确站点才合并。
- 标记已取后，时间晚于取件时间的新消息可以复用原码；能识别为同一条消息的重发仍会跳过。通知应用若既更换消息标识又更改时间，可能被识别为新件。
- 旧版未保存取件时间，升级保留原记录，旧已取件以原到件时间作为判断边界。旧版漏收的包裹请用历史扫描补录。

## 去重回归测试

使用 JDK 17 和 SQLite JDBC（已验证 3.43.0.0），将环境变量 `SQLITE_JDBC` 指向本机的驱动 JAR。测试只使用模拟消息和内存数据库。

```sh
javac -encoding UTF-8 -d build/check src/main/java/cn/mu/pickup/{Parse,Dedup}.java tests/{ParserTest,DedupTest}.java
java -cp build/check cn.mu.pickup.ParserTest
java -cp "build/check:$SQLITE_JDBC" cn.mu.pickup.DedupTest
```

## 从源码构建

使用 JDK 17 或更高的兼容 JDK，安装 Android SDK Platform 36.1，设置 `ANDROID_HOME`。本工程根目录即 Android 应用模块。

```sh
./gradlew assembleDebug
```

调试包生成在 `build/outputs/apk/debug/`。另可运行 `./gradlew assembleLocalApk` 生成关闭调试的本机签名包。自行构建的签名与发布包通常不同，不能直接覆盖安装。卸载前请留意本地记录会被移除。

第三方组件及许可证见 [THIRD_PARTY.md](THIRD_PARTY.md)。
