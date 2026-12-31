package com.example.data.repository

import com.example.data.local.ActionSequenceEntity
import com.example.data.local.DrillEntity
import com.example.data.local.SavedDiagramEntity
import com.example.data.local.SeedData
import com.example.data.local.SessionWithBlocks
import com.example.data.local.TacticalAnimationEntity
import com.example.data.local.TrainingBlockEntity
import com.example.data.local.TrainingSessionEntity
import com.example.data.local.VoleyDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class VoleyRepository(private val dao: VoleyDao) {

    private val seedMutex = Mutex()
    private var seeded = false

    val upcomingSessions: Flow<List<SessionWithBlocks>> = dao.observeUpcomingSessions()
    val completedSessions: Flow<List<SessionWithBlocks>> = dao.observeCompletedSessions()
    val allSessions: Flow<List<SessionWithBlocks>> = dao.observeAllSessions()
    val allDrills: Flow<List<DrillEntity>> = dao.observeAllDrills()
    val savedDiagrams: Flow<List<SavedDiagramEntity>> = dao.observeSavedDiagrams()
    val allAnimations: Flow<List<TacticalAnimationEntity>> = dao.observeAllAnimations()

    fun observeSession(sessionId: Long): Flow<SessionWithBlocks?> =
        dao.observeSessionWithBlocks(sessionId)

    suspend fun getSession(sessionId: Long): SessionWithBlocks? =
        dao.getSessionWithBlocks(sessionId)

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (dao.getDrillCount() == 0) {
                dao.insertDrills(SeedData.initialDrills())
            }
            if (dao.getSessionCount() == 0) {
                SeedData.initialSessions().forEach { bundle ->
                    dao.saveSessionWithBlocks(bundle.session, bundle.blocks, bundle.sequences)
                }
            }
            if (dao.getAnimationCount() == 0) {
                dao.insertAnimations(SeedData.initialAnimations())
            }
            seeded = true
        }
    }

    suspend fun saveSessionWithBlocks(
        session: TrainingSessionEntity,
        blocks: List<TrainingBlockEntity>,
        sequences: List<ActionSequenceEntity>? = null
    ): Long = dao.saveSessionWithBlocks(session, blocks, sequences)

    suspend fun deleteSession(sessionId: Long) = dao.deleteSessionById(sessionId)

    suspend fun setSessionCompleted(sessionId: Long, completed: Boolean) {
        val timestamp = if (completed) System.currentTimeMillis() else null
        dao.setSessionCompleted(sessionId, completed, timestamp)
    }

    suspend fun updatePostTrainingNotes(sessionId: Long, notes: String) =
        dao.updatePostTrainingNotes(sessionId, notes)

    suspend fun updateSessionDiagram(sessionId: Long, diagramJson: String) =
        dao.updateSessionDiagram(sessionId, diagramJson)

    suspend fun updateBlockDone(blockId: Long, isDone: Boolean) =
        dao.updateBlockDone(blockId, isDone)

    suspend fun updateBlockDiagram(blockId: Long, diagramJson: String) =
        dao.updateBlockDiagram(blockId, diagramJson)

    // Action Sequences
    suspend fun saveActionSequence(sequence: ActionSequenceEntity): Long =
        if (sequence.id == 0L) {
            dao.insertActionSequence(sequence)
        } else {
            dao.updateActionSequence(sequence)
            sequence.id
        }

    suspend fun deleteActionSequence(sequenceId: Long) =
        dao.deleteActionSequenceById(sequenceId)

    suspend fun addDrillToSession(drill: DrillEntity, sessionId: Long) {
        val nextIndex = dao.getMaxBlockOrderIndex(sessionId) + 1
        dao.insertBlock(
            TrainingBlockEntity(
                sessionId = sessionId,
                orderIndex = nextIndex,
                phase = drill.suggestedPhase,
                name = drill.name,
                durationMinutes = drill.durationMinutes,
                objective = drill.objective,
                notes = drill.description,
                diagramJson = drill.diagramJson,
                isDone = false
            )
        )
    }

    suspend fun duplicateSessionToAgenda(sessionId: Long): Long? {
        val existing = dao.getSessionWithBlocks(sessionId) ?: return null
        val copiedSession = existing.session.copy(
            id = 0L,
            title = "${existing.session.title} (Copia)",
            dateEpochMillis = System.currentTimeMillis() + 86_400_000L,
            isCompleted = false,
            postTrainingNotes = "",
            completedAtMillis = null,
            createdAtMillis = System.currentTimeMillis()
        )
        val copiedBlocks = existing.orderedBlocks.map { block ->
            block.copy(id = 0L, sessionId = 0L, isDone = false)
        }
        val copiedSequences = existing.orderedSequences.map { seq ->
            seq.copy(id = 0L, sessionId = 0L, createdAtMillis = System.currentTimeMillis())
        }
        return dao.saveSessionWithBlocks(copiedSession, copiedBlocks, copiedSequences)
    }

    suspend fun saveDrill(drill: DrillEntity): Long =
        if (drill.id == 0L) dao.insertDrill(drill) else {
            dao.updateDrill(drill)
            drill.id
        }

    suspend fun deleteDrill(drill: DrillEntity) = dao.deleteDrill(drill)

    suspend fun updateDrillDiagram(drillId: Long, diagramJson: String) =
        dao.updateDrillDiagram(drillId, diagramJson)

    suspend fun saveStandaloneDiagram(title: String, subtitle: String, diagramJson: String): Long =
        dao.insertSavedDiagram(
            SavedDiagramEntity(
                title = title,
                subtitle = subtitle,
                diagramJson = diagramJson,
                updatedAtMillis = System.currentTimeMillis()
            )
        )

    suspend fun deleteSavedDiagram(diagramId: Long) = dao.deleteSavedDiagramById(diagramId)

    suspend fun saveAnimation(animation: TacticalAnimationEntity): Long =
        dao.insertAnimation(animation)

    suspend fun deleteAnimation(animationId: Long) =
        dao.deleteAnimationById(animationId)
}
