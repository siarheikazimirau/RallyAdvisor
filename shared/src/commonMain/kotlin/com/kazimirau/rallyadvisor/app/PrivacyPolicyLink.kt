package com.kazimirau.rallyadvisor.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

/** The privacy policy page linked from the app and from the Google Play listing. */
const val PRIVACY_POLICY_URL = "https://siarheikazimirau.github.io/rallyadvisor-privacy/"

/** The underlined "Privacy policy" link; shown on the settings screens only. */
@Composable
internal fun PrivacyPolicyLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        stringResource(Res.string.privacy_policy),
        modifier.clickable(role = Role.Button) {
            // No browser installed (or a locked-down profile) must not crash the app.
            runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) }
        }.padding(vertical = 8.dp),
        color = RallyColors.caption,
        fontSize = 14.sp,
        fontFamily = LocalRallyFonts.current.caption,
        textDecoration = TextDecoration.Underline,
    )
}
