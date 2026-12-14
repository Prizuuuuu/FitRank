# FitRank 💪

App Android (Kotlin + Jetpack Compose) para entrenar en el gimnasio con gamificación.

## Funciones
- **Plan personalizado**: eliges objetivo, experiencia, músculos a trabajar y días; la app genera las rutinas repartiendo cada músculo ~2 veces por semana.
- **Rutinas**: crear, editar (series, reps, descanso, orden), borrar y regenerar.
- **Registro de entrenos**: peso y repeticiones por serie, rendimiento de la última vez, técnica de cada ejercicio.
- **Temporizador de descanso** automático al completar una serie, con vibración al terminar.
- **Progreso**: volumen semanal, evolución del 1RM estimado por ejercicio, historial completo.
- **Estilo "ventana del sistema"**: interfaz azul holográfica tipo videojuego, misión diaria, atributos del jugador (Fuerza, Resistencia, Constancia, Voluntad), títulos y clases.
- **Gamificación**: XP, niveles, 8 rangos (Hierro → Leyenda), liga semanal contra rivales virtuales, 13 logros, racha semanal, récords personales.
- **Aprende**: catálogo de 37 ejercicios con instrucciones y consejos, y 20 consejos y trucos generales (consejo del día en Inicio).
- **Perfil**: todas tus estadísticas, nivel, posición en la liga, mejores marcas, datos corporales (IMC, proteína recomendada) y ajustes para cambiar tus datos.

Todos los datos se guardan en el teléfono (sin cuentas ni internet).

## Compilar
Abre la carpeta en Android Studio y pulsa Run, o desde terminal:

```
./gradlew assembleDebug          # APK en app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # pruebas de lógica + capturas en app/build/screens
```

## Estructura
- `data/` modelos, catálogo de ejercicios, consejos y almacenamiento JSON
- `logic/` gamificación (XP, niveles, rangos, liga, logros) y generador de rutinas
- `ui/screens/` pantallas · `ui/components/` componentes y gráficas
Fuente Orbitron incluida bajo licencia SIL OFL (ver app/OFL-Orbitron.txt).
