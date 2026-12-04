// filepath: app/src/main/java/com/onemusic/app/utils/EqualizerHelper.kt
package com.onemusic.app.utils

import com.onemusic.app.rust.RustBridge

object EqualizerHelper {
    fun applyBand(band: Int, gain: Int): Int = RustBridge.rustEqualizerApply(band, gain)
}
