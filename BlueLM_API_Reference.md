# 蓝心大模型 (BlueLM) 文本生成 API — 開發參考

> 供 FinMaze 專案對接使用。此 API 走 **OpenAI 相容格式**,
> 需同時提供 **AppKey** (Header) 與 **AppID** (Body) 進行鑒權。

---

## 基本資訊

| 項目 | 值 |
|------|----|
| Endpoint | `https://api-ai.vivo.com.cn/v1/chat/completions` |
| Method | POST |
| Base URL | `https://api-ai.vivo.com.cn/v1` |

## 驗證方式

### 1. Header (AppKey)
| Header | 值 |
|--------|----|
| `Content-Type` | `application/json; charset=utf-8` |
| `Authorization` | `Bearer {AppKey}` |

### 2. Body (AppID / BusinessID)
| 參數 | 值 | 說明 |
|------|----|------|
| `businessid` | `aigc{AppID}` | 必須在 JSON Body 中攜帶，格式為 `"aigc"` 拼接 `AppID` |

---

## Query 參數

| 參數 | 型別 | 必須 | 說明 |
|------|------|------|------|
| `request_id` | uuid | 是 | 每次請求帶一個新的 uuid (部分接口可能要求 `requestId`) |

---

## 請求 Body (JSON)

```json
{
  "model": "Doubao-Seed-2.0-pro",
  "messages": [
    { "role": "system", "content": "系統提示內容" },
    { "role": "user", "content": "使用者輸入" }
  ],
  "businessid": "aigc你的AppID",
  "temperature": 0.7,
  "max_tokens": 1024,
  "stream": false
}
```

> [!TIP]
> 為確保相容性，建議請求體僅包含 `model`, `messages`, `businessid` 三個核心欄位。

---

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

---

## 錯誤碼對照

| code | 說明 | 處理 |
|------|------|------|
| 1001 | 參數異常 | 檢查 `request_id` 命名或 `businessid` 格式 |
| 30001 | 權限/限流錯誤 | 檢查 AppKey/AppID 權限或降低頻率 |
| 401 (HTTP) | 鑒權失敗 | 檢查 `Authorization` Header 格式 |
