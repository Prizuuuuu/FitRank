package com.fitrank.app.data

import com.fitrank.app.data.Equipment.*
import com.fitrank.app.data.Level.*
import com.fitrank.app.data.Muscle.*

object ExerciseCatalog {

    val all: List<Exercise> = listOf(
        // ---------- PECHO ----------
        Exercise(
            "press_banca", "Press de banca", PECHO, listOf(TRICEPS, HOMBROS), BARRA, INTERMEDIO,
            "Túmbate con los ojos bajo la barra, agarre algo más ancho que los hombros. Baja controlado hasta rozar el pecho y empuja hacia arriba.",
            listOf("Junta las escápulas y mantén un ligero arco lumbar.", "Los pies firmes en el suelo: empuja con las piernas.", "Codos a unos 45º del torso, no abiertos a 90º."),
            compound = true,
        ),
        Exercise(
            "press_inclinado_mancuernas", "Press inclinado con mancuernas", PECHO, listOf(HOMBROS, TRICEPS), MANCUERNAS, PRINCIPIANTE,
            "Banco a 30º. Empuja las mancuernas hacia arriba juntándolas ligeramente arriba y baja hasta notar estiramiento en el pecho.",
            listOf("Una inclinación de 30º enfatiza el pectoral superior sin cargar demasiado el hombro.", "Controla la bajada en 2-3 segundos."),
            compound = true,
        ),
        Exercise(
            "flexiones", "Flexiones", PECHO, listOf(TRICEPS, HOMBROS, ABDOMEN), PESO_CORPORAL, PRINCIPIANTE,
            "Manos algo más anchas que los hombros, cuerpo recto de cabeza a talones. Baja hasta casi tocar el suelo y sube.",
            listOf("Aprieta glúteos y abdomen para no hundir la cadera.", "Si no puedes, empieza apoyando rodillas o manos en un banco."),
            compound = true,
        ),
        Exercise(
            "aperturas_polea", "Aperturas en polea (cruce)", PECHO, emptyList(), POLEA, PRINCIPIANTE,
            "De pie entre dos poleas altas, lleva las manos hacia delante y abajo describiendo un arco hasta juntarlas.",
            listOf("Codos ligeramente flexionados y fijos durante todo el recorrido.", "Aprieta el pecho 1 segundo al juntar las manos."),
        ),
        Exercise(
            "fondos", "Fondos en paralelas", PECHO, listOf(TRICEPS, HOMBROS), PESO_CORPORAL, INTERMEDIO,
            "Sujétate en las paralelas, inclina el torso hacia delante y baja hasta que los hombros queden a la altura de los codos.",
            listOf("Más inclinación = más pecho; torso vertical = más tríceps.", "No bajes más de lo que tu hombro tolere."),
            compound = true,
        ),
        // ---------- ESPALDA ----------
        Exercise(
            "dominadas", "Dominadas", ESPALDA, listOf(BICEPS), PESO_CORPORAL, INTERMEDIO,
            "Cuélgate con agarre prono algo más ancho que los hombros y tira hasta que la barbilla supere la barra.",
            listOf("Inicia el movimiento bajando las escápulas.", "Si aún no puedes, usa una banda elástica o haz negativas lentas."),
            compound = true,
        ),
        Exercise(
            "jalon_pecho", "Jalón al pecho", ESPALDA, listOf(BICEPS), POLEA, PRINCIPIANTE,
            "Sentado, tira de la barra hacia la parte alta del pecho llevando los codos hacia abajo y atrás.",
            listOf("No te balancees: el torso solo se inclina un poco.", "Piensa en llevar los codos a los bolsillos."),
            compound = true,
        ),
        Exercise(
            "remo_barra", "Remo con barra", ESPALDA, listOf(BICEPS, ISQUIOS), BARRA, INTERMEDIO,
            "Inclina el torso a unos 45º con la espalda neutra y tira de la barra hacia el ombligo.",
            listOf("La espalda baja nunca se redondea.", "Aprieta las escápulas al final de cada repetición."),
            compound = true,
        ),
        Exercise(
            "remo_mancuerna", "Remo con mancuerna a una mano", ESPALDA, listOf(BICEPS), MANCUERNAS, PRINCIPIANTE,
            "Apoya rodilla y mano en un banco y tira de la mancuerna hacia la cadera.",
            listOf("Lleva la mancuerna hacia la cadera, no hacia el hombro.", "Permite un buen estiramiento abajo."),
            compound = true,
        ),
        Exercise(
            "remo_polea_baja", "Remo en polea baja", ESPALDA, listOf(BICEPS), POLEA, PRINCIPIANTE,
            "Sentado con la espalda recta, tira del agarre hacia el abdomen y vuelve controlado.",
            listOf("Pecho fuera y hombros abajo.", "No uses la zona lumbar para tirar."),
            compound = true,
        ),
        // ---------- HOMBROS ----------
        Exercise(
            "press_militar", "Press militar", HOMBROS, listOf(TRICEPS), BARRA, INTERMEDIO,
            "De pie, empuja la barra desde la clavícula hasta encima de la cabeza, bloqueando los codos arriba.",
            listOf("Aprieta glúteos y abdomen para no arquear la espalda.", "Mete la cabeza 'por la ventana' cuando la barra pasa la frente."),
            compound = true,
        ),
        Exercise(
            "press_hombro_mancuernas", "Press de hombro con mancuernas", HOMBROS, listOf(TRICEPS), MANCUERNAS, PRINCIPIANTE,
            "Sentado con respaldo, empuja las mancuernas desde la altura de las orejas hasta arriba.",
            listOf("No choques las mancuernas arriba: mantén la tensión.", "Codos ligeramente adelantados respecto al torso."),
            compound = true,
        ),
        Exercise(
            "elevaciones_laterales", "Elevaciones laterales", HOMBROS, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "Eleva las mancuernas hacia los lados hasta la altura de los hombros con los codos ligeramente flexionados.",
            listOf("Usa poco peso: es un músculo pequeño.", "Piensa en empujar hacia fuera, no hacia arriba.", "Evita encoger los hombros."),
        ),
        Exercise(
            "face_pull", "Face pull", HOMBROS, listOf(ESPALDA), POLEA, PRINCIPIANTE,
            "Con una cuerda en polea alta, tira hacia la cara separando las manos y rotando hacia fuera.",
            listOf("Excelente para la salud del hombro y la postura.", "Haz pausa de 1 segundo con las manos junto a las orejas."),
        ),
        // ---------- BÍCEPS ----------
        Exercise(
            "curl_barra", "Curl con barra", BICEPS, emptyList(), BARRA, PRINCIPIANTE,
            "De pie, flexiona los codos subiendo la barra hasta los hombros sin mover los codos de su sitio.",
            listOf("Nada de balanceo: si te balanceas, baja peso.", "Baja en 2-3 segundos para más estímulo."),
        ),
        Exercise(
            "curl_martillo", "Curl martillo", BICEPS, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "Con agarre neutro (palmas mirándose), flexiona los codos alternando brazos.",
            listOf("Trabaja también el braquial y el antebrazo.", "Mantén las muñecas rectas."),
        ),
        Exercise(
            "curl_inclinado", "Curl inclinado con mancuernas", BICEPS, emptyList(), MANCUERNAS, INTERMEDIO,
            "Sentado en un banco a 45º con los brazos colgando, flexiona los codos sin adelantarlos.",
            listOf("Estira el bíceps en posición alargada: gran estímulo.", "Usa menos peso que en el curl de pie."),
        ),
        // ---------- TRÍCEPS ----------
        Exercise(
            "extension_polea", "Extensión de tríceps en polea", TRICEPS, emptyList(), POLEA, PRINCIPIANTE,
            "De pie frente a la polea alta, extiende los codos empujando hacia abajo con cuerda o barra.",
            listOf("Codos pegados al cuerpo y quietos.", "Con cuerda, separa las manos al final."),
        ),
        Exercise(
            "press_frances", "Press francés", TRICEPS, emptyList(), BARRA, INTERMEDIO,
            "Tumbado, baja la barra Z hacia la frente o detrás de la cabeza flexionando solo los codos.",
            listOf("Bajar detrás de la cabeza estira más la cabeza larga del tríceps.", "Calienta bien los codos antes."),
        ),
        Exercise(
            "press_cerrado", "Press de banca agarre cerrado", TRICEPS, listOf(PECHO), BARRA, INTERMEDIO,
            "Como el press de banca, pero con las manos a la anchura de los hombros y codos pegados.",
            listOf("No cierres demasiado el agarre: duele la muñeca.", "Ideal para mover peso con tríceps."),
            compound = true,
        ),
        // ---------- CUÁDRICEPS ----------
        Exercise(
            "sentadilla", "Sentadilla con barra", CUADRICEPS, listOf(GLUTEOS, ISQUIOS, ABDOMEN), BARRA, INTERMEDIO,
            "Barra sobre los trapecios, pies a la anchura de los hombros. Baja como si te sentaras hasta que la cadera pase la rodilla y sube.",
            listOf("Rodillas en la dirección de las puntas de los pies.", "Respira hondo y bloquea el abdomen antes de bajar.", "El peso repartido en todo el pie."),
            compound = true,
        ),
        Exercise(
            "sentadilla_goblet", "Sentadilla goblet", CUADRICEPS, listOf(GLUTEOS), MANCUERNAS, PRINCIPIANTE,
            "Sujeta una mancuerna junto al pecho y haz una sentadilla profunda con el torso erguido.",
            listOf("Perfecta para aprender a hacer sentadilla.", "Usa los codos para abrir las rodillas abajo."),
            compound = true,
        ),
        Exercise(
            "prensa", "Prensa de piernas", CUADRICEPS, listOf(GLUTEOS), MAQUINA, PRINCIPIANTE,
            "Pies a la anchura de la cadera en la plataforma; baja hasta 90º o más y empuja sin bloquear las rodillas.",
            listOf("La zona lumbar nunca se despega del respaldo.", "Pies más bajos = más cuádriceps; más altos = más glúteo."),
            compound = true,
        ),
        Exercise(
            "zancadas", "Zancadas", CUADRICEPS, listOf(GLUTEOS, ISQUIOS), MANCUERNAS, PRINCIPIANTE,
            "Da un paso largo y baja hasta que la rodilla trasera casi toque el suelo. Alterna piernas.",
            listOf("Torso erguido.", "Paso más largo = más glúteo."),
            compound = true,
        ),
        Exercise(
            "extension_cuadriceps", "Extensión de cuádriceps", CUADRICEPS, emptyList(), MAQUINA, PRINCIPIANTE,
            "Sentado en la máquina, extiende las rodillas y baja controlado.",
            listOf("Aguanta 1 segundo arriba apretando.", "Buen ejercicio para terminar la sesión de pierna."),
        ),
        // ---------- ISQUIOS ----------
        Exercise(
            "peso_muerto_rumano", "Peso muerto rumano", ISQUIOS, listOf(GLUTEOS, ESPALDA), BARRA, INTERMEDIO,
            "Con rodillas semiflexionadas, lleva la cadera atrás bajando la barra pegada a las piernas hasta notar estiramiento.",
            listOf("La barra roza los muslos todo el recorrido.", "Espalda neutra: el movimiento sale de la cadera."),
            compound = true,
        ),
        Exercise(
            "peso_muerto", "Peso muerto convencional", ISQUIOS, listOf(GLUTEOS, ESPALDA, CUADRICEPS), BARRA, AVANZADO,
            "Barra sobre el medio pie, agárrala, tensa la espalda y levántala empujando el suelo con las piernas.",
            listOf("Saca el 'slack' de la barra antes de tirar.", "Nunca redondees la zona lumbar.", "Bloquea arriba con glúteos, sin hiperextender."),
            compound = true,
        ),
        Exercise(
            "curl_femoral", "Curl femoral", ISQUIOS, emptyList(), MAQUINA, PRINCIPIANTE,
            "Tumbado o sentado en la máquina, flexiona las rodillas llevando el rodillo hacia los glúteos.",
            listOf("La versión sentada estira más el músculo.", "Controla la fase de bajada."),
        ),
        // ---------- GLÚTEOS ----------
        Exercise(
            "hip_thrust", "Hip thrust", GLUTEOS, listOf(ISQUIOS), BARRA, PRINCIPIANTE,
            "Espalda alta apoyada en un banco, barra sobre la cadera. Empuja la cadera hacia arriba hasta alinear el torso.",
            listOf("Barbilla hacia el pecho y costillas abajo.", "Aprieta glúteos 1-2 segundos arriba.", "Usa una almohadilla para la barra."),
            compound = true,
        ),
        Exercise(
            "patada_gluteo", "Patada de glúteo en polea", GLUTEOS, emptyList(), POLEA, PRINCIPIANTE,
            "Con tobillera en polea baja, lleva la pierna hacia atrás extendiendo la cadera.",
            listOf("No arquees la zona lumbar para ganar recorrido.", "Movimiento lento y controlado."),
        ),
        Exercise(
            "abduccion", "Abducción de cadera", GLUTEOS, emptyList(), MAQUINA, PRINCIPIANTE,
            "Sentado en la máquina, separa las piernas contra la resistencia.",
            listOf("Inclina el torso hacia delante para enfatizar el glúteo mayor.", "Trabaja el glúteo medio, clave para estabilidad de rodilla."),
        ),
        // ---------- GEMELOS ----------
        Exercise(
            "elevacion_gemelos", "Elevación de talones de pie", GEMELOS, emptyList(), MAQUINA, PRINCIPIANTE,
            "Con la punta del pie en un escalón, sube los talones lo más alto posible y baja hasta estirar.",
            listOf("Pausa de 1-2 segundos abajo en estiramiento.", "Rango completo: los gemelos responden bien a reps altas."),
        ),
        Exercise(
            "gemelos_sentado", "Elevación de talones sentado", GEMELOS, emptyList(), MAQUINA, PRINCIPIANTE,
            "Sentado con peso sobre las rodillas, eleva los talones.",
            listOf("Con la rodilla flexionada trabajas más el sóleo.",),
        ),
        // ---------- ABDOMEN ----------
        Exercise(
            "plancha", "Plancha", ABDOMEN, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Apoya antebrazos y puntas de los pies manteniendo el cuerpo recto. (Las 'reps' son segundos.)",
            listOf("Aprieta glúteos y lleva el ombligo hacia la columna.", "Mejor 3 planchas perfectas de 30s que una mala de 2 min."),
        ),
        Exercise(
            "crunch_polea", "Crunch en polea", ABDOMEN, emptyList(), POLEA, INTERMEDIO,
            "De rodillas frente a la polea alta con cuerda, flexiona el tronco llevando los codos hacia las rodillas.",
            listOf("El movimiento lo hace la columna, no la cadera.", "Exhala al contraer."),
        ),
        Exercise(
            "elevacion_piernas", "Elevación de piernas colgado", ABDOMEN, emptyList(), PESO_CORPORAL, INTERMEDIO,
            "Colgado de una barra, eleva las piernas (o rodillas) sin balancearte.",
            listOf("Intenta enrollar la pelvis al final.", "Empieza con rodillas flexionadas."),
        ),
        Exercise(
            "rueda_abdominal", "Rueda abdominal", ABDOMEN, emptyList(), PESO_CORPORAL, AVANZADO,
            "De rodillas, rueda hacia delante extendiendo el cuerpo y vuelve usando el abdomen.",
            listOf("No dejes que la zona lumbar se hunda.", "Acorta el recorrido hasta tener fuerza."),
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): Exercise? = byId[id]

    fun byMuscle(muscle: Muscle): List<Exercise> = all.filter { it.muscle == muscle }

    /** Ejercicios recomendados para un músculo según nivel: compuestos primero, sin superar el nivel. */
    fun recommended(muscle: Muscle, level: Level): List<Exercise> =
        byMuscle(muscle)
            .filter { it.level.ordinal <= level.ordinal }
            .sortedWith(compareByDescending<Exercise> { it.compound }.thenBy { it.level.ordinal })
            .ifEmpty { byMuscle(muscle) }
}
