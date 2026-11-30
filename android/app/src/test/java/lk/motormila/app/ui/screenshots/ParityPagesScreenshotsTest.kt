package lk.motormila.app.ui.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import lk.motormila.app.ui.docs.CookieNoticeScreen
import lk.motormila.app.ui.docs.HowWePriceScreen
import lk.motormila.app.ui.transfer.SafeTransferScreen
import lk.motormila.app.ui.trust.BotInfoScreen
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MotormilaTheme
import org.junit.Rule
import org.junit.Test

/**
 * Review shots of the pages added for website parity in 2.0.0 that need no
 * ViewModel, so Paparazzi can compose them directly.
 *
 *   cd android && MM_PARITY=1 ./gradlew :app:recordPaparazziDirectDebug \
 *     --tests '*ParityPagesScreenshotsTest*'
 */
class ParityPagesScreenshotsTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6)

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        org.junit.Assume.assumeTrue(System.getenv("MM_PARITY") == "1")
        paparazzi.snapshot(name = "${name}_${if (dark) "dark" else "light"}") {
            MotormilaTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(MmColors.current.background)) { content() }
            }
        }
    }

    @Test fun how_we_price_light() = shot("how_we_price", false) { HowWePriceScreen(onBack = {}) }

    @Test fun how_we_price_dark() = shot("how_we_price", true) { HowWePriceScreen(onBack = {}) }

    @Test fun cookies_light() = shot("cookies", false) { CookieNoticeScreen(onBack = {}) }

    @Test fun cookies_dark() = shot("cookies", true) { CookieNoticeScreen(onBack = {}) }

    @Test fun bot_light() = shot("bot", false) { BotInfoScreen(onBack = {}) }

    @Test fun bot_dark() = shot("bot", true) { BotInfoScreen(onBack = {}) }

    @Test fun safe_transfer_light() = shot("safe_transfer", false) { SafeTransferScreen(onBack = {}) }

    @Test fun safe_transfer_dark() = shot("safe_transfer", true) { SafeTransferScreen(onBack = {}) }
}
