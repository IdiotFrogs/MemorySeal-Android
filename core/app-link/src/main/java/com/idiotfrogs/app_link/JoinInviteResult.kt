package com.idiotfrogs.app_link

sealed interface JoinInviteResult {
    data object Joined : JoinInviteResult
    data object AlreadyJoined : JoinInviteResult
    data class Failed(val message: String?) : JoinInviteResult
}
