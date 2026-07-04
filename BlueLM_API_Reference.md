# 蓝心大模型 (BlueLM) 文本生成 API — 開發參考

> 供 FinMaze 專案對接使用。此 API 走 **OpenAI 相容格式**,不需自製簽名,
> 只需在 Header 帶 Bearer AppKey 即可呼叫。

---

## 基本資訊

| 項目 | 值 |
|------|----|
| Endpoint | `https://api-ai.vivo.com.cn/v1/chat/completions` |
| Method | POST |
| Base URL | `https://api-ai.vivo.com.cn/v1` |

## 驗證方式 (Header)

| Header | 值 |
|--------|----|
| `Content-Type` | `application/json; charset=utf-8` |
| `Authorization` | `Bearer {AppKey}` |

- 目前驗證**只需要 AppKey**,放在 `Authorization: Bearer {AppKey}`。
- AppID 依文件目前用不到。若遇到 `30001 no model access permission`,再回頭確認金鑰組成方式。
- **AppKey 不可 commit 進版控**,放 `local.properties`,透過 `BuildConfig` 讀取。

## Query 參數

| 參數 | 型別 | 必須 | 說明 |
|------|------|------|------|
| `request_id` | uuid | 是 | 每次請求帶一個新的 uuid |

⚠️ 文件內容不一致:官方 Python 範例用 `request_id`,但錯誤碼表訊息寫 `requestId`。
**預設用 `request_id`**;若回傳錯誤碼 `1001 param can't be empty`,改成 `requestId` 重試。

## 請求 Body (JSON)

```json
{
  "model": "Doubao-Seed-2.0-pro",
  "messages": [
    { "role": "system", "content": "系統提示內容" },
    { "role": "user", "content": "使用者輸入" }
  ],
  "temperature": 0.7,
  "max_tokens": 1024,
  "stream": false
}
```

可用 model 值:`Volc-DeepSeek-V3.2`、`Doubao-Seed-2.0-pro`、`Doubao-Seed-2.0-mini`、
`Doubao-Seed-2.0-lite`、`qwen3.5-plus`。
(本專案建議用 `Doubao-Seed-2.0-pro`,品質與速度平衡;不需要串流,`stream` 設 false。)

常用 body 參數:
- `messages` (必須):`role` 可為 `system` / `user` / `assistant`
- `temperature` (選):0~2,預設 1
- `max_tokens` (選):回答最大長度,預設 4096
- `stream` (選):true 串流 / false 非串流

## 回應格式 (非串流)

```json
{
  "choices": [
    {
      "finish_reason": "stop",
      "index": 0,
      "message": {
        "content": "模型生成的內容在這裡",
        "role": "assistant"
      }
    }
  ],
  "usage": {
    "completion_tokens": 242,
    "prompt_tokens": 55,
    "total_tokens": 297
  }
}
```

👉 **要取用的生成內容路徑:`choices[0].message.content`**

## 錯誤碼對照

| code | 說明 | 處理 |
|------|------|------|
| 1001 | 參數異常,通常缺少必要參數 | 檢查 request_id / requestId 命名 |
| 1007 | 觸發審核後系統干預返回的內容 | 內容被安全審核攔截 |
| 30001 | no model access permission | 無存取權限或權限過期,聯繫官方 |
| 30001 | hit model rate limit | 觸發 QPS 限流,降低請求頻率 |
| 2003 | today usage limit | 當日用量用完,隔日再試 |

## 限流注意
觸發限流後 data 為 null、msg 為 429 或 inner error。可設計間隔重試機制,
但不保證重試一定成功,注意程式邏輯避免無限重試。
