package com.example.live

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.models.*
import com.example.ui.AcademyViewModel
import com.example.ui.components.LivePulsingDot
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.formatBilingualUrduText
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.view.TextureView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.webrtc.EglBase
import org.webrtc.EglRenderer
import org.webrtc.GlRectDrawer
import org.webrtc.VideoFrame
import org.webrtc.VideoSink
import org.webrtc.VideoTrack
import java.util.Locale
import java.util.UUID

private val StudioBgTop = Color(0xFF04140F)
private val StudioBgBottom = Color(0xFF08221A)
private val StudioCardBg = Color(0xFF0E2C22)
private val StudioBorder = Color(0xFF1B4D3E)

@Composable
fun InAppLiveClassroomDialog(
    session: OnlineClassSession,
    viewModel: AcademyViewModel,
    isHost: Boolean,
    linkedStudentIdsForParticipant: List<String> = emptyList(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val allStudents by viewModel.students.collectAsState(initial = emptyList())
    val cloudRepo = viewModel.cloudRepo
    val myUid = remember(viewModel.firebaseUid, currentUser.userId) {
        viewModel.firebaseUid.ifBlank { currentUser.userId.ifBlank { "user_${UUID.randomUUID().toString().take(8)}" } }
    }

    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    // Room states
    var isMicOn by remember { mutableStateOf(isHost) }
    var isCamOn by remember { mutableStateOf(true) }
    var pendingTurnMicOn by remember { mutableStateOf(false) }
    var pendingTurnCamOn by remember { mutableStateOf(false) }
    var selectedStudioTab by remember { mutableIntStateOf(0) } // 0=Stage, 1=Spotlight, 2=Chalkboard, 3=Chat & Roster
    var isHandRaised by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showEndConfirm by remember { mutableStateOf(false) }
    var showSabaqEditor by remember { mutableStateOf(false) }
    var lastObservedMuteEpoch by remember { mutableLongStateOf(0L) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micNow = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camNow = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPerm = micNow
        hasCameraPerm = camNow
        if (micNow && pendingTurnMicOn) {
            isMicOn = true
            pendingTurnMicOn = false
        }
        if (camNow && pendingTurnCamOn) {
            isCamOn = true
            pendingTurnCamOn = false
        }
    }

    LaunchedEffect(Unit) {
        if (!hasAudioPerm || !hasCameraPerm) {
            permLauncher.launch(
                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
            )
        }
    }

    val roomState by remember(session.id) {
        cloudRepo.observeClassroomRoomState(session.id)
    }.collectAsState(initial = null)
    val participants by remember(session.id, session.classId) {
        cloudRepo.observeClassroomParticipants(session.id, session.classId)
    }.collectAsState(initial = emptyList())
    val messages by remember(session.id, session.classId) {
        cloudRepo.observeClassroomMessages(session.id, session.classId)
    }.collectAsState(initial = emptyList())
    val strokes by remember(session.id, session.classId) {
        cloudRepo.observeClassroomWhiteboard(session.id, session.classId)
    }.collectAsState(initial = emptyList())
    val incomingSignals by remember(session.id, myUid) {
        cloudRepo.observeIncomingClassroomSignals(session.id, myUid)
    }.collectAsState(initial = emptyList())

    // WebRTC Engine
    val webRtcManager = remember(session.id, myUid) {
        LiveClassroomWebRtcManager(
            context = context.applicationContext,
            myUid = myUid,
            sessionId = session.id,
            classId = session.classId,
            onSendSignal = { sig ->
                cloudRepo.sendClassroomSignal(session.id, sig, myUid)
            },
            onConsumeSignal = { sigId ->
                cloudRepo.deleteClassroomSignal(session.id, sigId)
            }
        )
    }

    val localVideoTrack by webRtcManager.localVideoTrack.collectAsState()
    val remoteVideoTracks by webRtcManager.remoteVideoTracks.collectAsState()
    val peerStates by webRtcManager.peerStates.collectAsState()
    val isSpeakerOn by webRtcManager.isSpeakerOn.collectAsState()
    val cameraAvailable by webRtcManager.cameraAvailable.collectAsState()
    val firstCameraFrameReceived by webRtcManager.firstCameraFrameReceived.collectAsState()
    val webrtcError by webRtcManager.engineError.collectAsState()

    val studioReciter = com.example.util.rememberArabicWordReciter()

    // Initialize hardware audio/video tracks whenever permissions change
    LaunchedEffect(hasAudioPerm, hasCameraPerm) {
        webRtcManager.initializeMedia(
            hasAudioPermission = hasAudioPerm,
            hasCameraPermission = hasCameraPerm,
            startMicOn = isMicOn && hasAudioPerm,
            startCamOn = isCamOn && hasCameraPerm
        )
    }

    // Fast watchdog: if Camera2 produces no frames after 1.2s on emulator/device, fall back cleanly to Camera1
    LaunchedEffect(isCamOn, hasCameraPerm, cameraAvailable, firstCameraFrameReceived) {
        if (isCamOn && hasCameraPerm && cameraAvailable && !firstCameraFrameReceived) {
            delay(1200L)
            if (!firstCameraFrameReceived) {
                webRtcManager.fallbackToCamera1IfNeeded()
            }
        }
    }

    LaunchedEffect(isMicOn, hasAudioPerm) {
        webRtcManager.setMicEnabled(isMicOn && hasAudioPerm)
    }

    LaunchedEffect(isCamOn, hasCameraPerm) {
        webRtcManager.setCameraEnabled(isCamOn && hasCameraPerm)
    }

    LaunchedEffect(participants) {
        webRtcManager.syncParticipants(participants)
    }

    LaunchedEffect(incomingSignals) {
        webRtcManager.handleIncomingSignals(incomingSignals)
    }

    // Teacher "Mute All" enforcement on Student/Parent devices
    LaunchedEffect(roomState?.teacherMuteEpoch) {
        val epoch = roomState?.teacherMuteEpoch ?: 0L
        if (!isHost && epoch > lastObservedMuteEpoch && epoch > 0L) {
            lastObservedMuteEpoch = epoch
            isMicOn = false
        }
    }

    // Live timer
    LaunchedEffect(session.id) {
        while (true) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    // Host seeds initial Sabaq Spotlight & sets session status LIVE_NOW if needed
    LaunchedEffect(session.id, isHost) {
        if (isHost && session.status == OnlineClassStatus.SCHEDULED) {
            viewModel.setOnlineClassStatus(session.id, OnlineClassStatus.LIVE_NOW)
        }
        if (isHost) {
            cloudRepo.upsertClassroomRoomState(
                sessionId = session.id,
                state = roomState ?: ClassroomRoomState(
                    sessionId = session.id,
                    classId = session.classId,
                    sabaqTitle = session.title,
                    sabaqFocusText = session.topicDescription.ifBlank {
                        "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ • سبق، سبقی اور تجوید کی مشق"
                    },
                    recitationMode = ClassroomRecitationMode.SABAQ,
                    activeSpeakerUid = myUid,
                    activeSpeakerName = currentUser.name.ifBlank { session.teacherName }
                ),
                callerUid = myUid
            )
        }
    }

    // Sync participant presence whenever toggles change
    val effectiveStudentIds = remember(linkedStudentIdsForParticipant, currentUser.linkedStudentIds) {
        (linkedStudentIdsForParticipant + currentUser.linkedStudentIds).distinct().take(10)
    }
    LaunchedEffect(myUid, session.id, isMicOn, isCamOn, isHandRaised) {
        cloudRepo.upsertClassroomParticipant(
            sessionId = session.id,
            participant = ClassroomParticipant(
                uid = myUid,
                sessionId = session.id,
                classId = session.classId,
                displayName = currentUser.name.ifBlank { if (isHost) "Ustad" else "Parent / Student" },
                role = currentUser.role.name,
                linkedStudentIds = effectiveStudentIds,
                isMicOn = isMicOn && hasAudioPerm,
                isCamOn = isCamOn && hasCameraPerm,
                isHandRaised = isHandRaised,
                isPresentInRoom = true
            ),
            callerUid = myUid
        )
    }

    // Clean leave & WebRTC teardown
    DisposableEffect(session.id, myUid) {
        onDispose {
            webRtcManager.dispose()
            scope.launch {
                cloudRepo.deleteClassroomParticipant(session.id, myUid)
            }
        }
    }

    BackHandler {
        if (isHost) showEndConfirm = true else onDismiss()
    }

    // Floating reactions feed
    val recentReactions = remember(messages) {
        messages.filter { it.messageType == ClassroomMessageType.REACTION }.takeLast(4)
    }

    Dialog(
        onDismissRequest = { if (isHost) showEndConfirm = true else onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(StudioBgTop, StudioBgBottom)))
                .systemBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Studio Top Bar
                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LivePulsingDot(color = Color(0xFFEF4444), size = 7.dp)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFDC2626)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = formatElapsedDuration(elapsedSeconds),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = GoldChampagne
                                )
                                Text(
                                    text = "• ${participants.size} in room",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${session.className} • Ustad: ${session.teacherName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { webRtcManager.toggleSpeakerphone() },
                                modifier = Modifier.testTag("live_speaker_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = if (isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.Hearing,
                                    contentDescription = "Toggle Speakerphone",
                                    tint = if (isSpeakerOn) GoldChampagne else Color.White
                                )
                            }
                            if (cameraAvailable && isCamOn) {
                                IconButton(
                                    onClick = { webRtcManager.switchCamera() },
                                    modifier = Modifier.testTag("live_flip_camera_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cameraswitch,
                                        contentDescription = "Flip Camera",
                                        tint = Color.White
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (isHost) showEndConfirm = true else onDismiss()
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0xFF991B1B),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("live_leave_room_btn")
                            ) {
                                Text(
                                    text = if (isHost) "End" else "Leave",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Permission Prompt if Audio or Camera denied
                AnimatedVisibility(visible = !hasAudioPerm || !hasCameraPerm || !webrtcError.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFF451A03),
                        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    !hasAudioPerm && !hasCameraPerm -> "Allow Mic & Camera for full live recitation, or continue in listen/chat mode."
                                    !hasAudioPerm -> "Microphone permission needed to recite aloud."
                                    !hasCameraPerm -> "Audio Studio active. Allow Camera anytime to stream video."
                                    else -> webrtcError ?: ""
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A),
                                modifier = Modifier.weight(1f)
                            )
                            if (!hasAudioPerm || !hasCameraPerm) {
                                TextButton(
                                    onClick = {
                                        permLauncher.launch(
                                            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                                        )
                                    }
                                ) {
                                    Text("Allow", color = GoldChampagne, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 2. Studio Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "Video Stage", Icons.Default.Videocam),
                        Triple(1, "Quran, Qaida & Duas", Icons.Default.MenuBook),
                        Triple(2, "Chalkboard", Icons.Default.Brush),
                        Triple(3, "Chat (${messages.size}) & Roster", Icons.Default.Forum)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val selected = selectedStudioTab == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) EmeraldPrimary else StudioCardBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) GoldChampagne else StudioBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedStudioTab = idx }
                                .testTag("live_studio_tab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) GoldChampagne else Color(0xFFA7F3D0),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // 3. Active Studio Workspace
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    when (selectedStudioTab) {
                        0 -> StudioVideoStage(
                            myUid = myUid,
                            myName = currentUser.name.ifBlank { if (isHost) "Ustad" else "Parent" },
                            myRole = currentUser.role.name,
                            isMicOn = isMicOn && hasAudioPerm,
                            isCamOn = isCamOn && hasCameraPerm,
                            firstLocalFrameReceived = firstCameraFrameReceived,
                            participants = participants,
                            localVideoTrack = localVideoTrack,
                            remoteVideoTracks = remoteVideoTracks,
                            peerStates = peerStates,
                            roomState = roomState,
                            eglContext = webRtcManager.eglBase.eglBaseContext,
                            reciter = studioReciter
                        )

                        1 -> QuranQaidaDuasPanel(
                            session = session,
                            roomState = roomState,
                            participants = participants,
                            isHost = isHost,
                            reciter = studioReciter,
                            onSyncSabaq = { mode, title, focusText ->
                                scope.launch {
                                    cloudRepo.upsertClassroomRoomState(
                                        sessionId = session.id,
                                        state = (roomState ?: ClassroomRoomState(
                                            sessionId = session.id,
                                            classId = session.classId
                                        )).copy(
                                            recitationMode = mode,
                                            sabaqTitle = title,
                                            sabaqFocusText = focusText
                                        ),
                                        callerUid = myUid
                                    )
                                }
                            },
                            onOpenCustomEditor = { showSabaqEditor = true },
                            onSelectActiveSpeaker = { p ->
                                scope.launch {
                                    cloudRepo.upsertClassroomRoomState(
                                        sessionId = session.id,
                                        state = (roomState ?: ClassroomRoomState(
                                            sessionId = session.id,
                                            classId = session.classId
                                        )).copy(
                                            activeSpeakerUid = p.uid,
                                            activeSpeakerName = p.displayName
                                        ),
                                        callerUid = myUid
                                    )
                                }
                            }
                        )

                        2 -> LiveChalkboardPanel(
                            isHost = isHost,
                            strokes = strokes,
                            onAddStroke = { colorHex, width, pointsStr ->
                                scope.launch {
                                    cloudRepo.addClassroomStroke(
                                        sessionId = session.id,
                                        stroke = ClassroomStroke(
                                            id = "st_${UUID.randomUUID().toString().take(12)}",
                                            sessionId = session.id,
                                            classId = session.classId,
                                            authorUid = myUid,
                                            colorHex = colorHex,
                                            strokeWidth = width,
                                            points = pointsStr
                                        ),
                                        callerUid = myUid
                                    )
                                }
                            },
                            onClearBoard = {
                                scope.launch {
                                    cloudRepo.clearClassroomWhiteboard(session.id, session.classId)
                                }
                            }
                        )

                        3 -> ClassroomChatAndRosterPanel(
                            session = session,
                            isHost = isHost,
                            participants = participants,
                            messages = messages,
                            classStudents = allStudents.filter { it.classId == session.classId },
                            onSendMessage = { text, type ->
                                scope.launch {
                                    cloudRepo.sendClassroomMessage(
                                        sessionId = session.id,
                                        message = ClassroomMessage(
                                            id = "msg_${UUID.randomUUID().toString().take(12)}",
                                            sessionId = session.id,
                                            classId = session.classId,
                                            senderUid = myUid,
                                            senderName = currentUser.name.ifBlank { "Member" },
                                            senderRole = currentUser.role.name,
                                            messageText = text,
                                            messageType = type
                                        ),
                                        callerUid = myUid
                                    )
                                }
                            },
                            onMuteParticipant = { p ->
                                scope.launch {
                                    cloudRepo.upsertClassroomParticipant(
                                        sessionId = session.id,
                                        participant = p.copy(isMicOn = false, isHandRaised = false),
                                        callerUid = myUid
                                    )
                                }
                            },
                            onMarkAttendance = { studentIds ->
                                viewModel.markLiveRoomStudentsPresent(session.classId, studentIds)
                            }
                        )
                    }

                    // Live floating upward praise overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        recentReactions.forEach { reaction ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF064E3B).copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "${reaction.senderName.substringBefore(" ")}: ${reaction.messageText}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldChampagne,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Bottom Studio Control Dock
                Surface(
                    color = Color.Black.copy(alpha = 0.36f),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioControlPill(
                            icon = if (isMicOn && hasAudioPerm) Icons.Default.Mic else Icons.Default.MicOff,
                            label = if (isMicOn && hasAudioPerm) "Mic On" else "Muted",
                            active = isMicOn && hasAudioPerm,
                            activeColor = Color(0xFF059669),
                            inactiveColor = Color(0xFF7F1D1D),
                            testTag = "live_mic_toggle_btn",
                            onClick = {
                                if (!hasAudioPerm) {
                                    pendingTurnMicOn = true
                                    permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                } else {
                                    isMicOn = !isMicOn
                                }
                            }
                        )

                        StudioControlPill(
                            icon = if (isCamOn && hasCameraPerm) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            label = if (isCamOn && hasCameraPerm) "Cam On" else "Cam Off",
                            active = isCamOn && hasCameraPerm,
                            activeColor = Color(0xFF059669),
                            inactiveColor = StudioCardBg,
                            testTag = "live_cam_toggle_btn",
                            onClick = {
                                if (!hasCameraPerm) {
                                    pendingTurnCamOn = true
                                    permLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                                } else {
                                    isCamOn = !isCamOn
                                }
                            }
                        )

                        if (isHost) {
                            StudioControlPill(
                                icon = Icons.Default.VolumeOff,
                                label = "Mute All",
                                active = false,
                                activeColor = Color(0xFFB45309),
                                inactiveColor = StudioCardBg,
                                testTag = "live_mute_all_btn",
                                onClick = {
                                    scope.launch {
                                        val nextEpoch = (roomState?.teacherMuteEpoch ?: 0L) + 1L
                                        cloudRepo.upsertClassroomRoomState(
                                            sessionId = session.id,
                                            state = (roomState ?: ClassroomRoomState(
                                                sessionId = session.id,
                                                classId = session.classId
                                            )).copy(teacherMuteEpoch = nextEpoch),
                                            callerUid = myUid
                                        )
                                    }
                                }
                            )
                        } else {
                            StudioControlPill(
                                icon = Icons.Default.FrontHand,
                                label = if (isHandRaised) "Raised" else "Raise Hand",
                                active = isHandRaised,
                                activeColor = Color(0xFFD97706),
                                inactiveColor = StudioCardBg,
                                testTag = "live_raise_hand_btn",
                                onClick = {
                                    isHandRaised = !isHandRaised
                                    if (isHandRaised) {
                                        scope.launch {
                                            cloudRepo.sendClassroomMessage(
                                                sessionId = session.id,
                                                message = ClassroomMessage(
                                                    id = "msg_${UUID.randomUUID().toString().take(12)}",
                                                    sessionId = session.id,
                                                    classId = session.classId,
                                                    senderUid = myUid,
                                                    senderName = currentUser.name.ifBlank { "Student" },
                                                    senderRole = currentUser.role.name,
                                                    messageText = "Raised Hand for Sabaq ✋",
                                                    messageType = ClassroomMessageType.REACTION
                                                ),
                                                callerUid = myUid
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        StudioControlPill(
                            icon = Icons.Default.AutoAwesome,
                            label = "MashaAllah",
                            active = true,
                            activeColor = Color(0xFF0F766E),
                            inactiveColor = StudioCardBg,
                            testTag = "live_praise_reaction_btn",
                            onClick = {
                                scope.launch {
                                    cloudRepo.sendClassroomMessage(
                                        sessionId = session.id,
                                        message = ClassroomMessage(
                                            id = "msg_${UUID.randomUUID().toString().take(12)}",
                                            sessionId = session.id,
                                            classId = session.classId,
                                            senderUid = myUid,
                                            senderName = currentUser.name.ifBlank { "Member" },
                                            senderRole = currentUser.role.name,
                                            messageText = "ماشاءاللہ ✨",
                                            messageType = ClassroomMessageType.REACTION
                                        ),
                                        callerUid = myUid
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            icon = { Icon(Icons.Default.StopCircle, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Leave or End Live Class?", fontWeight = FontWeight.Bold) },
            text = { Text("Would you like to leave the studio while keeping it open, or end the live session for everyone?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setOnlineClassStatus(session.id, OnlineClassStatus.COMPLETED)
                        showEndConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_end_live_room_btn")
                ) {
                    Text("End for All")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showEndConfirm = false }) { Text("Stay") }
                    OutlinedButton(
                        onClick = {
                            showEndConfirm = false
                            onDismiss()
                        }
                    ) { Text("Just Leave") }
                }
            }
        )
    }

    if (showSabaqEditor) {
        EditSabaqSpotlightDialog(
            currentState = roomState ?: ClassroomRoomState(
                sessionId = session.id,
                classId = session.classId,
                sabaqTitle = session.title
            ),
            onDismiss = { showSabaqEditor = false },
            onSave = { mode, title, focusText ->
                scope.launch {
                    cloudRepo.upsertClassroomRoomState(
                        sessionId = session.id,
                        state = (roomState ?: ClassroomRoomState(
                            sessionId = session.id,
                            classId = session.classId
                        )).copy(
                            recitationMode = mode,
                            sabaqTitle = title,
                            sabaqFocusText = focusText
                        ),
                        callerUid = myUid
                    )
                }
                showSabaqEditor = false
            }
        )
    }
}

@Composable
private fun StudioVideoStage(
    myUid: String,
    myName: String,
    myRole: String,
    isMicOn: Boolean,
    isCamOn: Boolean,
    firstLocalFrameReceived: Boolean,
    participants: List<ClassroomParticipant>,
    localVideoTrack: VideoTrack?,
    remoteVideoTracks: Map<String, VideoTrack>,
    peerStates: Map<String, String>,
    roomState: ClassroomRoomState?,
    eglContext: EglBase.Context,
    reciter: com.example.util.ArabicWordReciter
) {
    val remoteParticipants = remember(participants, myUid) {
        participants.filter { it.uid != myUid }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Spotlight Banner Strip inside Video Stage
        if (roomState != null && roomState.sabaqTitle.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioCardBg,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = roomState.recitationMode.displayLabel.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = GoldChampagne
                        )
                        if (roomState.activeSpeakerName.isNotBlank()) {
                            Text(
                                text = "Reciter: ${roomState.activeSpeakerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatBilingualUrduText(roomState.sabaqTitle),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    if (roomState.sabaqFocusText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val hasArabic = roomState.sabaqFocusText.any { it in '\u0600'..'\u06FF' }
                        if (hasArabic) {
                            com.example.ui.components.TappableArabicWordBlock(
                                arabicText = roomState.sabaqFocusText,
                                sequenceId = "live_stage_spotlight",
                                reciter = reciter,
                                arabicFontSizeSp = 19,
                                darkSurface = true
                            )
                        } else {
                            Text(
                                text = roomState.sabaqFocusText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = QuranArabicFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    fontSize = 19.sp,
                                    lineHeight = 32.sp
                                ),
                                color = Color(0xFFFDE68A),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Keyed Remote Peers Grid (each remote renderer has an isolated lifecycle)
        remoteParticipants.forEach { peer ->
            key("remote_${peer.uid}") {
                val vTrack = if (peer.isCamOn) remoteVideoTracks[peer.uid] else null
                ParticipantStageCard(
                    name = peer.displayName,
                    role = peer.role,
                    isMicOn = peer.isMicOn,
                    isCamOn = peer.isCamOn,
                    isHandRaised = peer.isHandRaised,
                    connectionState = peerStates[peer.uid] ?: "LIVE",
                    videoTrack = vTrack,
                    mirrorVideo = false,
                    firstFrameHint = false,
                    eglContext = eglContext,
                    height = if (remoteParticipants.size == 1) 260.dp else 210.dp
                )
            }
        }

        // Stable Keyed Local Self-View (never torn down when remote peers join or toggle camera)
        key("local_self_$myUid") {
            ParticipantStageCard(
                name = if (remoteParticipants.isEmpty()) myName else "$myName (You)",
                role = myRole,
                isMicOn = isMicOn,
                isCamOn = isCamOn,
                isHandRaised = false,
                connectionState = if (remoteParticipants.isEmpty()) "STUDIO READY" else "LOCAL",
                videoTrack = if (isCamOn) localVideoTrack else null,
                mirrorVideo = true,
                firstFrameHint = firstLocalFrameReceived,
                eglContext = eglContext,
                height = if (remoteParticipants.isEmpty()) 300.dp else 185.dp
            )
        }

        if (remoteParticipants.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioCardBg.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Sensors, contentDescription = null, tint = Color(0xFF34D399))
                    Text(
                        text = "Live room is active & waiting for other Halaqah members to join. You can draw on the Chalkboard or set today's Sabaq Spotlight.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ParticipantStageCard(
    name: String,
    role: String,
    isMicOn: Boolean,
    isCamOn: Boolean,
    isHandRaised: Boolean,
    connectionState: String,
    videoTrack: VideoTrack?,
    mirrorVideo: Boolean,
    firstFrameHint: Boolean,
    eglContext: EglBase.Context,
    height: androidx.compose.ui.unit.Dp
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = StudioCardBg,
        border = BorderStroke(
            width = if (isMicOn) 1.5.dp else 1.dp,
            color = if (isMicOn) GoldChampagne.copy(alpha = 0.75f) else StudioBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (videoTrack != null) {
                    WebRtcVideoRenderer(
                        videoTrack = videoTrack,
                        eglContext = eglContext,
                        mirror = mirrorVideo,
                        firstFrameHint = firstFrameHint,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Illuminated Avatar Tile when Camera is off
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF144534), StudioBgTop)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(EmeraldPrimary, EmeraldDeep)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name.trim().take(1).uppercase(Locale.US),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldChampagne
                                )
                            }
                            if (isMicOn) {
                                AnimatedAudioBars()
                            } else {
                                Text(
                                    text = if (isCamOn) {
                                        if (mirrorVideo) "Starting Camera..." else "Waiting for Peer Video..."
                                    } else {
                                        "Audio Mode"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                        }
                    }
                }
            }

            // Status Strip positioned cleanly BELOW TextureView so video is never obscured
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF061A13))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (role == "ADMIN" || role == "TEACHER") Color(0xFF92400E) else Color(0xFF065F46)
                    ) {
                        Text(
                            text = if (role == "TEACHER") "USTAD" else role,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isHandRaised) {
                        Text("✋", fontSize = 15.sp)
                    }
                    Text(
                        text = connectionState,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA7F3D0)
                    )
                    Icon(
                        imageVector = if (isMicOn) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = if (isMicOn) Color(0xFF34D399) else Color(0xFFFCA5A5),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WebRtcVideoRenderer(
    videoTrack: VideoTrack,
    eglContext: EglBase.Context,
    mirror: Boolean,
    firstFrameHint: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var firstFrameRendered by remember(videoTrack) { mutableStateOf(false) }

    val renderer = remember(eglContext) {
        TextureVideoRenderer(context).apply {
            init(eglContext)
        }
    }

    // Never keep "Connecting Camera Feed..." stuck indefinitely once hardware/sink is live
    LaunchedEffect(videoTrack, firstFrameHint, firstFrameRendered) {
        if (!firstFrameRendered) {
            if (mirror && firstFrameHint) {
                delay(350L)
                firstFrameRendered = true
            } else {
                delay(2400L)
                firstFrameRendered = true
            }
        }
    }

    DisposableEffect(renderer, videoTrack) {
        firstFrameRendered = false
        renderer.attachTrack(videoTrack) {
            firstFrameRendered = true
        }
        onDispose {
            renderer.detachTrack(videoTrack)
        }
    }

    DisposableEffect(renderer) {
        onDispose {
            runCatching { renderer.release() }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { renderer },
            update = { view ->
                view.setMirror(mirror)
            },
            modifier = Modifier.fillMaxSize()
        )
        if (!firstFrameRendered) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A261D)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = GoldChampagne,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (mirror) "Starting Camera Feed..." else "Connecting Peer Video...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD1FAE5)
                    )
                }
            }
        }
    }
}

private class TextureVideoRenderer(
    context: Context
) : TextureView(context), TextureView.SurfaceTextureListener, VideoSink {
    private val eglRenderer = EglRenderer("HQA_TextureVideoRenderer")
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile
    private var isInitialized = false
    @Volatile
    private var isSurfaceReady = false
    @Volatile
    private var hasReceivedAnyFrame = false
    @Volatile
    private var firstFrameNotified = false
    @Volatile
    private var currentTrack: VideoTrack? = null
    @Volatile
    private var onFirstFrame: (() -> Unit)? = null

    init {
        surfaceTextureListener = this
        isOpaque = false
    }

    fun init(sharedContext: EglBase.Context) {
        if (isInitialized) return
        eglRenderer.init(sharedContext, EglBase.CONFIG_PLAIN, GlRectDrawer())
        isInitialized = true
        val existingSurface = surfaceTexture
        if (isAvailable && existingSurface != null) {
            runCatching { eglRenderer.createEglSurface(existingSurface) }
            isSurfaceReady = true
            updateLayoutAspectRatio(width, height)
        }
    }

    fun attachTrack(track: VideoTrack, onFirstFrameRendered: () -> Unit) {
        if (!isInitialized) return
        onFirstFrame = onFirstFrameRendered
        firstFrameNotified = false
        hasReceivedAnyFrame = false
        val previous = currentTrack
        if (previous != null && previous !== track) {
            runCatching { previous.removeSink(this) }
        }
        currentTrack = track
        runCatching { track.addSink(this) }
    }

    fun detachTrack(track: VideoTrack) {
        if (currentTrack === track) {
            currentTrack = null
            onFirstFrame = null
        }
        runCatching { track.removeSink(this) }
    }

    fun setMirror(mirror: Boolean) {
        if (isInitialized) {
            eglRenderer.setMirror(mirror)
        }
    }

    fun release() {
        currentTrack?.let { trk ->
            runCatching { trk.removeSink(this) }
        }
        currentTrack = null
        onFirstFrame = null
        if (isInitialized) {
            isInitialized = false
            isSurfaceReady = false
            runCatching { eglRenderer.release() }
        }
    }

    override fun onFrame(frame: VideoFrame) {
        if (!isInitialized) return
        hasReceivedAnyFrame = true
        eglRenderer.onFrame(frame)
        if (isSurfaceReady && !firstFrameNotified) {
            firstFrameNotified = true
            mainHandler.post { onFirstFrame?.invoke() }
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        if (isInitialized) {
            runCatching { eglRenderer.createEglSurface(surface) }
            isSurfaceReady = true
            updateLayoutAspectRatio(width, height)
            if (hasReceivedAnyFrame && !firstFrameNotified) {
                firstFrameNotified = true
                mainHandler.post { onFirstFrame?.invoke() }
            }
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        updateLayoutAspectRatio(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        val wasActive = isInitialized && isSurfaceReady
        isSurfaceReady = false
        if (wasActive) {
            runCatching {
                eglRenderer.releaseEglSurface {
                    runCatching { surface.release() }
                }
            }
            return false
        }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private fun updateLayoutAspectRatio(w: Int, h: Int) {
        if (isInitialized && w > 0 && h > 0) {
            eglRenderer.setLayoutAspectRatio(w.toFloat() / h.toFloat())
        }
    }
}

@Composable
private fun AnimatedAudioBars() {
    val inf = rememberInfiniteTransition(label = "audio_eq")
    val bar1 by inf.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by inf.animateFloat(
        initialValue = 0.9f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by inf.animateFloat(
        initialValue = 0.35f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(22.dp)
    ) {
        listOf(bar1, bar2, bar3, bar2, bar1).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((20 * frac).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(GoldChampagne)
            )
        }
    }
}

@Composable
private fun LiveChalkboardPanel(
    isHost: Boolean,
    strokes: List<ClassroomStroke>,
    onAddStroke: (colorHex: String, width: Float, points: String) -> Unit,
    onClearBoard: () -> Unit
) {
    val palette = listOf(
        "#FDE68A" to Color(0xFFFDE68A),
        "#FFFFFF" to Color.White,
        "#34D399" to Color(0xFF34D399),
        "#38BDF8" to Color(0xFF38BDF8),
        "#FB7185" to Color(0xFFFB7185)
    )
    var selectedColor by remember { mutableStateOf(palette.first()) }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var boardSize by remember { mutableStateOf(IntSize(1, 1)) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioCardBg,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isHost) "Interactive Tajweed Chalkboard (Draw with finger)" else "Ustad Live Chalkboard (Synced)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldChampagne,
                    modifier = Modifier.weight(1f)
                )
                if (isHost) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        palette.forEach { pair ->
                            Box(
                                modifier = Modifier
                                    .size(if (selectedColor.first == pair.first) 26.dp else 20.dp)
                                    .clip(CircleShape)
                                    .background(pair.second)
                                    .clickable { selectedColor = pair }
                            )
                        }
                        IconButton(
                            onClick = onClearBoard,
                            modifier = Modifier.testTag("clear_chalkboard_btn")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Chalkboard", tint = Color(0xFFFCA5A5))
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF041C14),
            border = BorderStroke(1.5.dp, GoldChampagne.copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { boardSize = it }
                    .then(
                        if (isHost) {
                            Modifier.pointerInput(selectedColor) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        activePoints = listOf(start)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        if (activePoints.size < 220) {
                                            activePoints = activePoints + change.position
                                        }
                                    },
                                    onDragEnd = {
                                        val w = boardSize.width.coerceAtLeast(1).toFloat()
                                        val h = boardSize.height.coerceAtLeast(1).toFloat()
                                        val serialized = activePoints.joinToString(";") { pt ->
                                            val nx = (pt.x / w).coerceIn(0f, 1f)
                                            val ny = (pt.y / h).coerceIn(0f, 1f)
                                            String.format(Locale.US, "%.3f,%.3f", nx, ny)
                                        }
                                        if (serialized.length >= 3) {
                                            onAddStroke(selectedColor.first, 7f, serialized)
                                        }
                                        activePoints = emptyList()
                                    },
                                    onDragCancel = { activePoints = emptyList() }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val w = size.width
                val h = size.height

                // Faint guide lines for Arabic/Haroof writing
                val gridColor = Color.White.copy(alpha = 0.06f)
                for (i in 1..5) {
                    val y = h * (i / 6f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }

                // Render persisted cloud strokes
                strokes.forEach { st ->
                    val pts = parseNormalizedStrokePoints(st.points, w, h)
                    if (pts.size >= 2) {
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        val col = runCatching {
                            Color(android.graphics.Color.parseColor(st.colorHex))
                        }.getOrDefault(GoldChampagne)
                        drawPath(
                            path = path,
                            color = col,
                            style = Stroke(
                                width = st.strokeWidth.dp.toPx().coerceIn(3f, 24f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Active stroke preview while dragging
                if (activePoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(activePoints.first().x, activePoints.first().y)
                        for (i in 1 until activePoints.size) lineTo(activePoints[i].x, activePoints[i].y)
                    }
                    drawPath(
                        path = path,
                        color = selectedColor.second,
                        style = Stroke(
                            width = 7.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

private fun parseNormalizedStrokePoints(raw: String, width: Float, height: Float): List<Offset> {
    if (raw.isBlank()) return emptyList()
    return raw.split(";").mapNotNull { pair ->
        val parts = pair.split(",")
        if (parts.size == 2) {
            val x = parts[0].toFloatOrNull()
            val y = parts[1].toFloatOrNull()
            if (x != null && y != null) Offset(x * width, y * height) else null
        } else null
    }
}

@Composable
private fun ClassroomChatAndRosterPanel(
    session: OnlineClassSession,
    isHost: Boolean,
    participants: List<ClassroomParticipant>,
    messages: List<ClassroomMessage>,
    classStudents: List<Student>,
    onSendMessage: (String, ClassroomMessageType) -> Unit,
    onMuteParticipant: (ClassroomParticipant) -> Unit,
    onMarkAttendance: (List<String>) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Live Roster Card + Host 1-Tap Attendance
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioCardBg,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Halaqah Roster (${participants.size} Joined)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldChampagne
                    )
                    if (isHost) {
                        val joinedStudentIds = remember(participants, classStudents) {
                            val fromParticipants = participants.flatMap { it.linkedStudentIds }.distinct()
                            fromParticipants.ifEmpty { classStudents.map { it.id } }
                        }
                        FilledTonalButton(
                            onClick = { onMarkAttendance(joinedStudentIds) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF065F46),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("live_mark_attendance_btn")
                        ) {
                            Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Present", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    participants.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, if (p.isHandRaised) GoldChampagne else StudioBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .then(
                                        if (isHost && p.isMicOn && p.role == "PARENT") {
                                            Modifier.clickable { onMuteParticipant(p) }
                                        } else Modifier
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (p.isHandRaised) "✋ ${p.displayName}" else p.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = if (p.isMicOn) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = null,
                                    tint = if (p.isMicOn) Color(0xFF34D399) else Color(0xFFFCA5A5),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Assalamu Alaikum! Send a question, Sabaq note, or MashaAllah encouragement below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA7F3D0),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (msg.senderRole == "ADMIN" || msg.senderRole == "TEACHER") {
                        Color(0xFF144534)
                    } else {
                        StudioCardBg
                    },
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${msg.senderName} (${if (msg.senderRole == "TEACHER") "Ustad" else msg.senderRole})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldChampagne
                            )
                        }
                        Text(
                            text = formatBilingualUrduText(msg.messageText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Quick Praise Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ماشاءاللہ ✨", "سبحان اللہ 🌿", "جزاک اللہ 🤲", "Sabaq Ready 📖").forEach { quick ->
                AssistChip(
                    onClick = { onSendMessage(quick, ClassroomMessageType.REACTION) },
                    label = { Text(quick, fontSize = 11.sp, color = Color.White) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = StudioCardBg)
                )
            }
        }

        // Compose Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Message Ustad / Halaqah...", color = Color(0xFFA7F3D0)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = GoldChampagne,
                    unfocusedBorderColor = StudioBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("live_chat_input")
            )
            IconButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        onSendMessage(clean, ClassroomMessageType.CHAT)
                        draft = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(EmeraldPrimary)
                    .testTag("live_chat_send_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Message",
                    tint = GoldChampagne
                )
            }
        }
    }
}

@Composable
private fun StudioControlPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else inactiveColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White
        )
    }
}

@Composable
private fun EditSabaqSpotlightDialog(
    currentState: ClassroomRoomState,
    onDismiss: () -> Unit,
    onSave: (ClassroomRecitationMode, String, String) -> Unit
) {
    var mode by remember { mutableStateOf(currentState.recitationMode) }
    var title by remember { mutableStateOf(currentState.sabaqTitle) }
    var focusText by remember { mutableStateOf(currentState.sabaqFocusText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Sabaq Spotlight", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClassroomRecitationMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.displayLabel, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Sabaq / Lesson Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = focusText,
                    onValueChange = { focusText = it },
                    label = { Text("Arabic Ayat / Urdu Guidance") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(mode, title.ifBlank { mode.displayLabel }, focusText) }
            ) {
                Text("Update Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatElapsedDuration(totalSec: Int): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
