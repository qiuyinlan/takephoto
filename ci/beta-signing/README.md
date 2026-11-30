# CI 签名说明（beta）

`takephoto-beta.jks` 是专门给 CI 出包用的自签名密钥，**不是**正式发布密钥。

- alias：`takephoto`
- 有效期：10000 天
- 密码：同目录 `store-password.txt` / `key-password.txt`
- SHA-256（v0.11.26 起）：
  `63:70:8A:F4:14:BF:1D:E4:F0:55:29:B0:58:FA:E8:9C:09:2B:29:F6:A1:08:B8:7B:3C:D9:7B:0A:4B:DF:0B:87`

## 为什么提交进仓库

GitHub 仓库没有配置 `RELEASE_KEYSTORE_*` secrets，tag 构建一直卡在「Configure release signing」。
把 beta 密钥放进仓库后，CI 才能稳定出包，并且**所有 beta 版本签名一致**，可以互相覆盖升级。

## 优先级

`.github/workflows/release.yml` 的逻辑：

1. 有 `RELEASE_KEYSTORE_BASE64` secret → 用 secrets 里的正式签名
2. 没有 → 回退用这份 beta 签名

## 注意

- 换签名（从别的签名切到这份）那一版，手机上必须**卸载重装**，不能覆盖安装。
- 以后要正式发布，把正式 keystore 转 base64 塞进 secrets 即可，不用改 workflow。
