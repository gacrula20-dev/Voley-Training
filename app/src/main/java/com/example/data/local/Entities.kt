package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.ActionStep
import com.example.data.model.DiagramSerializer

@Entity(tableName = "training_sessions")
data class TrainingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val dateEpochMillis: Long,
    val timeLabel: String = "19:00",
    val mainFocus: String,
    val generalNotes: String = "",
    val sessionDiagramJson: String = "",
    val isCompleted: Boolean = false,
    val postTrainingNotes: String = "",
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "training_blocks",
    foreignKeys = [
        ForeignKey(
            entity = TrainingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class TrainingBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val orderIndex: Int,
    val phase: String,
    val name: String,
    val durationMinutes: Int,
    val objective: String,
    val notes: String = "",
    val diagramJson: String = "",
    val isDone: Boolean = false
)

@Entity(
    tableName = "action_sequences",
    foreignKeys = [
        ForeignKey(
            entity = TrainingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class ActionSequenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val title: String,
    val description: String = "",
    val stepsJson: String = "[]",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun parsedSteps(): List<ActionStep> = DiagramSerializer.stepsFromJson(stepsJson)
}

@Entity(tableName = "drills")
data class DrillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val fundamental: String,
    val suggestedPhase: String,
    val durationMinutes: Int,
    val objective: String,
    val description: String,
    val diagramJson: String = "",
    val isCustom: Boolean = false
)

@Entity(tableName = "saved_diagrams")
data class SavedDiagramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subtitle: String = "",
    val diagramJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tactical_animations")
data class TacticalAnimationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val sessionId: Long? = null,
    val framesJson: String = "[]",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun parsedFrames(): List<com.example.data.model.AnimationKeyframe> =
        DiagramSerializer.keyframesFromJson(framesJson)
}

data class SessionWithBlocks(
    @Embedded val session: TrainingSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val blocks: List<TrainingBlockEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val sequences: List<ActionSequenceEntity> = emptyList()
) {
    val orderedBlocks: List<TrainingBlockEntity>
        get() = blocks.sortedBy { it.orderIndex }

    val orderedSequences: List<ActionSequenceEntity>
        get() = sequences.sortedBy { it.createdAtMillis }

    val totalDurationMinutes: Int
        get() = blocks.sumOf { it.durationMinutes }

    val diagramCount: Int
        get() = blocks.count { it.diagramJson.isNotBlank() } +
            (if (session.sessionDiagramJson.isNotBlank()) 1 else 0) +
            sequences.sumOf { seq -> seq.parsedSteps().count { it.diagramJson.isNotBlank() } }
}
