package com.lin0721.linmusic.core.network

import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.Interceptor
import okhttp3.Response

private const val TAG = "EmptyBodyInterceptor"
private const val BIZ_LOG_BODY_PARSE_LIMIT = 4_096
private const val BIZ_LOG_BODY_SNIPPET = 300

// 二维码轮询的 800~803 是正常状态码
private val BIZ_LOG_SKIP_PATH_KEYWORDS = listOf("login/qrcode")

// 拦截器：检测空响应体，避免 kotlinx.serialization 抛出 EOF 异常；顺带记录业务码非 200 的请求路径
class EmptyBodyInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        val bodyString = response.peekBody(Long.MAX_VALUE).string()
        if (bodyString.isBlank()) {
            AppLogger.w(TAG, "空响应体，疑似风控/未登录: ${request.url} code=${response.code}")
            throw ApiException("API body is empty, possibly auth failed")
        }

        logBizFailure(request.url.encodedPath, response.code, bodyString)
        return response
    }

    // 失败响应体都很小，超长或含 code:200 的直接跳过，避免对大列表整包解析
    private fun logBizFailure(path: String, httpCode: Int, body: String) {
        if (body.length > BIZ_LOG_BODY_PARSE_LIMIT || body.contains("\"code\":200")) return
        if (BIZ_LOG_SKIP_PATH_KEYWORDS.any { path.contains(it) }) return
        val root = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return
        val code = (root["code"] as? JsonPrimitive)?.intOrNull ?: return
        if (code == 200) return
        val message = (root["message"] as? JsonPrimitive)?.contentOrNull
            ?: (root["msg"] as? JsonPrimitive)?.contentOrNull
        AppLogger.w(
            TAG,
            "业务码非 200 path=$path http=$httpCode code=$code msg=$message body=${body.take(BIZ_LOG_BODY_SNIPPET)}"
        )
    }
}
