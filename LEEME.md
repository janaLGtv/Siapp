# SiaPP: cómo está organizado

## Ranking de usuarios

El botón **Ranking** de **Actividades** abre la clasificación local de todos los usuarios registrados en esta copia de SiaPP. Muestra la posición, el nombre, la XP acumulada y las partidas completadas. Se ordena de mayor a menor XP; los empates comparten posición (1, 1, 3) y se muestran por nombre. Los usuarios que todavía no jugaron aparecen con 0 XP.

Con una sesión iniciada, tu fila queda resaltada y el resumen muestra tu posición. Los invitados pueden consultar la clasificación, pero sus partidas no se guardan. La tabla se vuelve a leer al abrirla o pulsar **Refresh**. La XP ya guardada de FlashCards, Sentences, Questions/Answers, Common phrases y Songs cuenta automáticamente, sin cambiar los archivos de progreso.

El diseño está en **src/vistas/Ranking.fxml**, el controlador en **src/controladores/RankingController.java** y la lectura y ordenación en **src/servicios/RankingUsuarios.java**.

## Preguntas y respuestas y frases de uso frecuente

**Questions/Answers** ofrece 10 escenas en cada nivel **Easy**, **Medium** y **Hard**. **Common phrases** ofrece cinco temas **Easy**, incluido **Basic conversation**, y la ronda **All topics** con los 32 retos. La interfaz, las situaciones y las pistas están en inglés.

- En **Questions/Answers**, elige u ordena la pregunta que encaja con la situación y practícala en voz alta. Cuando la app la reconoce, contesta y hace otra pregunta de la misma escena. Elige u ordena tu respuesta y dila en voz alta para completar la escena. Cada escena incluye un reto de elección y uno de ordenar palabras.
- En **Common phrases**, lee la situación y la expresión equivalente en español junto a la ilustración del tema. Elige la expresión en inglés que encaja o constrúyela con las palabras del banco. Pulsa una palabra colocada para quitarla o usa **Clear words** para empezar de nuevo. Cuando la app reconoce la expresión completa, muestra una réplica. **Change topic** vuelve al selector.
- **Clue** ofrece una pista. **Listen to example** reproduce un ejemplo completo desde el inicio de cada reto de **Common phrases** y de cada turno de **Questions/Answers**. En **Questions/Answers**, escucharás un ejemplo de la pregunta o la respuesta que te toca formular. Para practicar, pulsa **Speak**, espera «Speak now» y di la frase completa. Vosk comprueba el texto reconocido contra las variantes del catálogo. **Cancel recording** detiene la grabación.
- Un ejercicio completado da 15 XP si acertaste cada comprobación al primer intento, o 10 XP si tuviste que corregir. **Skip** avanza sin puntos.
- Con una sesión iniciada, **Pause** guarda el turno, la selección, los intentos y la pronunciación pendiente. Para retomar, elige el mismo nivel en **Questions/Answers** o el mismo tema en **Common phrases** y pulsa **Return**. Cada nivel y cada tema guarda sus propios resultados. Las pausas anteriores de **Questions/Answers** se retoman en **Easy**. **All topics** conserva el historial y las pausas de su ronda original de diez ejercicios.

Para editar el diseño en Scene Builder, abre **src/vistas/Dialogos.fxml**. Su controlador es **src/controladores/DialogosController.java**. Los catálogos **src/actividades/questions_easy.tsv**, **questions_medium.tsv**, **questions_hard.tsv** y **phrases_easy.tsv** indican sus columnas en la primera fila. Separa las columnas con tabuladores y los elementos de cada lista con `||`. Conserva los identificadores, el orden de los ejercicios y el orden de las opciones y palabras para que las pausas se puedan retomar en el mismo punto.

`CatalogoDialogos` carga esos archivos y `EjercicioDialogo` compara respuestas completas, normaliza mayúsculas y puntuación y admite las contracciones configuradas. `AudioDialogos` gestiona la grabación y su cancelación mediante `ServicioAudioDialogos`, usando el modelo Vosk existente.

Para ejecutar esta copia, abre su carpeta en Visual Studio Code y selecciona **Abrir SiaPP**. El perfil usa JavaFX 21. Guarda los cambios y vuelve a ejecutar para cargar el código y los recursos actualizados.

## Estructura

```
src/
├── app/            Lo básico de la aplicación
│   ├── App.java           Abre la ventana y cambia de pantalla
│   ├── Pantalla.java      Lista de pantallas (MENU, LOGIN, REGISTRO, ACTIVIDADES, ELEGIR_NIVEL, ELEGIR_TIEMPO, NIVEL, MICROFONO)
│   ├── Ui.java            Alertas y ayudas de interfaz (mostrar/ocultar, animar)
│   ├── Rutas.java         Dónde está la carpeta del proyecto
│   └── Archivos.java      Leer y guardar archivos .properties
├── controladores/  Un controlador por pantalla
│   ├── MenuController.java        vistas/Menu.fxml (Login / Register / Guest)
│   ├── LoginController.java       vistas/Login.fxml
│   ├── RegistroController.java    vistas/Registro.fxml
│   ├── ActividadesController.java vistas/Actividades.fxml (FlashCards, Sentences, ...)
│   ├── ElegirNivelController.java vistas/ElegirNivel.fxml (Easy / Medium / Hard)
│   ├── ElegirTiempoController.java vistas/ElegirTiempo.fxml (los 5 tiempos de la dificultad)
│   ├── EjercicioBase.java         Lo que comparten Nivel y Micrófono
│   ├── NivelController.java       vistas/Nivel.fxml (invitado y usuario)
│   └── MicrofonoController.java   vistas/Microfono.fxml
├── modelo/         Los datos del juego
│   ├── Ejercicio.java     Un verbo con su traducción, imagen, pasado, -ing, participio y complemento
│   ├── Nivel.java         Un nivel: id, nombre y lista de ejercicios
│   ├── Niveles.java       Catálogo de niveles (lee niveles/<id>/verbos.txt)
│   ├── Puntaje.java       XP, aciertos, fallos, saltados de una partida
│   ├── Dificultad.java    Easy, Medium, Hard (y qué carpeta de verbos usa cada una; hoy las tres usan beginner)
│   ├── TiempoVerbal.java  Los 15 tiempos: respuestas de FlashCards, conjugación por sujeto y pistas
│   ├── Sujeto.java        I, You, He, She, We, They (am/is/are, was/were, has/have)
│   ├── Pregunta.java      Lo que se pregunta en una tarjeta y qué respuestas acepta
│   ├── Preguntas.java     Arma la pregunta: solo el verbo (FlashCards) u oración con espacio (Sentences)
│   ├── Practica.java      Actividad y tiempo verbal que eligio el estudiante
│   └── Usuario.java       Un usuario registrado
├── servicios/      Usuarios, contraseñas y progreso guardado
│   ├── RepositorioUsuarios.java   usuarios.txt + búsqueda rápida con HashMap
│   ├── Seguridad.java             Hash de contraseñas
│   ├── Validaciones.java          Reglas de usuario, correo y contraseña
│   ├── Sesion.java                Quién inició sesión
│   └── ProgresoUsuario.java       datos/usuarios/<usuario>/ (progreso, historial, pausa)
├── voz/            Audio
│   ├── Pronunciador.java  La voz Zira dice la palabra
│   └── ReconocedorVoz.java   El micrófono (Vosk)
├── vistas/         Menu, Login, Registro, Actividades, ElegirTiempo, ElegirNivel, Nivel, Microfono (.fxml)
├── estilos/        app.css
├── imagenes/       microfono.png, murcielago.png
└── niveles/
    └── beginner/   verbos.txt (verbo, traducción, imagen, pasado, -ing, participio, complemento) + las 15 imágenes
```

## Cómo se conectan

```
Menu ──► Login ─────────┐
  │  ──► Registro ──► Login
  └──► Log in as a guest ┤
                         ▼
                    Actividades ──► FlashCards / Sentences ──► ElegirNivel ──► ElegirTiempo ──► Nivel ──► Microfono
                         │                                      Easy / Medium /  los 5 tiempos de
                         │                                      Hard             esa dificultad
                         ├──► Questions/Answers ──► ElegirNivel ──► Dialogos (Easy / Medium / Hard)
                         └──► Common phrases ──► Dialogos (Easy)

                    Songs sigue pendiente como actividad propia.
```

- Las pantallas cambian con `App.mostrar(Pantalla.LOGIN)`.
- `NivelController` y `MicrofonoController` heredan de `EjercicioBase`.
- Cada pantalla solo escribe lo que la hace distinta.

## Agregar un nivel nuevo

1. Crea `src/niveles/intermediate/` con las imágenes y un `verbos.txt`. Cada línea lleva `verbo;traduccion;imagen.png;pasado;forma-ing;participio;complemento`.
2. En `modelo/Niveles.java` agrega:
   ```java
   public static final Nivel INTERMEDIATE = cargar("intermediate", "Medium");
   ```
   Después súmalo a la lista `TODOS`.
3. Listo. El botón **Medium** de ElegirNivel empieza a funcionar solo, porque busca el id `"intermediate"`. Para **Hard** usa el id `"advanced"`.
   El progreso, el mejor puntaje y la pausa ya se guardan por nivel.

Para agregar verbos a un nivel que ya existe, solo edita su `verbos.txt` y copia la imagen. No hay que tocar el código.

## Activar otro tiempo verbal

En `modelo/TiempoVerbal.java`:
1. Escribe su respuesta en el método `respuestas()`. Por ejemplo, Past Continuous sería `"was " + gerundio`.
2. Ponle su regla, la ayuda que se ve abajo (por ejemplo `"Use was + the verb + -ing."`). Sin ejemplos, para no dar la respuesta.
3. Cambia su `false` por `true`.

## FlashCards y Sentences

- **FlashCards**: se escribe solo la forma del verbo. Por ejemplo, *eat* en Present Perfect → `have eaten`.
- **Sentences**: se completa una oración y el verbo concuerda con el sujeto. Por ejemplo, *She ___ lunch many times.* → `has eaten`.
  El sujeto cambia en cada tarjeta (I, She, They, He, We, You). El final de la oración es el **complemento** de `verbos.txt` más el **marcador** del tiempo en `TiempoVerbal.java` (*every day*, *yesterday*...).
- Las pistas solo dicen la letra inicial y cómo se forma el tiempo, nunca un ejemplo.
- Para que las oraciones coincidan con las imágenes, edita la última columna de `verbos.txt`.

Cada tiempo y actividad guarda su propio progreso y su propia pausa (`beginner-past_simple`, `sentences-beginner-past_simple`, etc.).
Para mover un tiempo a otra dificultad, cambia su `Dificultad.EASY`, `MEDIUM` o `HARD`.
La pantalla ElegirTiempo tiene 5 botones. Si una dificultad tiene menos tiempos, los botones que sobran se ocultan solos.
Si un día una tiene más de 5, agrega botones en `ElegirTiempo.fxml`, dentro de `listaTiempos`.
