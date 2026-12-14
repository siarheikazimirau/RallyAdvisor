package com.kazimirau.rallyadvisor.liaison

/**
 * Whether the system has stopped showing the location permission dialog ("don't ask again").
 * [rationaleBefore] and [rationaleAfter] are `shouldShowRequestPermissionRationale` read right before launching the
 * request and in its denial callback; [askedBefore] is true when an EARLIER request had already been launched (it must
 * be remembered across processes). Once the user has refused for good the system rejects the request without a dialog,
 * so both rationale flags are false; that is told apart from a dismissed first dialog only by [askedBefore].
 */
fun isPermanentlyDenied(rationaleBefore: Boolean, rationaleAfter: Boolean, askedBefore: Boolean): Boolean =
    !rationaleAfter && (rationaleBefore || askedBefore)

/** What the Android layer does when GPS tracking should start. [Wait]: nothing now, only report the permission. */
enum class GpsStartAction { Wait, Start, Ask, OpenSettings }

/**
 * Decides how to start GPS. [auto] is a start the user did not ask for (Liaison became active, or the app came back to
 * the front): it respects the user's Stop ([stoppedByUser]) and does not ask again after a refusal ([asked]). A start
 * the user asked for ([auto] false) asks again, or opens the system settings once the denial is [permanent].
 * [asked] is true when a permission request was launched earlier, also in another process.
 */
fun gpsStartAction(auto: Boolean, stoppedByUser: Boolean, hasPermission: Boolean, asked: Boolean, permanentlyDenied: Boolean): GpsStartAction =
    when {
        auto && stoppedByUser -> GpsStartAction.Wait
        auto && !hasPermission && asked -> GpsStartAction.Wait
        hasPermission -> GpsStartAction.Start
        permanentlyDenied -> GpsStartAction.OpenSettings
        else -> GpsStartAction.Ask
    }
