package com.meta.wearable.dat.externalsampleapps.cameraaccess.wearables

import android.content.Context
import com.meta.wearable.dat.camera.addCamera
import com.meta.wearable.dat.camera.types.*
import com.meta.wearable.dat.core.Wearables
import com.meta.wearable.dat.core.selectors.DeviceSelector
import com.meta.wearable.dat.core.session.DeviceSessionState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class DatCameraSession(selector: DeviceSelector, configuration: StreamConfiguration, scope: CoroutineScope) {
    private val session = Wearables.createSession(selector).getOrNull()
    private val job = SupervisorJob(scope.coroutineContext[Job])
    private val worker = CoroutineScope(scope.coroutineContext + job)
    private var camera: com.meta.wearable.dat.camera.Camera? = null
    private val states = MutableStateFlow(StreamState.STARTING)
    val state = states.asStateFlow()
    private val frames = MutableSharedFlow<VideoFrame>(extraBufferCapacity = 1)
    val videoStream = frames.asSharedFlow()
    init {
        val s = session
        if (s == null) states.value = StreamState.STOPPED
        else {
            worker.launch { s.errors.collect { states.value = StreamState.STOPPED } }
            worker.launch {
                s.state.collect { status ->
                    if (status == DeviceSessionState.STARTED && camera == null) {
                        val c = s.addCamera(configuration).getOrNull()
                        if (c == null) states.value = StreamState.STOPPED
                        else {
                            camera = c
                            worker.launch { c.stream.state.collect { states.value = it } }
                            worker.launch { c.stream.videoStream.collect { frames.emit(it) } }
                            c.stream.start().onFailure { _, _ -> states.value = StreamState.STOPPED }
                        }
                    } else if (status == DeviceSessionState.STOPPED) states.value = StreamState.STOPPED
                }
            }
            s.start()
        }
    }
    suspend fun capturePhoto() = camera?.stream?.capturePhoto()
    fun close() {
        job.cancel()
        session?.stop()
        camera = null
        states.value = StreamState.STOPPED
    }
}
