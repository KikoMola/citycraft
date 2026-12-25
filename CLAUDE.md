# CityCraft

Mod de NeoForge para Minecraft 1.21.1 (Java 21), sin dependencias: un constructor de ciudades en tiempo real al estilo
de Cities: Skylines, visto desde arriba y con su propio HUD. Hermano de
[civicraft](https://github.com/KikoMola/civicraft).

Lee `docs/traspaso.md` antes de empezar: el encargo, las fases y lo aprendido en el otro mod.

## Cómo se trabaja

- Se habla en español. El código lleva los comentarios en español sin acentos, y los commits van en inglés.
- README y CHANGELOG en español con acentos, con líneas de 120 como mucho.
- Una rama por función (`feature/…`), una PR, la CI en verde, se fusiona en `main` y se sigue con la siguiente fase
  aprobada sin preguntar entre una y otra. Al acabar cada una, capturas del juego y qué viene después.
- Antes de un bloque grande nuevo se hace una propuesta con decisiones numeradas y una recomendación en cada una.
- Todo texto visible sale de `lang/es_es.json` y `lang/en_us.json`, los dos completos desde el primer día.
- Se reutilizan bloques, mobs, texturas y sonidos de Minecraft. Nada de nombres, logos ni recursos de Cities: Skylines.
- Las etiquetas y las Releases las crea el dueño desde la web de GitHub: `vX.Y.Z` en `main`, y la CI adjunta el `.jar`.
  La versión tiene que coincidir en la etiqueta, en `gradle.properties` y en `CHANGELOG.md` (`## X.Y.Z`).

## Órdenes

- `bash herramientas/comprueba.sh`: compila y pasa las pruebas (la primera vez, `LINEA=--no-daemon`, para que
  descargue).
- `. herramientas/cliente.sh`: abre el juego sin monitor, hace clics y saca capturas. Dentro está lo que hay que
  instalar.
- `bash herramientas/pr.sh "título" cuerpo.md`: abre la PR de la rama actual, espera a la CI y la fusiona.

## Reglas del código

- `core`: la simulación, en Java puro, inmutable o determinista y sin importar `net.minecraft`. Se prueba con JUnit.
- `world`: convierte el estado en bloques. `game`: servidor, guardado y órdenes. `network`: mensajes. `client`: cámara y
  HUD.
- Nada de `net.minecraft.client` fuera de `client`: haría caer un servidor dedicado.
- El servidor valida todas las órdenes. El cliente solo pide y dibuja.
