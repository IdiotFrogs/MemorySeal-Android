package com.idiotfrogs.analytics

import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CrashlyticsTracker @Inject constructor() {
    private val crashlytics = FirebaseCrashlytics.getInstance()

    fun setEntrySource(source: EntrySource) {
        crashlytics.setCustomKey("entry_source", source.name.lowercase())
    }

    fun setOperationStep(operation: CrashOperation, step: CrashStep) {
        val keys = CustomKeysAndValues.Builder()
            .putString("operation", operation.name.lowercase())
            .putString("step", step.name.lowercase())
            .build()
        crashlytics.setCustomKeys(keys)
    }
}

enum class EntrySource {
    LAUNCHER,
    PUSH,
    INVITE_LINK,
}

enum class CrashOperation {
    JOIN_INVITE,
    CREATE_CAPSULE,
    ADD_MESSAGE,
}

enum class CrashStep {
    LINK_RECEIVED,
    SUBMIT,
    AWAITING_LOGIN,
    OPEN_DETAIL,
    REFRESH,
    REFRESH_FAILED,
    COMPLETE,
    FAILED,
}
