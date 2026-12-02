package com.idiotfrogs.create

import com.idiotfrogs.analytics.AnalyticsTracker
import com.idiotfrogs.analytics.CrashOperation
import com.idiotfrogs.analytics.CrashStep
import com.idiotfrogs.analytics.CrashlyticsTracker
import com.idiotfrogs.domain.usecase.timecapsule.CreateTimeCapsuleUseCase
import com.idiotfrogs.model.timecapsule.TimeCapsuleCreateRequest
import com.idiotfrogs.model.timecapsule.TimeCapsuleCreateResponse
import com.idiotfrogs.util.base.BaseUiState
import com.idiotfrogs.util.base.BaseViewModel
import com.idiotfrogs.util.sideEffect.RefreshEvent
import com.idiotfrogs.util.sideEffect.RefreshSideEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.viewmodel.container
import java.io.File
import javax.inject.Inject

@HiltViewModel
class CreateViewModel @Inject constructor(
    private val createTimeCapsuleUseCase: CreateTimeCapsuleUseCase,
    private val analyticsTracker: AnalyticsTracker,
    private val crashlyticsTracker: CrashlyticsTracker,
) : BaseViewModel<CreateUiState, CreateSideEffect, CreateAction>() {
    override val container: Container<CreateUiState, CreateSideEffect> = container(CreateUiState())

    override fun onAction(action: CreateAction) {
        when (action) {
            is CreateAction.CreateButtonClicked -> createTimeCapsule(
                action.title, action.description, action.mainImage
            )
            CreateAction.BackClicked -> intent { postSideEffect(CreateSideEffect.NavigateToBack) }
        }
    }

    private fun createTimeCapsule(
        title: String,
        description: String?,
        mainImage: File
    ) {
        safeLaunch {
            crashlyticsTracker.setOperationStep(CrashOperation.CREATE_CAPSULE, CrashStep.SUBMIT)
            intent { reduce { state.copy(isLoading = true) } }

            val request = TimeCapsuleCreateRequest(
                title = title,
                description = description,
            )
            val result = createTimeCapsuleUseCase(request, mainImage)

            result.onSuccess { response ->
                analyticsTracker.ticketCreated()
                RefreshSideEffect.tryEmit(RefreshEvent.Home)
                crashlyticsTracker.setOperationStep(CrashOperation.CREATE_CAPSULE, CrashStep.OPEN_DETAIL)
                intent { postSideEffect(CreateSideEffect.NavigateToDetail(response)) }
            }.onFailure {
                crashlyticsTracker.setOperationStep(CrashOperation.CREATE_CAPSULE, CrashStep.FAILED)
                intent { reduce { state.copy(isLoading = false) } }
                showErrorToast()
            }
        }
    }
}

data class CreateUiState(
    override val isLoading: Boolean = false,
) : BaseUiState

sealed interface CreateAction {
    data class CreateButtonClicked(
        val title: String,
        val description: String?,
        val mainImage: File
    ) : CreateAction
    data object BackClicked : CreateAction
}

sealed interface CreateSideEffect {
    data class NavigateToDetail(val response: TimeCapsuleCreateResponse) : CreateSideEffect
    data object NavigateToBack : CreateSideEffect
}
