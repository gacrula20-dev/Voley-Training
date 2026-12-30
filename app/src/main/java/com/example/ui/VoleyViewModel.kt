package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActionSequenceEntity
import com.example.data.local.DrillEntity
import com.example.data.local.SavedDiagramEntity
import com.example.data.local.SessionWithBlocks
import com.example.data.local.TrainingBlockEntity
import com.example.data.local.TrainingSessionEntity
import com.example.data.local.VoleyDatabase
import com.example.data.model.ActionStep
import com.example.data.model.BlockPhase
import com.example.data.model.DiagramSerializer
import com.example.data.model.Fundamental
import com.example.data.model.SequenceActionType
import com.example.data.model.TacticalDiagram
import com.example.data.repository.VoleyRepository
import com.example.pdf.PdfExportOptions
import com.example.pdf.SessionPdfExporter
import com.example.ui.court.BoardBinding
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class VoleyTab {
    AGENDA,
    PLANNER,
    BOARD,
    DRILLS,
    HISTORY
}

data class DraftBlock(
    val localId: String = UUID.randomUUID().toString(),
    val persistedId: Long = 0L,
    val phase: BlockPhase = BlockPhase.TECNICO,
    val name: String = "",
    val durationMinutes: Int = 15,
    val objective: String = "",
    val notes: String = "",
    val diagramJson: String = "",
    val isDone: Boolean = false
)

data class DraftSequence(
    val localId: String = UUID.randomUUID().toString(),
    val persistedId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val steps: List<ActionStep> = emptyList()
)

sealed interface SequenceEditorTarget {
    data class PersistedSession(val sessionId: Long) : SequenceEditorTarget
    data class PlannerDraftSequence(val localSequenceId: String?) : SequenceEditorTarget
}

data class SequenceEditorDraft(
    val target: SequenceEditorTarget,
    val sequenceId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val steps: List<ActionStep> = listOf(
        ActionStep(
            id = UUID.randomUUID().toString(),
            actionType = SequenceActionType.SAQUE.name,
            title = "Inicio de la jugada",
            instruction = ""
        ),
        ActionStep(
            id = UUID.randomUUID().toString(),
            actionType = SequenceActionType.RECEPCION.name,
            title = "Segunda acción",
            instruction = ""
        )
    )
)

data class PlannerDraft(
    val sessionId: Long = 0L,
    val title: String = "",
    val category: String = "Sub-16",
    val dateEpochMillis: Long = System.currentTimeMillis() + 86_400_000L,
    val timeLabel: String = "19:00",
    val mainFocus: String = "",
    val generalNotes: String = "",
    val sessionDiagramJson: String = "",
    val isCompleted: Boolean = false,
    val postTrainingNotes: String = "",
    val completedAtMillis: Long? = null,
    val blocks: List<DraftBlock> = defaultStarterBlocks(),
    val sequences: List<DraftSequence> = emptyList()
) {
    val totalMinutes: Int get() = blocks.sumOf { it.durationMinutes }

    companion object {
        fun defaultStarterBlocks(): List<DraftBlock> = listOf(
            DraftBlock(
                phase = BlockPhase.ENTRADA_EN_CALOR,
                name = "Movilidad articular y juego de activación",
                durationMinutes = 15,
                objective = "Preparar hombros, tobillos y coordinación con balón."
            ),
            DraftBlock(
                phase = BlockPhase.TECNICO,
                name = "Bloque técnico principal",
                durationMinutes = 20,
                objective = "Ajustar mecánica del gesto técnico del día."
            ),
            DraftBlock(
                phase = BlockPhase.TACTICO,
                name = "Situación táctica en cancha",
                durationMinutes = 25,
                objective = "Aplicar rotaciones y lectura colectiva."
            ),
            DraftBlock(
                phase = BlockPhase.JUEGO,
                name = "Juego condicionado 6 vs 6",
                durationMinutes = 20,
                objective = "Transferencia bajo presión de marcador."
            ),
            DraftBlock(
                phase = BlockPhase.VUELTA_A_LA_CALMA,
                name = "Elongación y cierre grupal",
                durationMinutes = 10,
                objective = "Descarga muscular y devolución rápida."
            )
        )
    }
}

class VoleyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VoleyRepository =
        VoleyRepository(VoleyDatabase.getInstance(application).voleyDao())

    val upcomingSessions: StateFlow<List<SessionWithBlocks>> = repository.upcomingSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedSessions: StateFlow<List<SessionWithBlocks>> = repository.completedSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<SessionWithBlocks>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val drills: StateFlow<List<DrillEntity>> = repository.allDrills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedDiagrams: StateFlow<List<SavedDiagramEntity>> = repository.savedDiagrams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(VoleyTab.AGENDA)
    val currentTab: StateFlow<VoleyTab> = _currentTab.asStateFlow()

    private val _selectedSessionDetailId = MutableStateFlow<Long?>(null)
    val selectedSessionDetailId: StateFlow<Long?> = _selectedSessionDetailId.asStateFlow()

    private val _plannerDraft = MutableStateFlow(PlannerDraft())
    val plannerDraft: StateFlow<PlannerDraft> = _plannerDraft.asStateFlow()

    // Action Sequence Editor state
    private val _sequenceEditorDraft = MutableStateFlow<SequenceEditorDraft?>(null)
    val sequenceEditorDraft: StateFlow<SequenceEditorDraft?> = _sequenceEditorDraft.asStateFlow()

    // Holds editor draft temporarily while editing a step's diagram in the Tactical Board
    private var pausedSequenceEditorDraft: SequenceEditorDraft? = null

    // Tactical Board State
    private val _boardDiagram = MutableStateFlow(TacticalDiagram(showZones = true))
    val boardDiagram: StateFlow<TacticalDiagram> = _boardDiagram.asStateFlow()

    private val _undoStack = MutableStateFlow<List<TacticalDiagram>>(emptyList())
    val undoStack: StateFlow<List<TacticalDiagram>> = _undoStack.asStateFlow()

    private val _boardBinding = MutableStateFlow<BoardBinding>(BoardBinding.Standalone)
    val boardBinding: StateFlow<BoardBinding> = _boardBinding.asStateFlow()

    private var returnTabAfterBoard: VoleyTab = VoleyTab.AGENDA
    private var returnDetailSessionId: Long? = null

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isExportingPdf = MutableStateFlow(false)
    val isExportingPdf: StateFlow<Boolean> = _isExportingPdf.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: VoleyTab) {
        _selectedSessionDetailId.value = null
        _sequenceEditorDraft.value = null
        pausedSequenceEditorDraft = null
        if (tab == VoleyTab.BOARD && _boardBinding.value !is BoardBinding.Standalone) {
            _boardBinding.value = BoardBinding.Standalone
        }
        _currentTab.value = tab
    }

    fun openSessionDetail(sessionId: Long) {
        _sequenceEditorDraft.value = null
        _selectedSessionDetailId.value = sessionId
    }

    fun closeSessionDetail() {
        _selectedSessionDetailId.value = null
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    private fun postMessage(message: String) {
        _snackbarMessage.value = message
    }

    // --- Planner Actions ---

    fun startNewSessionInPlanner() {
        _selectedSessionDetailId.value = null
        _sequenceEditorDraft.value = null
        _plannerDraft.value = PlannerDraft()
        _currentTab.value = VoleyTab.PLANNER
    }

    fun editSessionInPlanner(sessionWithBlocks: SessionWithBlocks) {
        val s = sessionWithBlocks.session
        _selectedSessionDetailId.value = null
        _sequenceEditorDraft.value = null
        _plannerDraft.value = PlannerDraft(
            sessionId = s.id,
            title = s.title,
            category = s.category,
            dateEpochMillis = s.dateEpochMillis,
            timeLabel = s.timeLabel,
            mainFocus = s.mainFocus,
            generalNotes = s.generalNotes,
            sessionDiagramJson = s.sessionDiagramJson,
            isCompleted = s.isCompleted,
            postTrainingNotes = s.postTrainingNotes,
            completedAtMillis = s.completedAtMillis,
            blocks = sessionWithBlocks.orderedBlocks.map { block ->
                DraftBlock(
                    persistedId = block.id,
                    phase = BlockPhase.fromKey(block.phase),
                    name = block.name,
                    durationMinutes = block.durationMinutes,
                    objective = block.objective,
                    notes = block.notes,
                    diagramJson = block.diagramJson,
                    isDone = block.isDone
                )
            },
            sequences = sessionWithBlocks.orderedSequences.map { seq ->
                DraftSequence(
                    persistedId = seq.id,
                    title = seq.title,
                    description = seq.description,
                    steps = seq.parsedSteps()
                )
            }
        )
        _currentTab.value = VoleyTab.PLANNER
    }

    fun updateDraft(transform: (PlannerDraft) -> PlannerDraft) {
        _plannerDraft.update(transform)
    }

    fun addBlockToDraft(block: DraftBlock) {
        _plannerDraft.update { draft ->
            draft.copy(blocks = draft.blocks + block)
        }
    }

    fun addDrillAsBlockToDraft(drill: DrillEntity) {
        addBlockToDraft(
            DraftBlock(
                phase = BlockPhase.fromKey(drill.suggestedPhase),
                name = drill.name,
                durationMinutes = drill.durationMinutes,
                objective = drill.objective,
                notes = drill.description,
                diagramJson = drill.diagramJson
            )
        )
        postMessage("Ejercicio agregado al planificador")
    }

    fun updateDraftBlock(updated: DraftBlock) {
        _plannerDraft.update { draft ->
            draft.copy(
                blocks = draft.blocks.map { if (it.localId == updated.localId) updated else it }
            )
        }
    }

    fun removeDraftBlock(localId: String) {
        _plannerDraft.update { draft ->
            draft.copy(blocks = draft.blocks.filterNot { it.localId == localId })
        }
    }

    fun moveDraftBlock(localId: String, direction: Int) {
        _plannerDraft.update { draft ->
            val list = draft.blocks.toMutableList()
            val idx = list.indexOfFirst { it.localId == localId }
            val targetIdx = idx + direction
            if (idx in list.indices && targetIdx in list.indices) {
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
            }
            draft.copy(blocks = list)
        }
    }

    fun removeDraftSequence(localId: String) {
        _plannerDraft.update { draft ->
            draft.copy(sequences = draft.sequences.filterNot { it.localId == localId })
        }
    }

    fun savePlannerDraft(openDetailAfterSave: Boolean = true) {
        val draft = _plannerDraft.value
        val cleanTitle = draft.title.trim().ifBlank { "Entrenamiento ${draft.category}" }
        val cleanFocus = draft.mainFocus.trim().ifBlank { "Planificación general" }

        viewModelScope.launch {
            val sessionEntity = TrainingSessionEntity(
                id = draft.sessionId,
                title = cleanTitle,
                category = draft.category.trim().ifBlank { "Primera" },
                dateEpochMillis = draft.dateEpochMillis,
                timeLabel = draft.timeLabel.trim().ifBlank { "19:00" },
                mainFocus = cleanFocus,
                generalNotes = draft.generalNotes.trim(),
                sessionDiagramJson = draft.sessionDiagramJson,
                isCompleted = draft.isCompleted,
                postTrainingNotes = draft.postTrainingNotes,
                completedAtMillis = draft.completedAtMillis
            )
            val blockEntities = draft.blocks.mapIndexed { index, b ->
                TrainingBlockEntity(
                    id = 0L,
                    sessionId = draft.sessionId,
                    orderIndex = index,
                    phase = b.phase.name,
                    name = b.name.trim().ifBlank { b.phase.displayName },
                    durationMinutes = b.durationMinutes.coerceAtLeast(1),
                    objective = b.objective.trim(),
                    notes = b.notes.trim(),
                    diagramJson = b.diagramJson,
                    isDone = b.isDone
                )
            }
            val sequenceEntities = draft.sequences.map { seq ->
                ActionSequenceEntity(
                    id = 0L,
                    sessionId = draft.sessionId,
                    title = seq.title.trim().ifBlank { "Secuencia de acciones" },
                    description = seq.description.trim(),
                    stepsJson = DiagramSerializer.stepsToJson(seq.steps)
                )
            }
            val savedId = repository.saveSessionWithBlocks(sessionEntity, blockEntities, sequenceEntities)
            _plannerDraft.value = PlannerDraft()
            postMessage("Sesión guardada correctamente")
            if (openDetailAfterSave) {
                _currentTab.value = if (draft.isCompleted) VoleyTab.HISTORY else VoleyTab.AGENDA
                _selectedSessionDetailId.value = savedId
            }
        }
    }

    // --- Action Sequence Editor Flows ---

    fun openNewSequenceForPersistedSession(sessionId: Long) {
        _sequenceEditorDraft.value = SequenceEditorDraft(
            target = SequenceEditorTarget.PersistedSession(sessionId)
        )
    }

    fun openEditSequenceForPersistedSession(sessionId: Long, sequence: ActionSequenceEntity) {
        _sequenceEditorDraft.value = SequenceEditorDraft(
            target = SequenceEditorTarget.PersistedSession(sessionId),
            sequenceId = sequence.id,
            title = sequence.title,
            description = sequence.description,
            steps = sequence.parsedSteps()
        )
    }

    fun openNewSequenceForPlannerDraft() {
        _sequenceEditorDraft.value = SequenceEditorDraft(
            target = SequenceEditorTarget.PlannerDraftSequence(localSequenceId = null)
        )
    }

    fun openEditSequenceForPlannerDraft(draftSequence: DraftSequence) {
        _sequenceEditorDraft.value = SequenceEditorDraft(
            target = SequenceEditorTarget.PlannerDraftSequence(localSequenceId = draftSequence.localId),
            sequenceId = draftSequence.persistedId,
            title = draftSequence.title,
            description = draftSequence.description,
            steps = draftSequence.steps
        )
    }

    fun updateSequenceEditorDraft(transform: (SequenceEditorDraft) -> SequenceEditorDraft) {
        _sequenceEditorDraft.update { current -> current?.let(transform) }
    }

    fun cancelSequenceEditor() {
        _sequenceEditorDraft.value = null
        pausedSequenceEditorDraft = null
    }

    fun saveSequenceEditorDraft() {
        val editor = _sequenceEditorDraft.value ?: return
        val cleanTitle = editor.title.trim().ifBlank { "Secuencia de acciones" }
        val cleanDesc = editor.description.trim()

        when (val target = editor.target) {
            is SequenceEditorTarget.PersistedSession -> {
                viewModelScope.launch {
                    repository.saveActionSequence(
                        ActionSequenceEntity(
                            id = editor.sequenceId,
                            sessionId = target.sessionId,
                            title = cleanTitle,
                            description = cleanDesc,
                            stepsJson = DiagramSerializer.stepsToJson(editor.steps)
                        )
                    )
                    _sequenceEditorDraft.value = null
                    postMessage("Secuencia guardada en la sesión")
                }
            }

            is SequenceEditorTarget.PlannerDraftSequence -> {
                val updatedSeq = DraftSequence(
                    localId = target.localSequenceId ?: UUID.randomUUID().toString(),
                    persistedId = editor.sequenceId,
                    title = cleanTitle,
                    description = cleanDesc,
                    steps = editor.steps
                )
                _plannerDraft.update { draft ->
                    val nextList = if (target.localSequenceId == null) {
                        draft.sequences + updatedSeq
                    } else {
                        draft.sequences.map { if (it.localId == target.localSequenceId) updatedSeq else it }
                    }
                    draft.copy(sequences = nextList)
                }
                _sequenceEditorDraft.value = null
                postMessage("Secuencia agregada a la sesión")
            }
        }
    }

    fun deletePersistedSequence(sequenceId: Long) {
        viewModelScope.launch {
            repository.deleteActionSequence(sequenceId)
            postMessage("Secuencia eliminada")
        }
    }

    fun openBoardForSequenceStep(stepIndex: Int, step: ActionStep) {
        val editor = _sequenceEditorDraft.value ?: return
        pausedSequenceEditorDraft = editor
        returnTabAfterBoard = _currentTab.value
        returnDetailSessionId = _selectedSessionDetailId.value
        _sequenceEditorDraft.value = null
        _selectedSessionDetailId.value = null

        // If this step has no diagram yet, smart-inherit player positions from the previous step!
        val initialDiagram = if (step.diagramJson.isNotBlank()) {
            DiagramSerializer.fromJson(step.diagramJson)
        } else {
            val prevDiagramJson = editor.steps
                .take(stepIndex)
                .lastOrNull { it.diagramJson.isNotBlank() }
                ?.diagramJson
            if (prevDiagramJson != null) {
                // Keep previous players/objects so coach just moves them to the next phase
                DiagramSerializer.fromJson(prevDiagramJson).copy(strokes = emptyList())
            } else {
                TacticalDiagram(showZones = true)
            }
        }

        _boardBinding.value = BoardBinding.SequenceStep(
            stepId = step.id,
            stepLabel = "${stepIndex + 1}. ${step.title.ifBlank { SequenceActionType.fromKey(step.actionType).displayName }}"
        )
        _boardDiagram.value = initialDiagram
        _undoStack.value = emptyList()
        _currentTab.value = VoleyTab.BOARD
    }

    // --- Session & History Actions ---

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_selectedSessionDetailId.value == sessionId) {
                _selectedSessionDetailId.value = null
            }
            postMessage("Sesión eliminada")
        }
    }

    fun toggleSessionCompleted(sessionId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.setSessionCompleted(sessionId, completed)
            postMessage(
                if (completed) "Sesión movida a Historial" else "Sesión devuelta a Agenda"
            )
        }
    }

    fun toggleBlockDone(blockId: Long, isDone: Boolean) {
        viewModelScope.launch {
            repository.updateBlockDone(blockId, isDone)
        }
    }

    fun savePostTrainingNotes(sessionId: Long, notes: String) {
        viewModelScope.launch {
            repository.updatePostTrainingNotes(sessionId, notes)
            postMessage("Observaciones guardadas")
        }
    }

    fun duplicateSessionToAgenda(sessionId: Long) {
        viewModelScope.launch {
            val newId = repository.duplicateSessionToAgenda(sessionId)
            if (newId != null) {
                postMessage("Sesión duplicada en Agenda")
                _currentTab.value = VoleyTab.AGENDA
                _selectedSessionDetailId.value = newId
            }
        }
    }

    // --- Drills Library Actions ---

    fun createOrUpdateDrill(
        id: Long = 0L,
        name: String,
        fundamental: Fundamental,
        suggestedPhase: BlockPhase,
        durationMinutes: Int,
        objective: String,
        description: String,
        diagramJson: String = ""
    ) {
        viewModelScope.launch {
            repository.saveDrill(
                DrillEntity(
                    id = id,
                    name = name.trim(),
                    fundamental = fundamental.name,
                    suggestedPhase = suggestedPhase.name,
                    durationMinutes = durationMinutes.coerceAtLeast(1),
                    objective = objective.trim(),
                    description = description.trim(),
                    diagramJson = diagramJson,
                    isCustom = true
                )
            )
            postMessage(if (id == 0L) "Ejercicio creado en tu biblioteca" else "Ejercicio actualizado")
        }
    }

    fun deleteDrill(drill: DrillEntity) {
        viewModelScope.launch {
            repository.deleteDrill(drill)
            postMessage("Ejercicio eliminado")
        }
    }

    fun addDrillToExistingSession(drill: DrillEntity, sessionId: Long, sessionTitle: String) {
        viewModelScope.launch {
            repository.addDrillToSession(drill, sessionId)
            postMessage("\"${drill.name}\" agregado a $sessionTitle")
        }
    }

    // --- Tactical Board Actions ---

    fun openBoardForDraftBlock(draftBlock: DraftBlock) {
        returnTabAfterBoard = VoleyTab.PLANNER
        returnDetailSessionId = null
        _boardBinding.value = BoardBinding.DraftBlock(draftBlock.localId, draftBlock.name)
        _boardDiagram.value = DiagramSerializer.fromJson(draftBlock.diagramJson)
        _undoStack.value = emptyList()
        _currentTab.value = VoleyTab.BOARD
    }

    fun openBoardForDraftSession() {
        returnTabAfterBoard = VoleyTab.PLANNER
        returnDetailSessionId = null
        val draft = _plannerDraft.value
        _boardBinding.value = BoardBinding.DraftSession(draft.title)
        _boardDiagram.value = DiagramSerializer.fromJson(draft.sessionDiagramJson)
        _undoStack.value = emptyList()
        _currentTab.value = VoleyTab.BOARD
    }

    fun openBoardForPersistedBlock(sessionId: Long, block: TrainingBlockEntity, fromTab: VoleyTab) {
        returnTabAfterBoard = fromTab
        returnDetailSessionId = sessionId
        _selectedSessionDetailId.value = null
        _boardBinding.value = BoardBinding.PersistedBlock(sessionId, block.id, block.name)
        _boardDiagram.value = DiagramSerializer.fromJson(block.diagramJson)
        _undoStack.value = emptyList()
        _currentTab.value = VoleyTab.BOARD
    }

    fun openBoardForPersistedSession(session: TrainingSessionEntity, fromTab: VoleyTab) {
        returnTabAfterBoard = fromTab
        returnDetailSessionId = session.id
        _selectedSessionDetailId.value = null
        _boardBinding.value = BoardBinding.PersistedSession(session.id, session.title)
        _boardDiagram.value = DiagramSerializer.fromJson(session.sessionDiagramJson)
        _undoStack.value = emptyList()
        _currentTab.value = VoleyTab.BOARD
    }

    fun openBoardForDrill(drill: DrillEntity) {
        returnTabAfterBoard = VoleyTab.DRILLS
        returnDetailSessionId = null
        _boardBinding.value = BoardBinding.Drill(drill.id, drill.name)
        _boardDiagram.value = DiagramSerializer.fromJson(drill.diagramJson)
        _undoStack.value = emptyList()
        _currentTab.value = VoleyTab.BOARD
    }

    fun pushBoardUndoSnapshot() {
        val current = _boardDiagram.value
        _undoStack.update { stack -> (stack + current).takeLast(30) }
    }

    fun updateBoardDiagram(newDiagram: TacticalDiagram, pushUndo: Boolean) {
        if (pushUndo) {
            pushBoardUndoSnapshot()
        }
        _boardDiagram.value = newDiagram
    }

    fun undoBoard() {
        val stack = _undoStack.value
        if (stack.isNotEmpty()) {
            _boardDiagram.value = stack.last()
            _undoStack.value = stack.dropLast(1)
        }
    }

    fun clearBoard() {
        if (!_boardDiagram.value.isEmpty) {
            pushBoardUndoSnapshot()
            _boardDiagram.value = TacticalDiagram(showZones = _boardDiagram.value.showZones)
        }
    }

    fun loadSavedDiagramIntoBoard(diagram: TacticalDiagram) {
        pushBoardUndoSnapshot()
        _boardDiagram.value = diagram
        postMessage("Diagrama cargado en el pizarrón")
    }

    fun saveBoundDiagram() {
        val json = DiagramSerializer.toJson(_boardDiagram.value)
        when (val binding = _boardBinding.value) {
            is BoardBinding.DraftBlock -> {
                _plannerDraft.update { draft ->
                    draft.copy(
                        blocks = draft.blocks.map { block ->
                            if (block.localId == binding.draftBlockId) {
                                block.copy(diagramJson = json)
                            } else block
                        }
                    )
                }
                postMessage("Diagrama adjuntado al bloque")
                finishBoardReturn()
            }

            is BoardBinding.DraftSession -> {
                _plannerDraft.update { it.copy(sessionDiagramJson = json) }
                postMessage("Diagrama adjuntado a la sesión")
                finishBoardReturn()
            }

            is BoardBinding.PersistedBlock -> {
                viewModelScope.launch {
                    repository.updateBlockDiagram(binding.blockId, json)
                    postMessage("Diagrama guardado en el bloque")
                    finishBoardReturn()
                }
            }

            is BoardBinding.PersistedSession -> {
                viewModelScope.launch {
                    repository.updateSessionDiagram(binding.sessionId, json)
                    postMessage("Diagrama guardado en la sesión")
                    finishBoardReturn()
                }
            }

            is BoardBinding.Drill -> {
                viewModelScope.launch {
                    repository.updateDrillDiagram(binding.drillId, json)
                    postMessage("Diagrama guardado en el ejercicio")
                    finishBoardReturn()
                }
            }

            is BoardBinding.SequenceStep -> {
                val paused = pausedSequenceEditorDraft
                if (paused != null) {
                    val updatedEditor = paused.copy(
                        steps = paused.steps.map { step ->
                            if (step.id == binding.stepId) step.copy(diagramJson = json) else step
                        }
                    )
                    pausedSequenceEditorDraft = null
                    _boardBinding.value = BoardBinding.Standalone
                    _currentTab.value = returnTabAfterBoard
                    _selectedSessionDetailId.value = returnDetailSessionId
                    returnDetailSessionId = null
                    _sequenceEditorDraft.value = updatedEditor
                    postMessage("Cancha guardada en el paso de la secuencia")
                } else {
                    finishBoardReturn()
                }
            }

            BoardBinding.Standalone -> Unit
        }
    }

    fun cancelBoardBinding() {
        val paused = pausedSequenceEditorDraft
        if (paused != null && _boardBinding.value is BoardBinding.SequenceStep) {
            pausedSequenceEditorDraft = null
            _boardBinding.value = BoardBinding.Standalone
            _currentTab.value = returnTabAfterBoard
            _selectedSessionDetailId.value = returnDetailSessionId
            returnDetailSessionId = null
            _sequenceEditorDraft.value = paused
            return
        }
        finishBoardReturn()
    }

    private fun finishBoardReturn() {
        _boardBinding.value = BoardBinding.Standalone
        _currentTab.value = returnTabAfterBoard
        _selectedSessionDetailId.value = returnDetailSessionId
        returnDetailSessionId = null
    }

    fun saveDiagramToSessionOrBlock(sessionId: Long, blockId: Long?, diagramJson: String) {
        viewModelScope.launch {
            if (blockId != null) {
                repository.updateBlockDiagram(blockId, diagramJson)
                postMessage("Diagrama guardado en el bloque")
            } else {
                repository.updateSessionDiagram(sessionId, diagramJson)
                postMessage("Diagrama guardado en la sesión")
            }
        }
    }

    fun saveStandaloneDiagram(title: String, subtitle: String, diagramJson: String) {
        viewModelScope.launch {
            repository.saveStandaloneDiagram(title, subtitle, diagramJson)
            postMessage("Pizarrón \"$title\" guardado")
        }
    }

    fun deleteSavedDiagram(diagramId: Long) {
        viewModelScope.launch {
            repository.deleteSavedDiagram(diagramId)
            postMessage("Pizarrón eliminado")
        }
    }

    // --- PDF Export ---

    fun exportAndShareSessionPdf(sessionWithBlocks: SessionWithBlocks, options: PdfExportOptions) {
        if (_isExportingPdf.value) return
        viewModelScope.launch {
            _isExportingPdf.value = true
            try {
                val context = getApplication<Application>()
                val pdfFile = SessionPdfExporter.generateSessionPdf(context, sessionWithBlocks, options)
                val launched = SessionPdfExporter.sharePdf(context, pdfFile, sessionWithBlocks.session.title)
                if (!launched) {
                    postMessage("No se encontró una app para compartir el PDF.")
                }
            } catch (e: Exception) {
                postMessage("Error al generar el PDF: ${e.localizedMessage ?: "reintentá"}")
            } finally {
                _isExportingPdf.value = false
            }
        }
    }
}
