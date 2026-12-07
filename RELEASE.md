# 发版规则（takephoto / 分类相机）

> 参照 reminder_rest（休息豆芽）的发版纪律，按本项目实际 CI 调整。
> 核心一句：**没验证过的 commit 不许打 tag。**

## 🔴 八条铁律

1. **先验证，再打 tag**
   `v*` tag 一推就会自动建 Release，构建失败 = 线上挂一个坏版本。
   本项目只有 tag 触发构建（`.github/workflows/release.yml`），没有 main 预检查，所以打 tag 前必须确认代码能编译。

2. **版本号先改，再打 tag**
   `app/build.gradle.kts` 里：
   - `versionCode` 必须比上一个已发布版本 +1（当前 42）
   - `versionName` 必须和 tag 完全一致（如 `0.11.26` ↔ `v0.11.26`）
   - 两个都不许重复用；已经发出去的号不能回收。

3. **先 push main，再打 tag**
   tag 必须落在已推送的 commit 上。顺序：
   `commit → push origin main → git tag → push origin <tag>`

4. **tag 命名**
   - 正式版：`v0.11.26`（跟 versionName 一致）
   - 内测版：同样用 `vX.Y.Z`，但 Release 标成 prerelease
   - 不要用 `v0.11.26-rc1` 这类后缀，会把测试版发成正式 Release 名字

5. **发版后必须自查三件事**
   - GitHub Actions `Build and publish APK` 是 success
   - Releases 页面有新 tag，且 assets 里有 APK
   - 下载直链能打开（浏览器无痕试一次）

6. **失败先读日志，不许猜**
   Actions 页面看 `Build release APK` 那一步的报错。
   `packageRelease` 失败 = 签名/keystore secrets 问题；
   `compileReleaseKotlin` 失败 = 代码问题。

7. **签名必须同一把钥匙**
   CI 优先用仓库 Secrets 四件套：`RELEASE_KEYSTORE_BASE64` / `RELEASE_STORE_PASSWORD` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD`；没配就自动回退到仓库内置 beta 签名 `ci/beta-signing/takephoto-beta.jks`（密码在同目录）。
   换签名的那一版，用户必须卸载重装，发版说明里要写清楚。

8. **只给直链，不传文件**
   发版完成后直接给 GitHub Release 链接：
   `https://github.com/qiuyinlan/takephoto/releases/download/v<版本>/app-release.apk`
   （内测手动上传的包名是 `internal-v<版本>.apk`，链接要对上实际 assets 名）

## 发版流程

```bash
# 0. 改版本号（app/build.gradle.kts）
#    versionCode = 43
#    versionName = "0.11.26"

# 1. 提交并推 main
git add -A && git commit -m "release: v0.11.26"
git push origin main

# 2. 打 tag 并推送（触发构建）
git tag v0.11.26
git push origin v0.11.26

# 3. 等 CI（约 3-6 分钟），确认 success
#    https://github.com/qiuyinlan/takephoto/actions

# 4. 验证 Release 和直链
curl -s https://api.github.com/repos/qiuyinlan/takephoto/releases/tags/v0.11.26 \
  | grep -E 'browser_download_url|"name"'
```

## 2026-12-07 教训（v0.11.49 连挂一次）

- `gh run watch --exit-status` 偶发 502 时**会以退出码 0 提前结束**，不能当成功。
  判定只看 `gh run view <id> --json conclusion -q .conclusion` 是否为 `success`。
- 编译失败先读 `gh run view <id> --log-failed`，本次原因：新代码用了 `SharedPreferences` 但文件没 import。
- 版本没真正发出去（Release 没生成）时，可以删 tag 重打同一版本号：
  `git tag -d vX && git push --delete origin vX` → 修好 → 重新 `git tag vX && git push origin vX`。

## 发版前检查清单

- [ ] `versionCode` 已 +1，`versionName` 与 tag 一致
- [ ] 代码已编译验证（本地或临时分支 CI）
- [ ] main 已推送
- [ ] tag 打在正确的 commit 上（`git show <tag>` 对一下）
- [ ] Release 是 success，assets 里有 APK
- [ ] 直链能下载
- [ ] 已给用户直链，并在说明里写清改动 / 是否需要卸载重装

## 🔴 2026-12-01 血的教训（连挂 5 次构建）

1. **本机不是构建机**。不要在服务器上装 Android SDK 自己跑 Gradle，用户明确反对。一切靠 GitHub Actions。
2. **失败必须读日志，不许猜**。`build.yml` 失败时会把 `build.log` 推到 `ci-log` 分支：
   ```bash
   git clone -b ci-log https://gh-proxy.com/https://github.com/qiuyinlan/takephoto.git cilog
   grep -nE "^e: |error:|What went wrong" cilog/ci-build-failure.log
   ```
3. **gradlew 要有可执行位**。仓库里如果是 100644，runner 上直接 `Permission denied`：
   ```bash
   git update-index --chmod=+x gradlew
   ```
4. **不要加 `android-actions/setup-android@v3`**。ubuntu-latest 自带 Android SDK，这个 action 反而会挂。
5. **Compose 作用域**：`Modifier.align(Alignment.CenterEnd)` 只能在 BoxScope 里用；ColumnScope 里写 `Modifier.align(Alignment.End)`。
6. **顺序不能颠倒**：改版本号 → push main → 等 main 的 `Android Build Check` 绿 → 才打 tag。

## 当前项目的缺口（已补）

- 已加 `.github/workflows/build.yml`：push main / PR / 手动都能跑 `assembleDebug`，只验证不发布。
- 已加 `.github/workflows/release.yml` 的签名回退：没有 Secrets 时用 `ci/beta-signing/takephoto-beta.jks`。

## 版本历史口径

- v0.11.25 及之前：手动上传的签名（tag 构建一直失败）。
- v0.11.26 起：CI beta 签名，首次安装需要卸载旧版。
