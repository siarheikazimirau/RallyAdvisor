package com.kazimirau.rallyadvisor.ios

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIApplication
import platform.UIKit.UIInterfaceOrientationMaskAllButUpsideDown
import platform.UIKit.UIInterfaceOrientationMaskPortrait
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneGeometryPreferencesIOS
import platform.UIKit.setNeedsUpdateOfSupportedInterfaceOrientations

/** Asks the window to turn to portrait now (Recce) or to follow the phone again; the app delegate answers the mask. */
@OptIn(ExperimentalForeignApi::class)
internal fun applyOrientationLock(portrait: Boolean) {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull() as? UIWindowScene ?: return
    // iOS 16: make UIKit ask the app delegate for the supported orientations again (the old rotation call is deprecated).
    (scene.keyWindow ?: scene.windows.firstOrNull() as? UIWindow)?.rootViewController?.setNeedsUpdateOfSupportedInterfaceOrientations()
    val mask = if (portrait) UIInterfaceOrientationMaskPortrait else UIInterfaceOrientationMaskAllButUpsideDown
    scene.requestGeometryUpdateWithPreferences(UIWindowSceneGeometryPreferencesIOS(interfaceOrientations = mask)) { }
}
