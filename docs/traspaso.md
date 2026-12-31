# Traspaso

## El encargo

En palabras de quien lo pide:

> Quiero hacer Cities Skylines. Misma base, neoforge LTS (como se diga) y version 1.21.1. Empezaria por creacion de un
> par de mapas sencillitos para probar (uno con poco relieve de terreno, unas plains, y otro algo mas complejo), sistema
> de energia y agua sencillos y primeras carreteras. Obviamente el HUD y la vista desde arriba como Cities Skylines

Es un mod para jugarse solo, sin dependencias. Se llama `CityCraft` de momento, y puede cambiar: que el nombre visible
salga siempre de los textos. El logo lo pasó el dueño (`src/main/resources/citycraft.png`). La wiki está en su propio
repositorio, `KikoMola/citycraft-wiki`, como la de civicraft: Astro, en español e inglés.

## Primeras fases

Ya están pedidas: se hacen seguidas, cada una en su rama y con su PR, y con capturas al terminar.

1. **Mapas, cámara y HUD.** Botón en el menú principal, pantalla para crear la ciudad (nombre, mapa, semilla) con vista
   previa, y dos mapas: una llanura con poco relieve y otro con colinas, río y costa. Vista desde arriba con
   desplazamiento, zoom y giro. HUD con la barra de herramientas abajo, el dinero, la población, la fecha y pausa con
   tres velocidades. Guardar y continuar.
2. **Primeras carreteras.** Trazar arrastrando, con vista previa del recorrido, el coste y lo que lo impide. Cruces que
   se unen solos, cuestas, puentes sencillos y demoler.
3. **Energía.** Una o dos centrales, tendido eléctrico y una capa que enseña qué está conectado.
4. **Agua.** Bomba en la orilla, tuberías bajo las carreteras o trazadas aparte, desagüe y su capa.

Después toca **una propuesta para planear juntos** lo siguiente: zonas residencial, comercial e industrial con su
demanda, edificios que crecen, vecinos y tráfico, servicios, impuestos y presupuesto.

Decisiones que conviene tomar pronto, porque lo condicionan todo. Elige una con criterio y cuéntala al enseñar la fase:

- **Cuadrícula o trazado libre.** Con bloques, lo más limpio es una cuadrícula propia (por ejemplo, celdas de 4 o 5
  bloques) y carreteras a 0, 45 y 90 grados. Las curvas libres quedan dentadas.
- **Escala.** Cuánto ocupa una casa y un carril, para que la ciudad se lea desde lejos y quepa en la distancia de
  renderizado.
- **El estado manda y los bloques lo siguen.** Una sola fuente de verdad en `core`; los bloques se calculan a partir de
  ella.

## Segundo bloque

Lo que ha decidido el dueño, en el orden en que se hace. Cada punto va en su rama y con su PR.

1. **Viento y torre de agua.** Hecho. Los aerogeneradores dependen del viento de cada zona, no de la altura, con su vista. La
   torre de agua sirve para empezar sin bomba.
2. **Zonas y edificios que crecen.** Hecho. Residencial y comercial de baja y de alta densidad, e industria. **Un solo edificio
   por zona**: las variantes y los niveles, cuando el juego funcione. Crecen con calle, luz, agua y demanda, y se
   abandonan si algo falta mucho tiempo. Tres barras de demanda, que se irán equilibrando.
3. **Presupuesto.** Hecho. Impuesto por zona, gasto mensual y préstamo. Quedarse en negativo tiene que tener castigo, para que
   la gente gestione bien: perder la partida, pero solo cuando la ciudad haya avanzado.
4. **Carreteras.** Hecho. Con y sin aparcamiento a los lados, con carril bus, y rampas y pasos elevados para la autopista.
5. **Tráfico y autobús.** Hecho. El autobús va siempre por el carril bus si lo hay. Vecinos: cifras y algún aldeano paseando,
   que seguir a cada uno baja el rendimiento.

Que las calles lleven la tubería debajo le ha gustado: no se toca.

## Tercer bloque

Aprobado por el dueño, en este orden. Cada punto va en su rama y con su PR.

1. **Valor del suelo, contaminación y vistas.** Hecho. De 0 a 100 en cada celda. Sube con los servicios, las plazas, el
   transporte y el desarrollo; baja con la contaminación, la basura, el crimen y los atascos. Mueve los impuestos entre un 30 % menos
   y un 50 % más, y dónde crece antes la ciudad. Más adelante decidirá los niveles. Todas las vistas, en un botón.
2. **Basura.** Hecho. Vertedero, planta de reciclaje e incineradora, que da poca luz, contamina y sirve para empezar.
3. **Policía.** Hecho. Comisaría de barrio, central y cárcel.
4. **Salud.** Hecho. Clínica, centro de salud, hospital, cementerio y crematorio.
5. **Educación.** Hecho. Escuela infantil, primaria, instituto y universidad. Con estudios se pagan más impuestos y los comercios
   rinden más.
6. **Tranvía**, hecho: rojo, bajo y articulado, sin logos ni nombre. **Va por las calles**, con tres carreteras nuevas: avenida
   con doble vía central; calle de un carril por sentido con vía única central; y la misma con la vía única a un lado y
   aparcamiento al otro. Estaciones: final e intermedia. La línea se crea sola al unir dos finales por la vía.

Para todos: el alcance va por las calles y con un máximo de vecinos; no hacen falta hasta unos 200 vecinos; lo mediano se
desbloquea hacia los 300 y lo grande hacia los 1.000; si faltan, bajan el valor y la demanda, y solo la basura sin recoger
y los muertos sin enterrar vacían edificios. Los vehículos de los servicios son decorativos. Un botón «Servicios» con
pestañas y otro de «Transporte» con el bus y el tranvía. Los bomberos, para otro bloque, con los incendios.

## Cuarto bloque

Aprobado por el dueño, en este orden. Cada punto va en su rama y con su PR.

1. **Niveles de edificios.** Hecho. Tres por zona, que suben con el valor del suelo y los estudios.
2. **Más variedad.** Hecho. Dos o tres edificios distintos por zona y nivel.
3. **Incendios y bomberos.** Hecho. Parque pequeño y central; sin ellos, el fuego puede pasar al edificio de al lado. Pocos
   incendios, y nunca en pueblos de menos de 200 vecinos.
4. **Parques y ocio.** Hecho. Parque infantil, parque grande y campo de deportes.
5. **Noche, sol y sombras.** Hecho, con lo que pidió el dueño:
   - Un día dura **30 segundos a velocidad x1** (antes, 2). El dinero y el crecimiento no pueden ir 15 veces más lentos:
     hay que separar su ritmo del calendario.
   - El sol está **fijo por defecto**. Un menú deja moverlo, para hacer tomas de cine, y otra opción hace que siga la
     hora de la ciudad.
   - Las **luces y las sombras** tienen que responder a donde esté el sol. Ventanas y farolas encendidas de noche, solo
     como decoración y con opción de quitarlas.

## Quinto bloque

Aprobado por el dueño, en este orden. Cada punto va en su rama y con su PR.

1. **Objetivos de ciudad.** Hecho. Hitos por población que dan dinero y desbloquean edificios, en lugar de los límites
   sueltos de antes.
2. **Barrios.** Hecho. Pintar una zona, ponerle nombre y darle tres o cuatro normas propias.
3. **Rotondas y semáforos.** Hecho. Las rotondas son **prefabricadas**: el dueño no quiere que se tracen, porque en bloques es
   complicado. Un par de modelos listos para colocar. Los semáforos salen solos en los cruces grandes.
4. **Sonido.** Hecho. Tráfico, pájaros, obras y sirenas según lo que se tenga cerca, con sonidos de Minecraft y su volumen.
5. **Equilibrio y primeros pasos.** Hecho, a falta de lo que diga el dueño al jugar. Una guía corta para la primera ciudad y un repaso de la dificultad.

## Sexto bloque: la 0.2

El encargo: cinco diseños más por cada nivel y densidad en vivienda y en comercio, separar del comercio genérico el de
ocio y el de cultura, y al menos veinte zonas comunes. La rama es `version/0.2.0`, y no se fusiona hasta que esté
publicada la 0.1.0.

| Qué | Cuentas | Diseños |
| --- | --- | --- |
| Vivienda | 2 densidades × 3 niveles × 5 | 30 |
| Comercio genérico | 2 × 3 × 5 | 30 |
| Ocio | 2 × 3 × 5 | 30 |
| Cultura | 2 × 3 × 5 | 30 |
| Industria | 3 niveles × 5 | 15 |
| Oficinas | 5 niveles × 5 | 25 |
| Zonas comunes | 6 parques, 7 de deporte y 8 monumentos | 21 |

- El ocio y la cultura son zonas y no una norma de barrio: se eligen y se ven como las demás, y cada una tiene su
  demanda. El impuesto es el del comercio, para no llenar el presupuesto de barras.
- La diferencia tiene que notarse al jugar: el ocio deja más y molesta; la cultura deja menos y mejora el barrio. Varios
  juntos no suman, o una calle de bares hundiría todo a su alrededor.
- Las **oficinas** son la cuarta zona, junto a vivienda, comercio e industria, y no una variante del comercio: así lo pidió
  el dueño. No tienen densidades y llegan al nivel cinco (`BuildingKind.grades`); lo demás se queda en tres. La norma
  «Sin torres» de los barrios no las deja crecer.
- El ocio, la cultura y las oficinas suben de nivel mientras se pidan, aunque sobren empleos. Las tiendas y las fábricas
  siguen mirando si hay gente para trabajar en ellas.
- Hay un pintor por clase (`Homes`, `Flats`, `Shops`, `Stores`, `Venues`, `Resorts`, `Galleries`, `Museums`, `Factories`,
  `Offices`, `Commons`) sobre `Plan`, que tiene las piezas comunes: fachadas, tejados, terrazas y jardines.
- `Silhouette` saca la versión lejana de los propios bloques. Un diseño nuevo no hay que dibujarlo dos veces.
- `DesignTest` pinta todas las formas con los bloques del juego: que quepan en su solar, que no haya dos iguales y que no
  pasen de 96 de alto.
- Las zonas se guardan en cuatro bits, con los números en negativo para distinguirlos de los de la 0.1.
- El mundo mide 208 de alto en vez de 160: un rascacielos en una colina se salía.

## Séptimo bloque: la 0.3

El encargo: industria especializada, más allá de lo habitual en el género. **La rama `version/0.3.0` no se fusiona hasta
que el dueño haga su primera partida larga y lo diga.** Lo que pidió:

- Primero se saca la materia prima y se decide qué parte se exporta; con el resto se fabrican bienes, y se elige cuáles.
- La especialidad se da con la herramienta de barrios sobre zona de industria normal. Los yacimientos no se agotan.
- Que se use siempre que se pueda el producto local. Habrá industrias que necesiten cosas de varias ramas, y tocará
  importar lo de las que aún no estén abiertas.
- Nada de ventajas para la ciudad (abaratar obras): en su lugar, tiendas que venden según la demanda y producción
  ajustada a mano.
- Almacenes genéricos de tres tamaños y al menos uno por producto. Unos 99 edificios. Cada rama ensucia distinto.
- Fuera de esta versión: trenes de mercancías y puertos.

| Rama | Desde | Saca | Fabrica | Le hace falta de otras |
| --- | --- | --- | --- | --- |
| Forestal | Pueblo | Troncos (bosque) | Tablones, leña | |
| Agrícola | Pueblo | Cosecha (tierra fértil) | Harina, tela | |
| Pesquera | Pueblo | Pescado (caladero) | Congelados, harina de pescado | |
| Minera | Villa | Mineral | Carbón, cobre | |
| Cantera y cemento | Villa | Piedra | Hormigón, vidrio | |
| Alimentaria | Villa | | Pan, conservas, platos preparados | Harina, pescado, latas, cosecha, congelados, plástico |
| Papel y muebles | Villa | | Papel, muebles | Troncos, tablones, tela |
| Petrolera | Ciudad | Crudo | Gasolina, diésel | |
| Metalúrgica | Ciudad | | Acero, latas | Mineral, carbón |
| Química | Gran ciudad | | Plástico, fertilizante | Crudo, harina de pescado |
| Maquinaria | Gran ciudad | | Maquinaria, vehículos | Acero, cobre, plástico, vidrio |

### Decidido en la industria

- `Trade` no guarda nada: sale de la ciudad, como `Accounts`. Lo único que se guarda es `Industry`: el plan y lo que hay
  en los almacenes, en centésimas de unidad.
- `Good` va en orden de fabricación, así que basta recorrerlo una vez. Un empleo ocupado saca o fabrica una unidad al
  día.
- El reparto de lo hecho es siempre el mismo: fábricas de casa, tiendas, y lo que sobra se guarda o se exporta. Importar
  cuesta un 25 % más que el precio de fuera, y vender en una tienda deja un 50 % más.
- El plan de una materia prima es el tanto por ciento que se exporta sí o sí, y de entrada es 0: primero, las fábricas
  de casa, y lo que sobra se exporta igual. El de lo demás, el empeño que se le pone frente a
  lo otro que hace su rama. Se cambia de diez en diez.
- El precio de fuera sube y baja un 18 %, cada cosa a su ritmo. Los almacenes guardan por debajo de 100 y sueltan por
  encima de 105. El sitio propio de una mercancía se llena antes que el de todo.
- Los yacimientos salen de la semilla y no tocan el terreno: las partidas de antes también los tienen. De cada uno hay
  cuatro manchas, y la primera cae cerca del principio. Se pesca desde la orilla.
- Al dar una especialidad, las fábricas que ya había se van convirtiendo poco a poco; al quitarla, vuelven.
- Los edificios de cada rama son `BuildingKind` de la zona de industria, y se dibujan en `Woods`, `Fields`, `Harbours`,
  `Pits`, `Oils` y `Metals`; los almacenes y las tiendas, en `Depots`. Las piezas comunes están en `Yard`.
- `Utilities.buildings()` va siempre en el mismo orden: antes cambiaba de una ejecución a otra, y había una prueba que
  fallaba de vez en cuando.
- Mientras se da una especialidad, los barrios se pintan solo por el borde, para ver los yacimientos que hay debajo.

## Octavo bloque: la 0.4

Aprobado por el dueño, en este orden. Cada punto va en su rama y con su PR.

1. **Mejorar lo ya hecho y carreteras nuevas.** Hecho.
2. **Túneles** con sus bocas, y una vista subterránea que usará también el metro. Hecho.
3. **Cruces.** Lo pidió así: en el juego original era horrible y hacía falta un mod (Traffic Manager: President Edition)
   para elegir qué hace cada carril. Se elige a dónde va cada carril, y se ponen semáforos, stops o preferencia. **Los
   tiempos de los semáforos, no**: es demasiado. Además, tres enlaces de autopista prefabricados: diamante, trompeta y
   trébol. Hecho, siguiendo tres capturas que mandó del mod. La trompeta es un enlace en T sin lazo.
4. **Transbordos, panel de líneas y billetes**, con un precio por tipo de transporte y sin cocheras. Hasta 16 líneas. Hecho.
5. **Metro**, desde los 1.000 vecinos. Hecho.

## Noveno bloque: la 0.5

Aprobado por el dueño, en este orden. La idea es que la ciudad deje de depender solo de la autopista.

1. **Vías y tren de pasajeros**, con los arreglos de la 0.4 por delante: coches que se solapan al girar y el metro, que
   perdía demasiado. Hecho.
2. **Tren de mercancías.** Cada terminal quita camiones de la autopista y abarata lo que se importa, con un tope al día.
   El juego elige solo el camino más barato. Hecho.
3. **Barcos.** Ferry por líneas y barcazas bajas en los dos mapas; barcos grandes, solo en el mar. Hecho.
4. **Aeropuerto**, de una pieza y en dos tamaños: aeródromo (20 × 8 celdas) y aeropuerto (32 × 12). Hecho.
5. **Visitantes y equilibrio.** Llega gente de fuera en tren, barco y avión, gasta en la ciudad y va a los monumentos.
   Hecho.

- **No hay pasos a nivel**: el dueño los ve complejos. Una vía y una carretera solo se cruzan por puente o por túnel.
- Las vías son siempre dobles y se trazan libres. Si llegan al borde del mapa, quedan unidas con el exterior.
- Las líneas de dentro las hace el jugador; los trenes de fuera llegan solos.
- Se abre con 500 vecinos el tren, la terminal de mercancías y el ferry; con 1.000, el puerto de carga y el aeródromo; con
  2.000, el aeropuerto grande.
- Fuera: señales y horarios de tren, diseñar aviones o barcos, metro en superficie, taxis, monorraíl, teleférico y cocheras.
- **Hasta la 1.0 no hay que cuidar las partidas de versiones anteriores**: aún no juega nadie. El guardado puede cambiar.

## Décimo bloque: la 1.0

Aprobado por el dueño, en este orden.

1. **Modo creativo**, elegido al fundar y sin vuelta atrás, y los viajes al trabajo a todos los edificios. Hecho.
2. **Comprar terreno por casillas.** Lo pidió al aprobar el plan. Su vista, con menos detalle, para no ahogar el PC.
   Hecho.
3. **Logros**: contadores de la ciudad, y una segunda pestaña en el panel de objetivos (O). Hecho.
4. **Diez maravillas**, una de cada por ciudad y caras. Cada una se abre con su logro, sin pedir además vecinos, y tiene
   un efecto en toda la ciudad. Primero cinco: Instituto de la Vida (enterrar a 2.000), Estadio Olímpico (12 sitios de
   deporte y el estadio), Gran Biblioteca (3.000 graduados), Torre Vigía (15 incendios apagados) y Palacio de Justicia
   (60 días con policía en toda la ciudad). Hecho.
5. Las otras cinco: Gran Intercambiador (50.000 viajeros), Palacio de Exposiciones (20.000 mercancías exportadas), Árbol
   Milenario (30 parques y poca contaminación), Corona Solar (60 días sin carbón) y Gran Noria (50.000 visitantes).
   Hecho.
6. **Equilibrio, repaso, versión 1.0.0 y wiki.** Un hito más, hacia los 8.000 vecinos, si se ve que se puede llegar.
   Hecho: se llega a 10.000 con el terreno comprado, y el hito es la megalópolis.

- Las cifras de los logros son orientativas y se ajustan probando.
- **Desde la 1.0.0 las partidas son compatibles**: las versiones nuevas tienen que abrir las ciudades antiguas.

## Decidido en el modo creativo

- Es un dato del presupuesto (`Budget.creative`). La ciudad deja siempre la caja en `Budget.ENDLESS` al crearse, así que
  ninguna obra tiene que mirarlo; `reached` dice que sí a todo y `isGrown`, que no.
- Los puestos se siguen celebrando por los vecinos, pero sin premio ni lo que abren.

## Decidido en el terreno

- **Las casillas** (`core/Parcels`) miden 32 celdas, y hay 5 por 5. Van dentro de `RoadNetwork`, porque casi todo lo que
  pregunta si un sitio es de la ciudad ya tiene la red a mano (`owns`). `Grid.contains` dice si algo cae en el mapa, y
  `Parcels.contains`, si además es tuyo: para construir vale solo lo segundo.
- **El terreno de siempre no se mueve**: lo nuevo está en coordenadas negativas o de más de 95. El agua, la autopista y el
  punto de partida salen de `Grid.HOME`, así que cada semilla da el mismo sitio que antes.
- Fuera de lo comprado se ve el paisaje, pero no se prepara de antemano: `BlockLand` lo hace al mirarlo y lo olvida.
- **La vista de casillas** (`client/LandTool`) sube la cámara a 2.250 bloques y solo dibuja `FarLand`: ni bloques, ni
  coches, ni sombras. Al salir se vuelve adonde se estaba. Fuera de esa vista no hay nada de poco detalle.
- Una vía llega al exterior si desde su casilla se sale del mapa en línea recta sin volver a pisar terreno propio ni cruzar
  la autopista (`Rail.leadsOut`). El tramo de fuera son vías de verdad, así que al comprar la casilla ya están puestas.

## Decidido en los logros

- **`core/Feat`** dice qué se cuenta y hasta dónde, y `core/Feats`, por dónde va la ciudad. Van dentro del presupuesto, que
  ya viaja al cliente en cada turno.
- Hay tres clases: lo que se suma (en partes de unidad, para no perder lo poco de cada turno), los días seguidos, que
  vuelven a cero al fallar y cuentan desde los 500 vecinos, y lo que se tiene ahora.
- Cada día se muere y acaba los estudios uno de cada cien vecinos atendidos. Son cifras para contar: no quitan a nadie.
- Medido con unos 900 vecinos: al día, 8 entierros, 17 graduados, 250 viajeros y 107 mercancías; con todos los monumentos,
  750 visitantes. Los incendios son tan pocos que la meta bajó de 100 a 15.

## Decidido en las maravillas

- Son edificios de `BuildingKind` sin zona ni servicio. `Feat.wonder` dice cuál abre cada logro, y `Budget.allows` si algo
  se puede construir ya, sea por los vecinos o por un logro. Se dibujan en `world/Wonders`.
- **Las que dan un servicio lo dan en `Coverage`**: después de repartir lo de siempre, atienden a quien se haya quedado sin
  él, esté donde esté. Así, los edificios normales siguen contando y nada más tiene que saber que existen.
- Las demás preguntan a `Coverage.has` donde toca: el árbol en `Land`, el palacio en `Trade`, y la noria y el intercambiador
  en `Traffic`, que por eso recibe la cobertura. La corona es una central más (`isPlant`).
- Sin luz o sin agua no hacen nada. `Coverage.has` dice si una funciona.
- Para añadir otra: `BuildingKind` (con su `group` y su `beauty`), `Feat.wonder`, `UtilityTool.Mode`, `Wonders`, su icono y
  sus textos. `DesignTest` comprueba que quepa en su solar y en el mundo.

## Decidido en los objetivos

- **`core/Milestone`** sale del máximo de vecinos que ha tenido la ciudad (`Budget.peak`), así que no se guarda y no se
  pierde al encoger. Lo que abre cada uno está en `BuildingKind.from` y `Loan.from`.
- El premio se da en `Simulation.books` al pasar de uno a otro. Una partida que ya lo había pasado no lo cobra.
- Se puede quebrar desde `Milestone.CITY`. Un servicio nunca se echa en falta antes de poder construirse: hay una prueba.

## Decidido en los barrios

- **`core/Districts`** guarda el número de barrio de cada celda y la lista de barrios. Un edificio es del barrio en el que
  tiene la esquina (`Building.key`). Un barrio existe desde que se pinta la primera celda hasta que se borra.
- **`core/District.Rule`** son las normas, con sus cifras. Actúan en `Accounts` (impuestos y cuidado), `Land` (valor y
  suciedad) y `Simulation.grow` (torres). Las torres que ya hay se quedan.
- Se pintan con la herramienta de zonas, en su segunda pestaña (`client/DistrictTool`). El nombre se manda al dejar de
  escribir, y mientras se escribe las teclas no hacen nada más.

## Decidido en las rotondas

- **Prefabricadas**, como pidió el dueño: se colocan enteras y se demuelen enteras. Cada modelo es una clase de `RoadType`
  con `ring` (a cuántas celdas del centro va su anillo). Para añadir otro del mismo tamaño: la clase, `WorksPainter.island`,
  su color en `CityScreen.ringIcon` y los textos.
- **`core/Roundabout`** no se guarda: `RoadNetwork` la reconoce por sus tramos. En la red es un octógono de un solo sentido;
  la calzada, la pintura y los coches van en círculo (`Landscape.Mix`, `RoadMarks.round`, `Mover`).
- **`core/RoundaboutDraft`** quita el cruce que queda dentro y se une a las calles que llegan a sus entradas. A una rotonda
  solo se llega por ellas, y nada pasa por dentro ni por encima.
- **Semáforos** (`RoadNetwork.hasLights`): donde a una avenida se le une otra calle. En `Traffic` quitan un cuarto de lo que
  cabe al llegar; las rotondas, nada. Las luces son del cliente (`TrafficScenery.light`), con el reloj de los tranvías.

## Decidido en el sonido

- **`core/Ambience`** dice cuánto se oye cada cosa, de 0 a 1, según lo que hay bajo la cámara y su distancia. Los sonidos
  (`client/Soundscape`) son de Minecraft y van pegados a la cámara, que está demasiado alta para los que tienen sitio.
- En pausa callan los coches, las obras y las sirenas; los pájaros y el agua, no.
- Se puede comprobar sin altavoces: `herramientas/cliente.sh` graba lo que suena a un WAV. Los pájaros son un loro agudo, y
  su archivo es muy flojo: por eso su volumen es más alto que el de lo demás.

## Decidido en los primeros pasos

- **`core/FirstStep`** sale de la ciudad y no se guarda. Al llegar a pueblo se acaba. Si se quita, no vuelve en ninguna
  ciudad hasta que se pida desde los controles (`SunOptions.GUIDE`).
- **La dificultad se midió** con un jugador automático que paga todo, con cuatro semillas, prudente y lanzado: cien vecinos
  hacia el día 4, apuros entre los días 20 y 50, y beneficios desde unos 350 vecinos. No quebró ninguna de las ocho.
- **Lo que hundía todas las partidas** hacia el día 130 era un vertedero lleno del que nadie avisaba. Por eso `City.filling`
  avisa al 85 %. Los números no se tocaron.

## Decidido en la fase 1

- **Cuadrícula de celdas de 8 bloques** (`core/Grid`), media chunk: una celda es una calle de dos carriles con aceras o
  el solar de una casa pequeña. El terreno del principio tiene 96 por 96 celdas (768 bloques) y empieza
  en el bloque 0, 0. El mapa entero va de la celda −32 a la 127.
- **El terreno es una función de la semilla** (`core/Terrain`), que calculan igual el servidor y el cliente. No viaja.
- **Lo lejano es una malla** (`client/FarLand`): se dibuja antes que los chunks y luego se borra la profundidad, así que
  cualquier bloque la tapa. Lo que se construya tendrá que salir también en ella.
- **Un turno son 40 pasos** (2 segundos a x1): cada uno, la ciudad crece, vive y hace cuentas. Un día son 15 turnos, 30
  segundos, y solo sirve para la fecha y para dar las cifras del presupuesto. La velocidad dice cuántos pasos se dan por
  tick (1, 3 u 8).

## Decidido en la fase 2

- **Clases de carretera** (`core/RoadType`): las pidió el dueño como primeras de prueba, y se irán añadiendo más. Todas
  ocupan un número impar de celdas (1 o 3), así el eje va siempre por el centro de una y empalman entre sí.
- **La red** (`core/RoadNetwork`) son tramos entre celdas vecinas, en ocho direcciones, y una altura por celda. Las obras
  se calculan en `core/RoadDraft`, igual para la vista previa del cliente que para la orden en el servidor.
- **`core/Landscape`** dice qué hay en cada columna: desmontes, terraplenes, puentes y calzada. De él salen los bloques,
  la malla lejana y por dónde pasa el ratón. Lo que se construya después entra por ahí.
- **Los bloques los pone cada cliente** (`client/CityWorks`): el mundo guardado solo lleva el terreno virgen.
- **La pintura del asfalto** (`client/RoadMarks`) es una malla, no bloques: así las líneas salen finas y rectas.

## Decidido en la fase 3

- **Los edificios** (`core/Building`) ocupan celdas enteras y allanan su solar. Sus clases están en `core/BuildingKind`.
- **El tendido** (`core/Utilities`) guarda solo los cables: donde acaba uno hay un poste. Un cable mide 5 celdas como
  mucho, y un poste o una central dan luz a 4 celdas a la redonda.
- **La corriente va por zonas** (`PowerStatus`), como pidió el dueño: 4 celdas alrededor de centrales y postes y 3 de los
  demás edificios (`RELAY`), y las que se tocan son una red. Los cables solo unen zonas separadas. La red es una inundación
  por celdas, y si falta luz se apaga primero lo que queda a más pasos de una central.
- **Los edificios se colorean enteros** en las capas (`UtilityScenery.shell`) con las alturas que ya calcula `SunLight`.
- **`core/PowerStatus`** calcula a dónde llega la corriente. No se guarda: sale de lo construido, igual en los dos lados.
- **Consumen las farolas**, y desde la fase 4 también las bombas, los desagües y las fuentes. El gasto diario de
  cada uno es `BuildingKind.upkeep`.
- Las carreteras, los edificios y las zonas se mandan solo con lo que cambia.

## Decidido en la fase 4

- **Las calles llevan tubería debajo.** Las tuberías sueltas solo unen con ellas las bombas, los desagües y otros barrios,
  y pasan por debajo de todo.
- **`core/WaterStatus`** se calcula después de la electricidad: una bomba o un desagüe sin luz no cuentan. Lo que corre
  por una red es lo menor entre lo que sacan sus bombas y lo que tragan sus desagües.
- **La fuente** es el primer edificio que gasta agua, para que se vea si llega. Los que vengan después van a
  `BuildingKind`, con su consumo de luz (`load`).
- **`client/UtilityTool`** lleva las herramientas de luz y de agua, y `client/UtilityScenery`, sus capas.
- Lo que va en la orilla se engancha solo al hueco más cercano (`BuildingDraft.near`).

## Decidido en las zonas

- **`core/Zones`** guarda la zona de cada celda. Se puede marcar hasta 4 celdas desde una calle recta; en las diagonales
  aún no crece nada. Una obra encima no borra la zona: vuelve a verse si se quita.
- **`core/Simulation`** hace pasar el tiempo: una vez por turno mueve a los vecinos, abandona lo que lleva mucho sin algo y
  levanta edificios nuevos. Es determinista: la misma ciudad da siempre la misma, vaya a la velocidad que vaya.
- **`core/Demand`** sale de los edificios y de la población, así que no se guarda ni se manda. Sus números están arriba
  del archivo: son los que hay que tocar para equilibrarla.
- **`core/Life`** lleva los vecinos de cada edificio y los turnos que está sin algo, con los plazos del abandono.
- **Los edificios que crecen** son `BuildingKind` con `zone`, y miran a su calle (`Building.facing`). Se pintan en
  `world/ZonePainter`, siempre con la calle delante, y él los gira. Para añadir variantes: ahí, en `BuildingKind.of` y en
  `client/FarLand`, que es como se ven de lejos.
- **Solo crece lo que cabe en su red** (`PowerStatus.spare`, `WaterStatus.spare`): si no sobra, el nuevo dejaría a secas al
  más lejano. `core/Stall` dice por qué no crece algo que se pide, en la ciudad y en cada solar.
- **Las obras** (`world/Rise`, `client/Sites`) son solo del cliente y no se guardan: salen de los bloques del edificio
  terminado, así que uno nuevo no necesita nada. La simulación cuenta el edificio desde el primer día, salvo que en una
  vivienda no entra nadie hasta acabarla (`Life.rising`, con los vecinos en negativo). A x3 van a 2,5 y no a 8, o no se
  verían. Las grúas y las excavadoras se dibujan con cajas, como los coches.
- **Un poste ocupa su celda** y puede partir un solar: conviene llevar el tendido por el fondo de la manzana.
- Las mallas lejanas y las capas se rehacen por turnos (`client/TiledMesh`), para que una ciudad que crece no dé tirones.

## Decidido en el presupuesto

- **`core/Accounts`** dice lo que entra y sale al día con la ciudad como está. No se guarda. Se cobra en cada turno, un
  quinceavo, sin perder el resto. Un empleo sin nadie que lo ocupe no paga impuestos.
- **`core/Budget`** guarda lo que sí hay que recordar: impuestos, préstamo, días en números rojos, los vecinos que ha
  llegado a tener y si ha quebrado. Viaja en cada `Pulse`.
- **Perder**: doce días seguidos debiendo, pero solo si la ciudad ha llegado a 500 vecinos (`Budget.GROWN`). Quebrada, se
  queda parada y el servidor no acepta órdenes.
- **Equilibrio**: un barrio con carbón pierde dinero hasta unos 250 vecinos, y con 600 deja unos 1.850 al día.

## Decidido en las carreteras

- **Las variantes** son clases de `RoadType` con su `base` y su `extra` (aparcamiento o carril bus), que ocupa una franja
  junto a la acera. En las de un sentido va solo a la derecha de quien circula.
- La calle con aparcamiento y las avenidas ocupan tres celdas; las de un sentido con algo al lado, una. Junto a un cruce
  no se aparca: la acera avanza.
- Las clases se guardan por su orden en el enum: las nuevas van siempre al final.
- **`street` y `buildable`**: una autopista y una rampa se construyen, pero no son calles: no llevan agua ni luz, ni da a
  ellas ningún edificio.
- **Un paso elevado** es un nodo con el bit `Road.UP`: está en la misma celda que el de abajo, pero es otro. Solo hay dos
  pisos. `Landscape.Column` lleva el de encima en `over`, y `RoadNetwork.around` da los tramos de los dos.
- **Las rampas** (`RoadDraft.rampWay`) deciden su sentido por el lado de la autopista del que salen: se conduce por la
  derecha. Para la autopista no son un cruce (`RoadNetwork.main`).
- **El primer enlace** lo pone `core/Highway` al fundar: prueba los recorridos de mejor a peor hasta que cabe. La cámara
  de una ciudad nueva empieza mirándolo.
- A la autopista se le une cualquier carretera en cualquier celda, porque así lo quiere el dueño. Con una calle a ras hay
  un cruce normal, con la mediana abierta; con rampas, no.
- Lo que hay de autopista fuera del mapa no se puede demoler. El mantenimiento de las autopistas no lo paga la ciudad.

- **`core/RoadUpgrade`** cambia de clase una vía de un cruce al siguiente. Lo que ha crecido solo y estorba, o se queda sin
  calle, se derriba; lo que ha puesto el jugador lo impide. Trazar por encima, en cambio, nunca estrecha nada.
- **`RoadType.isHighway`, `isAvenue` y `hasCars`** en lugar de comparar con una clase: hay varias de cada.
- Un camino de tierra no tiene losas y sube de bloque en bloque (`Landscape.Mix.deck`).
- La calle peatonal está en la red, pero tan lenta que solo se usa para llegar a una puerta, y no suma tráfico.
- Las bicis salen de los viajes que no cogen nada más, según cuánto carril bici hay por el camino (`Traffic.Graph.cycles`).

## Decidido en los cruces

- **`core/Crossing`** es lo que se ha decidido en un nodo, y va en `RoadNetwork`: así lo ven igual el tráfico, los
  semáforos y el dibujo. Lo que no se toca lo pone `core/Lanes.normal`, y no se guarda.
- Una **unión** es un número: brazo y carril de entrada, brazo y carril de salida. Los brazos se nombran por su dirección, y
  los carriles, de izquierda a derecha. El carril bus y las bicis no cuentan.
- Al cambiar las calles de un cruce, sus carriles vuelven a lo normal; las señales se quedan.
- **`Traffic.queues`**: cada uno coge el carril menos lleno de los que le llevan, y la espera la dice el grupo de carriles más
  cargado. Un semáforo deja pasar un 75 %; un ceda y un stop, según lo llena que esté la vía con preferencia.
- **`client/JunctionTool`** tiene la elección y **`JunctionLines`** la dibuja encima de todo, sin mirar la profundidad.
- **`core/Interchange`**: los enlaces son una lista de carreteras que se construyen de una en una en una ciudad de prueba. Una
  prueba comprueba que desde cada punta se llega a todas las demás.

## Decidido en los túneles

- **Un túnel** es como un paso elevado hacia abajo: sus nodos llevan el bit `Road.DOWN`. Un tramo con un solo extremo así
  es la zanja que baja hasta la boca (`isUnder`); con los dos, va enterrado (`isBuried`) y para lo de arriba no existe.
- `RoadDraft.tunnel` decide la altura: seis bloques por debajo de lo que tenga encima, sin subir por las colinas.
- **`Landscape.Column.under`** es lo que hay debajo de una columna. Por detrás de la boca el terreno no se toca.
- **`client/Underground`** pone un velo sobre la escena y pinta los túneles sin mirar la profundidad.
- Hay una sola planta bajo tierra para las carreteras: dos túneles no se cruzan.

## Decidido en el tráfico

- **`core/Traffic`** no sigue a nadie: reparte los viajes entre las viviendas y los trabajos, y entre las
  fábricas y el borde del mapa, por el camino más corto. Va de tramo en tramo y no de cruce en cruce, porque así se sabe
  qué giros se pueden hacer (`turns`): en la autopista no se cruza la mediana.
- El servidor lo calcula cada cinco turnos y guarda solo el atasco (`City.jam`), que baja la demanda. El cliente lo calcula
  aparte, en otro hilo, para pintarlo.
- **`client/TrafficScenery`** pone coches solo cerca de la cámara, donde hay carga, y siguen por donde más va. No son
  nadie: aparecen y desaparecen. Los aldeanos son entidades que no están en el mundo, solo se dibujan.
- Lo que cabe en cada carretera y por dónde van sus carriles está en `RoadType` (`capacity`, `lanes`).
- **Cada vivienda manda gente a cuatro trabajos** (`Traffic.choose`), más a los grandes. Se eligen con un número fijo por
  pareja de casa y trabajo, así que levantar un edificio no cambia adónde van los demás. Los caminos se buscan para 48
  sitios como mucho: si hay más, los de una misma manzana comparten el suyo. Los giros permitidos se calculan una vez por
  red, que es lo que más tarda.

## Decidido en el autobús

- **`core/BusLine`** son solo las paradas. La vuelta que da la busca `Traffic.route`, que prefiere los carriles bus
  aunque dé un pequeño rodeo; si se corta una calle, la línea se queda sin servicio, pero no se borra.
- Coge el autobús quien tiene una parada de la misma línea a ocho celdas de casa y del trabajo: tres de cada diez, y
  hasta seis si toda la vuelta va por carril bus. Esos viajes ya no cargan las calles (`Traffic.board`).
- Un autobús por cada dos paradas. Cuestan dinero al día, y no se cobra billete.

## Decidido en los transbordos

- **`core/Passengers`** busca para cada vivienda y sitio de trabajo el camino más corto a pie y con hasta tres líneas. Se
  calcula desde el sitio de trabajo, en vueltas, así vale para todas las viviendas.
- De los que pueden, sube una parte: según lo cómodo que es cada transporte, menos un 9 por transbordo, y según lo que se
  tarda frente al coche y lo que cuestan los billetes. Lo que se espera depende de los vehículos de la línea.
- **`core/Transit`** guarda los precios y lo que se saca al día, que apunta el servidor cuando recalcula el tráfico.
- El registro de `City` ya tiene los 16 campos que admite un códec: lo nuevo va en `GameCodecs.Rest`.

## Decidido en el metro

- **`core/Metro`** va dentro de `Transit`: túneles (`Span`, de celda a celda), estaciones y líneas. Tiene su propia planta,
  más abajo que los túneles de las carreteras, y no se cruza con nada. No hay bloques: solo se ve bajo tierra.
- Una estación es una celda de calle. Si se quita la calle, se pierde; la línea se salta las que ya no están.
- **`client/MetroTool`** apunta al plano de las vías y no al terreno, menos al poner una estación.
- **`client/LineEditor`** es lo que comparten las líneas de autobús y de metro en el panel.
- Las bocas buscan sitio en la acera más cercana, porque en un cruce no caben (`TrafficScenery.placeEntrances`).

## Decidido en el tren

- **Una vía es una carretera** de la clase `RoadType.RAIL`: así hereda las cuestas, los puentes, los túneles, el guardado y la
  demolición. `RoadDraft.mixes` no deja que comparta nodo con una carretera, y `Traffic` no la cuenta.
- **`core/Rail`** va dentro de `Transit`: estaciones, líneas (las mismas `Metro.Line`) y recorridos. Los trenes no hacen curvas
  de más de 45 grados, pero pueden dar la vuelta en una estación.
- **Una estación** es una celda de vía con dos edificios, uno a cada lado (`RAIL_HALT` y `RAIL_TERMINAL`), que se ponen y se
  quitan juntos. Necesita cuatro tramos rectos; si hay un escalón, `Rail.level` los iguala.
- **Hacia fuera**, `Rail.extend` alarga la vía al llegar al borde y `trim` la quita. Por cada salida llega un tren a la central
  más cercana (`Rail.regionals`), y para `Passengers` es una línea más que acaba fuera.
- **`client/Trains`** mueve los trenes que se ven, y no guarda nada. Donde uno da la vuelta, los demás esperan lejos, porque al
  salir cambia de vía. Si se bloquean en corro, a los 25 segundos uno sigue. `TrainsTest` los hace circular veinte minutos.
- **Las mercancías**: `core/Freight` dice por dónde se entra sin autopista (`Way`, de lo más barato a lo más caro) y qué
  terminales están abiertas (`gates`: con calle y con vía al exterior). `Trade.ship` reparte el dinero, primero lo que se
  importa, y `Traffic.haul` los camiones. Los dos lo hacen por su cuenta, y `Freight.LOAD` es lo que los une.
- **Los cruces de coches**: `TrafficScenery.untilClash` mira por dónde irán los dos en el siguiente segundo.

## Decidido en los barcos

- **`core/Waterway`** dice por dónde se navega. Sale solo del terreno, que no cambia, y se guarda lo ya mirado. Una celda está
  abierta si tiene agua en el centro y a los lados, y es ancha, para los barcos grandes, si lo están también las de alrededor.
- **`core/Boats`** va dentro de `Transit`. `City` no conoce el terreno, así que los caminos se buscan al construir y se guardan
  con la línea o con el puerto (`Passage`: por dónde se entra y por dónde se sale).
- Los muelles y los puertos son edificios corrientes con `Site.QUAY`: la entrada en seco, el agua detrás y sin tapar ninguna
  celda abierta. Un muelle de ferry puede quedar a una celda del agua, y entonces se dibuja una pasarela.
- Los puentes dejan tres bloques: el ferry y la barcaza caben, y los grandes no (`takesShips`).
- **`client/Ships`** los mueve y no guarda nada. Van por el medio del cauce y por su derecha, se separan de los muelles en los
  que no paran y no entran en uno si otro sale de cara. `ShipsTest` comprueba quince minutos que no encallan ni se bloquean.

## Decidido en los aviones

- **`core/Airport`** son cuatro cifras: un aeropuerto es un edificio corriente, el más grande que hay. Necesita una calle, y
  se allana hasta catorce bloques de desnivel. `BuildingDraft.hooked` lo engancha a la calle más cercana.
- En `Traffic`, de cada cien que viajan fuera, treinta y cinco van al aeropuerto si caben, en coche o en transporte público.
- **`client/Planes`** mueve uno cada vez por aeropuerto: así no hay que ordenar el tráfico de la calle de rodaje. Las líneas
  por las que va son las que pinta `world/Runways`; si se cambia una, hay que cambiar la otra.
- La cuesta con la que suben y bajan sale de lo que haya delante de la pista (`Silhouette.height`), y se vuela hacia el lado
  más despejado.

## Decidido en la 1.1

- Sale de lo que contó el dueño tras jugar: costaba arrancar, el agua no llegaba a las puntas, no se veía dónde fallaba la
  luz y la calle con aparcamiento abultaba demasiado.
- **El alcance de los servicios** se subió la mitad en `BuildingKind`. A cuántos atienden no ha cambiado.
- **Las calles llevan agua, pero piden cero** (`WaterStatus`). Con que la red tenga caudal, están servidas. Si no hay para
  todos los edificios, se reparte por turno (`rank`: servicios y luego los demás) y en un orden fijo, sin mirar la distancia.
- **`RoadType.STREET_KERB`** sustituye a `STREET_PARKING` en el menú. La vieja no se quita, porque las partidas de la 1.0 la
  tienen guardada (`isOld`). Es la primera calle con los carriles descentrados: por eso `lanes` y `busLane` preguntan si se va
  en el sentido del trazado.
- **Zonas paradas** (`Stall`): el dueño no entendía por qué no crecían unas oficinas con demanda. Repetido el caso, faltaban
  28 m³ de agua de 2.348, y 874 se iban en las calles. Ahora `Stall.blocked` da lo que le falta a cada celda, y
  `UtilityScenery.signs` lo dibuja. Un hueco entre edificios de la misma zona no se marca: ahí no hay nada que arreglar.
- `Stall.Reason.FULL` avisa de que piden algo y no queda ni un solar, con una demanda de 60 o más y si no hay nada peor.
- La capa de la luz es una sola para todas sus herramientas. El mapa del viento solo se pinta donde no hay ninguna zona.

## Decidido en el repaso de la 1.0

- **Un turno se hace con una sola foto de la ciudad** (`Simulation.Look`: luz, agua, cobertura, suelo y tráfico), la del
  principio. Así `Simulation.prepare` la calcula en otro hilo durante el turno anterior. Si no da tiempo o se construye
  entre medias, se calcula en el momento y sale lo mismo (`ZoneTest.preparingChangesNothing`). Con 10.000 vecinos, el peor
  turno pasó de 777 a 9 ms.
- **El cliente atiende los mensajes en cola** (`ClientCity.inbox`): el que cambia la ciudad espera a que esté calculado su
  `Outlook`, también aparte, y los de detrás esperan con él. Nada nuevo debe hacer `new Landscape` en el hilo de dibujo.
- Lo que se anda por las calles desde cada edificio se guarda en la propia `RoadNetwork` (`doors`, `walk`), que no cambia.
- **Partidas compatibles**: `SaveTest` abre una ciudad de la 1.0.0 (`src/test/resources/partidas`), y ese archivo no se toca.
  Las carreteras, las zonas, las señales y las estaciones se guardan por su número de orden: lo nuevo va siempre al final.
  Los edificios van por su nombre. El terreno sale de la semilla, así que tampoco puede cambiar.
- Por carretera vienen visitantes hasta el 40 % de la autopista, sin pasar del 80 % con lo que ya lleva, y al menos el 10 %
  (`Tourism.ROAD_*`). Sin ese tope, las diez maravillas dejaban el 90 % del tráfico en atascos.
- Con 9.000 vecinos se ganan unos 19.000 al día con las diez maravillas puestas; con 6.500, unos 6.700.

## Decidido en los visitantes

- **`core/Tourism`** dice cuántos querrían venir (`appeal`, por edificio) y qué parte lo hace de cada forma. `Traffic` los
  sube a lo que tenga sitio, después de los vecinos, y los lleva a los seis sitios que más atraen.
- Llegan por la autopista, en los trenes de fuera, en ferry (`Boats.calls`: a dos muelles con salida, como mucho) y en avión.
- Cuántos vienen se guarda en `Transit.visitors`, igual que los ingresos, y `Accounts.visitors` es lo que gastan.
- Cifras de referencia, con 3.500 vecinos y sin nada: 6.700 al día. Con cinco monumentos, tren de fuera, aeropuerto y
  estadio, 11.300, después de gastar medio millón.

## Decidido en el valor del suelo

- **`core/Land`** no se guarda: sale de lo construido, y los dos lados lo calculan igual en alrededor de un milisegundo.
  Lo que suma o resta algo nuevo va en `Land.of`; lo que ensucia un edificio, en `BuildingKind.pollution`.
- La industria paga siempre lo normal, porque ella misma ensucia su suelo, y prefiere el terreno barato.
- **`client/View`** son las vistas. Una de celdas solo necesita su color en `HeatLayer` y su dato.

## Decidido en los servicios

- **`core/Service`** es cada servicio, con su pestaña (`Group`). Un edificio público es un `BuildingKind` con su servicio,
  cuántos atiende, hasta dónde llega y desde qué objetivo se puede construir.
- **`core/Coverage`** dice a quién atiende cada uno. No se guarda. Cuenta plazas, no vecinos de verdad, así solo cambia con
  las obras. Un edificio sin la luz o el agua que pide no atiende. Uno que no atiende a nadie (`serves` a 0), como la
  cárcel, ayuda a los de su servicio a los que llega.
- **`Service.patience`** son los turnos que se aguanta sin él antes de irse; a 0, nadie se va. Los turnos que lleva cada
  edificio van en `Life`, y su lista guardada dice delante cuántos números tiene cada uno, para poder añadir más.
- **Los estudios** son una sola cifra de toda la ciudad (`City.studies`), que sigue despacio a lo que enseñan las escuelas.
  Las cuatro comparten vista; con la herramienta en la mano se ve solo la de esa escuela.
- La cruz de los edificios de salud es azul: la roja sobre blanco es un emblema protegido.
- **Los edificios que se llenan** (`BuildingKind.store`) llevan lo suyo en `City.fill`; `Landscape.stage` son los escalones
  con los que se ve crecer.
- Miran a la calle que tengan delante (`BuildingDraft.towardsStreet`), y se dibujan en `world/ServicePainter` con las
  piezas de `Lot`. Para añadir uno: `BuildingKind`, `UtilityTool.Mode`, `ServicePainter`, `FarLand`, su icono y textos.

## Decidido en el tranvía

- **Las líneas no se guardan** (`core/Trams`): solo las estaciones (`City.stations`). Hay una línea entre cada dos finales
  unidos por la vía sin otro en medio.
- **Cada tranvía es función del reloj**, no algo que se simule: las líneas que comparten finales forman una ronda con su
  horario, que se prueba entero de antemano para poner tantos como quepan sin que dos se toquen.
- Al llegar a un final, el tranvía sale por la misma vía y cruza a la suya en un cambio de aguja, tres tramos después.
- **`RoadType.hasSides`**: una carretera que no es igual por los dos lados cuenta en qué sentido se trazó.
- Las vías son una malla (`client/RoadMarks`), con las mismas curvas por las que van los tranvías (`core/TramPath`).

## Decidido en los niveles

- **`Building.grade`**, de 1 a 3; `level` es la altura del suelo. Lo que pide cada nivel está en `core/Grade`. Los vecinos,
  la luz, el agua y la contaminación se piden al edificio (`building.room()`…) y no a su clase, que son los del nivel 1.
- Las tiendas y las fábricas suben si hay gente para sus empleos, aunque la demanda esté a cero: tiran de la ciudad.
- Nada sube si no sobran luz y agua: mejorar no puede dejar a nadie sin servicio.
- **La forma** de cada edificio (`Building.design`) sale de su posición y no se guarda. Están en `world/ZonePainter`.
- **Los incendios** (`core/Fires`) van en `City.fires`. Las llamas las dibuja `client/UtilityScenery` por fuera de las
  fachadas: las partículas sueltas no se ven de lejos.
- **La luz de las torres** (`CityWorks.dress`): el servidor solo manda la del terreno virgen. Por encima hay que rellenarla
  de cielo, o lo alto sale negro.

## Decidido en el sol y las sombras

- **No se tocan los sombreadores de Minecraft.** `client/SunLight` da un repaso con la escena ya hecha
  (`shaders/core/sun.fsh`): saca de la profundidad dónde está cada píxel y multiplica su color. Lo que se dibuja después
  (vistas, herramientas, ventanas encendidas) no se oscurece.
- **Las sombras** salen de un mapa con la altura de cada columna (`world/CitySurvey`), no de dibujar la escena desde el
  sol. `core/Sun.shade` lo barre una vez por cada posición del sol, en otro hilo. Con el sol quieto no cuesta nada.
- Lo que se mueve recibe sombra, pero no la da.
- **El sol tiene su reloj**: a velocidad x1 sigue la hora de la ciudad, y a más velocidad no corre más.
- Las opciones son de cada jugador (`client/SunOptions`, en `config/citycraft-client.toml`), no de la partida.

## Lo que vale del otro mod

`KikoMola/civicraft` se añade a la sesión con la herramienta de repositorios (`add_repo`), **solo para leer**. Todo está
en `src/main/java/io/github/kikomola/civicraft/`:

| Para | Mirar |
| --- | --- |
| Cámara desde arriba y pasar de ratón a mundo y al revés | `client/BoardCamera.java`, `client/SurfaceCache.java` |
| Enganchar la cámara, quitar el HUD de Minecraft, dibujar encima del mundo | `client/ClientEvents.java`, `client/BoardRenderer.java` |
| Generar un mapa propio sin cuevas ni estructuras | `world/BoardChunkGenerator.java`, `world/BoardBiomeSource.java`, `world/BoardWorld.java`, `data/…/dimension_type` |
| Bloques que cambian según el estado, sin tocar el mundo guardado | `client/CityWorks.java`, `world/Canvas.java`, `world/Blueprint.java` |
| Crear la partida con vista previa del mapa | `client/screen/SetupScreen.java`, `client/MapTexture.java`, `client/screen/GameDraft.java` |
| Botones, paneles, pestañas y ayudas con estilo propio | `client/screen/Ui.java`, `UiButton.java`, `TipPanel.java`, `Tabs.java` |
| Guardado y mensajes | `game/BoardGame.java`, `game/GameCodecs.java`, `network/Payloads.java` |
| Zona de pruebas para animaciones | `client/Playground.java`, `client/screen/PlaygroundScreen.java` |

La diferencia grande: aquel va por turnos y este en **tiempo real**. La simulación tiene que avanzar en el servidor con
un paso fijo, poder pausarse e ir más deprisa sin cambiar de resultado, y mandar al cliente solo lo que ha cambiado.

## Lo aprendido

- La cámara es el propio jugador en modo espectador. Su posición se fija en cada fotograma (`RenderFrameEvent.Pre`), no
  en cada tick, y así va fluida. No hacen falta mixins.
- En `ViewportEvent.ComputeFov` se fija el campo de visión (40 grados), y cancelar `RenderGuiEvent.Pre` quita mira y
  corazones.
- La pantalla de juego es un `Screen` siempre abierto y sin fondo: así se tiene el ratón libre.
- Los bloques no los dibuja Minecraft: `BlockLand` hace la malla de todo lo que se ve con sus mismos modelos, texturas,
  luz y esquinas (`BlockTile`), en otros hilos y sin que haya chunks cargados. Los que manda el servidor se vacían al
  llegar. La proyección se cambia en `AFTER_SKY`: la matriz del evento es la misma que se usa en todo el fotograma. El
  terreno del principio ocupa unos 160 MB de memoria gráfica, y con todo comprado, unos 450. `FarLand` queda para el primer segundo.
- Lejos del terreno de la ciudad no hay sombras: `SunLight` mide lo que él y 64 bloques más. Al comprar, se rehace.
- En un servidor dedicado, mover la cámara deprisa da «moved too quickly»: hay que avisar antes al servidor.
- Mediodía fijo, sin lluvia, sin mobs y con `randomTickSpeed` a 0, o el mapa cambia solo.
- Minecraft solo cae al inglés si falta un idioma. Las variantes del español se copian en `build.gradle`.
- `gradle.properties` se lee en Latin-1: los acentos van como `\u00ed`.
- Los selectores y botones por defecto se ven genéricos. Los propios, con la flecha separada del borde, gustaron más.
- Para jugar aquí se abre el juego con `tutorialStep:none`, y quien lo instala por primera vez no: el aviso del tutorial le
  tapaba los botones de arriba y no se vio hasta su captura. `Hitch` nació de esa misma partida.
- El rato de prueba en el juego encuentra lo que no ven las pruebas: textos cortados en inglés, paneles que se pisan,
  clics que caen fuera. Cada fase se mira en los dos idiomas y a 1920 por 1080.

## Trabajar desde la nube

- Primera compilación: varios minutos descargando. Después, `--offline` y segundos.
- El juego tarda en abrirse entre 15 segundos y minuto y medio, porque dibuja por software. Se lanza en su propia
  llamada, y no se compila ni se cambia de rama mientras arranca.
- Llamar a `pon` antes de hacer clics. Cerrar el juego con `cierra` al terminar.
- Subir etiquetas desde aquí da 403: es cosa del dueño.
- En la API de GitHub solo funciona REST (`gh api`), no `gh pr`.
- Avisos del registro que no significan nada: ALSA, goat_horn, Sampler2, UnknownHost y `Picked up JAVA_TOOL_OPTIONS`.
