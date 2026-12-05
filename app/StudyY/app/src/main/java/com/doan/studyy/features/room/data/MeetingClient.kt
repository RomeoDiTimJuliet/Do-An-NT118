package com.doan.studyy.features.room.data

import android.content.Context
import com.doan.studyy.R
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import livekit.org.webrtc.RendererCommon
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import io.livekit.android.room.participant.Participant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Cau noi giua UI (Java) va LiveKit (Kotlin, coroutine). Giu mot [Room] duy nhat
 * song ngoai vong doi Fragment: mo Menu / Thiet bi se huy view cua phong goi,
 * nhung cuoc goi phai tiep tuc. Chi [leave] moi ngat cuoc goi.
 */
object MeetingClient {

    class Person(
        @JvmField val identity: String,
        @JvmField val name: String,
        @JvmField val local: Boolean,
        @JvmField val speaking: Boolean,
        @JvmField val micOn: Boolean,
        @JvmField val cameraOn: Boolean,
        @JvmField val screenOn: Boolean,
    )

    interface Listener {
        fun onChanged()
        fun onFailed(message: String)
        fun onShareFailed(message: String) {}
    }

    private var scope: CoroutineScope? = null
    private var room: Room? = null
    private var roomName: String? = null
    private var listener: Listener? = null

    @JvmStatic
    @get:JvmName("isActive")
    val active: Boolean get() = room != null

    @JvmStatic
    fun currentRoom(): String? = roomName

    @JvmStatic
    fun setListener(value: Listener?) {
        listener = value
    }

    /** Chi go listener neu slot van la cua [value]; man hinh moi co the da dang ky truoc khi man cu bi huy. */
    @JvmStatic
    fun clearListener(value: Listener) {
        if (listener === value) listener = null
    }

    /** Vao phong. Neu dang o dung phong nay thi bo qua (mo lai man hinh sau khi vao Menu). */
    @JvmStatic
    fun join(context: Context, url: String, token: String, name: String) {
        if (room != null && roomName == name) {
            listener?.onChanged()
            return
        }
        leave()
        val app = context.applicationContext
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = s
        roomName = name
        s.launch {
            try {
                val r = LiveKit.create(app)
                room = r
                launch { r.events.events.collect { listener?.onChanged() } }
                r.connect(url, token)
                runCatching { r.localParticipant.setMicrophoneEnabled(true) }
                listener?.onChanged()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                leave()
                listener?.onFailed(e.message ?: "Không kết nối được phòng gọi")
            }
        }
    }

    @JvmStatic
    fun people(): List<Person> {
        val r = room ?: return emptyList()
        val out = ArrayList<Person>()
        out.add(toPerson(r.localParticipant, true))
        for (p in r.remoteParticipants.values) {
            out.add(toPerson(p, false))
        }
        return out
    }

    private fun toPerson(p: Participant, local: Boolean): Person {
        val id = p.identity?.value ?: ""
        val name = p.name?.takeIf { it.isNotBlank() } ?: id
        return Person(id, name, local, p.isSpeaking, p.isMicrophoneEnabled, p.isCameraEnabled, p.isScreenShareEnabled)
    }

    @JvmStatic
    fun isMicOn(): Boolean = room?.localParticipant?.isMicrophoneEnabled ?: false

    @JvmStatic
    fun isCameraOn(): Boolean = room?.localParticipant?.isCameraEnabled ?: false

    @JvmStatic
    fun toggleMic() {
        val r = room ?: return
        scope?.launch {
            runCatching { r.localParticipant.setMicrophoneEnabled(!r.localParticipant.isMicrophoneEnabled) }
            listener?.onChanged()
        }
    }

    @JvmStatic
    fun toggleCamera() {
        val r = room ?: return
        scope?.launch {
            runCatching { r.localParticipant.setCameraEnabled(!r.localParticipant.isCameraEnabled) }
            listener?.onChanged()
        }
    }

    @JvmStatic
    fun isScreenSharing(): Boolean = room?.localParticipant?.isScreenShareEnabled ?: false

    /** Bat chia se man hinh; [permissionData] la Intent tra ve tu MediaProjection. */
    @JvmStatic
    fun startScreenShare(permissionData: android.content.Intent) {
        val r = room ?: return
        scope?.launch {
            try {
                r.localParticipant.setScreenShareEnabled(
                    true,
                    io.livekit.android.room.track.screencapture.ScreenCaptureParams(permissionData),
                )
            } catch (e: Exception) {
                listener?.onShareFailed(e.message ?: "Không chia sẻ được màn hình")
            }
            listener?.onChanged()
        }
    }

    @JvmStatic
    fun stopScreenShare() {
        val r = room ?: return
        scope?.launch {
            runCatching { r.localParticipant.setScreenShareEnabled(false) }
            listener?.onChanged()
        }
    }

    // View nao da duoc initVideoRenderer (chi duoc goi mot lan tren moi view).
    private val ready: MutableSet<TextureViewRenderer> =
        java.util.Collections.newSetFromMap(java.util.WeakHashMap())

    /**
     * Gan video cua [identity] vao [view]: man hinh chia se neu co, khong thi camera.
     * Goi lai nhieu lan an toan: cung track thi khong lam gi. Tra ve true khi co track de ve.
     */
    @JvmStatic
    fun bindVideo(view: TextureViewRenderer, identity: String): Boolean {
        val r = room ?: return false
        val p: io.livekit.android.room.participant.Participant? =
            if (r.localParticipant.identity?.value == identity) r.localParticipant
            else r.remoteParticipants.values.firstOrNull { it.identity?.value == identity }
        val screenTrack = p?.getTrackPublication(Track.Source.SCREEN_SHARE)?.track as? VideoTrack
        val track = screenTrack ?: p?.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
        val screen = screenTrack != null

        val current = view.getTag(R.id.trv_meeting_video) as? VideoTrack
        if (current === track) return track != null
        current?.removeRenderer(view)
        view.setTag(R.id.trv_meeting_video, track)
        if (track == null) return false

        if (ready.add(view)) r.initVideoRenderer(view)
        view.setScalingType(
            if (screen) RendererCommon.ScalingType.SCALE_ASPECT_FIT
            else RendererCommon.ScalingType.SCALE_ASPECT_FILL,
        )
        view.setMirror(p === r.localParticipant && !screen)
        track.addRenderer(view)
        return true
    }

    /** Go sink va giai phong renderer; goi khi view bi huy hoac ve lai tile. */
    @JvmStatic
    fun releaseVideo(view: TextureViewRenderer) {
        (view.getTag(R.id.trv_meeting_video) as? VideoTrack)?.removeRenderer(view)
        view.setTag(R.id.trv_meeting_video, null)
        if (ready.remove(view)) view.release()
    }

    @JvmStatic
    fun leave() {
        room?.disconnect()
        room?.release()
        room = null
        roomName = null
        scope?.cancel()
        scope = null
    }
}
