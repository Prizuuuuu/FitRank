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
)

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
