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
)

@Serializable
data class UserProfile(
    val name: String = "",
    val age: Int? = null,
    val bodyWeightKg: Double? = null,
    val heightCm: Int? = null,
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
)
