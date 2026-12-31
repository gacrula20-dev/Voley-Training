package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CourtCyanSoft
import com.example.ui.theme.CourtGreen
import com.example.ui.theme.CourtLime
import com.example.ui.theme.CourtRoyalBlue
import com.example.ui.theme.CourtSky
import com.example.ui.theme.CourtTeal
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class BlockPhase(val displayName: String, val shortLabel: String, val accentColor: Color) {
    ENTRADA_EN_CALOR("Entrada en calor", "Calor", CourtLime),
    TECNICO("Técnico", "Técnico", CourtSky),
    TACTICO("Táctico", "Táctico", CourtRoyalBlue),
    JUEGO("Juego", "Juego", CourtGreen),
    VUELTA_A_LA_CALMA("Vuelta a la calma", "Calma", CourtTeal);

    companion object {
        fun fromKey(key: String): BlockPhase =
            entries.find { it.name == key } ?: TECNICO
    }
}

enum class Fundamental(val displayName: String, val accentColor: Color) {
    SAQUE("Saque", CourtLime),
    RECEPCION("Recepción", CourtSky),
    ARMADO("Armado", CourtCyanSoft),
    ATAQUE("Ataque", CourtRoyalBlue),
    BLOQUEO("Bloqueo", CourtTeal),
    DEFENSA("Defensa", CourtGreen);

    companion object {
        fun fromKey(key: String): Fundamental =
            entries.find { it.name == key } ?: SAQUE
    }
}

enum class SequenceActionType(val displayName: String, val accentColor: Color) {
    SAQUE("Saque", CourtLime),
    RECEPCION("Recepción", CourtSky),
    ARMADO("Armado", CourtCyanSoft),
    ATAQUE("Ataque", CourtRoyalBlue),
    BLOQUEO("Bloqueo", CourtTeal),
    DEFENSA("Defensa", CourtGreen),
    TRANSICION("Transición", CourtSky),
    COBERTURA("Cobertura", CourtGreen);

    companion object {
        fun fromKey(key: String): SequenceActionType =
            entries.find { it.name == key || it.displayName.equals(key, ignoreCase = true) } ?: TRANSICION
    }
}

val DefaultCategories = listOf(
    "Sub-14",
    "Sub-16",
    "Sub-18",
    "Sub-21",
    "Primera",
    "Mayores"
)

enum class CourtBoardType(
    val displayName: String,
    val shortLabel: String,
    val dimensionsLabel: String,
    val courtAspectRatio: Float,
    val previewAspectRatio: Float
) {
    FULL_COURT("Cancha completa", "Completa", "9×18 m", 9f / 18f, 0.66f),
    HALF_COURT("Media cancha", "Media", "9×9 m", 9f / 9f, 0.96f),
    NET_FRONT("Zona de red", "Red 3m", "9×6 m", 9f / 6f, 1.24f),
    HORIZONTAL_COURT("Horizontal", "Horizontal", "18×9 m", 18f / 9f, 1.48f),
    BLANK_BOARD("Pizarra libre", "Libre", "Grilla táctica", 1.15f, 1.05f);

    companion object {
        fun fromKey(key: String?): CourtBoardType =
            entries.find { it.name == key } ?: FULL_COURT
    }
}

enum class CourtItemType {
    TEAM_A,
    TEAM_B,
    BALL,
    CONE,
    TARGET_RING
}

@JsonClass(generateAdapter = true)
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class CourtItem(
    val id: String,
    val type: CourtItemType,
    val label: String = "",
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class CourtStroke(
    val id: String,
    val points: List<NormalizedPoint>,
    val colorHex: String = "#29C5F6",
    val isArrow: Boolean = true,
    val isDashed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TacticalDiagram(
    val items: List<CourtItem> = emptyList(),
    val strokes: List<CourtStroke> = emptyList(),
    val showZones: Boolean = true,
    val boardType: CourtBoardType = CourtBoardType.FULL_COURT
) {
    val isEmpty: Boolean
        get() = items.isEmpty() && strokes.isEmpty()
}

@JsonClass(generateAdapter = true)
data class ActionStep(
    val id: String,
    val actionType: String = SequenceActionType.TRANSICION.name,
    val title: String,
    val instruction: String = "",
    val diagramJson: String = ""
)

@JsonClass(generateAdapter = true)
data class AnimationKeyframe(
    val id: String,
    val label: String = "",
    val durationMs: Long = 1200L,
    val diagram: TacticalDiagram = TacticalDiagram(showZones = true)
)

object DiagramSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(TacticalDiagram::class.java)
    private val stepListType = Types.newParameterizedType(List::class.java, ActionStep::class.java)
    private val stepListAdapter = moshi.adapter<List<ActionStep>>(stepListType)
    private val keyframeListType = Types.newParameterizedType(List::class.java, AnimationKeyframe::class.java)
    private val keyframeListAdapter = moshi.adapter<List<AnimationKeyframe>>(keyframeListType)

    fun toJson(diagram: TacticalDiagram): String {
        if (diagram.isEmpty) return ""
        return runCatching { adapter.toJson(diagram) }.getOrDefault("")
    }

    fun fromJson(json: String?): TacticalDiagram {
        if (json.isNullOrBlank()) return TacticalDiagram()
        return runCatching { adapter.fromJson(json) ?: TacticalDiagram() }
            .getOrDefault(TacticalDiagram())
    }

    fun stepsToJson(steps: List<ActionStep>): String {
        if (steps.isEmpty()) return "[]"
        return runCatching { stepListAdapter.toJson(steps) }.getOrDefault("[]")
    }

    fun stepsFromJson(json: String?): List<ActionStep> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { stepListAdapter.fromJson(json) ?: emptyList() }
            .getOrDefault(emptyList())
    }

    fun keyframesToJson(frames: List<AnimationKeyframe>): String {
        if (frames.isEmpty()) return "[]"
        return runCatching { keyframeListAdapter.toJson(frames) }.getOrDefault("[]")
    }

    fun keyframesFromJson(json: String?): List<AnimationKeyframe> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { keyframeListAdapter.fromJson(json) ?: emptyList() }
            .getOrDefault(emptyList())
    }
}
