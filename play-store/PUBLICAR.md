# Cómo publicar FitRank en Play Store

Todo se puede hacer desde el navegador del móvil, aunque Play Console se maneja mejor en un ordenador o con el navegador en «modo escritorio».

---

## 0. Ranking con amigos
Antes de compilar la versión para la tienda, sigue [`firebase/CONFIGURAR.md`](../firebase/CONFIGURAR.md) para activar el ranking (opcional).

## 1. Cuenta de desarrollador (una sola vez)
1. Entra en **play.google.com/console** con tu cuenta de Google.
2. Elige cuenta **Personal**, paga la cuota única (25 US$) y verifica tu identidad y tu teléfono.
3. ⚠️ Las cuentas personales nuevas deben hacer una **prueba cerrada con al menos 12 personas durante 14 días seguidos** antes de poder publicar en producción (paso 7).

## 2. Activar la página web y la política de privacidad (una sola vez)
En GitHub: repositorio **FitRank > Settings > Pages**
- *Source*: **Deploy from a branch**
- *Branch*: **main** y carpeta **/docs** → **Save**

En un par de minutos estarán en línea:
- https://prizuuuuu.github.io/FitRank/
- https://prizuuuuu.github.io/FitRank/privacidad.html

## 3. Guardar la clave de firma en GitHub (una sola vez)
Usa el archivo `LEEME-CLAVE.txt` que te envié junto a `fitrank-upload.jks`.
En **Settings > Secrets and variables > Actions > New repository secret** crea estos 4 secretos:

| Nombre | Valor |
|---|---|
| `FITRANK_KEYSTORE_BASE64` | todo el texto de `fitrank-upload.jks.base64.txt` |
| `FITRANK_KEYSTORE_PASSWORD` | la contraseña de `LEEME-CLAVE.txt` |
| `FITRANK_KEY_ALIAS` | `fitrank-upload` |
| `FITRANK_KEY_PASSWORD` | la misma contraseña |

Guarda `fitrank-upload.jks` y `LEEME-CLAVE.txt` en un sitio privado (Google Drive, por ejemplo). **Nunca** los subas al repositorio.

## 4. Generar el paquete para Play Store
En GitHub: **Actions > Versión para Play Store > Run workflow**, escribe la versión (p. ej. `1.0.0`) y pulsa **Run workflow**.
Al terminar (unos 10 min), abre la ejecución y descarga el archivo de **Artifacts**. Dentro tienes:
- `FitRank-1.0.0-(N).aab` → el que se sube a Play Console
- `FitRank-1.0.0-(N).apk` → para instalarlo tú directamente si quieres probar
- `mapping.txt` → súbelo en Play Console (Explorador de App Bundle) para ver errores legibles

Cada vez que lo ejecutas, el número de versión (N) sube solo, como exige Play Store.

## 5. Crear la app en Play Console
**Crear aplicación** → Nombre: `FitRank` · Idioma: Español (España) · Aplicación · Gratuita → acepta las declaraciones.

## 6. «Configura tu aplicación» (Panel → Contenido de la aplicación)

**Política de privacidad**: `https://prizuuuuu.github.io/FitRank/privacidad.html`

**Acceso a la aplicación**: *Todas las funciones están disponibles sin restricciones de acceso* (no hay inicio de sesión).

**Anuncios**: *No, mi aplicación no contiene anuncios.*

**Clasificación de contenido**: rellena el cuestionario con correo de contacto, categoría **«Todas las demás categorías de aplicaciones»** y responde **No** a todo (violencia, sexo, lenguaje, drogas, apuestas…). A «¿Los usuarios pueden interactuar o intercambiar contenido?» → **No** (compartir tarjetas se hace con otras apps, no dentro de FitRank). Saldrá PEGI 3 / Para todos.

**Público objetivo**: marca **16-17** y **18 o más**. A «¿Podría atraer a niños?» → **No**.

**Aplicación de noticias**: No. **Apps gubernamentales**: No. **Funciones financieras**: Ninguna.

**Apps de salud**: marca **Actividad física y fitness** (seguimiento de entrenamientos y actividad). No es un dispositivo médico.

**Seguridad de los datos** (con el ranking con amigos activado):
- ¿Tu aplicación recoge o comparte datos de usuario? → **Sí**.
- ¿Todos los datos se cifran en tránsito? → **Sí**.
- ¿Los usuarios pueden pedir que se eliminen sus datos? → **Sí**.
- URL para eliminar la cuenta: `https://prizuuuuu.github.io/FitRank/privacidad.html#borrar-cuenta`
- Tipos de datos (todos: **recogidos, no compartidos, opcionales**, finalidad **Funciones de la aplicación**):

| Categoría | Tipo | Qué es |
|---|---|---|
| Información personal | **Nombre** | El apodo del ranking |
| Actividad en la aplicación | **Otras acciones** | Nivel, rango, XP y racha publicados |
| ID de dispositivo u otros IDs | **ID de dispositivo u otros IDs** | El identificador de la cuenta anónima de Firebase |

- Nada más se recoge: los entrenos, el peso, los datos de salud y los de Health Connect se quedan en el teléfono (compartir tarjetas o exportar copias lo inicia el usuario y no cuenta).
- Si publicas **sin** configurar Firebase, el ranking no existe en esa versión y puedes responder **No** a «¿recoge o comparte datos?».

**Eliminación de cuentas** (Contenido de la aplicación): la app permite crear una cuenta (anónima) → indica la misma URL de arriba y que se borra desde *Ranking > Amigos > Salir del ranking y borrar mis datos*.

**Health Connect** (aparece al subir el AAB, en *Contenido de la aplicación > Permisos de Health Connect*). Justificación de cada permiso:

| Permiso | Justificación |
|---|---|
| Escribir ejercicio | Guardar en Health Connect cada entrenamiento de fuerza que el usuario completa en FitRank (hora, duración y resumen), para que lo vea en sus otras apps de salud. |
| Leer peso | Mostrar la evolución del peso y el progreso hacia la meta aunque el usuario se pese con otra app o una báscula inteligente. |
| Escribir peso | Guardar en Health Connect el peso que el usuario registra en FitRank. |
| Leer pasos | Completar automáticamente el hábito «Camina 20 minutos» de la misión diaria cuando el usuario llega a 5.000 pasos. |

La pantalla de privacidad exigida ya está dentro de la app (se abre desde el diálogo de permisos y desde *Perfil > Acerca de*).

## 7. Prueba cerrada (obligatoria para cuentas personales nuevas)
1. **Probar y publicar > Pruebas > Prueba cerrada > Crear canal** (o usa «Alpha»).
2. **Testers**: crea una lista de correos con al menos **12 personas** (amigos, familia, compañeros del gym). Deben aceptar la invitación desde el enlace que da Play Console e instalar la app.
3. **Crear versión** → acepta **Firma de aplicaciones de Google Play** → sube el `.aab` → notas de la versión (p. ej. «Primera versión de FitRank») → **Revisar y publicar**.
4. Espera **14 días seguidos** con los 12 testers. Pídeles que la usen de verdad y te digan qué falla.
5. Después: **Panel > Solicitar acceso a producción** y responde las preguntas sobre la prueba.

## 8. Ficha de Play Store
Copia los textos de `ficha.md` y sube las imágenes de `graficos/`.

## 9. Publicar en producción
**Producción > Crear versión** → sube el `.aab` (o promociona el de la prueba cerrada) → **Enviar a revisión**. La primera revisión suele tardar de unos días a una semana.

## Nuevas versiones
1. Ejecuta otra vez el flujo de **Actions** con la nueva versión (`1.0.1`, `1.1.0`…).
2. Sube el nuevo `.aab` en Play Console. El número interno sube solo.

---

### Comprobaciones hechas
- Paquete: `io.github.prizuuuuu.fitrank` (no se puede cambiar después de publicar).
- `targetSdk 36` (requisito de Play Store para apps nuevas desde agosto de 2026).
- App optimizada con R8: el APK pasa de 22 MB a unos 3 MB.
- Firmada con la clave de subida (huella SHA-256 `3A:A2:7E:F6:60:D4:48:E0:18:B2:BC:FA:FB:8A:E6:F1:C7:FF:0E:82:12:83:6C:91:47:58:E2:BC:29:03:49:8F`).
- Sin anuncios ni analíticas. Internet solo se usa para el ranking con amigos (opcional, Firebase).
