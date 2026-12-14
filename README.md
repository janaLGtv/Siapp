# SiaPP - Learn English

Aplicación de escritorio para que estudiantes que ya tienen una base de inglés refuercen los **tiempos verbales** y su **pronunciación**. Practican con imágenes, flashcards, oraciones completas, frases comunes, diálogos y canciones, y pueden responder con la voz. La interfaz de la app está en inglés.

> **Capturas de pantalla:** 
![Menú](docs/menu.png)
![Actividades](docs/Actividades.png)
![Ejercicio](docs/ejercicio.png)
![Cancion](docs/cancion.png)
![Ranking Ejemplo](docs/ranking.png)

## Contenido

1. [Capturas de pantalla](#capturas-de-pantalla)
2. [Características](#características)
3. [Tecnologías](#tecnologías)
4. [Requisitos previos](#requisitos-previos)
5. [Instalación y ejecución](#instalación-y-ejecución)
6. [Cómo se usa](#cómo-se-usa)
7. [Estructura del proyecto (MVC)](#estructura-del-proyecto-mvc)
8. [Datos que guarda la aplicación](#datos-que-guarda-la-aplicación)
9. [Agregar contenido](#agregar-contenido)
10. [Limitaciones conocidas](#limitaciones-conocidas)
11. [Mejoras futuras](#mejoras-futuras)
12. [Autores y licencia](#autores)

## Características

- **FlashCards:** se escribe (o se dice) la forma del verbo que muestra la imagen.
- **Sentences:** se completa la oración y el verbo se conjuga según el pronombre (I, You, He, She, We, They). Las oraciones se generan automáticamente a partir de un archivo de verbos.
- **Questions/Answers:** 10 escenas por nivel (Easy, Medium y Hard) con preguntas y respuestas habladas.
- **Common phrases:** cinco temas Easy y una ronda con todos los temas (32 retos).
- **Songs:** la canción se pausa al terminar cada línea; el estudiante dice el verbo que falta y luego canta la línea.
- **15 tiempos verbales** repartidos en tres dificultades.
- **Voz:** reconocimiento sin conexión con Vosk y pronunciación con la voz de Windows.
- **Cuentas y progreso:** registro e inicio de sesión, modo invitado, XP, historial de partidas, partidas en pausa y **ranking** de usuarios.
- Contraseñas cifradas con PBKDF2 (HMAC-SHA256) y sal aleatoria.

## Tecnologías

Java 21 · JavaFX 21 · Scene Builder · Vosk 0.3.45 (modelo `vosk-model-small-en-us-0.15`) · JNA · arquitectura MVC · almacenamiento en archivos (`.properties`, `.csv`, `.tsv`, `.txt`, `.lrc`).

## Requisitos previos

| Requisito | Detalle |
|---|---|
| **JDK 21** | Con `java` y `javac` disponibles en la terminal. |
| **JavaFX SDK 21** | Descárgalo en <https://gluonhq.com/products/javafx/>. El proyecto está configurado para `C:\java\javafx-sdk-21.0.12`. |
| **Modelo de voz Vosk** | Va en `modelos/vosk-model-small-en-us-0.15/`. Si no viene incluido, descárgalo en <https://alphacephei.com/vosk/models> y descomprímelo ahí. |
| **Micrófono** | Necesario para las actividades con voz. |
| **Windows** | La pronunciación usa la voz Zira de Windows mediante PowerShell. En otros sistemas la app puede abrir, pero no pronuncia. |
| **Visual Studio Code** *(recomendado)* | Con la extensión *Extension Pack for Java*. |

## Instalación y ejecución

### 1. Descargar el proyecto

```bash
git clone <URL-DEL-REPOSITORIO>
cd <CARPETA-DEL-REPOSITORIO>
```

### 2. Instalar JDK, JavaFX y configurar las rutas

**JDK 21:** instálalo en cualquier carpeta (por ejemplo, desde <https://adoptium.net>). No necesita una ruta fija, pero debe estar instalado. Comprueba la versión en una terminal con `java -version`.

**JavaFX SDK 21:**

1. Descarga el SDK para Windows en <https://gluonhq.com/products/javafx/> y descomprímelo.
2. Copia la carpeta resultante a `C:\java\`, de modo que quede `C:\java\javafx-sdk-21.0.12\lib`.

Si lo colocas **en esa ruta exacta**, no tienes que cambiar nada. Si usas otra carpeta o versión, edita estos dos archivos del proyecto:

- **`.vscode/launch.json`**: en `vmArgs`, cambia la ruta después de `--module-path`:

  ```json
  "vmArgs": "--module-path C:/TU/RUTA/javafx-sdk-21.x.x/lib --add-modules javafx.controls,javafx.fxml,javafx.media"
  ```

- **`.vscode/settings.json`**: cambia la misma ruta en `java.debug.settings.vmArgs` y en cada línea de `java.project.referencedLibraries` que apunta a `javafx...jar`:

  ```json
  "java.debug.settings.vmArgs": "--module-path C:/TU/RUTA/javafx-sdk-21.x.x/lib --add-modules javafx.controls,javafx.fxml,javafx.media",
  "java.project.referencedLibraries": [
      "lib/**/*.jar",
      "C:\\TU\\RUTA\\javafx-sdk-21.x.x\\lib\\*.jar"
  ]
  ```

En las rutas de `launch.json` y de `vmArgs` usa `/`. En `referencedLibraries` usa `\\` o `/`.

Si VS Code no detecta el JDK 21, indícale dónde está agregando en `settings.json`:

```json
"java.configuration.runtimes": [
    { "name": "JavaSE-21", "path": "C:/RUTA/AL/JDK-21", "default": true }
]
```

**Modelo de voz:** comprueba que exista `modelos/vosk-model-small-en-us-0.15/`. Las librerías de `lib/` ya vienen con el proyecto.

### 3a. Ejecutar desde Visual Studio Code (recomendado)

1. Abre la carpeta del proyecto en VS Code.
2. Ve a **Run and Debug** (Ctrl + Shift + D).
3. Selecciona la configuración **Abrir SiaPP** y pulsa **Play**.

La clase principal es `app.App`. VS Code compila en `bin/` y la aplicación busca los datos (`datos/`, `modelos/`, `usuarios.txt`) en la carpeta del proyecto. Después de cambiar código o recursos, guarda y vuelve a ejecutar.

### 3b. Ejecutar desde la terminal (PowerShell, en la carpeta del proyecto)

```powershell
$FX = "C:\java\javafx-sdk-21.0.12\lib"
$MODS = "javafx.controls,javafx.fxml,javafx.media"

# Compilar
New-Item -ItemType Directory -Force bin | Out-Null
javac -encoding UTF-8 -d bin --module-path $FX --add-modules $MODS -cp "lib\*" (Get-ChildItem -Recurse src -Filter *.java).FullName

# Copiar los recursos (pantallas FXML, estilos, imágenes, canciones, niveles)
robocopy src bin /E /XF *.java

# Ejecutar
java --module-path $FX --add-modules $MODS -cp "bin;lib\*" app.App
```

> `robocopy` devuelve un código de salida 1 cuando copia archivos; es normal.
> **Importante:** la aplicación debe ejecutarse con las clases en la carpeta `bin/` del proyecto, porque desde ahí encuentra `datos/` y `modelos/`.

## Cómo se usa

1. En el menú elige **Register** y crea una cuenta (usuario de 3 a 20 caracteres con letras, números o `_`; correo válido; contraseña de 8 a 64 caracteres, sin espacios, con una letra y un número), o entra como **invitado** (su progreso no se guarda).
2. Inicia sesión (con usuario o correo) y elige una actividad. Las carpetas `datos/usuarios/<usuario>/` y el archivo `usuarios.txt` se crean automáticamente.
3. **FlashCards** y **Sentences:** elige dificultad (Easy, Medium, Hard) y tiempo verbal. En cada tarjeta puedes escribir la respuesta, pedir una pista (**Clue**), escuchar el ejemplo o responder con el micrófono.
4. **Questions/Answers** y **Common phrases:** elige la pregunta o expresión que encaja con la situación, o constrúyela con el banco de palabras, y dila en voz alta. **Speak** graba, **Cancel recording** detiene la grabación y **Skip** avanza sin puntos. Con sesión iniciada, **Pause** guarda el punto exacto para retomarlo.
5. **Songs:** la música se detiene al final de cada línea. Escribe o di el verbo que falta, y luego pulsa **Sing** para cantar la línea. Se aprueba reconociendo el 60 % de sus palabras.
6. **Ranking:** muestra la posición, el nombre, la XP y las partidas de todos los usuarios, ordenados de mayor a menor XP (los empates comparten posición). Tu fila aparece resaltada.

### Puntaje

| Acción | XP |
|---|---|
| Respuesta correcta al primer intento (FlashCards y Sentences) | 10 |
| Respuesta correcta tras reintentar | 5 |
| Verbo o línea dicha correctamente con la voz | 5 |
| Ejercicio de diálogos o frases, al primer intento / corrigiendo | 15 / 10 |
| Saltar | 0 |

La nota final se expresa en estrellas: 90 % o más da 3, 60 % o más da 2 y menos de eso da 1.

## Estructura del proyecto (MVC)

```
src/
├── app/            Arranque, navegación entre pantallas, rutas y lectura/escritura de archivos
├── controladores/  Un controlador por pantalla (Login, Registro, Nivel, Cancion, Ranking, Dialogos, ...)
│   └── EjercicioBase.java   Lo que comparten las pantallas de ejercicios (imagen, XP, voz, resultados)
├── modelo/         Datos y reglas: Ejercicio, TiempoVerbal, Sujeto, Pregunta(s), Letra, Hueco, Puntaje, Usuario, ...
├── servicios/      RepositorioUsuarios, Seguridad, Validaciones, Sesion, ProgresoUsuario, RankingUsuarios
├── voz/            ReconocedorVoz (Vosk), Pronunciador (voz de Windows), AudioDialogos
├── vistas/         Pantallas .fxml hechas con Scene Builder
├── estilos/        app.css
├── niveles/        verbos.txt e imágenes de cada nivel
├── canciones/      canciones.txt y una carpeta por canción
└── actividades/    Catálogos .tsv de preguntas y frases
lib/                Librerías externas (.jar)
modelos/            Modelo de voz de Vosk
datos/              Progreso de cada usuario (se crea al usar la app)
```

### Navegación entre pantallas

```
Menu ──► Login ─────────┐
  │  ──► Registro ──► Login
  └──► Log in as a guest ┤
                         ▼
                    Actividades ──► FlashCards / Sentences ──► ElegirNivel ──► ElegirTiempo ──► Nivel
                         │              (Easy / Medium / Hard)   (los 5 tiempos de la dificultad)
                         ├──► Questions/Answers ──► ElegirNivel ──► Dialogos
                         ├──► Common phrases ──► Dialogos
                         ├──► Songs ──► Canciones ──► Cancion
                         └──► Ranking
```

Las pantallas cambian con `App.mostrar(Pantalla.LOGIN)`. Cada controlador solo escribe lo que hace distinta a su pantalla; `NivelController` hereda de `EjercicioBase`.

### Cómo se generan las oraciones (Sentences)

Las oraciones no están escritas a mano. Se arman con cuatro piezas:

- **`verbos.txt`:** el verbo con su pasado, gerundio, participio y un complemento (`video games`, `lunch`...).
- **`Sujeto`:** el pronombre y su auxiliar (`am/is/are`, `was/were`, `have/has`).
- **`TiempoVerbal`:** la estructura de cada tiempo y su marcador (`every day`, `yesterday`...).
- **`Preguntas`:** une todo: `sujeto + ___ + complemento + marcador`.

El pronombre rota entre las tarjetas y se desplaza según el tiempo verbal. Con *We* y *They* se usa una imagen de dos personas (`niveles/dosUser`) y su propio complemento. Con 15 verbos y 15 tiempos se obtienen 225 oraciones distintas. Al escribir se aceptan varias formas (`learned/learnt`) y contracciones (`she's eating`).

## Datos que guarda la aplicación

| Archivo | Contenido |
|---|---|
| `usuarios.txt` | Una línea por cuenta: `usuario;correo;sal;hash`. La contraseña nunca se guarda en texto plano. Usuario y correo no distinguen mayúsculas. |
| `datos/usuarios/<usuario>/progreso.properties` | Resumen: XP total, partidas y mejor XP por nivel. |
| `datos/usuarios/<usuario>/partidas.csv` | Historial: `fecha;nivel;xp;primer_intento;pronunciadas;saltadas;total`, una línea por partida. |
| `datos/usuarios/<usuario>/pausa-<nivel>.properties` | Partida en pausa, para retomarla después. |

Cada actividad, nivel y tiempo verbal guarda su propio progreso y su propia pausa (por ejemplo `beginner-past_simple` o `sentences-beginner-past_simple`).

## Agregar contenido

### Verbos de un nivel

Edita `src/niveles/<id>/verbos.txt` y copia la imagen en esa carpeta. No hay que tocar el código. Cada línea es:

```
verbo;traduccion;imagen.png;pasado;forma-ing;participio;complemento
```

Si una forma admite dos opciones, sepáralas con `/` (por ejemplo `learned/learnt`). El **complemento** es lo que va después del verbo en Sentences y debe coincidir con lo que muestra la imagen. Las líneas que empiezan con `#` se ignoran.

### Un nivel nuevo

1. Crea `src/niveles/intermediate/` con las imágenes y su `verbos.txt`.
2. En `modelo/Niveles.java` agrega `public static final Nivel INTERMEDIATE = cargar("intermediate", "Medium");` y súmalo a la lista `TODOS`.
3. El botón **Medium** de ElegirNivel empieza a funcionar solo (para **Hard** usa el id `advanced`). Hoy las tres dificultades usan el nivel `beginner`. El progreso, el mejor puntaje y la pausa ya se guardan por nivel.

### Un tiempo verbal

En `modelo/TiempoVerbal.java`: escribe sus respuestas en `respuestas()` y `conjugar()`, ponle su regla (sin ejemplos, para no dar la respuesta) y su marcador, y cambia su `listo` a `true`. Para moverlo a otra dificultad cambia su `Dificultad`. La pantalla ElegirTiempo tiene 5 botones; los que sobran se ocultan solos.

### Canciones

Crea `src/canciones/<id>/` con:

- `letra.lrc` (obligatorio): letra con tiempos y los verbos entre llaves, por ejemplo `[00:12.50] Yesterday I {walked} to school`. Se admiten varias respuestas con `{learned|learnt}`. Los tiempos deben ir en orden y debe haber al menos un verbo marcado.
- `audio.mp3` (opcional): sin audio la canción se juega igual, línea por línea.
- `portada.png` (opcional).

Después agrega la canción a `src/canciones/canciones.txt`. Si una canción no tiene `letra.lrc`, su tarjeta muestra "coming soon".

> Por derechos de autor, no subas audios comerciales a un repositorio público si no tienes permiso.

### Preguntas y frases

Los catálogos `src/actividades/questions_easy.tsv`, `questions_medium.tsv`, `questions_hard.tsv` y `phrases_easy.tsv` indican sus columnas en la primera fila. Separa las columnas con tabuladores y los elementos de cada lista con `||`. Conserva los identificadores y el orden de los ejercicios y las opciones, para que las pausas se puedan retomar en el mismo punto. El diseño se edita en Scene Builder abriendo `src/vistas/Dialogos.fxml`.

## Limitaciones conocidas

- La pronunciación (voz sintética) solo funciona en Windows.
- El modelo pequeño de Vosk es menos preciso con acentos fuertes, ruido o al cantar.
- La recuperación de contraseña por correo **aún no está implementada** (las librerías de JavaMail están incluidas para una versión futura).
- Existe un solo nivel de verbos (`beginner`), reutilizado por las tres dificultades, y las frases solo tienen dificultad Easy.
- El generador de oraciones no incluye el pronombre *it*.
- Los datos se guardan en archivos de texto, no en una base de datos.

## Mejoras futuras

Ranking con estadísticas y Top 3, niveles intermedio y avanzado con generador de oraciones ampliado, modo de repaso personalizado con explicación detallada de los errores, metas de aprendizaje, accesibilidad (tamaño de texto, contraste y velocidad del audio) y recuperación de contraseña por correo.

## Autores
* **Jana Carolina** (GitHub: [@janaLGtv](https://github.com)) 
* **Kevin Apaza** (GitHub: [@Kevininsertatugit](https://github.com)) 
* **Materia:** [Metodos y taller de programacion]
* **Institución:** [UMSS-Universidad Mayor de Sansimon]

## Licencia

Este proyecto fue desarrollado con fines académicos y se distribuye bajo la licencia **MIT**.
