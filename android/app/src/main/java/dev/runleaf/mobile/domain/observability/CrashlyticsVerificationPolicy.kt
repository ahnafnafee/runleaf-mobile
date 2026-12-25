package dev.runleaf.mobile

internal object CrashlyticsVerificationPolicy {
    const val ENABLED_METADATA_KEY = "dev.runleaf.mobile.VERIFY_CRASHLYTICS"
    const val EXCEPTION_MESSAGE = "RunleafMobileCrashlyticsVerification"
    const val PREFERENCES_NAME = "release_observability"

    fun markerKey(versionCode: Long): String = "crashlytics_verified_$versionCode"

    fun shouldRecord(
        enabled: Boolean,
        alreadyRecorded: Boolean,
    ): Boolean = enabled && !alreadyRecorded
}
