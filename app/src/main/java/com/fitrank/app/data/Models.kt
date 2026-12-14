package com.fitrank.app.data

import kotlinx.serialization.Serializable

/** Grupos musculares que el usuario puede elegir entrenar. */
@Serializable
enum class Muscle(val label: String, val emoji: String) {
    PECHO("Pecho", "🛡️"),
    ESPALDA("Espalda", "🦅"),
    HOMBROS("Hombros", "🏋️"),
    BICEPS("Bíceps", "💪"),
    TRICEPS("Tríceps", "🦾"),
    CUADRICEPS("Cuádriceps", "🦵"),
    ISQUIOS("Isquiotibiales", "🦿"),
    GLUTEOS("Glúteos", "🍑"),
    GEMELOS("Gemelos", "🦶"),
    ABDOMEN("Abdomen", "🧱"),
}

@Serializable
enum class Sex(val label: String) { HOMBRE("Hombre"), MUJER("Mujer"), OTRO("Prefiero no decirlo") }

/**
 * Problemas de salud: la app evita ejercicios de riesgo para cada uno y muestra recomendaciones.
 * No sustituye la valoración de un profesional sanitario.
 */
@Serializable
enum class HealthCondition(val label: String, val emoji: String, val advice: String, val avoid: Set<String> = emptySet()) {
    RODILLA(
        "Lesión o dolor de rodilla", "🦵",
        "Evita impactos y flexiones profundas con carga. Prioriza rangos sin dolor y fortalece glúteos y cuádriceps de forma controlada.",
        setOf("sentadilla", "zancadas", "zancadas_atras", "sentadilla_bulgara", "saltos_tobillo", "curl_nordico"),
    ),
    ESPALDA_BAJA(
        "Dolor lumbar o hernia", "⚡",
        "Evita cargar la columna con barra y las flexiones de tronco con peso. Mantén siempre la espalda neutra y refuerza el core con ejercicios isométricos.",
        setOf("peso_muerto", "peso_muerto_rumano", "remo_barra", "sentadilla", "press_militar", "rueda_abdominal", "crunch_polea", "superman"),
    ),
    HOMBRO(
        "Lesión de hombro", "🦴",
        "Evita empujar por encima de la cabeza y los ejercicios con el hombro en posición extrema. Usa poco peso y calienta con rotaciones.",
        setOf("press_militar", "fondos", "flexiones_pica", "flexiones_declinadas", "press_frances", "pullover_mancuerna", "fondos_silla"),
    ),
    MUNECA_CODO(
        "Lesión de muñeca o codo", "✋",
        "Evita apoyar todo el peso sobre las manos y los agarres que te molesten. Usa mancuernas con agarre neutro cuando puedas.",
        setOf("flexiones_diamante", "press_frances", "fondos", "fondos_silla", "rueda_abdominal", "curl_barra"),
    ),
    HIPERTENSION(
        "Hipertensión", "❤️",
        "No aguantes la respiración al hacer fuerza (exhala al empujar), evita llegar al fallo y descansa más entre series. Controla tu tensión con tu médico.",
        setOf("sentadilla_pared", "curl_toalla"),
    ),
    CORAZON(
        "Problema cardíaco", "💓",
        "Necesitas autorización médica antes de entrenar. Intensidad moderada, descansos largos y detén el ejercicio si notas dolor en el pecho, mareo o falta de aire.",
        setOf("peso_muerto", "sentadilla_pared", "curl_toalla", "mountain_climbers", "curl_nordico"),
    ),
    ASMA(
        "Asma", "🌬️",
        "Ten el inhalador a mano, calienta progresivamente y evita esfuerzos explosivos largos sin descanso.",
        setOf("mountain_climbers", "saltos_tobillo"),
    ),
    DIABETES(
        "Diabetes", "🩸",
        "Controla tu glucosa antes y después de entrenar y lleva algo de azúcar rápido. El entrenamiento de fuerza ayuda a mejorar el control de la glucosa.",
    ),
    EMBARAZO(
        "Embarazo o posparto reciente", "🤰",
        "Consulta con tu médico o matrona. Evita tumbarte boca arriba largo tiempo a partir del segundo trimestre, los ejercicios abdominales intensos y los impactos.",
        setOf("crunch", "crunch_polea", "rueda_abdominal", "elevacion_piernas", "elevacion_piernas_suelo", "peso_muerto", "sentadilla", "saltos_tobillo", "mountain_climbers", "press_banca"),
    ),
}

@Serializable
data class WeightEntry(
    val dateMillis: Long,
    val kg: Double,
    /** null = registrado en FitRank; si no, nombre de la app de la que se importó (vía Health Connect). */
    val source: String? = null,
)

@Serializable
enum class Goal(val label: String, val description: String, val reps: Int, val sets: Int, val restSec: Int, val playerClass: String) {
    FUERZA("Fuerza", "Pocas repeticiones, mucho peso", 5, 5, 150, "Guerrero"),
    HIPERTROFIA("Ganar músculo", "Rango medio de repeticiones", 10, 4, 90, "Coloso"),
    RESISTENCIA("Resistencia / definir", "Más repeticiones, descansos cortos", 15, 3, 45, "Explorador"),
}

/** Dónde entrena la persona: determina qué ejercicios se pueden usar. */
@Serializable
enum class TrainingPlace(val label: String, val description: String, val emoji: String) {
    GIMNASIO("Gimnasio", "Barras, máquinas, poleas y mancuernas", "🏋️"),
    CASA_MANCUERNAS("Casa con mancuernas", "Mancuernas y tu propio peso", "🏠"),
    CASA_SIN_EQUIPO("Casa sin equipo", "Solo tu peso corporal (y algún mueble)", "🤸");

    fun allows(ex: Exercise): Boolean = when (this) {
        GIMNASIO -> !ex.homeOnly
        CASA_MANCUERNAS -> (ex.equipment == Equipment.MANCUERNAS || ex.equipment == Equipment.PESO_CORPORAL) && !ex.needsApparatus
        CASA_SIN_EQUIPO -> ex.equipment == Equipment.PESO_CORPORAL && !ex.needsApparatus
    }
}

/** Una sesión de una división semanal: nombre y grupos musculares que trabaja. */
data class SplitDay(val name: String, val muscles: List<Muscle>)

/** Cómo se organiza la semana. */
@Serializable
enum class SplitType(val label: String, val description: String, val days: List<SplitDay>) {
    PERSONALIZADO(
        "Personalizado", "Eliges los músculos y la app los reparte ~2 veces por semana", emptyList(),
    ),
    PUSH_PULL_LEGS(
        "Push / Pull / Pierna", "Empuje, tirón y pierna", listOf(
            SplitDay("Push", listOf(Muscle.PECHO, Muscle.HOMBROS, Muscle.TRICEPS)),
            SplitDay("Pull", listOf(Muscle.ESPALDA, Muscle.BICEPS, Muscle.ABDOMEN)),
            SplitDay("Pierna", listOf(Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS, Muscle.GEMELOS)),
        ),
    ),
    SUPERIOR_BRAZOS_INFERIOR(
        "Superior / Brazos / Inferior", "Tren superior, brazos y tren inferior", listOf(
            SplitDay("Tren superior", listOf(Muscle.PECHO, Muscle.ESPALDA, Muscle.HOMBROS)),
            SplitDay("Brazos", listOf(Muscle.BICEPS, Muscle.TRICEPS, Muscle.ABDOMEN)),
            SplitDay("Tren inferior", listOf(Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS, Muscle.GEMELOS)),
        ),
    ),
    TORSO_PIERNA(
        "Torso / Pierna", "Alterna tren superior y tren inferior", listOf(
            SplitDay("Torso", listOf(Muscle.PECHO, Muscle.ESPALDA, Muscle.HOMBROS, Muscle.BICEPS, Muscle.TRICEPS)),
            SplitDay("Pierna", listOf(Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS, Muscle.GEMELOS, Muscle.ABDOMEN)),
        ),
    ),
    CUERPO_COMPLETO(
        "Cuerpo completo", "Todo el cuerpo en cada sesión", listOf(
            SplitDay("Cuerpo completo", listOf(Muscle.PECHO, Muscle.ESPALDA, Muscle.HOMBROS, Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.ABDOMEN)),
        ),
    ),
}

@Serializable
enum class Level(val label: String) { PRINCIPIANTE("Principiante"), INTERMEDIO("Intermedio"), AVANZADO("Avanzado") }

@Serializable
enum class Equipment(val label: String) {
    BARRA("Barra"), MANCUERNAS("Mancuernas"), MAQUINA("Máquina"), POLEA("Polea"), PESO_CORPORAL("Peso corporal")
}

/** Ejercicio del catálogo (no se guarda, vive en [ExerciseCatalog]). */
data class Exercise(
    val id: String,
    val name: String,
    val muscle: Muscle,
    val secondary: List<Muscle> = emptyList(),
    val equipment: Equipment,
    val level: Level,
    val howTo: String,
    val tips: List<String>,
    val compound: Boolean = false,
    /** Necesita barra de dominadas, paralelas u otro aparato que no suele haber en casa. */
    val needsApparatus: Boolean = false,
) {
    /** Ejercicios que se miden en segundos en lugar de repeticiones. */
    val isTimed: Boolean get() = id in TIMED_IDS

    /** Variante pensada para casa (mochila, silla, mesa...): no se propone en el gimnasio. */
    val homeOnly: Boolean get() = id in HOME_ONLY_IDS
}

private val HOME_ONLY_IDS = setOf(
    "press_suelo_mancuernas", "remo_invertido", "remo_mochila", "curl_mochila", "curl_toalla",
    "fondos_silla", "puente_isquios", "hip_thrust_una_pierna", "flexiones_cerradas_rodillas",
)

private val TIMED_IDS = setOf("plancha", "curl_toalla", "sentadilla_pared", "mountain_climbers", "plancha_lateral", "saltos_tobillo")

/** Los días se guardan como 1 = lunes … 7 = domingo (igual que java.time.DayOfWeek). */
val ES: java.util.Locale = java.util.Locale.forLanguageTag("es-ES")

val DAY_NAMES = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
val DAY_SHORT = listOf("L", "M", "X", "J", "V", "S", "D")
fun dayName(day: Int) = DAY_NAMES[(day - 1).coerceIn(0, 6)]

@Serializable
data class RoutineExercise(
    val exerciseId: String,
    val sets: Int,
    val reps: Int,
    val restSec: Int,
)

@Serializable
data class Routine(
    val id: String,
    val name: String,
    val days: Set<Int> = emptySet(),
    val exercises: List<RoutineExercise> = emptyList(),
)

@Serializable
data class SetLog(
    val exerciseId: String,
    val reps: Int,
    val weight: Double,
)

@Serializable
data class WorkoutLog(
    val id: String,
    val dateMillis: Long,
    val routineName: String,
    val durationSec: Int,
    val sets: List<SetLog>,
    val xpEarned: Int,
    val newRecords: List<String> = emptyList(),
    /** Ejercicios en los que se cumplió la sobrecarga sugerida. */
    val overloads: List<String> = emptyList(),
)

@Serializable
data class UserProfile(
    val name: String = "",
    val age: Int? = null,
    val bodyWeightKg: Double? = null,
    val heightCm: Int? = null,
    val sex: Sex? = null,
    val targetWeightKg: Double? = null,
    val health: Set<HealthCondition> = emptySet(),
    val healthNotes: String = "",
    val goal: Goal = Goal.HIPERTROFIA,
    val place: TrainingPlace = TrainingPlace.GIMNASIO,
    val split: SplitType = SplitType.PERSONALIZADO,
    val level: Level = Level.PRINCIPIANTE,
    val muscles: Set<Muscle> = emptySet(),
    val trainingDays: Set<Int> = emptySet(),
    val onboarded: Boolean = false,
)

@Serializable
data class AppData(
    val profile: UserProfile = UserProfile(),
    val routines: List<Routine> = emptyList(),
    val logs: List<WorkoutLog> = emptyList(),
    val xp: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    /** Objetivos de la misión diaria completados: fecha ISO (yyyy-MM-dd) -> ids. */
    val questChecks: Map<String, Set<String>> = emptyMap(),
    /** Días (yyyy-MM-dd) en los que se reclamó la recompensa de la misión diaria completa. */
    val questClaimed: Set<String> = emptySet(),
    val weightLog: List<WeightEntry> = emptyList(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val notifications: NotificationSettings = NotificationSettings(),
    val activeSession: WorkoutSession? = null,
    /** Desafíos semanales reclamados: "semana:id" (p. ej. "2026-W50:workouts"). */
    val claimedChallenges: Set<String> = emptySet(),
    /** Títulos ganados en eventos semanales. */
    val eventTitles: Set<String> = emptySet(),
    /** Título que se muestra junto al nombre (null = el del rango actual). */
    val activeTitle: String? = null,
    /** Última vez que se exportó una copia de seguridad (epoch ms). */
    val lastBackupMillis: Long? = null,
    val health: HealthSettings = HealthSettings(),
    val social: SocialSettings = SocialSettings(),
)

/** Ejercicios que se deben evitar por los problemas de salud indicados. */
val UserProfile.excludedExercises: Set<String> get() = health.flatMap { it.avoid }.toSet()

/** Con hipertensión o problemas cardíacos se alargan los descansos. */
val UserProfile.extraRestSec: Int get() =
    if (HealthCondition.HIPERTENSION in health || HealthCondition.CORAZON in health) 30 else 0
