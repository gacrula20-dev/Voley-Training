package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VoleyDao {

    @Transaction
    @Query("SELECT * FROM training_sessions WHERE isCompleted = 0 ORDER BY dateEpochMillis ASC, id DESC")
    fun observeUpcomingSessions(): Flow<List<SessionWithBlocks>>

    @Transaction
    @Query("SELECT * FROM training_sessions WHERE isCompleted = 1 ORDER BY COALESCE(completedAtMillis, dateEpochMillis) DESC")
    fun observeCompletedSessions(): Flow<List<SessionWithBlocks>>

    @Transaction
    @Query("SELECT * FROM training_sessions ORDER BY dateEpochMillis DESC")
    fun observeAllSessions(): Flow<List<SessionWithBlocks>>

    @Transaction
    @Query("SELECT * FROM training_sessions WHERE id = :sessionId")
    fun observeSessionWithBlocks(sessionId: Long): Flow<SessionWithBlocks?>

    @Transaction
    @Query("SELECT * FROM training_sessions WHERE id = :sessionId")
    suspend fun getSessionWithBlocks(sessionId: Long): SessionWithBlocks?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TrainingSessionEntity): Long

    @Update
    suspend fun updateSession(session: TrainingSessionEntity)

    @Query("DELETE FROM training_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("UPDATE training_sessions SET isCompleted = :completed, completedAtMillis = :completedAt WHERE id = :sessionId")
    suspend fun setSessionCompleted(sessionId: Long, completed: Boolean, completedAt: Long?)

    @Query("UPDATE training_sessions SET postTrainingNotes = :notes WHERE id = :sessionId")
    suspend fun updatePostTrainingNotes(sessionId: Long, notes: String)

    @Query("UPDATE training_sessions SET sessionDiagramJson = :diagramJson WHERE id = :sessionId")
    suspend fun updateSessionDiagram(sessionId: Long, diagramJson: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: TrainingBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlocks(blocks: List<TrainingBlockEntity>)

    @Query("DELETE FROM training_blocks WHERE sessionId = :sessionId")
    suspend fun deleteBlocksForSession(sessionId: Long)

    @Query("UPDATE training_blocks SET isDone = :isDone WHERE id = :blockId")
    suspend fun updateBlockDone(blockId: Long, isDone: Boolean)

    @Query("UPDATE training_blocks SET diagramJson = :diagramJson WHERE id = :blockId")
    suspend fun updateBlockDiagram(blockId: Long, diagramJson: String)

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM training_blocks WHERE sessionId = :sessionId")
    suspend fun getMaxBlockOrderIndex(sessionId: Long): Int

    // Action Sequences inside a Session
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionSequence(sequence: ActionSequenceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionSequences(sequences: List<ActionSequenceEntity>)

    @Update
    suspend fun updateActionSequence(sequence: ActionSequenceEntity)

    @Query("DELETE FROM action_sequences WHERE id = :sequenceId")
    suspend fun deleteActionSequenceById(sequenceId: Long)

    @Query("DELETE FROM action_sequences WHERE sessionId = :sessionId")
    suspend fun deleteActionSequencesForSession(sessionId: Long)

    @Transaction
    suspend fun saveSessionWithBlocks(
        session: TrainingSessionEntity,
        blocks: List<TrainingBlockEntity>,
        sequences: List<ActionSequenceEntity>? = null
    ): Long {
        val savedSessionId = if (session.id == 0L) {
            insertSession(session)
        } else {
            updateSession(session)
            deleteBlocksForSession(session.id)
            session.id
        }
        val normalizedBlocks = blocks.mapIndexed { index, block ->
            block.copy(id = 0L, sessionId = savedSessionId, orderIndex = index)
        }
        if (normalizedBlocks.isNotEmpty()) {
            insertBlocks(normalizedBlocks)
        }
        if (sequences != null) {
            deleteActionSequencesForSession(savedSessionId)
            val normalizedSequences = sequences.map { seq ->
                seq.copy(id = 0L, sessionId = savedSessionId)
            }
            if (normalizedSequences.isNotEmpty()) {
                insertActionSequences(normalizedSequences)
            }
        }
        return savedSessionId
    }

    // Drills
    @Query("SELECT * FROM drills ORDER BY isCustom DESC, fundamental ASC, name ASC")
    fun observeAllDrills(): Flow<List<DrillEntity>>

    @Query("SELECT COUNT(*) FROM drills")
    suspend fun getDrillCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrill(drill: DrillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrills(drills: List<DrillEntity>)

    @Update
    suspend fun updateDrill(drill: DrillEntity)

    @Delete
    suspend fun deleteDrill(drill: DrillEntity)

    @Query("UPDATE drills SET diagramJson = :diagramJson WHERE id = :drillId")
    suspend fun updateDrillDiagram(drillId: Long, diagramJson: String)

    // Saved standalone tactical diagrams
    @Query("SELECT * FROM saved_diagrams ORDER BY updatedAtMillis DESC")
    fun observeSavedDiagrams(): Flow<List<SavedDiagramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedDiagram(diagram: SavedDiagramEntity): Long

    @Query("DELETE FROM saved_diagrams WHERE id = :diagramId")
    suspend fun deleteSavedDiagramById(diagramId: Long)

    // Saved tactical animations
    @Query("SELECT * FROM tactical_animations ORDER BY updatedAtMillis DESC")
    fun observeAllAnimations(): Flow<List<TacticalAnimationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnimation(animation: TacticalAnimationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnimations(animations: List<TacticalAnimationEntity>)

    @Query("DELETE FROM tactical_animations WHERE id = :animationId")
    suspend fun deleteAnimationById(animationId: Long)

    @Query("SELECT COUNT(*) FROM tactical_animations")
    suspend fun getAnimationCount(): Int

    @Query("SELECT COUNT(*) FROM training_sessions")
    suspend fun getSessionCount(): Int
}
