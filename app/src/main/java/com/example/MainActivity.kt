package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.VoleyTab
import com.example.ui.VoleyViewModel
import com.example.ui.court.BoardBinding
import com.example.ui.court.TacticalBoardScreen
import com.example.ui.screens.ActionSequenceEditorScreen
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.DrillsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SessionDetailScreen
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.VoleyPlanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(NavyBackground.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(NavyBackground.toArgb())
        )
        setContent {
            VoleyPlanTheme {
                VoleyPlanApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: VoleyTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NavItems = listOf(
    NavItemSpec(VoleyTab.AGENDA, "Agenda", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItemSpec(VoleyTab.PLANNER, "Planificar", Icons.Filled.EditCalendar, Icons.Outlined.EditCalendar),
    NavItemSpec(VoleyTab.BOARD, "Pizarrón", Icons.Filled.Draw, Icons.Outlined.Draw),
    NavItemSpec(VoleyTab.DRILLS, "Ejercicios", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavItemSpec(VoleyTab.HISTORY, "Historial", Icons.Filled.History, Icons.Outlined.History)
)

@Composable
fun VoleyPlanApp(
    viewModel: VoleyViewModel = viewModel()
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val selectedDetailId by viewModel.selectedSessionDetailId.collectAsStateWithLifecycle()
    val upcomingSessions by viewModel.upcomingSessions.collectAsStateWithLifecycle()
    val completedSessions by viewModel.completedSessions.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val drills by viewModel.drills.collectAsStateWithLifecycle()
    val savedDiagrams by viewModel.savedDiagrams.collectAsStateWithLifecycle()
    val savedAnimations by viewModel.savedAnimations.collectAsStateWithLifecycle()
    val animationFrames by viewModel.animationFrames.collectAsStateWithLifecycle()
    val activeFrameIndex by viewModel.activeFrameIndex.collectAsStateWithLifecycle()
    val activeAnimationTitle by viewModel.activeAnimationTitle.collectAsStateWithLifecycle()
    val animationAutoPlayTrigger by viewModel.animationAutoPlayTrigger.collectAsStateWithLifecycle()
    val plannerDraft by viewModel.plannerDraft.collectAsStateWithLifecycle()
    val sequenceEditorDraft by viewModel.sequenceEditorDraft.collectAsStateWithLifecycle()
    val boardDiagram by viewModel.boardDiagram.collectAsStateWithLifecycle()
    val undoStack by viewModel.undoStack.collectAsStateWithLifecycle()
    val boardBinding by viewModel.boardBinding.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isExportingPdf by viewModel.isExportingPdf.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Handle system Back when inside bound tactical board
    if (currentTab == VoleyTab.BOARD && boardBinding !is BoardBinding.Standalone) {
        BackHandler {
            viewModel.cancelBoardBinding()
        }
    }

    val detailSession = remember(allSessions, selectedDetailId) {
        selectedDetailId?.let { id -> allSessions.find { it.session.id == id } }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val isOverlayOpen = detailSession != null || sequenceEditorDraft != null

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab == VoleyTab.AGENDA && !isOverlayOpen) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.startNewSessionInPlanner() },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Nueva sesión") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("agenda_create_session_fab")
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail && !isOverlayOpen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        NavItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && !isOverlayOpen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    val activeSequenceDraft = sequenceEditorDraft
                    if (activeSequenceDraft != null) {
                        ActionSequenceEditorScreen(
                            draft = activeSequenceDraft,
                            onUpdateDraft = { viewModel.updateSequenceEditorDraft(it) },
                            onOpenBoardForStep = { idx, step ->
                                viewModel.openBoardForSequenceStep(idx, step)
                            },
                            onSave = { viewModel.saveSequenceEditorDraft() },
                            onCancel = { viewModel.cancelSequenceEditor() },
                            modifier = contentModifier
                        )
                    } else if (detailSession != null) {
                        val linkedAnimations = remember(savedAnimations, detailSession.session.id) {
                            savedAnimations.filter { it.sessionId == detailSession.session.id }
                        }
                        SessionDetailScreen(
                            sessionWithBlocks = detailSession,
                            linkedAnimations = linkedAnimations,
                            isExportingPdf = isExportingPdf,
                            onBack = { viewModel.closeSessionDetail() },
                            onEdit = { viewModel.editSessionInPlanner(detailSession) },
                            onDelete = { viewModel.deleteSession(detailSession.session.id) },
                            onDuplicate = { viewModel.duplicateSessionToAgenda(detailSession.session.id) },
                            onToggleCompleted = { completed ->
                                viewModel.toggleSessionCompleted(detailSession.session.id, completed)
                            },
                            onToggleBlockDone = { blockId, isDone ->
                                viewModel.toggleBlockDone(blockId, isDone)
                            },
                            onSavePostNotes = { notes ->
                                viewModel.savePostTrainingNotes(detailSession.session.id, notes)
                            },
                            onOpenSessionBoard = {
                                viewModel.openBoardForPersistedSession(detailSession.session, currentTab)
                            },
                            onOpenBlockBoard = { block ->
                                viewModel.openBoardForPersistedBlock(detailSession.session.id, block, currentTab)
                            },
                            onAddSequence = {
                                viewModel.openNewSequenceForPersistedSession(detailSession.session.id)
                            },
                            onEditSequence = { seq ->
                                viewModel.openEditSequenceForPersistedSession(detailSession.session.id, seq)
                            },
                            onDeleteSequence = { seqId ->
                                viewModel.deletePersistedSequence(seqId)
                            },
                            onPlayAnimation = { anim ->
                                viewModel.loadAnimationIntoBoard(anim, autoPlay = true)
                            },
                            onCreateAnimation = {
                                viewModel.openAnimationStudioFromSession(detailSession.session.sessionDiagramJson)
                            },
                            onExportPdf = { options ->
                                viewModel.exportAndShareSessionPdf(detailSession, options)
                            },
                            modifier = contentModifier
                        )
                    } else {
                        when (currentTab) {
                            VoleyTab.AGENDA -> AgendaScreen(
                                upcomingSessions = upcomingSessions,
                                completedCount = completedSessions.size,
                                onSessionClick = { viewModel.openSessionDetail(it) },
                                onCreateNewSession = { viewModel.startNewSessionInPlanner() },
                                modifier = contentModifier
                            )

                            VoleyTab.PLANNER -> PlannerScreen(
                                draft = plannerDraft,
                                drills = drills,
                                onUpdateDraft = { viewModel.updateDraft(it) },
                                onResetDraft = { viewModel.startNewSessionInPlanner() },
                                onAddBlock = { viewModel.addBlockToDraft(it) },
                                onAddDrillAsBlock = { viewModel.addDrillAsBlockToDraft(it) },
                                onUpdateBlock = { viewModel.updateDraftBlock(it) },
                                onRemoveBlock = { viewModel.removeDraftBlock(it) },
                                onMoveBlock = { id, dir -> viewModel.moveDraftBlock(id, dir) },
                                onOpenBoardForBlock = { viewModel.openBoardForDraftBlock(it) },
                                onOpenBoardForSession = { viewModel.openBoardForDraftSession() },
                                onAddSequence = { viewModel.openNewSequenceForPlannerDraft() },
                                onEditSequence = { viewModel.openEditSequenceForPlannerDraft(it) },
                                onRemoveSequence = { viewModel.removeDraftSequence(it) },
                                onSaveSession = { viewModel.savePlannerDraft(openDetailAfterSave = true) },
                                modifier = contentModifier
                            )

                            VoleyTab.BOARD -> TacticalBoardScreen(
                                diagram = boardDiagram,
                                canUndo = undoStack.isNotEmpty(),
                                binding = boardBinding,
                                allSessions = allSessions,
                                savedDiagrams = savedDiagrams,
                                animationFrames = animationFrames,
                                activeFrameIndex = activeFrameIndex,
                                activeAnimationTitle = activeAnimationTitle,
                                savedAnimations = savedAnimations,
                                autoPlayTrigger = animationAutoPlayTrigger,
                                onDiagramChange = { updated, pushUndo ->
                                    viewModel.updateBoardDiagram(updated, pushUndo)
                                },
                                onChangeBoardType = { viewModel.changeBoardType(it) },
                                onPushUndoSnapshot = { viewModel.pushBoardUndoSnapshot() },
                                onUndo = { viewModel.undoBoard() },
                                onClear = { viewModel.clearBoard() },
                                onSaveBoundDiagram = { viewModel.saveBoundDiagram() },
                                onSaveToSessionOrBlock = { sessionId, blockId, json ->
                                    viewModel.saveDiagramToSessionOrBlock(sessionId, blockId, json)
                                },
                                onSaveStandalone = { title, subtitle, json ->
                                    viewModel.saveStandaloneDiagram(title, subtitle, json)
                                },
                                onLoadSavedDiagram = { viewModel.loadSavedDiagramIntoBoard(it) },
                                onDeleteSavedDiagram = { viewModel.deleteSavedDiagram(it) },
                                onCancelBinding = { viewModel.cancelBoardBinding() },
                                onSelectFrame = { viewModel.selectAnimationFrame(it) },
                                onAddKeyframe = { viewModel.addAnimationKeyframe() },
                                onDeleteKeyframe = { viewModel.deleteAnimationKeyframe(it) },
                                onUpdateKeyframeMeta = { idx, label, durationMs ->
                                    viewModel.updateAnimationKeyframeMeta(idx, label, durationMs)
                                },
                                onResetAnimation = { viewModel.resetAnimationStudio() },
                                onSaveAnimation = { title, desc, sessionId ->
                                    viewModel.saveCurrentAnimation(title, desc, sessionId)
                                },
                                onLoadAnimation = { viewModel.loadAnimationIntoBoard(it, autoPlay = true) },
                                onDeleteAnimation = { viewModel.deleteSavedAnimation(it) },
                                modifier = contentModifier
                            )

                            VoleyTab.DRILLS -> DrillsScreen(
                                drills = drills,
                                upcomingSessions = upcomingSessions,
                                onAddDrillToSession = { drill, sessionId, title ->
                                    viewModel.addDrillToExistingSession(drill, sessionId, title)
                                },
                                onAddDrillToPlannerDraft = { drill ->
                                    viewModel.addDrillAsBlockToDraft(drill)
                                },
                                onCreateDrill = { name, fund, phase, mins, obj, desc ->
                                    viewModel.createOrUpdateDrill(
                                        name = name,
                                        fundamental = fund,
                                        suggestedPhase = phase,
                                        durationMinutes = mins,
                                        objective = obj,
                                        description = desc
                                    )
                                },
                                onDeleteDrill = { viewModel.deleteDrill(it) },
                                onOpenDrillBoard = { viewModel.openBoardForDrill(it) },
                                modifier = contentModifier
                            )

                            VoleyTab.HISTORY -> HistoryScreen(
                                completedSessions = completedSessions,
                                isExportingPdf = isExportingPdf,
                                onToggleBlockDone = { blockId, isDone ->
                                    viewModel.toggleBlockDone(blockId, isDone)
                                },
                                onSavePostNotes = { sessionId, notes ->
                                    viewModel.savePostTrainingNotes(sessionId, notes)
                                },
                                onOpenDetail = { viewModel.openSessionDetail(it) },
                                onDuplicateToAgenda = { viewModel.duplicateSessionToAgenda(it) },
                                onExportPdf = { swb, options ->
                                    viewModel.exportAndShareSessionPdf(swb, options)
                                },
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}
