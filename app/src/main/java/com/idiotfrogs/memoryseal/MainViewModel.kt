package com.idiotfrogs.memoryseal

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.idiotfrogs.analytics.CrashOperation
import com.idiotfrogs.analytics.CrashStep
import com.idiotfrogs.analytics.CrashlyticsTracker
import com.idiotfrogs.analytics.EntrySource
import com.idiotfrogs.app_link.AppLink
import com.idiotfrogs.app_link.AppLinkManager
import com.idiotfrogs.app_link.JoinInviteResult
import com.idiotfrogs.util.exception.LoginRequiredException
import com.idiotfrogs.util.sideEffect.AppSideEffect
import com.idiotfrogs.util.sideEffect.MSSideEffect
import com.idiotfrogs.util.sideEffect.RefreshEvent
import com.idiotfrogs.util.sideEffect.RefreshSideEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val appLinkManager: AppLinkManager,
    private val crashlyticsTracker: CrashlyticsTracker,
) : ViewModel() {
    private val _event = MutableSharedFlow<MainEvent>()
    val event = _event.asSharedFlow()

    private val _navigationEvent = Channel<MainNavigationEvent>(Channel.BUFFERED)
    val navigationEvent = _navigationEvent.receiveAsFlow()

    val pendingInviteCapsuleId = savedStateHandle.getStateFlow<Long?>(
        PENDING_INVITE_CAPSULE_ID_KEY,
        null,
    )

    init {
        val entrySource = savedStateHandle.get<EntrySource>(ENTRY_SOURCE_KEY) ?: EntrySource.LAUNCHER
        crashlyticsTracker.setEntrySource(entrySource)
        if (pendingInviteCapsuleId.value != null) {
            crashlyticsTracker.setOperationStep(CrashOperation.JOIN_INVITE, CrashStep.LINK_RECEIVED)
        }
    }

    fun collectAppSideEffect() {
        viewModelScope.launch {
            MSSideEffect.appSideEffect.collect { sideEffect ->
                when (sideEffect) {
                    AppSideEffect.LoginRequired -> _event.emit(MainEvent.NavigateToLogin)
                    AppSideEffect.ShowErrorToast -> _event.emit(MainEvent.ShowToast(ERROR_TOAST_MESSAGE))
                }
            }
        }
    }

    fun onPushReceived(
        action: String?,
        capsuleId: String?,
    ) {
        val id = capsuleId?.toLongOrNull() ?: return

        val event = when (action) {
            "member" -> MainNavigationEvent.NavigateToFriend(id)
            // 오픈도 detail에서 열람 이력 확인 후 애니메이션 노출 여부 결정
            "detail", "open" -> MainNavigationEvent.NavigateToDetail(id)
            "season" -> MainNavigationEvent.NavigateToDetail(id, refreshHome = true)
            else -> return
        }

        recordEntrySource(EntrySource.PUSH)
        _navigationEvent.trySend(event)
    }

    fun onLauncherEntry() = recordEntrySource(EntrySource.LAUNCHER)

    fun onAppLinkReceived(uri: Uri) {
        when (val appLink = appLinkManager.parseAppLink(uri)) {
            is AppLink.Invite -> {
                recordEntrySource(EntrySource.INVITE_LINK)
                crashlyticsTracker.setOperationStep(CrashOperation.JOIN_INVITE, CrashStep.LINK_RECEIVED)
                savedStateHandle[PENDING_INVITE_CAPSULE_ID_KEY] = appLink.capsuleId
            }
            null -> Unit
        }
    }

    fun joinPendingInvite() {
        val capsuleId = pendingInviteCapsuleId.value ?: return
        viewModelScope.launch {
            try {
                crashlyticsTracker.setOperationStep(CrashOperation.JOIN_INVITE, CrashStep.SUBMIT)
                val result = appLinkManager.joinInvite(capsuleId)

                if (result.isFailure) {
                    crashlyticsTracker.setOperationStep(CrashOperation.JOIN_INVITE, CrashStep.FAILED)
                    clearPendingInvite()
                    _event.emit(MainEvent.ShowToast(INVITE_FAILURE_MESSAGE))
                    return@launch
                }

                when (result.getOrThrow()) {
                    JoinInviteResult.Joined -> completeInvite(capsuleId)
                    JoinInviteResult.AlreadyJoined -> {
                        completeInvite(
                            capsuleId = capsuleId,
                            toastMessage = ALREADY_CONTRIBUTOR_MESSAGE,
                        )
                    }
                }
            } catch (_: LoginRequiredException) {
                crashlyticsTracker.setOperationStep(CrashOperation.JOIN_INVITE, CrashStep.AWAITING_LOGIN)
                _event.emit(MainEvent.NavigateToLogin)
            }
        }
    }

    private suspend fun completeInvite(
        capsuleId: Long,
        toastMessage: String? = null,
    ) {
        clearPendingInvite()
        RefreshSideEffect.tryEmit(RefreshEvent.Home)
        crashlyticsTracker.setOperationStep(CrashOperation.JOIN_INVITE, CrashStep.OPEN_DETAIL)
        _navigationEvent.send(
            MainNavigationEvent.NavigateToDetail(
                capsuleId = capsuleId,
                toastMessage = toastMessage,
            ),
        )
    }

    private fun clearPendingInvite() {
        savedStateHandle[PENDING_INVITE_CAPSULE_ID_KEY] = null
    }

    private fun recordEntrySource(source: EntrySource) {
        savedStateHandle[ENTRY_SOURCE_KEY] = source
        crashlyticsTracker.setEntrySource(source)
    }

    companion object {
        private const val ENTRY_SOURCE_KEY = "entrySource"
        private const val PENDING_INVITE_CAPSULE_ID_KEY = "pendingInviteCapsuleId"
        private const val ALREADY_CONTRIBUTOR_MESSAGE = "이미 참여한 타임캡슐이에요."
        private const val INVITE_FAILURE_MESSAGE = "타임캡슐 참여에 실패했어요. 다시 시도해 주세요."
        private const val ERROR_TOAST_MESSAGE = "일시적인 오류가 발생했어요. 잠시 후 다시 시도해 주세요."
    }
}

sealed interface MainEvent {
    data object NavigateToLogin : MainEvent
    data class ShowToast(val message: String) : MainEvent
}

sealed interface MainNavigationEvent {
    data class NavigateToFriend(val capsuleId: Long) : MainNavigationEvent
    data class NavigateToDetail(
        val capsuleId: Long,
        val toastMessage: String? = null,
        val refreshHome: Boolean = false
    ) : MainNavigationEvent
    data class NavigateToMemory(val capsuleId: Long) : MainNavigationEvent
}
