package com.whitelistchecker.domain.notifications

import com.whitelistchecker.R
import com.whitelistchecker.domain.model.WhitelistState

internal data class MonitoringMeasurement(
    val state: WhitelistState,
    val checkedAtMillis: Long,
)

internal data class MonitoringStatusPresentation(
    val labelRes: Int,
    val colorRes: Int,
    val statusIconRes: Int,
) {
    fun smallIconRes(enabled: Boolean): Int =
        if (enabled) statusIconRes else R.drawable.ic_stat_whitelist
}

internal fun monitoringStatusPresentation(state: WhitelistState?): MonitoringStatusPresentation =
    when (state) {
        null -> MonitoringStatusPresentation(R.string.active_monitoring_notification_no_result, R.color.monitoring_indicator_neutral, R.drawable.ic_stat_network_unknown)
        WhitelistState.UNKNOWN -> MonitoringStatusPresentation(R.string.home_result_state_unknown, R.color.monitoring_indicator_neutral, R.drawable.ic_stat_network_unknown)
        WhitelistState.WHITELIST_OFF -> MonitoringStatusPresentation(R.string.home_result_state_whitelist_off, R.color.monitoring_indicator_green, R.drawable.ic_stat_network_available)
        WhitelistState.WHITELIST_ON -> MonitoringStatusPresentation(R.string.home_result_state_whitelist_on, R.color.monitoring_indicator_red, R.drawable.ic_stat_network_unavailable)
        WhitelistState.NO_MOBILE_INTERNET -> MonitoringStatusPresentation(R.string.home_result_state_no_mobile_internet, R.color.monitoring_indicator_red, R.drawable.ic_stat_network_unavailable)
        WhitelistState.MOBILE_DNS_FAILURE -> MonitoringStatusPresentation(R.string.home_result_state_mobile_dns_failure, R.color.monitoring_indicator_orange, R.drawable.ic_stat_network_warning)
        WhitelistState.PARTIAL_PROBLEM -> MonitoringStatusPresentation(R.string.home_result_state_partial_problem, R.color.monitoring_indicator_orange, R.drawable.ic_stat_network_warning)
        WhitelistState.CELLULAR_NETWORK_UNAVAILABLE -> MonitoringStatusPresentation(R.string.home_result_state_cellular_unavailable, R.color.monitoring_indicator_neutral, R.drawable.ic_stat_network_unknown)
    }

/** Session-local notification state; all transitions are confined to the service main dispatcher. */
internal class ActiveMonitoringIndicator {
    private var nextCheckId = 0L
    private var activeCheckId: Long? = null

    var measurement: MonitoringMeasurement? = null
        private set
    var stopped: Boolean = false
        private set
    val isChecking: Boolean
        get() = activeCheckId != null

    fun beginCheck(): Long? {
        if (stopped || isChecking) return null
        return (++nextCheckId).also { activeCheckId = it }
    }

    fun complete(checkId: Long, result: MonitoringMeasurement): Boolean {
        if (!finish(checkId)) return false
        measurement = result
        return true
    }

    fun alreadyRunning(checkId: Long): Boolean = finish(checkId)

    fun fail(checkId: Long): Boolean {
        if (!finish(checkId)) return false
        measurement = null
        return true
    }

    fun clearAfterError() {
        if (stopped) return
        activeCheckId = null
        measurement = null
    }

    fun stop() {
        stopped = true
        activeCheckId = null
        measurement = null
    }

    private fun finish(checkId: Long): Boolean {
        if (stopped || activeCheckId != checkId) return false
        activeCheckId = null
        return true
    }
}
