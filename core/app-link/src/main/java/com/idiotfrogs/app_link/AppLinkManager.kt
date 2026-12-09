package com.idiotfrogs.app_link

import android.net.Uri
import com.idiotfrogs.domain.usecase.timecapsule.GetTimeCapsuleInviteCodeUseCase
import com.idiotfrogs.domain.usecase.timecapsule.JoinTimeCapsuleUseCase
import com.idiotfrogs.network.util.readServerError
import java.net.HttpURLConnection.HTTP_CONFLICT
import javax.inject.Inject

class AppLinkManager @Inject constructor(
    private val getTimeCapsuleInviteCodeUseCase: GetTimeCapsuleInviteCodeUseCase,
    private val joinTimeCapsuleUseCase: JoinTimeCapsuleUseCase,
) {
    suspend fun createInviteLink(capsuleId: Long): Result<String> =
        getTimeCapsuleInviteCodeUseCase(capsuleId).map { response ->
            Uri.parse(APP_LINK_BASE_URL)
                .buildUpon()
                .appendQueryParameter(CODE_PARAMETER, response.code)
                .appendQueryParameter(ACTION_PARAMETER, INVITE_ACTION)
                .appendQueryParameter(CAPSULE_ID_PARAMETER, capsuleId.toString())
                .build()
                .toString()
        }

    fun parseAppLink(uri: Uri): AppLink? {
        val isSupportedUrl =
            uri.scheme.equals(APP_LINK_SCHEME, ignoreCase = true) &&
                uri.host.equals(APP_LINK_HOST, ignoreCase = true)

        if (!isSupportedUrl) return null

        return when (uri.getQueryParameter(ACTION_PARAMETER)) {
            INVITE_ACTION -> {
                uri.getQueryParameter(CAPSULE_ID_PARAMETER)
                    ?.toLongOrNull()
                    ?.let { AppLink.Invite(capsuleId = it) }
            }
            else -> null
        }
    }

    suspend fun joinInvite(capsuleId: Long): JoinInviteResult =
        joinTimeCapsuleUseCase(capsuleId).fold(
            onSuccess = { JoinInviteResult.Joined },
            onFailure = { error ->
                val serverError = error.readServerError()

                if (serverError?.httpStatus == HTTP_CONFLICT && serverError.code == "ALREADY_CONTRIBUTOR") {
                    JoinInviteResult.AlreadyJoined
                } else {
                    JoinInviteResult.Failed(serverError?.message)
                }
            },
        )

    companion object {
        private const val APP_LINK_SCHEME = "https"
        private const val APP_LINK_HOST = "memory-seal-front.vercel.app"
        private const val APP_LINK_BASE_URL = "$APP_LINK_SCHEME://$APP_LINK_HOST/"

        private const val CODE_PARAMETER = "code"
        private const val ACTION_PARAMETER = "action"
        private const val CAPSULE_ID_PARAMETER = "capsuleId"
        private const val INVITE_ACTION = "invite"
    }
}
