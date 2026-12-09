package com.idiotfrogs.network.util

import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

private const val DEFAULT_ERROR_MESSAGE = "일시적인 오류가 발생했어요. 잠시 후 다시 시도해 주세요."

data class ServerError(
    val httpStatus: Int,
    val code: String?,
    val message: String?,
)

fun List<Throwable>.errorMessage(): String =
    firstNotNullOfOrNull { it.readServerError()?.message } ?: DEFAULT_ERROR_MESSAGE

fun Throwable.readServerError(): ServerError? {
    val response = (this as? HttpException)?.response() ?: return null
    val body = response.errorBody() ?: return null

    return try {
        val json = JSONObject(body.string())

        ServerError(
            httpStatus = response.code(),
            code = json.opt("error") as? String,
            message = (json.opt("message") as? String)?.takeUnless { it.isBlank() },
        )
    } catch (_: JSONException) {
        null
    } catch (_: IOException) {
        null
    }
}
