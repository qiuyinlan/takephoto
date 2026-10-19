# Android 桌面小组件开发规范

这份规范适用于后续 Android 项目的桌面小组件。交给 AI 实现或修改小组件时，应要求它先阅读本文，并且只改需求涉及的小组件文件。

## 先确认平台约束

- Android 桌面小组件由 `AppWidgetProvider` 和 `RemoteViews` 提供，不能当成普通 Activity/View 随意使用自定义 View、绑定逻辑或不受支持的布局属性。
- 小组件声明通常在 `res/xml/*_widget_info.xml`，布局在 `res/layout/`，更新和点击处理在 `AppWidgetProvider` 或对应 updater 中。修改前先找齐这三处及 Manifest 注册。
- 尺寸属性使用 `dp`，图标控件尺寸也使用固定 `dp`。系统设置文字可以使用 `sp`。
- `android:minResizeWidth`、`android:minResizeHeight` 从 Android 12（API 31）开始生效。项目要兼容更早版本时，还要为旧版启动器保留合理的 `minWidth`、`minHeight` 和可用布局。
- 启动器的网格、边距、组件内边距和厂商实现各不相同。dp 数值只能作为期望尺寸，不能把“一格固定等于多少 dp”写死；必须在目标手机上确认。

## 先设计尺寸，再写布局

1. 明确组件允许的最小宽高，以及最小尺寸下必须保留的内容。
2. 在 `*_widget_info.xml` 中设置 `minWidth`、`minHeight`、`minResizeWidth`、`minResizeHeight` 和 `resizeMode`。不可缩放的方向不要开放对应的 resize 方向。
3. 最小尺寸应能容纳固定图标、内边距和必要文字。若最小尺寸容不下文字，应在缩放回调中隐藏文字或切换到紧凑布局，而不是挤压所有内容。
4. 双操作区等内容要按最小宽度实际核算每个子区域的空间。若要求至少两格宽，应将最小宽度设为约两格，并在目标启动器验证；不要只缩小内部文字来假装支持一格。
5. `minWidth`/`minHeight` 是尺寸提示，不等于保证启动器恰好分配相同大小。不同启动器可能按网格取整或添加宿主留白。

例如，组件允许在 52dp 左右缩到一个较小方块，但平常按较舒适的尺寸放置：

```xml
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:initialLayout="@layout/example_widget"
    android:minWidth="70dp"
    android:minHeight="70dp"
    android:minResizeWidth="52dp"
    android:minResizeHeight="52dp"
    android:resizeMode="horizontal|vertical"
    android:widgetCategory="home_screen" />
```

以上数值只是示例，需按内容和目标设备网格调整。

## 缩放外框时保持主图形稳定

- 外框负责填满可用空间；主图标使用固定的 `layout_width`、`layout_height`，不要让图标跟着根布局用 `match_parent`、权重或百分比尺寸扩张/缩小。
- 用根容器的 `match_parent`、背景和 gravity 适配组件尺寸；图标尺寸单独设置，例如固定 `40dp` 或 `48dp`。这些值应根据最小布局留白测试后确定。
- 需要保持图片完整时，在 ImageView 上设置合适的 `scaleType`（常见为 `fitCenter`）。同时检查矢量或位图本身是否带有透明留白；控件固定不代表图案视觉大小一定一致。
- 不要把缩放组件的整个主内容做成一张随容器缩放的背景图。优先用背景 shape + 独立固定尺寸图标 + 文本。
- 缩放时如果文字会拥挤，可在 `onAppWidgetOptionsChanged()` 中读取 `AppWidgetManager` 的尺寸选项并更新 RemoteViews；保留图标和点击区域，只隐藏次要文字或切换紧凑排列。更新逻辑也要用于首次 `onUpdate()`，避免两种尺寸状态不一致。
- 图标控件固定尺寸后，较大的组件里图标会保持相同 dp 大小，这是防止主图形随外框改变而变丑的预期行为。若大尺寸需要更大图标，应明确设计分档尺寸，并在尺寸变化回调中切档，而不是依赖根布局自动拉伸。

## 背景、边框和圆角

- 若外框要求圆角，给根容器设置 shape drawable 背景，并明确 `<corners android:radius="...dp" />`。只给图标或内部按钮设置圆角，不会自动让组件外框变圆。
- 若背景与桌面壁纸或启动器底色接近，增加清晰但克制的 `<stroke>`，并保持足够的根内边距，否则外框即使存在也可能视觉上像“没有边框”。
- 根背景负责组件外框，内部按钮如有独立底色，应各自使用 shape drawable；不要靠一个大白底覆盖所有操作区。
- 小尺寸时必须检查实际圆角。宿主/启动器可能会再次裁剪组件，shape drawable 不一定等同于宿主裁剪；若显示成方形，要在真机截图中定位是根背景、子布局铺满还是宿主裁剪造成。
- 注意圆角半径是 dp 常量。小尺寸下不应让内部内容贴住四角；预留内边距，防止图标盖住背景轮廓。

shape 示例：

```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="#F5F7F4" />
    <stroke android:width="1dp" android:color="#C8D8CE" />
    <corners android:radius="16dp" />
</shape>
```

## RemoteViews 与点击行为

- 只使用 Android 当前版本 RemoteViews 支持的控件、布局和可远程调用属性。不要在组件布局中放自定义 View、复杂主题依赖或未经验证的控件；布局能在 Activity 预览不代表启动器一定能 inflate。
- 新增或改动布局后，用实际 RemoteViews 更新组件并查看 logcat 中的 inflate/RemoteViews 错误。尤其要验证嵌套布局、隐藏状态、点击区域以及最小尺寸；空白组件优先检查布局 inflate 错误、ID 和 Provider 更新逻辑。
- 关键区域分别绑定明确的 `PendingIntent`。多个组件实例的 PendingIntent 要保证身份唯一（例如 URI 或 requestCode 中包含 widgetId 和 action），否则系统可能把它们合并，点击后打开错误内容。
- `onAppWidgetOptionsChanged()` 应在尺寸变化后重新构建并提交 RemoteViews；不要假设系统会自动重新运行应用内的布局逻辑。
- 如需在安装更新后刷新已有实例，可处理 `ACTION_MY_PACKAGE_REPLACED` 并逐个更新现有 widgetId。自定义 `onReceive()` 时，其余广播仍应交给 `super.onReceive()`。
- 只有确实需要定时刷新的组件才设置周期更新。Android 对周期更新有下限，并会合并任务；不要用很短周期模拟实时刷新。

## 验收清单

每次改完都至少检查：

- 新增组件和已有组件都能显示，不出现白屏或空白布局。
- 最小宽高、正常尺寸和最大常用尺寸下，边框/圆角清楚，图标视觉尺寸符合预期，文字没有裁切或重叠。
- 调整组件外框尺寸时，主图标不会意外跟着缩放；若实现了尺寸分档，分档切换符合预期。
- 支持缩小的组件可以缩到声明的最小宽高；不支持更小尺寸的组件会被启动器正确限制。
- 每个点击区域都打开正确页面，多个组件实例互不串状态。
- 重新安装/覆盖安装后，桌面上的已有组件仍能显示并响应，必要时验证更新广播刷新。
- 在目标手机的真实启动器验证并截图；模拟器或 XML 预览不能替代 OEM 启动器验收。
- 检查 `adb shell dumpsys appwidget` 中 Provider 声明的最小尺寸，并通过截图确认实际呈现。系统登记值正确不等于视觉效果正确。

## 给 AI 的任务说明模板

```text
先阅读《Android桌面小组件开发规范.md》。只修改本需求涉及的小组件文件，不做额外重构。
修改前检查 Provider、RemoteViews 布局、Manifest 和现有点击逻辑。先明确最小尺寸下需要显示的内容，再设置 widget_info 尺寸。
根外框尺寸与主图标尺寸分开控制：图标使用固定 dp；缩放时通过 onAppWidgetOptionsChanged 调整次要文字/布局；圆角外框使用根背景 shape，必要时加描边和留白。
实现后构建 APK，并在目标启动器验证最小尺寸、圆角、边框、图标比例、空白布局和每个点击区域。报告真实验证结果以及未能验证的项目。
```
