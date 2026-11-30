# App 更新服务

应用默认从 GitHub Raw 读取更新清单：

`https://raw.githubusercontent.com/qiuyinlan/takephoto/main/update-manifest.json`

发版流程会自动把新版本号、APK 下载地址和 SHA-256 写入该清单。正常构建无需额外配置；如需自建更新服务，仍可用 Gradle 属性覆盖：

```powershell
.\gradlew.bat :app:assembleRelease -PappUpdateManifestUrl=https://updates.example.com/app/latest.json
```

清单响应为 JSON：

```json
{
  "versionCode": 45,
  "versionName": "0.11.28",
  "apkUrl": "https://github.com/qiuyinlan/takephoto/releases/download/v0.11.28/app-release.apk",
  "sha256": "APK 文件的 64 位十六进制 SHA-256"
}
```

App 启动时会自动检查清单；发现较新版本后提示下载。也可在“更多”页手动检查。下载后会校验 SHA-256、应用包名、版本号及 APK 签名证书，然后交由 Android 系统安装器确认。签名必须沿用当前安装版本的发布密钥。Android 8.0 或更新版本需要用户允许本 App 安装未知应用。

Debug APK 使用本机 debug 签名，只能更新由同一 debug 签名生成的版本；正式发布请使用同一发布密钥签名的 Release APK。
