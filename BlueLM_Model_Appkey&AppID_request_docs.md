# 中国高校计算机大赛·AIGC创新赛 - 鉴权方式 (已同步最新規範)

**更新時間:** 2026-07-04 (同步 FinMaze 實作規範)
**官網地址:** https://aigc.vivo.com.cn/#/platform

---

## 1. 鑒權金鑰（AppKey 與 AppID）獲取與使用

從 AIGC 官網中獲取 AppKey 與 AppID，並在發起 API 請求時進行以下配置：

* **AppKey（請求頭驗證）：** 必須在 HTTP 請求頭中包含 `Authorization` 參數。
    *   格式：`Authorization: Bearer {AppKey}`
* **AppID（業務標識）：** 在請求體（JSON Body）中，需要攜帶 `businessid` 字段。
    *   格式：`businessid: "aigc" + AppID`

---

## 2. 文本生成 API 請求示例 (JSON)

針對 `chat/completions` 接口的標準請求格式：

```json
{
  "model": "Doubao-Seed-2.0-pro",
  "messages": [
    { "role": "user", "content": "你好" }
  ],
  "businessid": "aigc{你的AppID}"
}
```

---

## 3. 異常說明與解決

| 響應體內容 | 說明 | 解決 |
| :--- | :--- | :--- |
| `{"message":"missing required app id..."}` | 認證格式無效 | 檢查請求頭是否包含正確的 AppKey |
| `{"message":"invalid api-key"}` | AppKey 無效 | 檢查 AppKey 是否填寫正確 |
| `30001` 或權限報錯 | 無模型權限 | 確認 `businessid` 是否已正確拼接 AppID |

---

## 4. 實作注意事項 (Android/Retrofit)

1.  **超時設定**：連線/讀取超時應設定為 **60s** 以上。
2.  **欄位過濾**：建議不發送 `null` 或預設值的欄位，僅保留 `model`, `messages`, `businessid`。
3.  **安全性**：AppKey 與 AppID 應存放於 `local.properties`，禁止提交至版本控制。
