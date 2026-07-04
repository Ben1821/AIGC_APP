package com.example.finmaze.domain

/**
 * 依 BlueLM_API_Reference.md 錯誤碼表(§7.5)把 (code, msg, httpCode) 轉成 BlueLmException。
 * 回傳 null 代表這不是一次錯誤回應。
 */
object BlueLmErrorMapper {
    fun mapCode(code: Int?, msg: String?, httpCode: Int): BlueLmException? = when {
        code == 1001 -> BlueLmException.ParamError
        code == 1007 -> BlueLmException.ContentBlocked
        code == 30001 && msg?.contains("rate limit", ignoreCase = true) == true -> BlueLmException.RateLimited
        code == 30001 -> BlueLmException.NoPermission
        code == 2003 -> BlueLmException.QuotaExceeded
        httpCode == 429 -> BlueLmException.RateLimited
        code != null -> BlueLmException.Unknown
        else -> null
    }
}
