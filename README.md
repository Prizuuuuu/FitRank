# FitRank 💪

App Android (Kotlin + Jetpack Compose) para entrenar en el gimnasio con gamificación.

## Funciones
- **Plan personalizado**: eliges objetivo, experiencia, lugar, división semanal y días; la app genera las rutinas.
  - **Divisiones**: Push/Pull/Pierna, Superior/Brazos/Inferior, Torso/Pierna, Cuerpo completo o Personalizado (eliges músculos y se reparten ~2 veces por semana).
  - **Lugar**: Gimnasio, Casa con mancuernas o Casa sin equipo; solo se proponen ejercicios posibles con lo que tienes.
- **Rutinas**: crear, editar (series, reps, descanso, orden), borrar y regenerar.
- **Registro de entrenos**: peso y repeticiones por serie, rendimiento de la última vez, técnica de cada ejercicio.
- **Temporizador de descanso** automático al completar una serie, con vibración al terminar.
- **Progreso**: volumen semanal, evolución del 1RM estimado por ejercicio, historial completo.
- **Estilo "ventana del sistema"**: interfaz azul holográfica tipo videojuego, misión diaria, atributos del jugador (Fuerza, Resistencia, Constancia, Voluntad), títulos y clases.
- **Pop-ups y celebraciones**: notificaciones animadas al completar objetivos, ejercicios, logros y récords; pantalla de "misión diaria completada" con confeti, rayos de luz, contador de XP y recompensa extra; celebración de subida de nivel y nuevo rango.
- **Sonidos**: efectos sintetizados propios (tools/generate_sounds.py) al completar objetivos, ejercicios, logros, la misión diaria, reclamar la recompensa, subir de nivel y de rango. Se pueden desactivar en Perfil → Ajustes, igual que la vibración.
- **Notificaciones**: recordatorio en tus días de entreno a la hora que elijas, aviso nocturno si aún no has entrenado, y cuenta atrás del descanso con aviso sonoro aunque tengas la pantalla apagada. Configurables en Perfil → Ajustes.
- **Entreno a prueba de cierres**: el entreno en curso y el descanso se guardan en disco; si Android cierra la app, al volver sigues donde lo dejaste.
- **Sobrecarga progresiva**: cada ejercicio llega con el peso y las repeticiones sugeridos para hoy (sube el peso si completaste todo, repite si faltaron reps, descarga del 10 % tras 3 sesiones atascado; en peso corporal o por tiempo suma repeticiones o segundos). Cumplir la sugerencia da XP extra y cuenta para 2 logros nuevos.
- **Mapa muscular**: figura de frente y espalda (diseño vectorial propio) en Progreso, coloreada según las series de cada músculo en 7 o 30 días. Señala los músculos descuidados y, al tocar uno, muestra sus series, cuándo lo entrenaste por última vez y ejercicios recomendados.
- **Tarjetas para compartir**: imágenes 1080×1350 con el estilo de la app para Instagram, WhatsApp, etc.: entreno completado (desde el resumen), subida de nivel o de rango (desde la celebración), récord personal (ficha del ejercicio) y ficha del jugador (perfil). Se pueden compartir o guardar en Imágenes/FitRank.
- **Eventos semanales**: cada lunes empieza un evento nuevo (semana de piernas, del empuje, del tirón, núcleo de acero, maratón de volumen, caza de récords o disciplina) con XP extra y 3 desafíos con recompensa. Completar los 3 da +200 XP y un título exclusivo, que puedes mostrar junto a tu nombre (Perfil → Títulos).
- **Copia de seguridad**: guarda tus datos en un archivo (o envíalo a Drive, correo…) y restáuralo en cualquier teléfono, incluso desde la pantalla de bienvenida. La restauración se puede deshacer. Además, la copia automática de Android incluye tus datos. Inicio recuerda hacer copia si no tienes una reciente.
- **Widget**: en la pantalla de inicio del teléfono (Jetpack Glance), con tu emblema, nivel, barra de XP, misión del día, racha y evento semanal. El botón inicia o continúa la misión de hoy. Se adapta a tamaño pequeño o grande y se actualiza solo.
- **Health Connect**: cada entreno terminado se guarda como «Entrenamiento de fuerza» (visible en Google Fit, Samsung Health, Fitbit…); el peso se sincroniza en los dos sentidos (si te pesas con una báscula inteligente aparece solo en FitRank) y los pasos de hoy completan el hábito «Camina» al llegar a 5.000. Se activa en Perfil > Health Connect, con pantalla de privacidad propia. En Android 13 o anterior hace falta instalar la app Health Connect.
- **Registro completo**: nombre, sexo, edad, estatura, peso, meta de peso (con IMC y ritmo saludable), problemas de salud (evitan ejercicios de riesgo y dan recomendaciones), objetivo y experiencia. Registro de peso con gráfica y celebración al alcanzar la meta.
- **Gamificación**: XP, niveles, 8 rangos (Hierro → Leyenda) con emblemas vectoriales propios, liga semanal contra rivales virtuales, 15 logros, racha semanal, récords personales.
- **Aprende**: catálogo de 76 ejercicios (gimnasio y casa) con instrucciones y consejos, y 20 consejos y trucos generales (consejo del día en Inicio).
- **Perfil**: todas tus estadísticas, nivel, posición en la liga, mejores marcas, datos corporales (IMC, proteína recomendada) y ajustes para cambiar tus datos.

- **Ranking con amigos** (opcional): cuenta anónima, código de amigo de 6 caracteres, clasificación semanal y total, aviso cuando un amigo te adelanta. Servidor Firebase (Auth anónimo + Firestore) con reglas de seguridad probadas en [`firebase/`](firebase/). Para activarlo: [`firebase/CONFIGURAR.md`](firebase/CONFIGURAR.md).

Todos los datos se guardan en el teléfono. Solo si te unes al ranking se publica tu apodo, nivel, rango y XP.

## Compilar
Abre la carpeta en Android Studio y pulsa Run, o desde terminal:

```
./gradlew assembleDebug          # APK de pruebas («FitRank Dev») en app/build/outputs/apk/debug/
./gradlew bundleRelease          # paquete para Play Store (necesita la firma, ver play-store/PUBLICAR.md)
./gradlew testDebugUnitTest      # pruebas de lógica + capturas en app/build/screens
```

## Publicar en Play Store
Todo lo necesario está en [`play-store/`](play-store/):
- [`PUBLICAR.md`](play-store/PUBLICAR.md): guía paso a paso (cuenta, firma, Play Console, seguridad de los datos, Health Connect, prueba cerrada).
- [`ficha.md`](play-store/ficha.md): nombre, descripciones y categoría.
- `graficos/`: icono 512 px, gráfico destacado y 8 capturas.
- Política de privacidad en [`docs/`](docs/) (GitHub Pages).
- El paquete firmado (.aab) lo genera GitHub Actions: **Actions > Versión para Play Store > Run workflow**.

Para regenerar los gráficos: `./gradlew testDebugUnitTest`, `python3 tools/prepare_icons.py` y `python3 tools/store_assets.py`.

## Estructura
- `data/` modelos, catálogo de ejercicios, consejos y almacenamiento JSON
- `logic/` gamificación (XP, niveles, rangos, liga, logros) y generador de rutinas
- `social/` ranking con amigos (Firebase)
- `health/` conexión con Health Connect y pantalla de privacidad
- `ui/screens/` pantallas · `ui/components/` componentes y gráficas
Fuente Orbitron incluida bajo licencia SIL OFL (ver app/OFL-Orbitron.txt).
