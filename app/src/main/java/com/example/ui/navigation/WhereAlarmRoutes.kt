package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface WhereAlarmRoute {
    @Serializable
    data object Splash : WhereAlarmRoute

    @Serializable
    data object Onboarding : WhereAlarmRoute

    @Serializable
    data object Permissions : WhereAlarmRoute

    @Serializable
    data object Dashboard : WhereAlarmRoute

    @Serializable
    data class CreateAlarm(val alarmId: String? = null) : WhereAlarmRoute

    @Serializable
    data object MapPicker : WhereAlarmRoute

    @Serializable
    data object SavedAlarms : WhereAlarmRoute

    @Serializable
    data object History : WhereAlarmRoute

    @Serializable
    data object Settings : WhereAlarmRoute

    @Serializable
    data object Diagnostics : WhereAlarmRoute
}
