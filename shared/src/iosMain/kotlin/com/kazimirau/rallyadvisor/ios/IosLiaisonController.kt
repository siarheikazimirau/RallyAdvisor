package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.liaison.GpsFeed
import com.kazimirau.rallyadvisor.liaison.IosGpsPlan
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.liaison.LocationAuthorization
import com.kazimirau.rallyadvisor.liaison.gpsFixFromCoreLocation
import com.kazimirau.rallyadvisor.liaison.iosGpsPlan
import com.kazimirau.rallyadvisor.recce.MonotonicClock
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLAccuracyAuthorization
import platform.CoreLocation.CLActivityTypeAutomotiveNavigation
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import com.kazimirau.rallyadvisor.liaison.facts
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLDistanceFilterNone
import platform.CoreLocation.kCLErrorDenied
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSinceNow
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.NSObject

/**
 * The iOS twin of `LiaisonController` plus `LiaisonService`: asks for the "While Using" permission and feeds
 * [LiaisonModel] from CoreLocation, also with the screen locked (background location mode). Main thread only.
 */
@OptIn(ExperimentalForeignApi::class)
class IosLiaisonController(
    private val model: LiaisonModel,
    private val liaisonIsActive: () -> Boolean,
) {
    private val feed = GpsFeed(model)
    private val manager = CLLocationManager()
    /** Tracking was started and not stopped: the feed receives (also while Location Services is off). */
    private var tracking = false

    /** The manager is delivering updates (false while Location Services is off). */
    private var updating = false

    // `delegate` is a weak reference: this field keeps the object alive.
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            for (item in didUpdateLocations) {
                val location = item as? CLLocation ?: continue
                val (lat, lon) = location.coordinate.useContents { latitude to longitude }
                feed.offer(
                    gpsFixFromCoreLocation(
                        ageMs = (-location.timestamp.timeIntervalSinceNow * 1000).toLong(),
                        nowMonotonicMs = MonotonicClock.nowMs(),
                        latitude = lat,
                        longitude = lon,
                        horizontalAccuracyM = location.horizontalAccuracy,
                        speedMps = location.speed,
                    ),
                )
            }
        }

        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            val servicesOn = CLLocationManager.locationServicesEnabled()
            val stopped = model.state.value.stoppedByUser
            val active = liaisonIsActive() && !stopped
            when (iosGpsPlan(servicesOn, authorization(), auto = true, stoppedByUser = stopped)) {
                // Location Services is off for the whole phone: keep tracking, say "location off", resume when it is on.
                IosGpsPlan.LocationOff -> if (tracking) pauseForLocationOff() else if (active) reportLocationOff()
                IosGpsPlan.Start -> if (active) startTracking() else feed.setLocationEnabled(true)
                // Refused or not yet asked: no permission.
                IosGpsPlan.Wait, IosGpsPlan.Ask, IosGpsPlan.OpenSettings -> {
                    model.setPermission(false)
                    stop()
                }
            }
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            // "Location unknown" is transient: iOS keeps trying. A refusal ends tracking.
            // While Location Services is off iOS also reports "denied": that case is handled by the authorization callback.
            if (didFailWithError.code == kCLErrorDenied && CLLocationManager.locationServicesEnabled()) {
                model.setPermission(false)
                stop()
            }
        }
    }

    init {
        manager.delegate = delegate
    }

    /** Liaison became active, or the app came back to the front: start unless the user stopped it or refused the permission. */
    fun ensureRunning() = start(auto = true)

    /** The user pressed Start GPS. */
    fun userStart() {
        model.clearUserStop()
        start(auto = false)
    }

    /** The user pressed the GPS button while tracking: remembered, tracking stopped. */
    fun userStop() {
        model.stopByUser()
        stop()
    }

    fun stop() {
        if (!tracking) return
        tracking = false
        if (updating) {
            updating = false
            manager.stopUpdatingLocation()
        }
        manager.allowsBackgroundLocationUpdates = false
        feed.stop()
    }

    private fun start(auto: Boolean) {
        val status = authorization()
        when (iosGpsPlan(CLLocationManager.locationServicesEnabled(), status, auto, model.state.value.stoppedByUser)) {
            IosGpsPlan.Wait -> model.setPermission(status.facts().hasPermission)
            IosGpsPlan.LocationOff -> reportLocationOff()
            IosGpsPlan.Start -> startTracking()
            // The answer arrives in locationManagerDidChangeAuthorization.
            IosGpsPlan.Ask -> manager.requestWhenInUseAuthorization()
            IosGpsPlan.OpenSettings -> openSettings()
        }
    }

    private fun startTracking() {
        if (updating) return
        updating = true
        tracking = true
        manager.desiredAccuracy = kCLLocationAccuracyBest
        manager.distanceFilter = kCLDistanceFilterNone
        manager.activityType = CLActivityTypeAutomotiveNavigation
        manager.pausesLocationUpdatesAutomatically = false
        manager.allowsBackgroundLocationUpdates = true
        manager.showsBackgroundLocationIndicator = true
        manager.startUpdatingLocation()
        feed.start(locationEnabled = true)
        // Approximate fixes are kilometres off and are dropped by the accuracy filter: ask for precise ones.
        if (manager.accuracyAuthorization == CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy) {
            manager.requestTemporaryFullAccuracyAuthorizationWithPurposeKey(PURPOSE_KEY)
        }
    }

    /** Tracking was asked for while Location Services is off: report it (no Start button) and wait for the callback. */
    private fun reportLocationOff() {
        if (tracking) return
        tracking = true
        feed.start(locationEnabled = false)
    }

    /** Location Services went off during tracking: stop the manager, keep the tracking state and say "location off". */
    private fun pauseForLocationOff() {
        if (updating) {
            updating = false
            manager.stopUpdatingLocation()
        }
        feed.setLocationEnabled(false)
    }

    private fun authorization(): LocationAuthorization = when (manager.authorizationStatus) {
        kCLAuthorizationStatusAuthorizedWhenInUse -> LocationAuthorization.WhenInUse
        kCLAuthorizationStatusAuthorizedAlways -> LocationAuthorization.Always
        kCLAuthorizationStatusDenied -> LocationAuthorization.Denied
        kCLAuthorizationStatusRestricted -> LocationAuthorization.Restricted
        else -> LocationAuthorization.NotDetermined
    }

    private fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    private companion object {
        /** The key of the text in `NSLocationTemporaryUsageDescriptionDictionary` (Info.plist). */
        const val PURPOSE_KEY = "OdometerPrecise"
    }
}
