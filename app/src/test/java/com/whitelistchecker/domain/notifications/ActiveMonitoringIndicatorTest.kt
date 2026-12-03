package com.whitelistchecker.domain.notifications

import com.whitelistchecker.R
import com.whitelistchecker.domain.model.WhitelistState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveMonitoringIndicatorTest {
    @Test
    fun mapsAllStatesAndMissingResultToDistinctLabelsAndSemanticColors() {
        val cases = mapOf(
            null to MonitoringStatusPresentation(R.string.active_monitoring_notification_no_result, R.color.monitoring_indicator_neutral, R.drawable.ic_stat_network_unknown),
            WhitelistState.UNKNOWN to MonitoringStatusPresentation(R.string.home_result_state_unknown, R.color.monitoring_indicator_neutral, R.drawable.ic_stat_network_unknown),
            WhitelistState.WHITELIST_OFF to MonitoringStatusPresentation(R.string.home_result_state_whitelist_off, R.color.monitoring_indicator_green, R.drawable.ic_stat_network_available),
            WhitelistState.WHITELIST_ON to MonitoringStatusPresentation(R.string.home_result_state_whitelist_on, R.color.monitoring_indicator_red, R.drawable.ic_stat_network_unavailable),
            WhitelistState.NO_MOBILE_INTERNET to MonitoringStatusPresentation(R.string.home_result_state_no_mobile_internet, R.color.monitoring_indicator_red, R.drawable.ic_stat_network_unavailable),
            WhitelistState.MOBILE_DNS_FAILURE to MonitoringStatusPresentation(R.string.home_result_state_mobile_dns_failure, R.color.monitoring_indicator_orange, R.drawable.ic_stat_network_warning),
            WhitelistState.PARTIAL_PROBLEM to MonitoringStatusPresentation(R.string.home_result_state_partial_problem, R.color.monitoring_indicator_orange, R.drawable.ic_stat_network_warning),
            WhitelistState.CELLULAR_NETWORK_UNAVAILABLE to MonitoringStatusPresentation(R.string.home_result_state_cellular_unavailable, R.color.monitoring_indicator_neutral, R.drawable.ic_stat_network_unknown),
        )
        assertEquals(WhitelistState.entries.toSet(), cases.keys.filterNotNull().toSet())
        cases.forEach { (state, expected) ->
            val presentation = monitoringStatusPresentation(state)
            assertEquals(expected, presentation)
            assertEquals(expected.statusIconRes, presentation.smallIconRes(true))
            assertEquals(R.drawable.ic_stat_whitelist, presentation.smallIconRes(false))
        }
        assertEquals(cases.size, cases.values.map { it.labelRes }.toSet().size)
        assertEquals(4, cases.values.map { it.statusIconRes }.toSet().size)
    }

    @Test
    fun startingAndAlreadyRunningKeepLastCompletedMeasurementAndTimestamp() {
        val indicator = ActiveMonitoringIndicator()
        assertNull(indicator.measurement)
        val first = requireNotNull(indicator.beginCheck())
        assertNull(indicator.measurement)
        val measurement = MonitoringMeasurement(WhitelistState.WHITELIST_OFF, 100L)
        assertTrue(indicator.complete(first, measurement))
        val second = requireNotNull(indicator.beginCheck())
        assertTrue(indicator.isChecking)
        assertNull(indicator.beginCheck())
        assertEquals(measurement, indicator.measurement)
        assertEquals(R.drawable.ic_stat_network_available, monitoringStatusPresentation(indicator.measurement?.state).smallIconRes(true))
        assertTrue(indicator.alreadyRunning(second))
        assertFalse(indicator.isChecking)
        assertEquals(measurement, indicator.measurement)
        assertEquals(R.drawable.ic_stat_network_available, monitoringStatusPresentation(indicator.measurement?.state).smallIconRes(true))
    }

    @Test
    fun everyCompletedStateReplacesPreviousMeasurementIncludingUnknown() {
        val indicator = ActiveMonitoringIndicator()
        WhitelistState.entries.forEachIndexed { index, state ->
            val previous = indicator.measurement
            val checkId = requireNotNull(indicator.beginCheck())
            assertEquals(previous, indicator.measurement)
            val result = MonitoringMeasurement(state, index.toLong())
            assertTrue(indicator.complete(checkId, result))
            assertEquals(result, indicator.measurement)
        }
        val unknown = MonitoringMeasurement(WhitelistState.UNKNOWN, 100L)
        assertTrue(indicator.complete(requireNotNull(indicator.beginCheck()), unknown))
        assertEquals(unknown, indicator.measurement)
    }

    @Test
    fun staleCompletionAndBusyUpdateCannotOverwriteNewerResult() {
        val indicator = ActiveMonitoringIndicator()
        val first = requireNotNull(indicator.beginCheck())
        assertTrue(indicator.alreadyRunning(first))
        val second = requireNotNull(indicator.beginCheck())
        val latest = MonitoringMeasurement(WhitelistState.NO_MOBILE_INTERNET, 200L)
        assertTrue(indicator.complete(second, latest))
        assertFalse(indicator.complete(first, MonitoringMeasurement(WhitelistState.WHITELIST_OFF, 100L)))
        assertFalse(indicator.alreadyRunning(first))
        assertFalse(indicator.fail(first))
        assertEquals(latest, indicator.measurement)
    }

    @Test
    fun monitoringFailureClearsResultAndAllowsRecovery() {
        val indicator = ActiveMonitoringIndicator()
        indicator.complete(requireNotNull(indicator.beginCheck()), MonitoringMeasurement(WhitelistState.WHITELIST_OFF, 100L))
        assertTrue(indicator.fail(requireNotNull(indicator.beginCheck())))
        assertNull(indicator.measurement)
        assertEquals(R.drawable.ic_stat_network_unknown, monitoringStatusPresentation(indicator.measurement?.state).smallIconRes(true))
        assertFalse(indicator.isChecking)
        val recovered = MonitoringMeasurement(WhitelistState.WHITELIST_ON, 200L)
        assertTrue(indicator.complete(requireNotNull(indicator.beginCheck()), recovered))
        assertEquals(recovered, indicator.measurement)
        val pending = requireNotNull(indicator.beginCheck())
        indicator.clearAfterError()
        assertFalse(indicator.complete(pending, recovered))
        assertNull(indicator.measurement)
    }

    @Test
    fun stopInvalidatesPendingResultAndDisallowsFurtherUpdates() {
        val indicator = ActiveMonitoringIndicator()
        val checkId = requireNotNull(indicator.beginCheck())
        indicator.stop()
        assertTrue(indicator.stopped)
        assertNull(indicator.measurement)
        assertFalse(indicator.complete(checkId, MonitoringMeasurement(WhitelistState.WHITELIST_OFF, 100L)))
        assertFalse(indicator.alreadyRunning(checkId))
        assertFalse(indicator.fail(checkId))
        assertNull(indicator.beginCheck())
    }
}
