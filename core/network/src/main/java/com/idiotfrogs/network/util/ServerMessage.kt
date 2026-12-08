package com.idiotfrogs.network.util

import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

private const val DEFAULT_ERROR_MESSAGE = "일시적인 오류가 발생했어요. 잠시 후 다시 시도해 주세요."

fun List<Throwable>.errorMessage(): String =
    firstNotNullOfOrNull { it.serverMessage() } ?: DEFAULT_ERROR_MESSAGE

private fun Throwable.serverMessage(): String? {
    val body = (this as? HttpException)?.response()?.errorBody() ?: return null
    return try {
        val message = JSONObject(body.string()).opt("message") as? String
        message?.takeUnless { it.isBlank() }
    } catch (_: JSONException) {
        null
    } catch (_: IOException) {
        null
    }
}
