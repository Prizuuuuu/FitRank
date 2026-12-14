package com.fitrank.app.data

data class Tip(val category: String, val title: String, val text: String)

object Tips {
    val all = listOf(
        Tip("Progresión", "Sobrecarga progresiva", "Para seguir mejorando, sube poco a poco el peso, las repeticiones o las series. Si completas todas las reps de una serie con buena técnica, la próxima vez añade 1-2,5 kg."),
        Tip("Progresión", "Regla de las 2 reps", "Cuando puedas hacer 2 repeticiones más de las previstas en la última serie durante 2 sesiones seguidas, sube el peso."),
        Tip("Progresión", "Deja 1-3 reps en reserva", "No hace falta llegar al fallo en cada serie. Terminar con 1-3 repeticiones 'en el tanque' da casi el mismo estímulo con menos fatiga."),
        Tip("Técnica", "La técnica primero", "Un peso que no controlas no te hace más fuerte, te lesiona. Graba tus series de vez en cuando para revisar la técnica."),
        Tip("Técnica", "Controla la bajada", "La fase excéntrica (bajar el peso) en 2-3 segundos aumenta el estímulo muscular y reduce el riesgo de lesión."),
        Tip("Técnica", "Rango completo", "Entrenar con todo el recorrido del ejercicio, sobre todo en la posición de estiramiento, genera más músculo que las medias repeticiones."),
        Tip("Calentamiento", "Series de aproximación", "Antes del primer ejercicio pesado haz 2-3 series ligeras subiendo el peso: por ejemplo 50%×10, 70%×5, 85%×2."),
        Tip("Calentamiento", "5 minutos de movilidad", "Unos minutos de cardio suave y movilidad de las articulaciones que vas a usar preparan el cuerpo y mejoran el rendimiento."),
        Tip("Descanso", "Descansa entre series", "En ejercicios compuestos pesados, 2-3 minutos de descanso te permiten rendir más. En aislamientos bastan 60-90 segundos."),
        Tip("Descanso", "48 horas por músculo", "Un músculo necesita unas 48 horas para recuperarse. Por eso es buena idea trabajar cada grupo 2 veces por semana en días separados."),
        Tip("Descanso", "Duerme 7-9 horas", "El músculo crece mientras descansas. Dormir poco reduce la fuerza, la recuperación y aumenta el hambre."),
        Tip("Nutrición", "Proteína suficiente", "Apunta a 1,6-2,2 g de proteína por kg de peso corporal al día, repartida en 3-5 comidas."),
        Tip("Nutrición", "Hidrátate", "Perder un 2% de agua corporal ya reduce el rendimiento. Bebe agua a lo largo del día y durante el entrenamiento."),
        Tip("Nutrición", "Carbohidratos antes de entrenar", "Una comida con carbohidratos 1-3 horas antes te da energía para entrenar con intensidad."),
        Tip("Mentalidad", "La constancia gana", "Entrenar 3 días por semana durante un año vale mucho más que 6 días durante un mes. ¡Mantén tu racha!"),
        Tip("Mentalidad", "Apunta todo", "Lo que no se mide no se mejora. Registrar tus series te permite ver el progreso y saber cuándo subir peso."),
        Tip("Mentalidad", "Compárate contigo", "El único ranking que importa de verdad es el tuyo de la semana pasada."),
        Tip("Trucos", "Superseries para ahorrar tiempo", "Alterna dos ejercicios de músculos opuestos (p. ej. pecho y espalda) sin descanso entre ellos para acortar la sesión."),
        Tip("Trucos", "Conexión mente-músculo", "En los ejercicios de aislamiento, concentrarte en el músculo que trabaja aumenta su activación."),
        Tip("Trucos", "Descarga cada 6-8 semanas", "Una semana con la mitad de series ayuda a recuperarte y volver más fuerte."),
    )

    /** Consejo del día: cambia cada día, el mismo para todo el día. */
    fun ofTheDay(epochDay: Long): Tip = all[(epochDay % all.size).toInt()]
}
