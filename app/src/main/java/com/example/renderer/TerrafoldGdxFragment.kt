package com.example.renderer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.badlogic.gdx.backends.android.AndroidFragmentApplication

/**
 * Official libGDX Fragment host embedded cleanly beneath the Jetpack Compose HUD layer.
 */
class TerrafoldGdxFragment : AndroidFragmentApplication() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useGyroscope = false
            useImmersiveMode = false
            numSamples = 0
            r = 8; g = 8; b = 8; a = 8
        }
        val engine = TerrafoldGdxBridge.activeEngine
            ?: return View(requireContext())
        return initializeForView(TerrafoldGdxGame(engine), config)
    }
}

object TerrafoldGdxBridge {
    @Volatile
    var activeEngine: Terrafold2DEngine? = null
}
