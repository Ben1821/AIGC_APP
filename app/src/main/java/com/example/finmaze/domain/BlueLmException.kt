package com.example.finmaze.domain

sealed class BlueLmException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Network(cause: Throwable) : BlueLmException("網路連線不穩,請檢查網路後重試。", cause)
    data object RateLimited : BlueLmException("請求太頻繁,請稍候再試。")
    data object QuotaExceeded : BlueLmException("今日 AI 用量已達上限,請明日再試,或查看基本說明。")
    data object NoPermission : BlueLmException("AI 服務暫時無法使用(權限問題)。")
    data object ContentBlocked : BlueLmException("內容暫時無法生成,請重試或直接查看基本說明。")
    data object ParamError : BlueLmException("發生未知錯誤,請重試。")
    data object Unknown : BlueLmException("發生未知錯誤,請重試。")
}
