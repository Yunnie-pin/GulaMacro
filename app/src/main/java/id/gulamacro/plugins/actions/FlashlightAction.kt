package id.gulamacro.plugins.actions

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireOneOf

/** Params: state ("on"/"off"). */
class FlashlightAction(context: Context) : ActionExecutor {
    override val type = "flashlight"

    private val cameras = context.getSystemService(CameraManager::class.java)

    override suspend fun execute(config: ActionConfig) {
        val on = config.params.requireOneOf("state", setOf("on", "off")) == "on"
        val cameraId = checkNotNull(
            cameras.cameraIdList.firstOrNull {
                cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            },
        ) { "This device has no flashlight" }
        cameras.setTorchMode(cameraId, on)
    }
}
