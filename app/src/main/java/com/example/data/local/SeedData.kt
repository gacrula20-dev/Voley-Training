package com.example.data.local

import com.example.data.model.ActionStep
import com.example.data.model.AnimationKeyframe
import com.example.data.model.BlockPhase
import com.example.data.model.CourtItem
import com.example.data.model.CourtItemType
import com.example.data.model.CourtStroke
import com.example.data.model.DiagramSerializer
import com.example.data.model.Fundamental
import com.example.data.model.NormalizedPoint
import com.example.data.model.SequenceActionType
import com.example.data.model.TacticalDiagram
import java.util.Calendar

data class SeedSessionBundle(
    val session: TrainingSessionEntity,
    val blocks: List<TrainingBlockEntity>,
    val sequences: List<ActionSequenceEntity>
)

object SeedData {

    private fun buildK1ReceptionDiagram(): String {
        val diagram = TacticalDiagram(
            items = listOf(
                CourtItem("a1", CourtItemType.TEAM_A, "A", 0.65f, 0.57f),
                CourtItem("a2", CourtItemType.TEAM_A, "L", 0.24f, 0.78f),
                CourtItem("a3", CourtItemType.TEAM_A, "P", 0.52f, 0.80f),
                CourtItem("a4", CourtItemType.TEAM_A, "P", 0.80f, 0.76f),
                CourtItem("a5", CourtItemType.TEAM_A, "C", 0.45f, 0.60f),
                CourtItem("a6", CourtItemType.TEAM_A, "O", 0.84f, 0.64f),
                CourtItem("b1", CourtItemType.TEAM_B, "1", 0.72f, 0.06f),
                CourtItem("ball1", CourtItemType.BALL, "", 0.68f, 0.11f),
                CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.65f, 0.55f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "s1",
                    points = listOf(
                        NormalizedPoint(0.68f, 0.12f),
                        NormalizedPoint(0.58f, 0.46f),
                        NormalizedPoint(0.52f, 0.77f)
                    ),
                    colorHex = "#84E13E",
                    isArrow = true,
                    isDashed = true
                ),
                CourtStroke(
                    id = "s2",
                    points = listOf(
                        NormalizedPoint(0.53f, 0.76f),
                        NormalizedPoint(0.60f, 0.64f),
                        NormalizedPoint(0.65f, 0.56f)
                    ),
                    colorHex = "#29C5F6",
                    isArrow = true,
                    isDashed = false
                ),
                CourtStroke(
                    id = "s3",
                    points = listOf(
                        NormalizedPoint(0.64f, 0.56f),
                        NormalizedPoint(0.36f, 0.54f),
                        NormalizedPoint(0.16f, 0.53f)
                    ),
                    colorHex = "#22E082",
                    isArrow = true,
                    isDashed = false
                )
            ),
            showZones = true
        )
        return DiagramSerializer.toJson(diagram)
    }

    private fun buildK1Step1Serve(): String = DiagramSerializer.toJson(
        TacticalDiagram(
            items = listOf(
                CourtItem("a1", CourtItemType.TEAM_A, "A", 0.68f, 0.60f),
                CourtItem("a2", CourtItemType.TEAM_A, "L", 0.24f, 0.78f),
                CourtItem("a3", CourtItemType.TEAM_A, "P", 0.52f, 0.80f),
                CourtItem("a4", CourtItemType.TEAM_A, "P", 0.80f, 0.76f),
                CourtItem("b1", CourtItemType.TEAM_B, "1", 0.72f, 0.06f),
                CourtItem("ball1", CourtItemType.BALL, "", 0.69f, 0.12f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "seq_s1",
                    points = listOf(
                        NormalizedPoint(0.69f, 0.13f),
                        NormalizedPoint(0.60f, 0.48f),
                        NormalizedPoint(0.52f, 0.78f)
                    ),
                    colorHex = "#84E13E",
                    isArrow = true,
                    isDashed = true
                )
            ),
            showZones = true
        )
    )

    private fun buildK1Step2Pass(): String = DiagramSerializer.toJson(
        TacticalDiagram(
            items = listOf(
                CourtItem("a1", CourtItemType.TEAM_A, "A", 0.65f, 0.56f),
                CourtItem("a2", CourtItemType.TEAM_A, "L", 0.24f, 0.76f),
                CourtItem("a3", CourtItemType.TEAM_A, "P", 0.52f, 0.78f),
                CourtItem("a4", CourtItemType.TEAM_A, "P", 0.80f, 0.74f),
                CourtItem("ball1", CourtItemType.BALL, "", 0.53f, 0.74f),
                CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.65f, 0.55f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "seq_s2",
                    points = listOf(
                        NormalizedPoint(0.54f, 0.74f),
                        NormalizedPoint(0.60f, 0.64f),
                        NormalizedPoint(0.65f, 0.56f)
                    ),
                    colorHex = "#29C5F6",
                    isArrow = true,
                    isDashed = false
                )
            ),
            showZones = true
        )
    )

    private fun buildK1Step3Attack(): String = DiagramSerializer.toJson(
        TacticalDiagram(
            items = listOf(
                CourtItem("a1", CourtItemType.TEAM_A, "A", 0.65f, 0.56f),
                CourtItem("a2", CourtItemType.TEAM_A, "L", 0.30f, 0.66f),
                CourtItem("a3", CourtItemType.TEAM_A, "P", 0.16f, 0.54f),
                CourtItem("a5", CourtItemType.TEAM_A, "C", 0.45f, 0.56f),
                CourtItem("b2", CourtItemType.TEAM_B, "2", 0.18f, 0.46f),
                CourtItem("ball1", CourtItemType.BALL, "", 0.18f, 0.52f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "seq_s3a",
                    points = listOf(
                        NormalizedPoint(0.64f, 0.56f),
                        NormalizedPoint(0.40f, 0.53f),
                        NormalizedPoint(0.18f, 0.53f)
                    ),
                    colorHex = "#29C5F6",
                    isArrow = true,
                    isDashed = false
                ),
                CourtStroke(
                    id = "seq_s3b",
                    points = listOf(
                        NormalizedPoint(0.18f, 0.51f),
                        NormalizedPoint(0.48f, 0.34f),
                        NormalizedPoint(0.76f, 0.20f)
                    ),
                    colorHex = "#22E082",
                    isArrow = true,
                    isDashed = false
                )
            ),
            showZones = true
        )
    )

    private fun buildServeTargetDiagram(): String {
        val diagram = TacticalDiagram(
            items = listOf(
                CourtItem("a1", CourtItemType.TEAM_A, "1", 0.28f, 0.94f),
                CourtItem("a2", CourtItemType.TEAM_A, "2", 0.72f, 0.94f),
                CourtItem("ball1", CourtItemType.BALL, "", 0.34f, 0.90f),
                CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.20f, 0.20f),
                CourtItem("ring2", CourtItemType.TARGET_RING, "", 0.78f, 0.28f),
                CourtItem("cone1", CourtItemType.CONE, "", 0.50f, 0.34f),
                CourtItem("cone2", CourtItemType.CONE, "", 0.22f, 0.36f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "sv1",
                    points = listOf(
                        NormalizedPoint(0.32f, 0.89f),
                        NormalizedPoint(0.25f, 0.50f),
                        NormalizedPoint(0.21f, 0.22f)
                    ),
                    colorHex = "#29C5F6",
                    isArrow = true,
                    isDashed = true
                ),
                CourtStroke(
                    id = "sv2",
                    points = listOf(
                        NormalizedPoint(0.72f, 0.90f),
                        NormalizedPoint(0.76f, 0.52f),
                        NormalizedPoint(0.78f, 0.30f)
                    ),
                    colorHex = "#22E082",
                    isArrow = true,
                    isDashed = true
                )
            ),
            showZones = true
        )
        return DiagramSerializer.toJson(diagram)
    }

    private fun buildDoubleBlockDefenseDiagram(): String {
        val diagram = TacticalDiagram(
            items = listOf(
                CourtItem("b1", CourtItemType.TEAM_B, "4", 0.84f, 0.45f),
                CourtItem("ball1", CourtItemType.BALL, "", 0.82f, 0.49f),
                CourtItem("a1", CourtItemType.TEAM_A, "C", 0.72f, 0.54f),
                CourtItem("a2", CourtItemType.TEAM_A, "O", 0.84f, 0.54f),
                CourtItem("a3", CourtItemType.TEAM_A, "P", 0.28f, 0.64f),
                CourtItem("a4", CourtItemType.TEAM_A, "L", 0.24f, 0.80f),
                CourtItem("a5", CourtItemType.TEAM_A, "6", 0.55f, 0.85f),
                CourtItem("a6", CourtItemType.TEAM_A, "A", 0.82f, 0.76f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "bk1",
                    points = listOf(
                        NormalizedPoint(0.82f, 0.48f),
                        NormalizedPoint(0.55f, 0.65f),
                        NormalizedPoint(0.28f, 0.79f)
                    ),
                    colorHex = "#29C5F6",
                    isArrow = true,
                    isDashed = false
                ),
                CourtStroke(
                    id = "bk2",
                    points = listOf(
                        NormalizedPoint(0.50f, 0.55f),
                        NormalizedPoint(0.70f, 0.55f)
                    ),
                    colorHex = "#22E082",
                    isArrow = true,
                    isDashed = true
                )
            ),
            showZones = true
        )
        return DiagramSerializer.toJson(diagram)
    }

    private fun buildSetterTransitionDiagram(): String {
        val diagram = TacticalDiagram(
            items = listOf(
                CourtItem("a1", CourtItemType.TEAM_A, "A", 0.78f, 0.78f),
                CourtItem("a2", CourtItemType.TEAM_A, "C", 0.48f, 0.57f),
                CourtItem("a3", CourtItemType.TEAM_A, "P", 0.16f, 0.64f),
                CourtItem("a4", CourtItemType.TEAM_A, "L", 0.34f, 0.82f),
                CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.66f, 0.55f),
                CourtItem("cone1", CourtItemType.CONE, "", 0.20f, 0.55f)
            ),
            strokes = listOf(
                CourtStroke(
                    id = "st1",
                    points = listOf(
                        NormalizedPoint(0.78f, 0.76f),
                        NormalizedPoint(0.72f, 0.64f),
                        NormalizedPoint(0.67f, 0.56f)
                    ),
                    colorHex = "#22E082",
                    isArrow = true,
                    isDashed = true
                ),
                CourtStroke(
                    id = "st2",
                    points = listOf(
                        NormalizedPoint(0.35f, 0.80f),
                        NormalizedPoint(0.52f, 0.66f),
                        NormalizedPoint(0.65f, 0.56f)
                    ),
                    colorHex = "#29C5F6",
                    isArrow = true,
                    isDashed = false
                )
            ),
            showZones = false
        )
        return DiagramSerializer.toJson(diagram)
    }

    fun initialDrills(): List<DrillEntity> {
        val k1Json = buildK1ReceptionDiagram()
        val serveJson = buildServeTargetDiagram()
        val blockDefJson = buildDoubleBlockDefenseDiagram()
        val setterJson = buildSetterTransitionDiagram()

        return listOf(
            DrillEntity(
                name = "Saque flotante a zonas objetivo",
                fundamental = Fundamental.SAQUE.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 15,
                objective = "Aumentar precisión del saque flotante entre zonas 1-6 y 5-6.",
                description = "Dos filas en línea de fondo sacan hacia aros ubicados en zonas 1 y 5. Objetivo: 8 de 10 saques tensos sin tocar la faja.",
                diagramJson = serveJson
            ),
            DrillEntity(
                name = "Saque bajo presión (Serie 3 seguidos)",
                fundamental = Fundamental.SAQUE.name,
                suggestedPhase = BlockPhase.TACTICO.name,
                durationMinutes = 12,
                objective = "Mantener rutina y eficacia de saque con fatiga acumulada.",
                description = "Cada jugador debe convertir 3 saques consecutivos hacia la zona indicada por el entrenador tras 15 segundos de desplazamiento lateral.",
                diagramJson = serveJson
            ),
            DrillEntity(
                name = "Recepción en W con transición K1",
                fundamental = Fundamental.RECEPCION.name,
                suggestedPhase = BlockPhase.TACTICO.name,
                durationMinutes = 20,
                objective = "Estabilizar recepción positiva (++) a zona 2-3 y habilitar 3 salidas de ataque.",
                description = "Saque real desde campo rival. Trío receptor (L + 2 puntas) dirige la pelota al armador en zona 2-3 para construir primer tiempo o punta.",
                diagramJson = k1Json
            ),
            DrillEntity(
                name = "Recepción corta y larga alternada",
                fundamental = Fundamental.RECEPCION.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 15,
                objective = "Ajustar postura baja y ángulo de plataforma ante saques cortos a 3m y profundos.",
                description = "Entrenador alterna lanzamientos y saques cortos cerca de la línea de 3 metros con pelotas tensas al fondo. Enfoque en primer paso explosivo.",
                diagramJson = k1Json
            ),
            DrillEntity(
                name = "Duelo 3 vs 3 de recepción y control",
                fundamental = Fundamental.RECEPCION.name,
                suggestedPhase = BlockPhase.ENTRADA_EN_CALOR.name,
                durationMinutes = 12,
                objective = "Activar comunicación vocal y lectura de trayectoria en espacio reducido.",
                description = "Juego cooperativo-competitivo con saque controlado: punto doble si la recepción llega limpia al aro del armador.",
                diagramJson = ""
            ),
            DrillEntity(
                name = "Penetración desde zona 1 y armado en suspensión",
                fundamental = Fundamental.ARMADO.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 18,
                objective = "Mejorar velocidad de llegada a red y salida equilibrada hacia zona 4 y zona 2.",
                description = "El armador parte desde zona 1, llega a la marca de 2-3 antes del contacto de recepción y arma alternando pelota alta a punta y rápida por centro.",
                diagramJson = setterJson
            ),
            DrillEntity(
                name = "Armado de espalda y corrección desde 3 metros",
                fundamental = Fundamental.ARMADO.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 15,
                objective = "Resolver pelotas separadas de la red manteniendo orientación corporal.",
                description = "Recepciones intencionalmente separadas a 3-4 metros; el armador identifica el perfil del atacante opuesto y ejecuta armado tenso hacia atrás.",
                diagramJson = setterJson
            ),
            DrillEntity(
                name = "Carrera de ataque y golpe sobre bloqueo simple",
                fundamental = Fundamental.ATAQUE.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 20,
                objective = "Coordinar los últimos 3 pasos, brazo alto y selección diagonal/paralela.",
                description = "Armado continuo hacia zona 4 y zona 2 frente a un bloqueador que cierra diagonal o línea al último segundo para forzar lectura visual.",
                diagramJson = k1Json
            ),
            DrillEntity(
                name = "Primer tiempo rápido por centro + cobertura",
                fundamental = Fundamental.ATAQUE.name,
                suggestedPhase = BlockPhase.TACTICO.name,
                durationMinutes = 18,
                objective = "Sincronizar despegue del central con el toque del armador y cubrir el rebote.",
                description = "Ataque rápido por zona 3 (bola A y B) con extremos y líbero cerrando arco de cobertura a 2 metros del atacante.",
                diagramJson = setterJson
            ),
            DrillEntity(
                name = "Oleada de ataque y contraataque (K2)",
                fundamental = Fundamental.ATAQUE.name,
                suggestedPhase = BlockPhase.JUEGO.name,
                durationMinutes = 20,
                objective = "Acelerar la salida de transición defensa-ataque sin perder altura de golpe.",
                description = "Tras defender una pelota libre o ataque controlado, los atacantes retroceden rápido detrás de 3m y ejecutan carrera completa.",
                diagramJson = blockDefJson
            ),
            DrillEntity(
                name = "Desplazamiento cruzado y cierre de bloqueo doble",
                fundamental = Fundamental.BLOQUEO.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 15,
                objective = "Eliminar huecos entre central y extremo con penetración firme de manos.",
                description = "El central lee la dirección del armador rival, realiza paso cruzado explosivo y junta plano de manos con el bloqueador de esquina.",
                diagramJson = blockDefJson
            ),
            DrillEntity(
                name = "Lectura de bloqueo 3 opciones (Read Blocking)",
                fundamental = Fundamental.BLOQUEO.name,
                suggestedPhase = BlockPhase.TACTICO.name,
                durationMinutes = 18,
                objective = "Retardar el salto hasta leer el hombro del atacante y canalizar la defensa.",
                description = "Tres atacantes en campo contrario; la línea de bloqueo trabaja lectura de pase-armador-atacante evitando saltar en falso al primer tiempo.",
                diagramJson = blockDefJson
            ),
            DrillEntity(
                name = "Sistema defensivo 3-1-2 ante ataque por punta",
                fundamental = Fundamental.DEFENSA.name,
                suggestedPhase = BlockPhase.TACTICO.name,
                durationMinutes = 20,
                objective = "Ajustar posición del líbero en diagonal media y zona 6 cubriendo fondo.",
                description = "Bloqueo doble cierra diagonal larga; defensa en perímetro se planta en split-step al momento del contacto atacante.",
                diagramJson = blockDefJson
            ),
            DrillEntity(
                name = "Defensa de emergencia y rodamiento controlado",
                fundamental = Fundamental.DEFENSA.name,
                suggestedPhase = BlockPhase.TECNICO.name,
                durationMinutes = 15,
                objective = "Ampliar rango defensivo en pelotas tocadas en red y caídas bajas.",
                description = "Series cortas de 6 pelotas consecutivas (finta corta, remate fuerte y pelota desviada) priorizando elevar el balón al centro de la cancha.",
                diagramJson = ""
            )
        )
    }

    fun initialSessions(): List<SeedSessionBundle> {
        val now = Calendar.getInstance()
        val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
        val inThreeDays = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 3) }.timeInMillis
        val twoDaysAgo = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }.timeInMillis

        val k1Json = buildK1ReceptionDiagram()
        val serveJson = buildServeTargetDiagram()
        val blockDefJson = buildDoubleBlockDefenseDiagram()

        val upcoming1 = TrainingSessionEntity(
            title = "Rotación K1 y Saque Flotante",
            category = "Sub-16",
            dateEpochMillis = tomorrow,
            timeLabel = "18:30",
            mainFocus = "Recepción en W y eficacia en salida por puntas",
            generalNotes = "Traer 16 pelotas, 6 conos y 3 aros objetivo. Priorizar intensidad en transiciones.",
            sessionDiagramJson = k1Json,
            isCompleted = false
        )
        val upcoming1Blocks = listOf(
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 0,
                phase = BlockPhase.ENTRADA_EN_CALOR.name,
                name = "Movilidad articular y control en parejas",
                durationMinutes = 15,
                objective = "Elevar temperatura corporal y activar toque de dedos/antebrazos.",
                notes = "Incluir desplazamientos defensivos laterales cada 2 minutos."
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 1,
                phase = BlockPhase.TECNICO.name,
                name = "Saque flotante a zonas objetivo",
                durationMinutes = 15,
                objective = "Lograr 75% de precisión hacia zonas 1 y 5 sin perder tensión.",
                notes = "Marcar zonas con aros y conos en línea de 3m.",
                diagramJson = serveJson
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 2,
                phase = BlockPhase.TACTICO.name,
                name = "Recepción en W con transición K1",
                durationMinutes = 25,
                objective = "Conectar recepción positiva con ataque rápido por zona 4 y 3.",
                notes = "Rotar cada 5 puntos ganados por el equipo receptor.",
                diagramJson = k1Json
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 3,
                phase = BlockPhase.JUEGO.name,
                name = "Set condicionado 6 vs 6 (K1 vale doble)",
                durationMinutes = 25,
                objective = "Transferir disciplina de recepción a situación real de partido.",
                notes = "Sets a 15 puntos; tiempo muerto táctico al punto 8."
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 4,
                phase = BlockPhase.VUELTA_A_LA_CALMA.name,
                name = "Elongación de hombros, cadera y feedback",
                durationMinutes = 10,
                objective = "Descarga muscular y cierre grupal con 2 claves del día.",
                notes = "Foco en manguito rotador y gemelos."
            )
        )
        val upcoming1Sequences = listOf(
            ActionSequenceEntity(
                sessionId = 0L,
                title = "Secuencia K1: Recepción y salida por Punta 4",
                description = "Encadenamiento de 3 acciones desde saque flotante rival hasta ataque diagonal con cobertura.",
                stepsJson = DiagramSerializer.stepsToJson(
                    listOf(
                        ActionStep(
                            id = "k1_1",
                            actionType = SequenceActionType.SAQUE.name,
                            title = "Saque flotante rival a zona 6",
                            instruction = "Receptores en W anticipan trayectoria; líbero y punta comunican zona de conflicto.",
                            diagramJson = buildK1Step1Serve()
                        ),
                        ActionStep(
                            id = "k1_2",
                            actionType = SequenceActionType.RECEPCION.name,
                            title = "Recepción positiva al armador (zona 2-3)",
                            instruction = "Plataforma firme dirigida al aro objetivo; central prepara despegue de primer tiempo.",
                            diagramJson = buildK1Step2Pass()
                        ),
                        ActionStep(
                            id = "k1_3",
                            actionType = SequenceActionType.ATAQUE.name,
                            title = "Armado tenso a 4 y ataque diagonal + cobertura",
                            instruction = "Punta ataca alto sobre bloqueo simple mientras líbero cierra cobertura a 2 metros.",
                            diagramJson = buildK1Step3Attack()
                        )
                    )
                )
            )
        )

        val upcoming2 = TrainingSessionEntity(
            title = "Bloqueo Doble y Sistema Defensivo K2",
            category = "Primera",
            dateEpochMillis = inThreeDays,
            timeLabel = "20:00",
            mainFocus = "Cierre de bloqueo en extremos y defensa 3-1-2",
            generalNotes = "Sesión previa al partido del sábado. Enfatizar comunicación central-extremo.",
            sessionDiagramJson = blockDefJson,
            isCompleted = false
        )
        val upcoming2Blocks = listOf(
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 0,
                phase = BlockPhase.ENTRADA_EN_CALOR.name,
                name = "Activación pliométrica y juego reducido 3v3",
                durationMinutes = 15,
                objective = "Preparar saltabilidad reactiva y velocidad de lectura.",
                notes = "Saltos cortos al bloqueo con aterrizaje suave."
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 1,
                phase = BlockPhase.TECNICO.name,
                name = "Desplazamiento cruzado y cierre de manos",
                durationMinutes = 20,
                objective = "Reducir brechas entre central y punta/opuesto.",
                notes = "Trabajo con pelota lanzada y luego armado real.",
                diagramJson = blockDefJson
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 2,
                phase = BlockPhase.TACTICO.name,
                name = "Defensa 3-1-2 y contraataque rápido",
                durationMinutes = 25,
                objective = "Convertir defensas de diagonal larga en contraataque organizado.",
                notes = "Líbero lidera ajuste de perímetro.",
                diagramJson = blockDefJson
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 3,
                phase = BlockPhase.JUEGO.name,
                name = "Juego 6 vs 6 con bonus por bloqueo punto",
                durationMinutes = 25,
                objective = "Sostener agresividad en red bajo presión de marcador.",
                notes = "2 puntos por bloqueo directo o contraataque tras toque."
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 4,
                phase = BlockPhase.VUELTA_A_LA_CALMA.name,
                name = "Movilidad lumbar y revisión táctica",
                durationMinutes = 10,
                objective = "Recuperación y repaso de rotaciones iniciales.",
                notes = ""
            )
        )
        val upcoming2Sequences = listOf(
            ActionSequenceEntity(
                sessionId = 0L,
                title = "Secuencia K2: Bloqueo doble → Defensa → Contraataque",
                description = "Coordinación defensiva frente a ataque rival por zona 4.",
                stepsJson = DiagramSerializer.stepsToJson(
                    listOf(
                        ActionStep(
                            id = "k2_1",
                            actionType = SequenceActionType.BLOQUEO.name,
                            title = "Cierre de bloqueo doble en zona 2",
                            instruction = "Central llega con paso cruzado y cierra paralelo junto al opuesto.",
                            diagramJson = blockDefJson
                        ),
                        ActionStep(
                            id = "k2_2",
                            actionType = SequenceActionType.DEFENSA.name,
                            title = "Defensa del líbero en diagonal media",
                            instruction = "Split-step en el impacto rival y control alto al centro de la línea de 3m.",
                            diagramJson = ""
                        ),
                        ActionStep(
                            id = "k2_3",
                            actionType = SequenceActionType.TRANSICION.name,
                            title = "Salida rápida de atacantes y contraataque",
                            instruction = "Punta y opuesto retroceden detrás de 3m para atacar en velocidad.",
                            diagramJson = ""
                        )
                    )
                )
            )
        )

        val completed1 = TrainingSessionEntity(
            title = "Velocidad de Armado y Ataque Rápido",
            category = "Sub-18",
            dateEpochMillis = twoDaysAgo,
            timeLabel = "19:00",
            mainFocus = "Timing armador-central y cobertura ofensiva",
            generalNotes = "Énfasis en salidas desde zona 1 sin bajar la cadera.",
            sessionDiagramJson = buildSetterTransitionDiagram(),
            isCompleted = true,
            postTrainingNotes = "Muy buena respuesta de las centrales en bola A. Falta mejorar la cobertura del opuesto cuando atacamos por zona 4; retomarlo el jueves.",
            completedAtMillis = twoDaysAgo
        )
        val completed1Blocks = listOf(
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 0,
                phase = BlockPhase.ENTRADA_EN_CALOR.name,
                name = "Entrada en calor dinámica con balón",
                durationMinutes = 15,
                objective = "Activar muñecas, tobillos y precisión de pase.",
                isDone = true
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 1,
                phase = BlockPhase.TECNICO.name,
                name = "Penetración desde zona 1 y armado en suspensión",
                durationMinutes = 20,
                objective = "Llegar estable antes del primer toque de recepción.",
                diagramJson = buildSetterTransitionDiagram(),
                isDone = true
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 2,
                phase = BlockPhase.TACTICO.name,
                name = "Primer tiempo rápido por centro + cobertura",
                durationMinutes = 25,
                objective = "Mantener arco de cobertura activo en cada ataque.",
                isDone = true
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 3,
                phase = BlockPhase.JUEGO.name,
                name = "Partido controlado 6 vs 6",
                durationMinutes = 20,
                objective = "Aplicar combinaciones ofensivas en rotación real.",
                isDone = true
            ),
            TrainingBlockEntity(
                sessionId = 0L,
                orderIndex = 4,
                phase = BlockPhase.VUELTA_A_LA_CALMA.name,
                name = "Estiramiento y charla post-práctica",
                durationMinutes = 10,
                objective = "Vuelta a la calma y autoevaluación de intensidad.",
                isDone = false
            )
        )

        return listOf(
            SeedSessionBundle(upcoming1, upcoming1Blocks, upcoming1Sequences),
            SeedSessionBundle(upcoming2, upcoming2Blocks, upcoming2Sequences),
            SeedSessionBundle(completed1, completed1Blocks, emptyList())
        )
    }

    fun initialAnimations(): List<TacticalAnimationEntity> {
        val k1Frames = listOf(
            AnimationKeyframe(
                id = "anim_k1_f1",
                label = "Saque flotante rival",
                durationMs = 1300L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("a1", CourtItemType.TEAM_A, "A", 0.72f, 0.62f),
                        CourtItem("a2", CourtItemType.TEAM_A, "L", 0.24f, 0.79f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.52f, 0.81f),
                        CourtItem("a4", CourtItemType.TEAM_A, "P", 0.80f, 0.77f),
                        CourtItem("a5", CourtItemType.TEAM_A, "C", 0.46f, 0.60f),
                        CourtItem("a6", CourtItemType.TEAM_A, "O", 0.84f, 0.64f),
                        CourtItem("b1", CourtItemType.TEAM_B, "1", 0.74f, 0.06f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.50f, 0.45f),
                        CourtItem("b3", CourtItemType.TEAM_B, "O", 0.20f, 0.45f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.71f, 0.11f),
                        CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.65f, 0.56f)
                    ),
                    strokes = emptyList(),
                    showZones = true
                )
            ),
            AnimationKeyframe(
                id = "anim_k1_f2",
                label = "Recepción en W hacia el armador",
                durationMs = 1300L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("a1", CourtItemType.TEAM_A, "A", 0.65f, 0.56f),
                        CourtItem("a2", CourtItemType.TEAM_A, "L", 0.26f, 0.76f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.52f, 0.77f),
                        CourtItem("a4", CourtItemType.TEAM_A, "P", 0.78f, 0.74f),
                        CourtItem("a5", CourtItemType.TEAM_A, "C", 0.45f, 0.65f),
                        CourtItem("a6", CourtItemType.TEAM_A, "O", 0.85f, 0.66f),
                        CourtItem("b1", CourtItemType.TEAM_B, "1", 0.76f, 0.22f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.48f, 0.45f),
                        CourtItem("b3", CourtItemType.TEAM_B, "O", 0.20f, 0.45f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.52f, 0.74f),
                        CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.65f, 0.56f)
                    ),
                    strokes = emptyList(),
                    showZones = true
                )
            ),
            AnimationKeyframe(
                id = "anim_k1_f3",
                label = "Armado rápido a Punta 4",
                durationMs = 1200L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("a1", CourtItemType.TEAM_A, "A", 0.65f, 0.55f),
                        CourtItem("a2", CourtItemType.TEAM_A, "L", 0.28f, 0.68f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.16f, 0.63f),
                        CourtItem("a4", CourtItemType.TEAM_A, "P", 0.62f, 0.75f),
                        CourtItem("a5", CourtItemType.TEAM_A, "C", 0.46f, 0.54f),
                        CourtItem("a6", CourtItemType.TEAM_A, "O", 0.86f, 0.58f),
                        CourtItem("b1", CourtItemType.TEAM_B, "1", 0.76f, 0.24f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.44f, 0.45f),
                        CourtItem("b3", CourtItemType.TEAM_B, "O", 0.18f, 0.45f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.64f, 0.55f),
                        CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.65f, 0.56f)
                    ),
                    strokes = emptyList(),
                    showZones = true
                )
            ),
            AnimationKeyframe(
                id = "anim_k1_f4",
                label = "Ataque diagonal + cobertura",
                durationMs = 1400L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("a1", CourtItemType.TEAM_A, "A", 0.58f, 0.60f),
                        CourtItem("a2", CourtItemType.TEAM_A, "L", 0.22f, 0.62f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.16f, 0.53f),
                        CourtItem("a4", CourtItemType.TEAM_A, "P", 0.42f, 0.68f),
                        CourtItem("a5", CourtItemType.TEAM_A, "C", 0.42f, 0.55f),
                        CourtItem("a6", CourtItemType.TEAM_A, "O", 0.78f, 0.64f),
                        CourtItem("b1", CourtItemType.TEAM_B, "1", 0.78f, 0.22f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.26f, 0.45f),
                        CourtItem("b3", CourtItemType.TEAM_B, "O", 0.16f, 0.45f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.78f, 0.20f),
                        CourtItem("ring1", CourtItemType.TARGET_RING, "", 0.65f, 0.56f)
                    ),
                    strokes = listOf(
                        CourtStroke(
                            id = "anim_k1_s4",
                            points = listOf(
                                NormalizedPoint(0.18f, 0.52f),
                                NormalizedPoint(0.48f, 0.36f),
                                NormalizedPoint(0.76f, 0.21f)
                            ),
                            colorHex = "#22E082",
                            isArrow = true,
                            isDashed = false
                        )
                    ),
                    showZones = true
                )
            )
        )

        val k2Frames = listOf(
            AnimationKeyframe(
                id = "anim_k2_f1",
                label = "Cierre de bloqueo doble en 2",
                durationMs = 1400L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("b1", CourtItemType.TEAM_B, "4", 0.84f, 0.46f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.50f, 0.44f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.82f, 0.49f),
                        CourtItem("a1", CourtItemType.TEAM_A, "C", 0.72f, 0.54f),
                        CourtItem("a2", CourtItemType.TEAM_A, "O", 0.84f, 0.54f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.28f, 0.64f),
                        CourtItem("a4", CourtItemType.TEAM_A, "L", 0.24f, 0.80f),
                        CourtItem("a5", CourtItemType.TEAM_A, "6", 0.55f, 0.85f),
                        CourtItem("a6", CourtItemType.TEAM_A, "A", 0.82f, 0.75f),
                        CourtItem("cone1", CourtItemType.CONE, "", 0.66f, 0.56f)
                    ),
                    strokes = emptyList(),
                    showZones = true
                )
            ),
            AnimationKeyframe(
                id = "anim_k2_f2",
                label = "Defensa del líbero y transición",
                durationMs = 1300L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("b1", CourtItemType.TEAM_B, "4", 0.82f, 0.42f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.48f, 0.45f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.27f, 0.77f),
                        CourtItem("a1", CourtItemType.TEAM_A, "C", 0.50f, 0.62f),
                        CourtItem("a2", CourtItemType.TEAM_A, "O", 0.86f, 0.67f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.16f, 0.68f),
                        CourtItem("a4", CourtItemType.TEAM_A, "L", 0.26f, 0.79f),
                        CourtItem("a5", CourtItemType.TEAM_A, "6", 0.52f, 0.80f),
                        CourtItem("a6", CourtItemType.TEAM_A, "A", 0.66f, 0.56f),
                        CourtItem("cone1", CourtItemType.CONE, "", 0.66f, 0.56f)
                    ),
                    strokes = emptyList(),
                    showZones = true
                )
            ),
            AnimationKeyframe(
                id = "anim_k2_f3",
                label = "Contraataque rápido por Opuesto",
                durationMs = 1400L,
                diagram = TacticalDiagram(
                    items = listOf(
                        CourtItem("b1", CourtItemType.TEAM_B, "4", 0.82f, 0.45f),
                        CourtItem("b2", CourtItemType.TEAM_B, "C", 0.66f, 0.45f),
                        CourtItem("ball1", CourtItemType.BALL, "", 0.22f, 0.21f),
                        CourtItem("a1", CourtItemType.TEAM_A, "C", 0.48f, 0.54f),
                        CourtItem("a2", CourtItemType.TEAM_A, "O", 0.85f, 0.53f),
                        CourtItem("a3", CourtItemType.TEAM_A, "P", 0.18f, 0.56f),
                        CourtItem("a4", CourtItemType.TEAM_A, "L", 0.58f, 0.70f),
                        CourtItem("a5", CourtItemType.TEAM_A, "6", 0.46f, 0.76f),
                        CourtItem("a6", CourtItemType.TEAM_A, "A", 0.66f, 0.56f),
                        CourtItem("cone1", CourtItemType.CONE, "", 0.66f, 0.56f)
                    ),
                    strokes = listOf(
                        CourtStroke(
                            id = "anim_k2_s3",
                            points = listOf(
                                NormalizedPoint(0.84f, 0.52f),
                                NormalizedPoint(0.52f, 0.36f),
                                NormalizedPoint(0.24f, 0.22f)
                            ),
                            colorHex = "#29C5F6",
                            isArrow = true,
                            isDashed = false
                        )
                    ),
                    showZones = true
                )
            )
        )

        return listOf(
            TacticalAnimationEntity(
                title = "Animación K1: Recepción W y ataque por 4",
                description = "Transición completa desde saque rival hasta remate diagonal con cobertura.",
                sessionId = null,
                framesJson = DiagramSerializer.keyframesToJson(k1Frames)
            ),
            TacticalAnimationEntity(
                title = "Animación K2: Bloqueo doble y contraataque",
                description = "Cierre en red, defensa del líbero y salida rápida por el opuesto.",
                sessionId = null,
                framesJson = DiagramSerializer.keyframesToJson(k2Frames)
            )
        )
    }
}
