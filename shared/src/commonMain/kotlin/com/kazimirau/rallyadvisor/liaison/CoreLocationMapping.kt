package com.kazimirau.rallyadvisor.liaison

/**
 * One CoreLocation fix as a [GpsFix]. [ageMs] is how old the fix already is (a negative age counts as 0) and
 * [nowMonotonicMs] the monotonic "now", so the fix gets a time on the monotonic scale the model uses. CoreLocation marks
 * an invalid accuracy and an invalid speed with a negative number: those become "no accuracy" and "no speed".
 */
fun gpsFixFromCoreLocation(
    ageMs: Long,
    nowMonotonicMs: Long,
    latitude: Double,
    longitude: Double,
    horizontalAccuracyM: Double,
    speedMps: Double,
): GpsFix = GpsFix(
    timeMs = nowMonotonicMs - ageMs.coerceAtLeast(0L),
    latitude = latitude,
    longitude = longitude,
    accuracyM = if (horizontalAccuracyM >= 0) horizontalAccuracyM.toFloat() else Float.MAX_VALUE,
    speedMps = if (speedMps >= 0) speedMps.toFloat() else null,
)

/** The iOS location authorization status, as the platform reports it. */
enum class LocationAuthorization { NotDetermined, Restricted, Denied, WhenInUse, Always }

/** The three facts [gpsStartAction] needs. On iOS the system keeps them, so nothing is stored by the app. */
data class PermissionFacts(val hasPermission: Boolean, val asked: Boolean, val permanentlyDenied: Boolean)

fun LocationAuthorization.facts(): PermissionFacts = PermissionFacts(
    hasPermission = this == LocationAuthorization.WhenInUse || this == LocationAuthorization.Always,
    asked = this != LocationAuthorization.NotDetermined,
    permanentlyDenied = this == LocationAuthorization.Denied || this == LocationAuthorization.Restricted,
)

/** What the iOS controller does when GPS should start. [LocationOff]: report "location is off" and wait for it to come back. */
enum class IosGpsPlan { Wait, LocationOff, Start, Ask, OpenSettings }

/**
 * [gpsStartAction] plus the one thing iOS adds: with Location Services switched off for the whole phone iOS reports the
 * status "denied", which is not a refusal by the user. That case must show "location is off" and must neither ask again
 * nor send the user to the app's Settings page, where the permission is fine. A user's Stop still wins over an auto start.
 */
fun iosGpsPlan(servicesOn: Boolean, status: LocationAuthorization, auto: Boolean, stoppedByUser: Boolean): IosGpsPlan {
    if (auto && stoppedByUser) return IosGpsPlan.Wait
    if (!servicesOn) return IosGpsPlan.LocationOff
    val f = status.facts()
    return when (gpsStartAction(auto, stoppedByUser, f.hasPermission, f.asked, f.permanentlyDenied)) {
        GpsStartAction.Wait -> IosGpsPlan.Wait
        GpsStartAction.Start -> IosGpsPlan.Start
        GpsStartAction.Ask -> IosGpsPlan.Ask
        GpsStartAction.OpenSettings -> IosGpsPlan.OpenSettings
    }
}
