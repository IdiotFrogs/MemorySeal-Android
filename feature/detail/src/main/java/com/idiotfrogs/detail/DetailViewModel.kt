package com.idiotfrogs.detail

import androidx.compose.runtime.Immutable
import com.idiotfrogs.analytics.AnalyticsTracker
import com.idiotfrogs.domain.usecase.timecapsule.BuryTimeCapsuleUseCase
import com.idiotfrogs.domain.usecase.timecapsule.GetTimeCapsuleCollaboratorsUseCase
import com.idiotfrogs.domain.usecase.timecapsule.GetTimeCapsuleUseCase
import com.idiotfrogs.model.timecapsule.BuryTimeCapsuleRequest
import com.idiotfrogs.model.timecapsule.TimeCapsuleCollaboratorsResponse
import com.idiotfrogs.model.timecapsule.TimeCapsuleResponse
import com.idiotfrogs.model.timecapsule.TimeCapsuleStatus
import com.idiotfrogs.util.base.DataUiState
import com.idiotfrogs.util.base.BaseViewModel
import com.idiotfrogs.util.sideEffect.RefreshEvent
import com.idiotfrogs.util.sideEffect.RefreshSideEffect
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.datetime.LocalDate
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
class DetailViewModel @AssistedInject constructor(
    @Assisted private val capsuleId: Long,
    private val getTimeCapsuleUseCase: GetTimeCapsuleUseCase,
    private val getTimeCapsuleCollaboratorsUseCase: GetTimeCapsuleCollaboratorsUseCase,
    private val buryTimeCapsuleUseCase: BuryTimeCapsuleUseCase,
    private val analyticsTracker: AnalyticsTracker,
) : BaseViewModel<DetailUiState, DetailSideEffect, DetailAction>() {
    override val container: Container<DetailUiState, DetailSideEffect> = container(
        initialState = DetailUiState(),
        onCreate = {
            safeLaunch {
                fetchDetail(capsuleId)
                RefreshSideEffect.events.collect {
                    if (it is RefreshEvent.Detail && it.id == capsuleId) {
                        fetchDetail(capsuleId)
                    }
                }
            }
        }
    )

    private fun fetchDetail(capsuleId: Long) {
        safeLaunch {
            intent { reduce { state.copy(isLoading = true) } }

            val capsuleDeferred = fetchWithAsyncRetry { getTimeCapsuleUseCase(capsuleId) }
            val collaboratorsDeferred = fetchWithAsyncRetry { getTimeCapsuleCollaboratorsUseCase(capsuleId, 0, 12) }

            val capsuleResult = capsuleDeferred.await()
            val collaboratorsResult = collaboratorsDeferred.await()

            val errors = listOf(capsuleResult, collaboratorsResult)
                .mapNotNull { it.exceptionOrNull() }

            intent {
                if (errors.isNotEmpty()) {
                    reduce { state.copy(isLoading = false) }
                    if (state.data == null) {
                        postSideEffect(DetailSideEffect.NavigateToBack)
                    } else {
                        showErrorToast(errors)
                    }
                } else {
                    val capsule = capsuleResult.getOrNull()
                    // 반드시 애니메이션 재생 여부와 오픈 여부를 함께 검사해야 한다
                    if (capsule?.animationShown == false && capsule.timeCapsuleStatus == TimeCapsuleStatus.OPENED) {
                        postSideEffect(DetailSideEffect.NavigateToOpen(capsuleId))
                        RefreshSideEffect.tryEmit(RefreshEvent.Home)
                    } else {
                        if (capsule?.timeCapsuleStatus == TimeCapsuleStatus.OPENED) {
                            analyticsTracker.openedTicketVisited()
                        }
                        reduce {
                            state.copy(
                                data = TimeCapsuleData(
                                    capsule = capsuleResult.getOrNull(),
                                    collaborators = collaboratorsResult.getOrNull(),
                                ),
                                isLoading = false,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun buryTimeCapsule(openedAt: LocalDate) {
        safeLaunch {
            intent { reduce { state.copy(isLoading = true) } }

            buryTimeCapsuleUseCase(
                capsuleId = capsuleId,
                body = BuryTimeCapsuleRequest(openedAt),
            ).onSuccess { response ->
                val buriedAt = response.buriedAt
                val scheduledOpenAt = response.openedAt
                if (buriedAt != null && scheduledOpenAt != null) {
                    analyticsTracker.ticketBuried(
                        createdDays = buriedAt.toEpochDays() - response.createdAt.toEpochDays(),
                        buriedDays = scheduledOpenAt.toEpochDays() - buriedAt.toEpochDays(),
                    )
                }
                RefreshSideEffect.tryEmit(RefreshEvent.Home)
                intent {
                    reduce {
                        val currentData = state.data ?: TimeCapsuleData()
                        state.copy(
                            data = currentData.copy(capsule = response),
                            isLoading = false,
                        )
                    }
                }
            }.onFailure {
                intent {
                    reduce { state.copy(isLoading = false) }
                    postSideEffect(DetailSideEffect.ShowToast(DetailScreenActionState.BURY_FAILED))
                }
            }
        }
    }


    override fun onAction(action: DetailAction) {
        when (action) {
            is DetailAction.MemberSectionClicked -> intent { postSideEffect(DetailSideEffect.NavigateToFriend(action.id)) }
            is DetailAction.MessageSectionClicked -> intent {
                val sideEffect = when (state.data?.capsule?.timeCapsuleStatus) {
                    TimeCapsuleStatus.BEFOREBURIED -> DetailSideEffect.NavigateToMessage(action.id)
                    TimeCapsuleStatus.BURIED -> DetailSideEffect.ShowToast(DetailScreenActionState.ALREADY_BURIED)
                    TimeCapsuleStatus.OPENED -> DetailSideEffect.NavigateToMemory(action.id)
                    null -> return@intent
                }

                postSideEffect(sideEffect)
            }
            is DetailAction.ManagementClicked -> intent { postSideEffect(DetailSideEffect.NavigateToManagement(action.id, action.title)) }
            is DetailAction.MemoryClicked -> intent { postSideEffect(DetailSideEffect.NavigateToMemory(action.id)) }
            DetailAction.BackClicked -> intent { postSideEffect(DetailSideEffect.NavigateToBack) }
            is DetailAction.BuryConfirmClicked -> buryTimeCapsule(action.openedAt)
            is DetailAction.WateringClicked -> intent { postSideEffect(DetailSideEffect.NavigateToWatering(action.id))}
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(capsuleId: Long): DetailViewModel
    }
}

@Immutable
data class DetailUiState(
    override val data: TimeCapsuleData? = null,
    override val isLoading: Boolean = false,
) : DataUiState<TimeCapsuleData>

@Immutable
data class TimeCapsuleData(
    val capsule: TimeCapsuleResponse? = null,
    val collaborators: TimeCapsuleCollaboratorsResponse? = null,
)

sealed interface DetailAction {
    data class MemberSectionClicked(val id: Long) : DetailAction
    data class MessageSectionClicked(val id: Long) : DetailAction
    data class ManagementClicked(val id: Long, val title: String) : DetailAction
    data class MemoryClicked(val id: Long) : DetailAction
    data object BackClicked : DetailAction
    data class BuryConfirmClicked(val openedAt: LocalDate) : DetailAction
    data class WateringClicked(val id: Long) : DetailAction
}

sealed interface DetailSideEffect {
    data class NavigateToFriend(val id: Long) : DetailSideEffect
    data class NavigateToMessage(val id: Long) : DetailSideEffect
    data class NavigateToMemory(val id: Long) : DetailSideEffect
    data class NavigateToManagement(val id: Long, val title: String) : DetailSideEffect
    data class NavigateToWatering(val id: Long) : DetailSideEffect
    data object NavigateToBack : DetailSideEffect
    data class NavigateToOpen(val id: Long) : DetailSideEffect
    data class ShowToast(val state: DetailScreenActionState) : DetailSideEffect
}
