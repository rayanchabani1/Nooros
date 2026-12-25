package com.example.ps4

import android.content.Context

/**
 * Compatibility facade delegating cleanly to NoorHubProbe and NoorHubSessionManager (NoorOS 0.1.3).
 */
class NoorHubEngine(
    context: Context,
    val probe: NoorHubProbe = NoorHubProbe(context),
    val sessionManager: NoorHubSessionManager = NoorHubSessionManager(probe, NoorHubStore(context))
) {
    fun getPhoneLanIpv4(): String? = probe.getPhoneLanIpv4()
    fun subnetMatches(phoneIp: String?, ps4Ip: String): Boolean? = probe.subnetMatches(phoneIp, ps4Ip)

    suspend fun probeAllCapabilities(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta
    ): NoorHubCapabilityReport = probe.probeAllCapabilities(
        profile = profile,
        meta = meta,
        checkSessionRemote = { sessionManager.checkRemoteSessionInstalled(it) }
    )

    suspend fun deployTempSession(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        report: NoorHubCapabilityReport?,
        duration: NoorHubSessionDuration
    ): Result<NoorHubTempSession> =
        sessionManager.deployTempSession(profile, meta, report, duration).map { it.first }

    suspend fun removeTempSession(profile: Ps4DeviceProfile): Result<Unit> =
        sessionManager.removeTempSession(profile).map { Unit }

    fun formatFullDiagnostics(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        report: NoorHubCapabilityReport?
    ): String = probe.formatFullDiagnostics(profile, meta, report)

    fun isBatteryLowForBigTransfer(): Boolean = probe.isBatteryLowForBigTransfer()
}
