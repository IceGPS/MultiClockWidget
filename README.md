# Multi Clock

A small Android home-screen widget that shows two or four city clocks. The first clock always follows the phone’s current time zone. The others are cities you pick. Built for a Xiaomi MIX Fold 4 on HyperOS / 澎湃 OS first, and it is a normal Android app widget everywhere else.

There is no network, no ads, no analytics, and no account. The only optional permission is notifications, and only if you turn on the lock-screen notification.

## Screenshots

Taken on an Android 17 emulator (Pixel launcher). The phone zone is Asia/Shanghai, so New York and London are still on the previous day.

Light, 2 clocks:

![Two clocks, light](docs/screenshots/widget-2-light.png)

Light, 4 clocks:

![Four clocks, light](docs/screenshots/widget-4-light.png)

Dark, 2 clocks:

![Two clocks, dark](docs/screenshots/widget-2-dark.png)

Dark, 4 clocks:

![Four clocks, dark](docs/screenshots/widget-4-dark.png)

Simplified Chinese (`zh-Hans-CN`): city names and the weekday/date come from the system locale.

![Two clocks, Chinese](docs/screenshots/widget-2-zh.png)

## What the widget does

- Default is **2 clocks**. In the app, switch to **4**. Every placed widget updates immediately.
- Default is **24-hour**. You can switch to **12-hour**. This is the app’s choice, not the system’s 12/24 setting.
- **Show seconds** is off by default. Turning it on makes each `TextClock` use `HH:mm:ss` (or `h:mm:ss` with the 12-hour marker). The launcher ticks the seconds. The time type gets smaller only while seconds are on, so a four-clock cell still fits; turning seconds off restores the previous sizes.
- **Timer tools** are on by default. Four faint corner buttons add a stopwatch (no laps), a countdown, and a pomodoro on the last clock only. Clock 1 stays on the phone’s time zone. One timer is shared by every widget. See `RELEASE_NOTES_v0.1.7.md` for alerts, permissions, and the HyperOS switches.
- Each cell is the city in small type, the time `HH:mm` in large type, then the weekday and date in small type.
- **Language** defaults to **Follow system**, which uses the phone’s language. You can choose **English** or **简体中文** (the only languages with string resources; each is listed in its own name). Switching among those three redraws every widget immediately, including back to the phone language. The same choice is registered with Android’s per-app language settings.
- **Weekday & month format** defaults to **Abbreviated** (`Thu, Dec 3`, `12月3日 周四`). **Full** uses the longer names (`Thursday, December 3`, `12月3日 星期四`). A long full line stays on one line and ellipsizes; the type sizes do not change.
- Colors follow light/dark. On Android 12 and newer they use the system dynamic colors (Material You).
- Clock 1 does not store a zone. Its `TextClock` has no time zone set, so it tracks the system zone inside the launcher even if this app’s process is frozen. The label is the zone’s city name (for example 上海 for `Asia/Shanghai`).
- Clocks 2–4 are chosen from a searchable list of IANA zones. Names come from ICU exemplar cities in the current language, and search also matches the English city and the zone id.

The time is a `TextClock`, so `HH:mm` ticks once a minute inside the launcher. The weekday and date are plain text formatted in this app, in the language you chose and in that city’s time zone. A `TextClock` date pattern would be formatted by the launcher’s locale, which ignored the in-app language. `updatePeriodMillis` is 0. A few seconds after the earliest next local midnight among the cities on the widget, an alarm redraws every widget and schedules the following midnight. Changing the language or the date format redraws them immediately, as do time, time-zone, locale, and date broadcasts, boot, and app update.

Two clocks sit side by side. Four clocks are a 2×2 grid. If you squeeze the widget very narrow and tall, the cells stack vertically so a short cover-screen span can still be read. Drag the edges to resize. For four clocks, a taller widget (about 4×4) is more comfortable; a wide 4×2 still fits, with smaller type.

Tap the widget, or the app icon, to open settings. On Android 12 and newer the widget is also reconfigurable from the launcher. Settings are stored in `SharedPreferences` and applied to every instance.

## Install on a Xiaomi / HyperOS phone

The debug APK is signed with the Android debug key. That is enough to install it; it is not a Play Store build.

1. Copy `app/build/outputs/apk/debug/app-debug.apk` onto the phone (USB, nearby share, or a download). A built copy from this environment is also attached as `MultiClockWidget-debug.apk`.
2. Allow the installer. On HyperOS: **设置 → 隐私保护 → 特殊权限 → 安装未知应用**, then enable it for the Files app or the browser you used. The installer may run a security scan; choose **继续安装**.
3. Open the app once if you want to change cities before adding the widget. Defaults are New York, London, and Tokyo for clocks 2–4. Clock 1 is always this phone.
4. Add the widget on the **inner screen**: pinch the home screen with two fingers (or long-press an empty area) → **小部件** → search **安卓小部件** / **Android widgets** → **世界时钟** / **World clocks** → drag it onto the home screen. You can also use **添加到桌面** inside the app when the launcher allows pinning.
5. Drag the edges to resize. Tap the widget to change the number of clocks, the hour format, the language, the weekday and month format, or the cities.

You do not need to turn off battery optimization. The clock digits tick in the launcher via `TextClock`, so HyperOS freezing this app does not stop the time. The weekday line is drawn by the app, so it changes when the midnight alarm runs or when you open the app. The time on clock 1 is still the system time even if the app is frozen.

## Inner screen, cover screen, lock screen

This is the honest status. It was checked against Xiaomi’s HyperOS widget docs and against how Android widgets actually work. It was **not** run on a physical MIX Fold 4.

### Inner (main) screen — this is the supported place

HyperOS home screen widgets are Android app widgets. Xiaomi’s own “小米小部件” catalog is a separate, reviewed program (their docs require a `:widgetProvider` process, a `miuiWidget` flag, and store review). This app does **not** pretend to be one of those. You add it from the **Android widgets** entry in the widget picker, which is the path Xiaomi documents for normal app widgets. Once it is on the home screen it stays there. That is priority 1, and it is what the widget is built for.

Long-press → edit is wired with the standard `android:configure` activity and, where HyperOS reads it, `miuiEditUri`. Tap the widget in any case.

### Cover / outer screen — same launcher, not a special API

The MIX Fold 4 outer display is a full 6.56-inch 1080p screen running the same HyperOS launcher (`com.miui.home`), not a tiny Flip-style cover UI. Xiaomi’s widget docs say a phone widget is scaled onto the foldable by the launcher, and that a separate cover layout is not required. So the same widget can be placed on the cover home **while that screen is on**, with the same pinch → widgets → Android widgets steps.

There is no third-party “cover widget” API beyond that. Some HyperOS builds hide unreviewed Android widgets, refuse to stack them with Xiaomi widgets, or only list them under Android widgets rather than the Xiaomi catalog. If you do not see it on the cover, search **安卓小部件**, or add it on the inner screen and fold the phone if your launcher mirrors home pages. Do not expect it to appear in a cover-only whitelist.

### Lock screen — not possible for this app

- `android.appwidget.category.keyguard` has been unsupported on phones since Android 5. Declaring it does nothing, so this app does not declare it.
- The HyperOS lock-screen editor only offers system pieces (clock, weather, battery, steps, and similar). Third-party app widgets cannot be injected there. Community tools that edit that screen still only rearrange system components.
- What you can do instead:
  1. Put this widget on the cover-screen home. It is visible as soon as you fold the phone, before you unlock.
  2. Leave the system lock-screen clock as it is. HyperOS already draws a large one.
  3. Turn on **锁屏通知 / Lock screen notification** in the app. It is off by default. It posts one ongoing, silent, public notification whose times are `TextClock`s, so they tick without a polling alarm. Android 13 and newer will ask for notification permission when you enable it. Some skins collapse custom notification layouts; the notification then falls back to the city names until the next refresh.
  4. Open the app. The top of the screen is the same live board as the widget.

## Build

Requirements: JDK 17 or newer, Android SDK platform **37.2**, build-tools 36. The project uses Android Gradle Plugin 9.5.3, Gradle 9.6, Kotlin via AGP’s built-in Kotlin, and Jetpack Compose. `minSdk` is 26. `targetSdk` is 37. `compileSdk` is 37.2.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"   # or wherever the SDK lives
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleDebug
```

The debug APK is:

```text
app/build/outputs/apk/debug/app-debug.apk
```

`assembleDebug` signs it with the debug keystore that the Android Gradle plugin creates under `~/.android/debug.keystore`. That file is not in this repository. Release builds are also wired to that debug key so `assembleRelease` does not need a private keystore. Do not ship that release APK on the Play Store.

`./gradlew test` runs the unit tests for layout choice (2 side by side, 4 as a grid, narrow stack), zone search, and the 2-or-4 clock count.

## 中文说明

多城时钟是一个桌面小组件。默认 2 个时钟，可改为 4 个；默认 24 小时制，可改为 12 小时制。**显示秒**默认关闭。打开后时间是 `HH:mm:ss`（12 小时制为 `h:mm:ss` 加上下午），由桌面的 `TextClock` 每秒走字。只有打开秒时时间字号变小，关掉后恢复原来的大小。**计时工具**默认打开：四个角上有秒表（不计圈）、倒计时和番茄钟，只替换最后一格，第一格仍是本机时区。所有小组件共用一个计时器。提醒方式和澎湃 OS 权限见 `RELEASE_NOTES_v0.1.7.md`。每一格上面是城市，中间是大号时间，下面是星期和日期。第一格永远是手机当前时区。其余城市在应用里搜索选择。**语言**默认**跟随系统**，用的是手机的系统语言。也可选手动的 **English** 和 **简体中文**（应用里已有字符串的语言，各自用自己的名字显示）。在这三项之间来回切换都会立刻刷新小组件，切回跟随系统会回到手机语言。这个选择同时写入 Android 的应用语言设置。**星期和月份格式**默认**缩写**（如 `Thu, Dec 3`、`12月3日 周四`），可改为**全称**（如 `Thursday, December 3`、`12月3日 星期四`）。全称太长时仍只显示一行并在末尾省略，字号不变。深色模式和 Android 12 以上的动态取色会跟着系统走。

安装：把 `app-debug.apk` 拷到手机，在 **设置 → 隐私保护 → 特殊权限 → 安装未知应用** 里允许文件管理或浏览器安装，然后点安装。安全扫描出现时选择继续安装。

添加到内屏：桌面双指捏合 → 小部件 → **安卓小部件** → **世界时钟**。也可以在应用里点 **添加到桌面**。拖动边缘改变大小。四个时钟建议拉高。

外屏：MIX Fold 4 的外屏是完整桌面，不是单独的小封面接口。外屏亮着时用同样的步骤添加。没有专门的第三方外屏小组件接口。如果列表里没有，请搜索「安卓小部件」。

锁屏：澎湃 OS 不允许第三方锁屏小组件，Android 5 之后手机也不再支持 keyguard 小组件。锁屏请用系统时钟，或在应用里打开「锁屏通知」（默认关闭）。应用顶部本身也是一块实时的多城时钟。

时间用 `TextClock` 在桌面进程里自己走字。星期和日期是应用按所选语言、用该城市自己的时区排好的文字，因为 `TextClock` 的星期会用桌面的系统语言。所有已选城市里，最早到达当地午夜后再过几秒，会刷新全部小组件并预约下一次。在应用里改语言或星期格式会立刻刷新。改时间、时区、系统语言、日期、开机和更新应用也会刷新。不联网。第一格的时间即使应用被冻结也会跟着系统时区走。
