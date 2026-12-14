# Activar el ranking con amigos (Firebase)

El ranking usa Firebase de Google: plan gratuito **Spark** (sin tarjeta). Mientras no lo configures, la pestaña *Amigos* muestra «Muy pronto» y el resto de la app funciona igual.

Se hace una sola vez, unos 10 minutos, desde el navegador del móvil (mejor en «modo escritorio»).

## 1. Crear el proyecto
1. Entra en **console.firebase.google.com** con tu cuenta de Google.
2. **Crear un proyecto** → nombre `FitRank` → puedes **desactivar Google Analytics** (no se usa) → Crear.

## 2. Registrar la app Android
1. En el proyecto: icono de **Android** («Añadir app»).
2. Nombre del paquete: `io.github.prizuuuuu.fitrank` (exactamente así). Apodo: FitRank. El SHA-1 no hace falta.
3. **Registrar app** → **Descargar google-services.json**. Los demás pasos del asistente (SDK, plugin) sáltalos: ya están hechos.

## 3. Activar el inicio de sesión anónimo
Menú lateral **☰ > Seguridad > Authentication > Comenzar**. Pestaña **Método de acceso** (*Sign-in method*; desliza las pestañas si no la ves) **> Anónimo > Habilitar > Guardar**.

(En consolas antiguas está en *Compilación > Authentication*).

## 4. Crear la base de datos
1. Menú lateral **☰ > Bases de datos y almacenamiento > Firestore Database > Crear base de datos** (en consolas antiguas: *Compilación > Firestore Database*).
2. Ubicación: `eur3 (europe-west)` o la más cercana a tus jugadores. Edición **Standard**.
3. Empieza en **modo de producción**.
4. Pestaña **Reglas**: borra lo que haya, pega **todo** el contenido de [`firestore.rules`](firestore.rules) y pulsa **Publicar**.

## 5. Subir la configuración al repositorio
En GitHub: carpeta **firebase/** > **Add file > Upload files** > sube `google-services.json` > **Commit changes**.

(O envíamelo por el chat y lo subo yo). No es secreto: identifica tu proyecto, y lo que protege los datos son las reglas del paso 4.

## 6. Compilar
Ejecuta **Actions > Versión para Play Store > Run workflow**. El APK y el AAB nuevos ya traerán el ranking activado.

---

### Límites del plan gratuito
50.000 lecturas y 20.000 escrituras al día. Cada jugador gasta unas pocas decenas al día, así que da para cientos de jugadores activos. Si algún día se queda corto, Firebase avisa antes de cobrar nada (y sin tarjeta, nunca cobra).

### Probar las reglas en un ordenador (opcional)
```
cd firebase
npm install
npm test        # arranca los emuladores y prueba las reglas
```
