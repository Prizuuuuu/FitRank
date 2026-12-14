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
            needsApparatus = true,
        ),
        // ---------- ESPALDA ----------
        Exercise(
            "dominadas", "Dominadas", ESPALDA, listOf(BICEPS), PESO_CORPORAL, INTERMEDIO,
            "Cuélgate con agarre prono algo más ancho que los hombros y tira hasta que la barbilla supere la barra.",
            listOf("Inicia el movimiento bajando las escápulas.", "Si aún no puedes, usa una banda elástica o haz negativas lentas."),
            compound = true,
            needsApparatus = true,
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
            needsApparatus = true,
        ),
        Exercise(
            "rueda_abdominal", "Rueda abdominal", ABDOMEN, emptyList(), PESO_CORPORAL, AVANZADO,
            "De rodillas, rueda hacia delante extendiendo el cuerpo y vuelve usando el abdomen.",
            listOf("No dejes que la zona lumbar se hunda.", "Acorta el recorrido hasta tener fuerza."),
            needsApparatus = true,
        ),

        // =============== EJERCICIOS PARA CASA ===============
        // ---------- Pecho ----------
        Exercise(
            "flexiones_declinadas", "Flexiones declinadas", PECHO, listOf(HOMBROS, TRICEPS), PESO_CORPORAL, INTERMEDIO,
            "Flexiones con los pies elevados sobre una silla o el sofá. Baja hasta casi tocar el suelo con el pecho.",
            listOf("Cuanto más altos los pies, más trabaja el pectoral superior y el hombro.", "Mantén el cuerpo recto como una tabla."),
            compound = true,
        ),
        Exercise(
            "flexiones_abiertas", "Flexiones con agarre abierto", PECHO, listOf(HOMBROS), PESO_CORPORAL, PRINCIPIANTE,
            "Manos bastante más anchas que los hombros. Baja lento y empuja apretando el pecho.",
            listOf("Baja en 3 segundos para hacerlas más difíciles sin peso.", "Si te cuestan, apoya las rodillas."),
            compound = true,
        ),
        Exercise(
            "press_suelo_mancuernas", "Press en el suelo con mancuernas", PECHO, listOf(TRICEPS, HOMBROS), MANCUERNAS, PRINCIPIANTE,
            "Tumbado en el suelo con rodillas flexionadas, empuja las mancuernas hacia arriba y baja hasta que los codos toquen el suelo.",
            listOf("Sustituye al press de banca si no tienes banco.", "Pausa 1 segundo con los codos en el suelo."),
            compound = true,
        ),
        Exercise(
            "aperturas_mancuernas", "Aperturas con mancuernas", PECHO, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "Tumbado (en banco o suelo), abre los brazos en arco con los codos semiflexionados y vuelve a juntarlos arriba.",
            listOf("Usa poco peso y siente el estiramiento.", "No bloquees los codos."),
        ),
        // ---------- Espalda ----------
        Exercise(
            "remo_invertido", "Remo invertido bajo una mesa", ESPALDA, listOf(BICEPS), PESO_CORPORAL, PRINCIPIANTE,
            "Túmbate bajo una mesa robusta, agarra el borde y tira del pecho hacia ella con el cuerpo recto.",
            listOf("Comprueba que la mesa aguanta tu peso antes de empezar.", "Rodillas flexionadas = más fácil; piernas estiradas = más difícil."),
            compound = true,
        ),
        Exercise(
            "superman", "Superman", ESPALDA, listOf(GLUTEOS), PESO_CORPORAL, PRINCIPIANTE,
            "Boca abajo, eleva a la vez brazos y piernas del suelo y aguanta 2 segundos arriba.",
            listOf("Fortalece la zona lumbar.", "Mira al suelo para no forzar el cuello."),
        ),
        Exercise(
            "remo_mochila", "Remo con mochila", ESPALDA, listOf(BICEPS), PESO_CORPORAL, PRINCIPIANTE,
            "Llena una mochila con libros o botellas, inclina el torso y tira de ella hacia el abdomen.",
            listOf("Ajusta el peso añadiendo o quitando libros.", "Espalda recta durante todo el movimiento."),
            compound = true,
        ),
        Exercise(
            "pullover_mancuerna", "Pull-over con mancuerna", ESPALDA, listOf(PECHO), MANCUERNAS, INTERMEDIO,
            "Tumbado, sujeta una mancuerna con ambas manos sobre el pecho y llévala hacia atrás por encima de la cabeza con los brazos casi rectos.",
            listOf("Estira el dorsal sin arquear la espalda.", "Movimiento lento y controlado."),
        ),
        // ---------- Hombros ----------
        Exercise(
            "flexiones_pica", "Flexiones en pica", HOMBROS, listOf(TRICEPS), PESO_CORPORAL, INTERMEDIO,
            "Con la cadera alta formando una V invertida, flexiona los codos acercando la cabeza al suelo y empuja.",
            listOf("Es el press de hombro sin peso.", "Eleva los pies en una silla para hacerlas más difíciles."),
            compound = true,
        ),
        Exercise(
            "plancha_toque_hombro", "Plancha con toque de hombro", HOMBROS, listOf(ABDOMEN), PESO_CORPORAL, PRINCIPIANTE,
            "En posición de flexión con brazos estirados, toca el hombro contrario con una mano alternando sin mover la cadera.",
            listOf("Pies separados para tener más estabilidad.", "Lento y controlado."),
        ),
        Exercise(
            "ytw", "Y-T-W en el suelo", HOMBROS, listOf(ESPALDA), PESO_CORPORAL, PRINCIPIANTE,
            "Boca abajo, eleva los brazos formando una Y, luego una T y luego una W. Cada letra cuenta como una repetición.",
            listOf("Excelente para la postura y la salud del hombro.", "Pulgares hacia arriba."),
        ),
        Exercise(
            "pajaros_mancuernas", "Pájaros con mancuernas", HOMBROS, listOf(ESPALDA), MANCUERNAS, PRINCIPIANTE,
            "Inclinado hacia delante, abre los brazos hacia los lados con los codos ligeramente flexionados.",
            listOf("Trabaja el deltoides posterior.", "Usa poco peso y no balancees el torso."),
        ),
        // ---------- Bíceps ----------
        Exercise(
            "curl_mochila", "Curl con mochila", BICEPS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Sujeta una mochila con peso por las asas y flexiona los codos como en un curl.",
            listOf("Codos pegados al cuerpo.", "Baja en 3 segundos."),
        ),
        Exercise(
            "curl_toalla", "Curl isométrico con toalla", BICEPS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Pisa el centro de una toalla, agarra los extremos y tira hacia arriba con todas tus fuerzas con el codo a 90º. Las 'reps' son segundos.",
            listOf("Aprieta el bíceps al máximo durante todo el tiempo.", "Respira, no bloquees la respiración."),
        ),
        Exercise(
            "curl_concentrado", "Curl concentrado", BICEPS, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "Sentado, apoya el codo en la cara interna del muslo y sube la mancuerna hacia el hombro.",
            listOf("Gira la muñeca hacia fuera al subir.", "Aprieta 1 segundo arriba."),
        ),
        // ---------- Tríceps ----------
        Exercise(
            "fondos_silla", "Fondos en silla", TRICEPS, listOf(PECHO, HOMBROS), PESO_CORPORAL, PRINCIPIANTE,
            "Apoya las manos en el borde de una silla estable a tu espalda y baja flexionando los codos hasta 90º.",
            listOf("Codos hacia atrás, no hacia los lados.", "Pies más lejos = más difícil."),
        ),
        Exercise(
            "flexiones_cerradas_rodillas", "Flexiones cerradas de rodillas", TRICEPS, listOf(PECHO), PESO_CORPORAL, PRINCIPIANTE,
            "Flexiones apoyando las rodillas, con las manos a la anchura de los hombros y los codos pegados al cuerpo.",
            listOf("Paso previo a las flexiones diamante.", "Baja hasta casi tocar el suelo."),
        ),
        Exercise(
            "flexiones_diamante", "Flexiones diamante", TRICEPS, listOf(PECHO), PESO_CORPORAL, INTERMEDIO,
            "Flexiones con las manos juntas formando un rombo con pulgares e índices bajo el pecho.",
            listOf("Codos pegados al cuerpo.", "Si te cuestan, apoya las rodillas."),
            compound = true,
        ),
        Exercise(
            "extension_mancuerna", "Extensión de tríceps sobre la cabeza", TRICEPS, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "Sujeta una mancuerna con ambas manos por encima de la cabeza y bájala por detrás flexionando solo los codos.",
            listOf("Estira mucho la cabeza larga del tríceps.", "Codos apuntando al techo."),
        ),
        Exercise(
            "patada_triceps", "Patada de tríceps", TRICEPS, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "Inclinado con el brazo pegado al cuerpo, extiende el codo llevando la mancuerna hacia atrás.",
            listOf("Solo se mueve el antebrazo.", "Aprieta 1 segundo con el brazo estirado."),
        ),
        // ---------- Cuádriceps ----------
        Exercise(
            "sentadilla_libre", "Sentadilla con peso corporal", CUADRICEPS, listOf(GLUTEOS), PESO_CORPORAL, PRINCIPIANTE,
            "Pies a la anchura de los hombros, baja como si te sentaras lo más profundo posible y sube.",
            listOf("Brazos al frente para equilibrarte.", "Para progresar: más reps, más lento o pausa abajo."),
            compound = true,
        ),
        Exercise(
            "sentadilla_bulgara", "Sentadilla búlgara", CUADRICEPS, listOf(GLUTEOS), PESO_CORPORAL, INTERMEDIO,
            "Apoya el empeine del pie trasero en una silla y baja con la pierna delantera hasta que la rodilla trasera casi toque el suelo.",
            listOf("Uno de los mejores ejercicios de pierna sin peso.", "Añade una mochila o mancuernas cuando sea fácil."),
            compound = true,
        ),
        Exercise(
            "zancadas_atras", "Zancadas hacia atrás", CUADRICEPS, listOf(GLUTEOS, ISQUIOS), PESO_CORPORAL, PRINCIPIANTE,
            "Da un paso largo hacia atrás y baja hasta que la rodilla trasera casi toque el suelo. Alterna piernas.",
            listOf("Más amables con la rodilla que las zancadas hacia delante.", "Torso erguido."),
            compound = true,
        ),
        Exercise(
            "sentadilla_pared", "Sentadilla isométrica en pared", CUADRICEPS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Espalda contra la pared y rodillas a 90º, como sentado en una silla invisible. Las 'reps' son segundos.",
            listOf("Ideal para terminar la sesión de pierna.", "Peso en los talones."),
        ),
        // ---------- Isquios ----------
        Exercise(
            "peso_muerto_rumano_mancuernas", "Peso muerto rumano con mancuernas", ISQUIOS, listOf(GLUTEOS), MANCUERNAS, PRINCIPIANTE,
            "Con las mancuernas delante de los muslos, lleva la cadera atrás bajándolas pegadas a las piernas hasta notar estiramiento.",
            listOf("Espalda neutra siempre.", "Rodillas ligeramente flexionadas y fijas."),
            compound = true,
        ),
        Exercise(
            "puente_isquios", "Puente de isquios con talones en silla", ISQUIOS, listOf(GLUTEOS), PESO_CORPORAL, PRINCIPIANTE,
            "Tumbado boca arriba con los talones sobre una silla, eleva la cadera empujando con los talones.",
            listOf("Cuanto más estiradas las piernas, más trabajan los isquios.", "Hazlo a una pierna para más dificultad."),
        ),
        Exercise(
            "curl_nordico", "Curl nórdico", ISQUIOS, emptyList(), PESO_CORPORAL, AVANZADO,
            "De rodillas con los talones sujetos (bajo un sofá), déjate caer hacia delante lo más lento posible y ayúdate con las manos.",
            listOf("Muy exigente: empieza solo con la bajada.", "Excelente para prevenir lesiones de isquios."),
        ),
        // ---------- Glúteos ----------
        Exercise(
            "puente_gluteo", "Puente de glúteo", GLUTEOS, listOf(ISQUIOS), PESO_CORPORAL, PRINCIPIANTE,
            "Tumbado boca arriba con rodillas flexionadas, eleva la cadera apretando glúteos y baja controlado.",
            listOf("Aprieta 2 segundos arriba.", "Pon una mancuerna o mochila sobre la cadera para progresar."),
        ),
        Exercise(
            "hip_thrust_una_pierna", "Hip thrust a una pierna", GLUTEOS, listOf(ISQUIOS), PESO_CORPORAL, INTERMEDIO,
            "Espalda alta apoyada en el sofá, una pierna en el aire, sube la cadera con la pierna apoyada.",
            listOf("Mantén la pelvis nivelada.", "Mismas reps con cada pierna."),
            compound = true,
        ),
        Exercise(
            "patada_cuadrupedia", "Patada de glúteo en cuadrupedia", GLUTEOS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "A cuatro patas, lleva una pierna hacia atrás y arriba con la rodilla flexionada.",
            listOf("No arquees la zona lumbar.", "Aprieta el glúteo arriba."),
        ),
        Exercise(
            "sentadilla_sumo_mancuerna", "Sentadilla sumo con mancuerna", GLUTEOS, listOf(CUADRICEPS), MANCUERNAS, PRINCIPIANTE,
            "Pies muy abiertos y puntas hacia fuera, sujeta una mancuerna entre las piernas y baja recto.",
            listOf("Rodillas en la dirección de los pies.", "Enfatiza glúteos y aductores."),
            compound = true,
        ),
        // ---------- Gemelos ----------
        Exercise(
            "gemelos_escalon", "Elevación de talones en escalón", GEMELOS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Con la punta de los pies en un escalón, sube los talones lo más alto posible y baja hasta estirar.",
            listOf("Hazlo a una pierna cuando sea fácil.", "Pausa abajo en estiramiento."),
        ),
        Exercise(
            "gemelos_mancuerna", "Elevación de talones a una pierna con mancuerna", GEMELOS, emptyList(), MANCUERNAS, PRINCIPIANTE,
            "De pie sobre un escalón con una pierna y una mancuerna en la mano del mismo lado, eleva el talón.",
            listOf("Apóyate en la pared con la otra mano.", "Rango completo."),
        ),
        Exercise(
            "gemelos_una_pierna", "Elevación de talones a una pierna", GEMELOS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "De pie sobre una pierna (en el suelo o en un escalón), eleva el talón lo más alto posible y baja lento.",
            listOf("Apóyate en la pared para mantener el equilibrio.", "Pausa 1 segundo arriba."),
        ),
        Exercise(
            "saltos_tobillo", "Saltos de tobillo", GEMELOS, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Salta en el sitio usando solo los tobillos, con las rodillas casi rectas y aterrizando suave. Las 'reps' son segundos.",
            listOf("Como saltar a la comba sin cuerda.", "Aterriza sobre la punta del pie."),
        ),
        // ---------- Abdomen ----------
        Exercise(
            "crunch", "Crunch abdominal", ABDOMEN, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Tumbado con rodillas flexionadas, eleva los hombros del suelo enrollando la columna.",
            listOf("No tires del cuello con las manos.", "Exhala al subir."),
        ),
        Exercise(
            "elevacion_piernas_suelo", "Elevación de piernas tumbado", ABDOMEN, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Tumbado boca arriba, sube las piernas estiradas hasta la vertical y bájalas sin tocar el suelo.",
            listOf("Pega la zona lumbar al suelo.", "Flexiona las rodillas si notas molestias."),
        ),
        Exercise(
            "mountain_climbers", "Escaladores (mountain climbers)", ABDOMEN, listOf(HOMBROS), PESO_CORPORAL, PRINCIPIANTE,
            "En posición de flexión, lleva las rodillas al pecho alternando rápido. Las 'reps' son segundos.",
            listOf("Cadera baja y estable.", "Sirve también como cardio."),
        ),
        Exercise(
            "plancha_lateral", "Plancha lateral", ABDOMEN, emptyList(), PESO_CORPORAL, PRINCIPIANTE,
            "Apoyado en un antebrazo y el lateral del pie, mantén el cuerpo recto. Las 'reps' son segundos por lado.",
            listOf("Trabaja los oblicuos.", "No dejes caer la cadera."),
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): Exercise? = byId[id]

    fun byMuscle(muscle: Muscle): List<Exercise> = all.filter { it.muscle == muscle }

    /** Prioridad: compuestos primero y, a igualdad, con material (más fácil de progresar en carga). */
    private fun score(ex: Exercise): Int = (if (ex.compound) 2 else 0) + (if (ex.equipment != Equipment.PESO_CORPORAL) 1 else 0)

    /** Ejercicios disponibles según el lugar de entrenamiento. */
    fun available(place: TrainingPlace): List<Exercise> = all.filter { place.allows(it) }

    /** Ejercicios recomendados para un músculo según lugar y nivel: compuestos primero, sin superar el nivel. */
    fun recommended(muscle: Muscle, level: Level, place: TrainingPlace = TrainingPlace.GIMNASIO, excluded: Set<String> = emptySet()): List<Exercise> {
        val forPlace = byMuscle(muscle).filter { place.allows(it) && it.id !in excluded }
        return forPlace
            .filter { it.level.ordinal <= level.ordinal }
            .sortedWith(compareByDescending<Exercise> { score(it) }.thenBy { it.level.ordinal })
            .ifEmpty { forPlace }
    }
}
