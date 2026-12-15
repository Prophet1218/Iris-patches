package app.iris.patches.instagram

import app.iris.patches.shared.Constants.COMPATIBILITY_INSTAGRAM
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.patch.patch
import java.util.logging.Logger

/**
 * Instagram's choice between a SurfaceView and a TextureView for a video: the static
 * (UserSession, String) -> boolean method that reads the phone model (found thanks to HushGram's
 * VideoSurfacePatch, GPLv3). LX/06As;->A01 in 457.0.0.55.73.
 */
object VideoSurfaceChoiceFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Lcom/instagram/common/session/UserSession;", "Ljava/lang/String;"),
    filters = listOf(
        fieldAccess(definingClass = "Landroid/os/Build;", name = "MODEL")
    )
)

@Suppress("unused")
val videoTexturePatch = patch(
    name = "Glass over videos",
    description = "Plays videos on a TextureView instead of a SurfaceView, so the liquid glass bars " +
        "refract videos too instead of looking solid over them. HDR videos play at normal brightness.",
    default = true
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        // A newer Instagram may have changed this method: then videos stay as they are (the glass
        // looks solid over them) instead of the whole patching failing.
        val method = VideoSurfaceChoiceFingerprint.methodOrNull
        if (method == null) {
            Logger.getLogger("GlassOverVideos").warning(
                "Glass over videos: Instagram's video surface choice was not found in this version, skipped"
            )
            return@execute
        }
        // always answer "no SurfaceView"
        method.addInstructions(
            0,
            """
                const/4 v0, 0x0
                return v0
            """
        )
    }
}
