package com.idiotfrogs.util.sideEffect

sealed interface AppSideEffect {
    object LoginRequired : AppSideEffect
    data class ShowErrorToast(val errors: List<Throwable>) : AppSideEffect
}
