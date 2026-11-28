package com.example.live

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.example.data.models.ClassroomParticipant
import com.example.data.models.ClassroomSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Built-in real WebRTC peer-to-peer audio/video engine for HQA Live Rooms.
 * - Runs all PeerConnectionFactory, camera capture, and SDP state mutations on a dedicated
 *   single-threaded engine dispatcher so UI composition & rendering remain instant.
 * - Implements Perfect Negotiation (polite/impolite tie-breaker + glare rollback + seamless
 *   RtpSender track replacement on Camera2 -> Camera1 fallback or delayed permissions),
 *   so Teacher and Parent cameras remain strictly independent and mutually active.
 */
class LiveClassroomWebRtcManager(
    private val context: Context,
    private val myUid: String,
    private val sessionId: String,
    private val classId: String,
    private val onSendSignal: suspend (ClassroomSignal) -> Unit,
    private val onConsumeSignal: suspend (String) -> Unit
) {
    private val engineExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "HQA-WebRTC-Engine").apply { isDaemon = true }
    }
    private val engineDispatcher = engineExecutor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + engineDispatcher)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tag = "HQALiveWebRTC"

    val eglBase: EglBase = EglBase.create()

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = audioManager?.mode ?: AudioManager.MODE_NORMAL
    private var previousSpeakerState: Boolean = audioManager?.isSpeakerphoneOn ?: false

    private var factory: PeerConnectionFactory? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var videoCapturer: VideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var isFrontCamera = true
    @Volatile
    private var isDisposed = false
    private var mediaInitialized = false
    private var desiredMicOn = false
    private var desiredCamOn = true

    private val peers = ConcurrentHashMap<String, PeerConnection>()
    private val pendingIceCandidates = ConcurrentHashMap<String, MutableList<IceCandidate>>()
    private val remoteDescriptionsSet = ConcurrentHashMap<String, Boolean>()
    private val processedSignalIds = ConcurrentHashMap.newKeySet<String>()
    private val initiatorOffersSent = ConcurrentHashMap.newKeySet<String>()
    private val makingOffer = ConcurrentHashMap<String, Boolean>()
    private val pendingRenegotiate = ConcurrentHashMap<String, Boolean>()
    private var latestParticipants: List<ClassroomParticipant> = emptyList()

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _peerStates = MutableStateFlow<Map<String, String>>(emptyMap())
    val peerStates: StateFlow<Map<String, String>> = _peerStates.asStateFlow()

    private val _cameraAvailable = MutableStateFlow(false)
    val cameraAvailable: StateFlow<Boolean> = _cameraAvailable.asStateFlow()

    private val _firstCameraFrameReceived = MutableStateFlow(false)
    val firstCameraFrameReceived: StateFlow<Boolean> = _firstCameraFrameReceived.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _engineError = MutableStateFlow<String?>(null)
    val engineError: StateFlow<String?> = _engineError.asStateFlow()

    private var usedCamera1Fallback = false
    private var captureWidth = 480
    private var captureHeight = 360
    private var captureFps = 24
    private var isCaptureRunning = false

    fun initializeMedia(
        hasAudioPermission: Boolean,
        hasCameraPermission: Boolean,
        startMicOn: Boolean,
        startCamOn: Boolean
    ) {
        if (isDisposed) return
        scope.launch {
            if (isDisposed) return@launch
            desiredMicOn = startMicOn && hasAudioPermission
            desiredCamOn = startCamOn && hasCameraPermission
            try {
                if (factory == null) {
                    ensureFactoryInitialized()
                }
                if (!mediaInitialized) {
                    configureCommunicationAudio(true)
                    if (hasAudioPermission) {
                        createLocalAudioTrack(desiredMicOn)
                    }
                    if (hasCameraPermission) {
                        setupCameraTrack(desiredCamOn, preferCamera1 = false)
                    }
                    mediaInitialized = true
                    if (latestParticipants.isNotEmpty()) {
                        syncParticipantsInternal(latestParticipants)
                    }
                } else {
                    if (hasAudioPermission && localAudioTrack == null) {
                        createLocalAudioTrack(desiredMicOn)
                    } else {
                        runCatching { localAudioTrack?.setEnabled(desiredMicOn) }
                    }
                    if (hasCameraPermission && _localVideoTrack.value == null) {
                        setupCameraTrack(desiredCamOn, preferCamera1 = false)
                    } else {
                        setCameraEnabledInternal(desiredCamOn)
                    }
                    attachLocalTracksToExistingPeers()
                }
            } catch (t: Throwable) {
                Log.e(tag, "Media initialization issue", t)
                _engineError.value = "Audio/Video setup note: ${t.localizedMessage ?: "Device media fallback active"}"
            }
        }
    }

    private fun ensureFactoryInitialized() {
        val initOptions = PeerConnectionFactory.InitializationOptions.builder(context)
            .setEnableInternalTracer(false)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(initOptions)

        val audioDeviceModule = JavaAudioDeviceModule.builder(context)
            .setUseHardwareAcousticEchoCanceler(true)
            .setUseHardwareNoiseSuppressor(true)
            .createAudioDeviceModule()

        val encoderFactory = DefaultVideoEncoderFactory(
            eglBase.eglBaseContext,
            true,
            true
        )
        val decoderFactory = DefaultVideoDecoderFactory(eglBase.eglBaseContext)

        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(audioDeviceModule)
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .createPeerConnectionFactory()

        audioDeviceModule.release()
    }

    private fun createLocalAudioTrack(enabled: Boolean) {
        val f = factory ?: return
        val aConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        audioSource = f.createAudioSource(aConstraints)
        localAudioTrack = f.createAudioTrack("HQA_AUDIO_$myUid", audioSource).apply {
            setEnabled(enabled)
        }
    }

    private fun setupCameraTrack(startEnabled: Boolean, preferCamera1: Boolean) {
        val f = factory ?: return
        _firstCameraFrameReceived.value = false

        val useCamera2 = !preferCamera1 && runCatching { Camera2Enumerator.isSupported(context) }.getOrDefault(false)
        val primaryEnum: CameraEnumerator = if (useCamera2) Camera2Enumerator(context) else Camera1Enumerator(false)

        var chosenEnum: CameraEnumerator = primaryEnum
        var deviceNames = runCatching { primaryEnum.deviceNames }.getOrDefault(emptyArray())
        if (deviceNames.isEmpty() && useCamera2) {
            chosenEnum = Camera1Enumerator(false)
            deviceNames = runCatching { chosenEnum.deviceNames }.getOrDefault(emptyArray())
            usedCamera1Fallback = true
        }
        if (deviceNames.isEmpty()) {
            _cameraAvailable.value = false
            return
        }

        val preferred = deviceNames.firstOrNull {
            if (isFrontCamera) chosenEnum.isFrontFacing(it) else chosenEnum.isBackFacing(it)
        } ?: deviceNames.firstOrNull() ?: return

        val eventsHandler = object : CameraVideoCapturer.CameraEventsHandler {
            override fun onCameraError(errorDescription: String?) {
                Log.w(tag, "Camera error: $errorDescription")
                if (!usedCamera1Fallback && !isDisposed) {
                    fallbackToCamera1IfNeeded(force = true)
                }
            }

            override fun onCameraDisconnected() {
                Log.w(tag, "Camera disconnected")
            }

            override fun onCameraFreezed(errorDescription: String?) {
                Log.w(tag, "Camera freezed: $errorDescription")
            }

            override fun onCameraOpening(cameraName: String?) {}

            override fun onFirstFrameAvailable() {
                _firstCameraFrameReceived.value = true
                _engineError.value = null
            }

            override fun onCameraClosed() {
                isCaptureRunning = false
            }
        }

        val capturer = runCatching { chosenEnum.createCapturer(preferred, eventsHandler) }.getOrNull()
            ?: if (useCamera2) {
                usedCamera1Fallback = true
                val cam1 = Camera1Enumerator(false)
                val cam1Names = runCatching { cam1.deviceNames }.getOrDefault(emptyArray())
                val cam1Name = cam1Names.firstOrNull {
                    if (isFrontCamera) cam1.isFrontFacing(it) else cam1.isBackFacing(it)
                } ?: cam1Names.firstOrNull()
                cam1Name?.let {
                    chosenEnum = cam1
                    cam1.createCapturer(it, eventsHandler)
                }
            } else {
                null
            }

        if (capturer == null) {
            _cameraAvailable.value = false
            return
        }

        val activeDeviceName = if (chosenEnum is Camera1Enumerator && !useCamera2) {
            chosenEnum.deviceNames.firstOrNull {
                if (isFrontCamera) chosenEnum.isFrontFacing(it) else chosenEnum.isBackFacing(it)
            } ?: preferred
        } else {
            preferred
        }

        // Choose fast, low-latency supported format near 480x360..640x480
        val formats = runCatching { chosenEnum.getSupportedFormats(activeDeviceName) }.getOrNull().orEmpty()
        val bestFormat = formats
            .filter { it.width in 320..960 && it.height in 240..720 }
            .minByOrNull { kotlin.math.abs(it.width - 480) + kotlin.math.abs(it.height - 360) }
            ?: formats.firstOrNull()

        if (bestFormat != null) {
            captureWidth = bestFormat.width.coerceAtLeast(320)
            captureHeight = bestFormat.height.coerceAtLeast(240)
            val rawMaxFps = bestFormat.framerate.max
            val normalizedFps = if (rawMaxFps > 1000) rawMaxFps / 1000 else rawMaxFps
            captureFps = normalizedFps.coerceIn(15, 30)
        } else {
            captureWidth = 480
            captureHeight = 360
            captureFps = 24
        }

        _cameraAvailable.value = true
        videoCapturer = capturer
        val helper = SurfaceTextureHelper.create("HQA_CaptureThread", eglBase.eglBaseContext)
        surfaceTextureHelper = helper
        val vSource = f.createVideoSource(capturer.isScreencast)
        videoSource = vSource
        capturer.initialize(helper, context, vSource.capturerObserver)

        if (startEnabled) {
            startCapturerSafely(capturer)
        }

        val oldTrack = _localVideoTrack.value
        val track = f.createVideoTrack("HQA_VIDEO_${myUid}_${UUID.randomUUID().toString().take(4)}", vSource).apply {
            setEnabled(startEnabled)
        }
        _localVideoTrack.value = track
        attachLocalTracksToExistingPeers()
        if (oldTrack != null && oldTrack !== track) {
            runCatching { oldTrack.dispose() }
        }
    }

    private fun startCapturerSafely(capturer: VideoCapturer) {
        if (isCaptureRunning) return
        runCatching {
            capturer.startCapture(captureWidth, captureHeight, captureFps)
            isCaptureRunning = true
        }.onFailure { err ->
            Log.w(tag, "startCapture($captureWidth x $captureHeight @ $captureFps) failed: ${err.localizedMessage}")
            if (!usedCamera1Fallback) {
                fallbackToCamera1IfNeeded(force = true)
            }
        }
    }

    fun fallbackToCamera1IfNeeded(force: Boolean = false) {
        if (isDisposed) return
        scope.launch {
            if (isDisposed || usedCamera1Fallback) return@launch
            if (!force && _firstCameraFrameReceived.value) return@launch
            if (factory == null) return@launch

            usedCamera1Fallback = true
            runCatching { videoCapturer?.stopCapture() }
            runCatching { videoCapturer?.dispose() }
            videoCapturer = null
            isCaptureRunning = false

            val oldTrack = _localVideoTrack.value
            val oldSource = videoSource
            val oldHelper = surfaceTextureHelper
            videoSource = null
            surfaceTextureHelper = null

            Log.i(tag, "Switching to Camera1Enumerator fallback for camera video")
            setupCameraTrack(startEnabled = desiredCamOn, preferCamera1 = true)

            if (oldTrack != null && oldTrack !== _localVideoTrack.value) {
                runCatching { oldTrack.dispose() }
            }
            runCatching { oldSource?.dispose() }
            runCatching { oldHelper?.dispose() }
        }
    }

    private fun attachLocalTracksToExistingPeers() {
        peers.forEach { (remoteUid, pc) ->
            val needsOffer = ensureLocalTracksAttachedToPeer(pc)
            if (needsOffer) {
                requestOffer(remoteUid, pc)
            }
        }
    }

    /**
     * Attaches or cleanly swaps RtpSender tracks without dropping existing transceivers.
     * Returns true if a brand-new RtpSender track was added and requires SDP renegotiation.
     */
    private fun ensureLocalTracksAttachedToPeer(pc: PeerConnection): Boolean {
        val streamIds = listOf("HQA_STREAM_$myUid")
        var addedNewSender = false

        val audioSender = pc.senders.firstOrNull { it.track()?.kind() == "audio" }
        localAudioTrack?.let { aTrack ->
            if (audioSender != null) {
                if (audioSender.track() !== aTrack) {
                    runCatching { audioSender.setTrack(aTrack, false) }
                }
            } else {
                runCatching { pc.addTrack(aTrack, streamIds) }
                addedNewSender = true
            }
        }

        val videoSender = pc.senders.firstOrNull { it.track()?.kind() == "video" }
        _localVideoTrack.value?.let { vTrack ->
            if (videoSender != null) {
                if (videoSender.track() !== vTrack) {
                    runCatching { videoSender.setTrack(vTrack, false) }
                }
            } else {
                runCatching { pc.addTrack(vTrack, streamIds) }
                addedNewSender = true
            }
        }
        return addedNewSender
    }

    fun setMicEnabled(enabled: Boolean) {
        if (isDisposed) return
        scope.launch {
            desiredMicOn = enabled
            runCatching { localAudioTrack?.setEnabled(enabled) }
        }
    }

    fun setCameraEnabled(enabled: Boolean) {
        if (isDisposed) return
        scope.launch {
            setCameraEnabledInternal(enabled)
        }
    }

    private fun setCameraEnabledInternal(enabled: Boolean) {
        desiredCamOn = enabled
        val capturer = videoCapturer
        if (enabled && capturer != null && !isCaptureRunning) {
            startCapturerSafely(capturer)
        }
        runCatching { _localVideoTrack.value?.setEnabled(enabled) }
    }

    fun switchCamera() {
        if (isDisposed) return
        scope.launch {
            val cam = videoCapturer as? CameraVideoCapturer ?: return@launch
            isFrontCamera = !isFrontCamera
            cam.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFront: Boolean) {
                    isFrontCamera = isFront
                }

                override fun onCameraSwitchError(errorDescription: String?) {
                    Log.w(tag, "Camera switch error: $errorDescription")
                }
            })
        }
    }

    fun toggleSpeakerphone() {
        val next = !_isSpeakerOn.value
        _isSpeakerOn.value = next
        configureCommunicationAudio(next)
    }

    private fun configureCommunicationAudio(speakerOn: Boolean) {
        runCatching {
            audioManager?.let { am ->
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = speakerOn
            }
        }
    }

    fun syncParticipants(participants: List<ClassroomParticipant>) {
        if (isDisposed) return
        scope.launch {
            latestParticipants = participants
            syncParticipantsInternal(participants)
        }
    }

    private fun syncParticipantsInternal(participants: List<ClassroomParticipant>) {
        if (isDisposed || factory == null) return
        val activeRemoteUids = participants
            .map { it.uid }
            .filter { it.isNotBlank() && it != myUid }
            .toSet()

        val existingUids = peers.keys.toList()
        for (uid in existingUids) {
            if (uid !in activeRemoteUids) {
                closePeer(uid)
            }
        }

        for (remoteUid in activeRemoteUids) {
            val isInitiator = myUid < remoteUid
            val pc = getOrCreatePeerConnection(remoteUid)
            if (pc != null) {
                val addedTracks = ensureLocalTracksAttachedToPeer(pc)
                if ((isInitiator && initiatorOffersSent.add(remoteUid)) || addedTracks) {
                    requestOffer(remoteUid, pc)
                }
            }
        }
    }

    fun handleIncomingSignals(signals: List<ClassroomSignal>) {
        if (isDisposed) return
        scope.launch {
            if (isDisposed || factory == null) return@launch
            for (sig in signals) {
                if (sig.fromUid == myUid || sig.toUid != myUid) continue
                if (!processedSignalIds.add(sig.id)) continue

                when (sig.signalType) {
                    "OFFER" -> handleOfferSignal(sig)
                    "ANSWER" -> handleAnswerSignal(sig)
                    "ICE" -> handleIceSignal(sig)
                }
                ioScope.launch {
                    onConsumeSignal(sig.id)
                }
            }
        }
    }

    private fun getOrCreatePeerConnection(remoteUid: String): PeerConnection? {
        peers[remoteUid]?.let { return it }
        val f = factory ?: return null

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun3.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
            rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
            tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val pc = f.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                if (state == PeerConnection.SignalingState.STABLE &&
                    pendingRenegotiate.remove(remoteUid) == true
                ) {
                    scope.launch {
                        peers[remoteUid]?.let { activePc ->
                            requestOffer(remoteUid, activePc)
                        }
                    }
                }
            }

            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                val label = when (state) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> "CONNECTED"
                    PeerConnection.IceConnectionState.CHECKING -> "CONNECTING"
                    PeerConnection.IceConnectionState.DISCONNECTED -> "RECONNECTING"
                    PeerConnection.IceConnectionState.FAILED -> "RETRYING"
                    else -> state?.name ?: "LIVE"
                }
                _peerStates.update { it + (remoteUid to label) }
            }

            override fun onStandardizedIceConnectionChange(newState: PeerConnection.IceConnectionState?) {}
            override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {}
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}

            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null || isDisposed) return
                val signal = ClassroomSignal(
                    id = "sig_${UUID.randomUUID().toString().take(12)}",
                    sessionId = sessionId,
                    classId = classId,
                    fromUid = myUid,
                    toUid = remoteUid,
                    signalType = "ICE",
                    sdpMid = candidate.sdpMid ?: "",
                    sdpMLineIndex = candidate.sdpMLineIndex,
                    candidate = candidate.sdp
                )
                ioScope.launch { onSendSignal(signal) }
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}

            override fun onAddStream(stream: MediaStream?) {
                val vTrack = stream?.videoTracks?.firstOrNull() ?: return
                runCatching { vTrack.setEnabled(true) }
                _remoteVideoTracks.update { it + (remoteUid to vTrack) }
            }

            override fun onRemoveStream(stream: MediaStream?) {
                // Keep remote video slot tracked cleanly unless peer disconnects
            }

            override fun onDataChannel(channel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}

            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    runCatching { track.setEnabled(true) }
                    _remoteVideoTracks.update { it + (remoteUid to track) }
                }
            }
        }) ?: return null

        val streamIds = listOf("HQA_STREAM_$myUid")
        localAudioTrack?.let { pc.addTrack(it, streamIds) }
        _localVideoTrack.value?.let { pc.addTrack(it, streamIds) }

        peers[remoteUid] = pc
        return pc
    }

    private fun defaultSdpConstraints() = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
    }

    private fun requestOffer(remoteUid: String, pc: PeerConnection) {
        if (isDisposed) return
        if (makingOffer[remoteUid] == true || pc.signalingState() != PeerConnection.SignalingState.STABLE) {
            pendingRenegotiate[remoteUid] = true
            return
        }
        makingOffer[remoteUid] = true
        pc.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null || isDisposed) {
                    makingOffer[remoteUid] = false
                    return
                }
                pc.setLocalDescription(object : SdpObserverAdapter() {
                    override fun onSetSuccess() {
                        makingOffer[remoteUid] = false
                        val signal = ClassroomSignal(
                            id = "sig_${UUID.randomUUID().toString().take(12)}",
                            sessionId = sessionId,
                            classId = classId,
                            fromUid = myUid,
                            toUid = remoteUid,
                            signalType = "OFFER",
                            sdp = desc.description
                        )
                        ioScope.launch { onSendSignal(signal) }
                    }

                    override fun onSetFailure(error: String?) {
                        makingOffer[remoteUid] = false
                        Log.w(tag, "setLocalDescription offer failed: $error")
                    }
                }, desc)
            }

            override fun onCreateFailure(error: String?) {
                makingOffer[remoteUid] = false
                Log.w(tag, "createOffer failed: $error")
            }
        }, defaultSdpConstraints())
    }

    private fun handleOfferSignal(sig: ClassroomSignal) {
        val pc = getOrCreatePeerConnection(sig.fromUid) ?: return
        val polite = myUid > sig.fromUid
        val signalingState = pc.signalingState()
        val offerCollision = (makingOffer[sig.fromUid] == true) ||
            (signalingState != PeerConnection.SignalingState.STABLE)

        if (offerCollision && !polite) {
            Log.d(tag, "Ignoring colliding offer from ${sig.fromUid} (impolite peer)")
            return
        }

        val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, sig.sdp)
        val applyRemoteOffer = {
            pc.setRemoteDescription(object : SdpObserverAdapter() {
                override fun onSetSuccess() {
                    remoteDescriptionsSet[sig.fromUid] = true
                    flushQueuedIceCandidates(sig.fromUid, pc)
                    ensureLocalTracksAttachedToPeer(pc)
                    pc.createAnswer(object : SdpObserverAdapter() {
                        override fun onCreateSuccess(answerDesc: SessionDescription?) {
                            if (answerDesc == null || isDisposed) return
                            pc.setLocalDescription(object : SdpObserverAdapter() {
                                override fun onSetSuccess() {
                                    val answerSig = ClassroomSignal(
                                        id = "sig_${UUID.randomUUID().toString().take(12)}",
                                        sessionId = sessionId,
                                        classId = classId,
                                        fromUid = myUid,
                                        toUid = sig.fromUid,
                                        signalType = "ANSWER",
                                        sdp = answerDesc.description
                                    )
                                    ioScope.launch { onSendSignal(answerSig) }
                                }

                                override fun onSetFailure(error: String?) {
                                    Log.w(tag, "setLocalDescription answer failed: $error")
                                }
                            }, answerDesc)
                        }

                        override fun onCreateFailure(error: String?) {
                            Log.w(tag, "createAnswer failed: $error")
                        }
                    }, defaultSdpConstraints())
                }

                override fun onSetFailure(error: String?) {
                    Log.w(tag, "setRemoteDescription offer failed: $error")
                }
            }, remoteDesc)
        }

        if (offerCollision && polite && signalingState == PeerConnection.SignalingState.HAVE_LOCAL_OFFER) {
            makingOffer[sig.fromUid] = false
            pc.setLocalDescription(object : SdpObserverAdapter() {
                override fun onSetSuccess() {
                    applyRemoteOffer()
                }

                override fun onSetFailure(error: String?) {
                    Log.w(tag, "Rollback failed: $error")
                }
            }, SessionDescription(SessionDescription.Type.ROLLBACK, ""))
        } else {
            applyRemoteOffer()
        }
    }

    private fun handleAnswerSignal(sig: ClassroomSignal) {
        val pc = peers[sig.fromUid] ?: return
        if (pc.signalingState() != PeerConnection.SignalingState.HAVE_LOCAL_OFFER) return
        val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, sig.sdp)
        pc.setRemoteDescription(object : SdpObserverAdapter() {
            override fun onSetSuccess() {
                remoteDescriptionsSet[sig.fromUid] = true
                flushQueuedIceCandidates(sig.fromUid, pc)
            }

            override fun onSetFailure(error: String?) {
                Log.w(tag, "setRemoteDescription answer failed: $error")
            }
        }, remoteDesc)
    }

    private fun handleIceSignal(sig: ClassroomSignal) {
        val candidate = IceCandidate(sig.sdpMid, sig.sdpMLineIndex, sig.candidate)
        val pc = getOrCreatePeerConnection(sig.fromUid) ?: return
        if (remoteDescriptionsSet[sig.fromUid] == true) {
            pc.addIceCandidate(candidate)
        } else {
            pendingIceCandidates.getOrPut(sig.fromUid) { mutableListOf() }.add(candidate)
        }
    }

    private fun flushQueuedIceCandidates(remoteUid: String, pc: PeerConnection) {
        val queued = pendingIceCandidates.remove(remoteUid) ?: return
        for (ice in queued) {
            pc.addIceCandidate(ice)
        }
    }

    private fun closePeer(remoteUid: String) {
        peers.remove(remoteUid)?.let { pc ->
            runCatching { pc.close() }
            runCatching { pc.dispose() }
        }
        remoteDescriptionsSet.remove(remoteUid)
        pendingIceCandidates.remove(remoteUid)
        initiatorOffersSent.remove(remoteUid)
        makingOffer.remove(remoteUid)
        pendingRenegotiate.remove(remoteUid)
        _remoteVideoTracks.update { it - remoteUid }
        _peerStates.update { it - remoteUid }
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        isCaptureRunning = false

        scope.launch {
            peers.values.forEach { pc ->
                runCatching { pc.close() }
                runCatching { pc.dispose() }
            }
            peers.clear()
            pendingIceCandidates.clear()
            remoteDescriptionsSet.clear()
            makingOffer.clear()
            pendingRenegotiate.clear()
            _remoteVideoTracks.value = emptyMap()

            runCatching { videoCapturer?.stopCapture() }
            runCatching { videoCapturer?.dispose() }
            videoCapturer = null

            runCatching { _localVideoTrack.value?.dispose() }
            _localVideoTrack.value = null
            runCatching { videoSource?.dispose() }
            videoSource = null
            runCatching { surfaceTextureHelper?.dispose() }
            surfaceTextureHelper = null

            runCatching { localAudioTrack?.dispose() }
            localAudioTrack = null
            runCatching { audioSource?.dispose() }
            audioSource = null

            runCatching { factory?.dispose() }
            factory = null

            runCatching {
                audioManager?.let { am ->
                    am.isSpeakerphoneOn = previousSpeakerState
                    am.mode = previousAudioMode
                }
            }
            runCatching { eglBase.release() }
            scope.cancel()
            ioScope.cancel()
            runCatching { engineExecutor.shutdown() }
        }
    }

    private open class SdpObserverAdapter : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }
}
