# JavaFX Support for NetBeans

Módulo para Apache NetBeans que añade soporte de JavaFX: un asistente de proyecto Maven, generación de documentos FXML con su controlador y preferencias para los valores por defecto.

![Acciones en el menú File](docs/file-menu.png)

## Características

- **New JavaFX Project...**: crea un proyecto Maven listo para JavaFX con plantilla básica o FXML, empaquetado modular (`module-info.java`) o classpath.
- **New JavaFX FXML Document...**: crea `<Clase>.fxml` y `<Clase>Controller.java` dentro de un proyecto Maven existente y abre el FXML en el editor.
- **Tools > Options > Advanced > JavaFX**: versión de Java, versión de JavaFX, plantilla y modo modular por defecto.
- Empaquetado `.nbm` instalable en NetBeans.

![Asistente de documento FXML](docs/fxml-wizard.png)

## Requisitos

- JDK 17 o superior (probado con JDK 21).
- Maven 3.9 o superior.
- Apache NetBeans 25 (`RELEASE250`) o una versión compatible. El módulo se compila contra las APIs de `RELEASE250`.
- Para ejecutar los proyectos generados: JDK 17+ y JavaFX 21 (Maven descarga JavaFX automáticamente).

## Compilar

```bash
mvn -B verify
```

El artefacto instalable queda en:

```text
javafx-support/target/javafx-support-0.1.0-SNAPSHOT.nbm
```

## Instalar en NetBeans

1. Abre `Tools > Plugins > Downloaded`.
2. Pulsa `Add Plugins...` y selecciona el archivo `.nbm`.
3. Instala el plugin y reinicia el IDE.
4. Usa `File > New JavaFX Project...` o `File > New JavaFX FXML Document...`.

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

El script `run-dev.sh` compila y arranca la aplicación con los flags de JVM que necesita NetBeans 25 sobre JDK 21.

> La aplicación de desarrollo incluye los clusters `platform`, `ide` y `harness`, pero no el soporte completo de proyectos Java/Maven. Para probar la apertura automática de proyectos generados, instala el `.nbm` en un NetBeans completo.

## Uso

### Nuevo proyecto JavaFX

1. `File > New JavaFX Project...`
2. Indica nombre, ubicación, coordenadas Maven, paquete, versión de Java/JavaFX y plantilla.
3. Marca o desmarca `Modular project` según necesites `module-info.java`.
4. Pulsa `Finish`.

Estructura generada para la plantilla FXML:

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

### Nuevo documento FXML

1. Selecciona una carpeta del proyecto (opcional; el asistente intenta deducir el proyecto y el paquete).
2. `File > New JavaFX FXML Document...`
3. Revisa la carpeta del proyecto, el paquete y el nombre de la clase.
4. Pulsa `Finish`.

Se crean:

```text
src/main/java/<paquete>/<Clase>Controller.java
src/main/resources/<paquete>/<Clase>.fxml
```

El FXML generado referencia el controlador y el controlador incluye un manejador `onAction` de ejemplo. El documento se abre automáticamente en el editor.

### Preferencias

`Tools > Options > Advanced > JavaFX` permite cambiar los valores que el asistente de proyecto propone por defecto. Las preferencias se guardan con `NbPreferences` en el espacio del módulo.

## Arquitectura

| Paquete / módulo | Responsabilidad |
| --- | --- |
| `generator` | Lógica pura de JDK: plantillas, validación, generación de proyectos y documentos. Se prueba sin arrancar NetBeans. |
| `wizard` | Paneles y controladores de los asistentes. |
| `actions` | Acciones del menú `File`. |
| `options` | Panel de preferencias y persistencia con `NbPreferences`. |
| `util` | Utilidades de apertura de proyectos y contexto de selección. |
| `javafx-support` | Módulo NetBeans empaquetado como `.nbm`. |
| `javafx-support-app` | Aplicación de plataforma para desarrollo y pruebas manuales. |

Las acciones y la página de opciones se registran en `layer.xml`. El manifiesto del módulo declara esa capa con `OpenIDE-Module-Layer`.

## Pruebas

```bash
mvn -B -pl javafx-support test
```

Incluye pruebas unitarias de:

- motor de plantillas,
- validación de especificaciones,
- generación de proyectos,
- generación de documentos FXML y controladores.

También se ha verificado manualmente que:

- los proyectos generados compilan con `mvn package`,
- la aplicación FXML generada arranca con `mvn javafx:run`,
- el módulo carga en una aplicación NetBeans real,
- los dos asistentes aparecen en `File` y generan archivos válidos.

## Limitaciones

- Solo se generan proyectos Maven; no hay plantilla Ant.
- El asistente FXML asume la disposición Maven estándar (`src/main/java` y `src/main/resources`).
- No incluye un editor visual FXML; genera los archivos y los abre en el editor de texto de NetBeans.
- El módulo está compilado contra `RELEASE250`; otras versiones de NetBeans pueden requerir ajustar `netbeans.version`.

## Licencia

Apache License 2.0. Consulta [LICENSE](LICENSE).