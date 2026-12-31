# JavaFX Support for NetBeans

Módulo para Apache NetBeans que añade soporte de JavaFX: un asistente de proyecto Maven o Ant, generación de documentos FXML con su controlador y preferencias para los valores por defecto.

![Acciones en el menú File](docs/file-menu.png)

## Características

- **New JavaFX Project...**: crea un proyecto Maven o Ant listo para JavaFX con plantilla básica o FXML, empaquetado modular (`module-info.java`) o classpath.
- **New JavaFX FXML Document...**: crea `<Clase>.fxml` y `<Clase>Controller.java` dentro de un proyecto Maven o Ant existente y abre el FXML en el editor. En Ant usa `src/` y `resources/` (o los directorios declarados en `nbproject/project.xml`).
- **Run / Debug / Stop JavaFX Application**: acciones en el menú contextual de proyectos Maven y Ant. Run ejecuta `mvn javafx:run` o `ant run`; Debug arranca la aplicación suspendida con JDWP; Stop termina el proceso y sus hijos.
- **Diseñador FXML integrado**: abre un `.fxml` en una pestaña de diseño basada en Gluon Scene Builder Kit, con biblioteca de controles, jerarquía, inspector y sincronización bidireccional con el editor de código.
- **Project Properties > JavaFX**: clase principal, opciones VM, argumentos del programa, directorio de trabajo y puerto de depuración por proyecto (`.javafx.properties`).
- **Tools > Options > Advanced > JavaFX**: versión de Java, versión de JavaFX, sistema de compilación, ejecutables de Maven y Ant, plantilla y modo modular por defecto.
- Empaquetado `.nbm` instalable en NetBeans.

![Asistente de documento FXML](docs/fxml-wizard.png)

## Requisitos

- JDK 17 o superior para el módulo de soporte; el módulo del diseñador requiere JDK 21 o superior (probado con JDK 21).
- Maven 3.9 o superior para los proyectos Maven generados; Apache Ant 1.10 o superior (incluido en NetBeans) para los proyectos Ant.
- Apache NetBeans 23, 24, 25 o 32. Por defecto se compila contra NetBeans 32 (`RELEASE320`); los perfiles `netbeans-23`, `netbeans-24` y `netbeans-25` usan `RELEASE230`, `RELEASE240` y `RELEASE250`.
- Para ejecutar los proyectos generados: JDK 17+ y JavaFX 21 (Maven descarga JavaFX automáticamente; la plantilla Ant lo descarga en el primer build).
- El diseñador incluye Gluon Scene Builder Kit 24.0.0-RC1 y JavaFX 23.0.1. El `.nbm` generado contiene las librerías nativas de JavaFX de la plataforma de destino; `./package-platforms.sh` genera las variantes de Linux, macOS y Windows desde un solo host.

## Compilar

```bash
mvn -B verify                  # NetBeans 32 (por defecto)
mvn -B -Pnetbeans-25 verify    # NetBeans 25
mvn -B -Pnetbeans-24 verify    # NetBeans 24
mvn -B -Pnetbeans-23 verify    # NetBeans 23
```

Los artefactos instalables quedan en:

```text
javafx-support/target/javafx-support-0.1.0-SNAPSHOT.nbm
javafx-designer/target/javafx-designer-0.1.0-SNAPSHOT.nbm
```

El `.nbm` generado queda vinculado a la versión de NetBeans usada al compilar. Genera un paquete por cada versión que quieras distribuir.

### Compatibilidad con NetBeans

El perfil por defecto usa `RELEASE320` (NetBeans 32). Para compilar contra una versión anterior:

```bash
mvn -B -Pnetbeans-25 verify
```

También puedes sobrescribir la propiedad directamente, por ejemplo:

```bash
mvn -B -Dnetbeans.version=RELEASE250 verify
```

La compilación y las pruebas se han verificado con `RELEASE230`, `RELEASE240`, `RELEASE250` y `RELEASE320`. El CI ejecuta la matriz `netbeans-23`/`netbeans-24`/`netbeans-25` además del build por defecto con NetBeans 32.

Al cambiar de perfil, usa `mvn clean verify`: el cluster de la aplicación de desarrollo conserva módulos de la versión anterior en `target/` y la comprobación de integridad puede fallar si se reutiliza.

### Empaquetado multiplataforma

El `.nbm` del diseñador incluye las librerías nativas de JavaFX. Para generar las variantes de todas las plataformas desde un solo host:

```bash
./package-platforms.sh
```

El script deja los paquetes en `dist/`:

```text
javafx-support-0.1.0-SNAPSHOT.nbm
javafx-designer-0.1.0-SNAPSHOT-linux.nbm
javafx-designer-0.1.0-SNAPSHOT-linux-aarch64.nbm
javafx-designer-0.1.0-SNAPSHOT-mac.nbm
javafx-designer-0.1.0-SNAPSHOT-mac-aarch64.nbm
javafx-designer-0.1.0-SNAPSHOT-win.nbm
SHA256SUMS
```

Verifica las descargas con `cd dist && sha256sum -c SHA256SUMS`.

Cada variante del diseñador contiene el clasificador de OpenJFX correspondiente (`-linux`, `-linux-aarch64`, `-mac`, `-mac-aarch64` o `-win`). El script comprueba que estén los seis módulos de JavaFX (`base`, `graphics`, `controls`, `fxml`, `swing` y `web`) y que no se haya colado un clasificador de otra plataforma. También verifica que el `.nbm` común de `javafx-support` incluya las clases del soporte Ant. El `.nbm` de `javafx-support` es común a todas las plataformas. El script omite las pruebas del diseñador para las variantes cruzadas; ejecuta `mvn -B verify` en el host y prueba cada `.nbm` en su sistema operativo antes de publicarlo.

En GitHub Actions, el job `package-platforms` ejecuta este script al publicar un tag `v*` o al lanzar el workflow manualmente, y sube los seis `.nbm` y `SHA256SUMS` como artefacto.

## Instalar en NetBeans

1. Abre `Tools > Plugins > Downloaded`.
2. Pulsa `Add Plugins...` y selecciona ambos archivos `.nbm`.
3. Instala los plugins y reinicia el IDE.
4. Usa `File > New JavaFX Project...`, `File > New JavaFX FXML Document...` o abre un `.fxml` con `Open JavaFX Designer`.

## IDE de desarrollo

El proyecto incluye una aplicación NetBeans de desarrollo para probar el módulo sin instalarlo:

```bash
mvn -B -pl javafx-support-app -am package
./javafx-support-app/target/javafxsupport/bin/javafxsupport
```

En Linux sin entorno gráfico:

```bash
xvfb-run -a ./javafx-support-app/target/javafxsupport/bin/javafxsupport
```

El script `run-dev.sh` compila y arranca la aplicación con los flags de JVM que necesita la versión de NetBeans seleccionada (32 por defecto) sobre JDK 21.

> La aplicación de desarrollo incluye los clusters `platform`, `ide` y `harness`, pero no el soporte completo de proyectos Java/Maven. Para probar la apertura automática de proyectos generados, instala el `.nbm` en un NetBeans completo.

## Uso

### Nuevo proyecto JavaFX

1. `File > New JavaFX Project...`
2. Indica nombre, ubicación, coordenadas, paquete, versión de Java/JavaFX, sistema de compilación (`Maven` o `Ant`) y plantilla.
3. Marca o desmarca `Modular project` según necesites `module-info.java`.
4. Pulsa `Finish`.

Estructura generada para la plantilla FXML con Maven:

```text
mi-app/
├── pom.xml
├── README.md
├── .gitignore
└── src/main/
    ├── java/
    │   ├── module-info.java              (solo si es modular)
    │   └── com/example/miapp/
    │       ├── App.java
    │       └── AppController.java        (plantilla FXML)
    └── resources/com/example/miapp/
        ├── app.fxml
        └── styles.css
```

Para ejecutarlo:

```bash
cd mi-app
mvn javafx:run
```

Estructura generada para la plantilla FXML con Ant:

```text
mi-app/
├── build.xml
├── nbproject/project.xml
├── README.md
├── .gitignore
├── src/
│   ├── module-info.java                  (solo si es modular)
│   └── com/example/miapp/
│       ├── App.java
│       └── AppController.java            (plantilla FXML)
└── resources/com/example/miapp/
    ├── app.fxml
    └── styles.css
```

Para ejecutarlo:

```bash
cd mi-app
ant run
```

El primer `ant run` descarga los JARs de JavaFX en `lib/javafx/<plataforma>` y los usa como module path. `ant jar` genera `dist/mi-app.jar`. NetBeans abre el proyecto como proyecto Ant libre y expone `Build`, `Clean`, `Run` y las acciones del plugin `Run / Debug / Stop JavaFX Application`.

### Nuevo documento FXML

1. Selecciona una carpeta del proyecto (opcional; el asistente intenta deducir el proyecto y el paquete).
2. `File > New JavaFX FXML Document...`
3. Revisa la carpeta del proyecto, el paquete y el nombre de la clase.
4. Pulsa `Finish`.

Se crean en la raíz de fuentes principal y en el primer directorio de recursos existente. El asistente tiene en cuenta `<resources>`, los perfiles activos y los directorios declarados por plugins; por defecto:

```text
Maven: src/main/java/<paquete>/<Clase>Controller.java
Maven: src/main/resources/<paquete>/<Clase>.fxml
Ant:   src/<paquete>/<Clase>Controller.java
Ant:   resources/<paquete>/<Clase>.fxml
```

Si el POM, un POM padre, un perfil activo o `nbproject/project.xml` definen otros directorios, el asistente los respeta.

El FXML generado referencia el controlador y el controlador incluye un manejador `onAction` de ejemplo. El documento se abre automáticamente en el editor.

### Diseñador FXML integrado

1. Abre un archivo `.fxml` en el editor de NetBeans.
2. Selecciona la pestaña `Design` del editor. También puedes usar `Window > Open JavaFX Designer` o el menú contextual del archivo.
3. La pestaña `Design` muestra la biblioteca de controles, la jerarquía, el lienzo y el inspector de propiedades.
4. Los cambios en el editor de código se reflejan en el diseñador y los cambios del diseñador se escriben en el documento de NetBeans (queda pendiente de guardar como cualquier edición).
5. Usa `Save` para guardar el documento o `Reload` para recargar el FXML desde el disco.

El diseñador usa la biblioteca de controles integrada de Scene Builder Kit y añade los controles personalizados compilados en el classpath de ejecución del proyecto, tanto en `target/classes` como en los JARs de sus dependencias. Las clases públicas que extienden `Node` y tienen constructor público sin argumentos aparecen en la sección `Custom`; la vista previa resuelve esas clases con el mismo classloader del proyecto.

Si el FXML no se puede cargar, el lienzo muestra el motivo (por ejemplo una clase que no se encuentra o un XML mal formado) en lugar de quedarse vacío, y la barra de estado indica el mismo error. Las clases de JavaFX se toman siempre del kit, no del proyecto: un proyecto que declara otra versión de JavaFX (la plantilla usa la 21) no rompe la vista previa. Las clases propias del proyecto se resuelven con su classpath de ejecución, así que los controles personalizados siguen apareciendo en la sección `Custom`.

![Diseñador FXML integrado](docs/designer.png)

Cambio entre el editor FXML y el diseñador:

![Cambio de Editor a Designer](docs/designer.gif)

### Ejecutar y depurar un proyecto existente

1. Abre un proyecto Maven que declare JavaFX (`org.openjfx`) y `javafx-maven-plugin`, o un proyecto Ant con un `build.xml` que compile JavaFX.
2. Haz clic derecho sobre el proyecto y elige `Run JavaFX Application`, `Debug JavaFX Application` o `Stop JavaFX Application`.
3. La salida del proceso aparece en la ventana `Output > JavaFX`.
4. Debug arranca la aplicación con `suspend=y` en el puerto configurado (5005 por defecto). Adjunta el depurador con `Debug > Attach Debugger...` al mismo puerto.

La clase principal se detecta desde `<mainClass>` del POM, la propiedad `main.class` del `build.xml` o, si faltan, desde `module-info.java` y las clases que extienden `Application`. Puedes sobrescribirla en `Project Properties > JavaFX`.

En Maven, las opciones VM y el agente JDWP se inyectan en un POM temporal (`.javafx-pom-*.xml`, ignorado por Git) para que `javafx:run` siga gestionando el module path de JavaFX. En Ant se pasan como propiedades (`javafx.vmargs`, `javafx.args`, `javafx.working.dir` y `javafx.debug.port`). Los `build.xml` antiguos que no tengan target `debug` reciben un build temporal (`.javafx-ant-*.xml`) que importa el original y reutiliza sus targets `compile` y propiedades estándar.

### Preferencias

`Tools > Options > Advanced > JavaFX` permite cambiar los valores que el asistente de proyecto propone por defecto, incluidos el sistema de compilación y los ejecutables de Maven (`mvn` por defecto) y Ant (`ant` o el incluido en NetBeans por defecto). Las preferencias se guardan con `NbPreferences` en el espacio del módulo.

## Arquitectura

| Paquete / módulo | Responsabilidad |
| --- | --- |
| `generator` | Lógica pura de JDK: plantillas, validación, generación de proyectos y documentos. Se prueba sin arrancar NetBeans. |
| `project` | Detección de proyectos JavaFX, ajustes por proyecto, comandos Maven y Ant, ejecución/depuración y panel de propiedades. |
| `wizard` | Paneles y controladores de los asistentes. |
| `actions` | Acciones del menú `File` y del menú contextual del proyecto. |
| `options` | Panel de preferencias y persistencia con `NbPreferences`. |
| `util` | Utilidades de apertura de proyectos y contexto de selección. |
| `javafx-support` | Módulo NetBeans empaquetado como `.nbm`. |
| `javafx-designer` | Módulo NetBeans que embebe Scene Builder Kit en una pestaña de editor y sincroniza el FXML con el documento de NetBeans. |
| `javafx-support-app` | Aplicación de plataforma para desarrollo y pruebas manuales. |

Las acciones y la página de opciones se registran en `layer.xml`. El manifiesto del módulo declara esa capa con `OpenIDE-Module-Layer`. El módulo `javafx-designer` empaqueta Scene Builder Kit y JavaFX como librerías externas en `modules/ext` y las declara en `Class-Path`.

## Pruebas

```bash
mvn -B -pl javafx-support test
xvfb-run -a mvn -B -pl javafx-designer -am test
```

Incluye pruebas unitarias de:

- motor de plantillas,
- validación de especificaciones,
- generación de proyectos Maven y Ant,
- generación de documentos FXML y controladores,
- detección de proyectos JavaFX y clase principal,
- persistencia de ajustes por proyecto,
- construcción de comandos Run/Debug para Maven y Ant, y POM/build temporal,
- carga de un FXML en el panel embebido de Scene Builder Kit (requiere pantalla o Xvfb).

También se ha verificado manualmente que:

- los proyectos generados compilan con `mvn package`,
- la aplicación FXML generada arranca con `mvn javafx:run`,
- los proyectos Ant generados compilan con `ant compile` y arrancan con `ant run`,
- el comando generado para Debug arranca el listener JDWP en el puerto configurado, tanto en Maven como en Ant,
- las opciones VM se pasan al POM o build temporal sin romper el module path de JavaFX,
- el módulo carga en una aplicación NetBeans real,
- los dos asistentes aparecen en `File` y generan archivos válidos.

## Limitaciones

- La plantilla Ant descarga los JARs de JavaFX desde Maven Central en el primer build y requiere conexión a Internet. Las acciones de Ant usan el ejecutable configurado en `Tools > Options > Advanced > JavaFX` (`ant` o el incluido en NetBeans por defecto) y esperan los targets `compile`, `run` y `debug` del `build.xml` generado; un `build.xml` con nombres de target o propiedades no estándar puede requerir adaptación. En ese caso, `ant run` o las acciones nativas de NetBeans siguen disponibles.
- En proyectos Ant, el asistente FXML usa `src/` y `resources/` o los valores de `src.dir` y `resources.dir` declarados en `nbproject/project.xml`. En proyectos Maven, el asistente FXML resuelve `<sourceDirectory>`, `<resources>`, POMs padre (`relativePath` o repositorio local) y perfiles activados por `activeByDefault`, propiedades, archivos, JDK u OS. También lee perfiles activados con `-P` desde `.mvn/maven.config`, `MAVEN_ARGS` y `settings.xml`, la configuración de NetBeans (`profiles.xml`, `nb-configuration.xml` y `nbproject/private/private.xml`) y detecta raíces declaradas por plugins mediante `<sources>`, `<sourceDirectory>`, `<sourceRoot>`, `<generatedSourcesDirectory>`, `<resources>` y `<resourceDirectory>`, incluidos `output`/`outputDirectory` en plugins de generación de código. Las raíces generadas que ya existen en `target/generated-sources` y `target/generated-test-sources` también se incorporan. Solo queda fuera lo que no está persistido en disco o se genera fuera de esas carpetas sin declararlo en la configuración del plugin.
- El diseñador carga los controles personalizados del classpath de ejecución del proyecto abierto, tanto desde `target/classes` como desde los JARs de sus dependencias: las clases públicas que extienden `Node`, tienen constructor público sin argumentos y están compiladas aparecen en la sección `Custom` de la biblioteca, y la vista previa resuelve sus clases con el mismo classloader. Los cambios en el proyecto requieren recompilar y volver a abrir el diseñador para refrescar la biblioteca.
- El `.nbm` del diseñador incluye las librerías nativas de JavaFX de una sola plataforma. `./package-platforms.sh` genera las variantes, pero las compiladas para otro sistema operativo no se ejecutan en el host de compilación; hay que probarlas en su plataforma antes de publicarlas.
- El módulo se compila por defecto contra `RELEASE320`; los perfiles `netbeans-23`, `netbeans-24` y `netbeans-25` cubren `RELEASE230`, `RELEASE240` y `RELEASE250`. Otras versiones de NetBeans no están probadas.

## Licencia

Apache License 2.0. Consulta [LICENSE](LICENSE). El módulo del diseñador incluye
componentes de terceros; consulta [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).