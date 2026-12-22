# TOYO LOCO · Gestor de cartas

## Preparar el menú
1. Abre CartasToyoLoco.exe. Mantén las carpetas app y runtime junto al ejecutable. Usa una sola instancia a la vez, incluso desde IntelliJ.
2. Al iniciar verás la carta de hoy si ya existe. Para recuperar otra, pulsa **Abrir carta** y elige el día. Para copiarla pulsa **Usar hoy** antes de guardar. Para una revisión anterior entra en **Abrir carta → Ver todas las versiones**.
3. Edita entradas, platos y precios. Acepta 13, 13.50 o 13,50. Usa ↑ para subir una fila y × para quitarla. Catálogo busca entre las cartas guardadas. Cada página admite hasta 12 segundos.
4. Activa la promoción si corresponde. El ejecutable local incluye el QR del restaurante. En un clon de GitHub pulsa Configurar QR para añadirlo. Cambiar QR permite seleccionar una imagen clara del código y afecta todas las futuras exportaciones de este equipo. Verifica el destinatario en Yape antes de distribuir la carta.
5. Pulsa **Guardar**. Cada fecha muestra su última versión y las anteriores se conservan. Exportar PDF, Imagen PNG e Imprimir son acciones independientes del guardado. Para imprimir, selecciona A4 vertical y solo tinta negra en tu impresora. La carta web se administra aparte.

## Datos
La base H2 funciona sin red. Con la aplicación cerrada, respalda la carpeta %USERPROFILE%\ToyoLocoDatos. Contiene cartas.mv.db y, si cambiaste el código, yape.png. Para volver al QR original, cierra el programa y renombra yape.png a yape-anterior.png.

Para trabajar con XAMPP, inicia MySQL, pulsa Base local y escribe el puerto, usuario y contraseña de tu servidor local. Al conectar se crea toyoloco y su tabla cartas_toyo si faltan y tienes permisos. En phpMyAdmin puedes consultar los registros. Cada guardado añade una fila con fecha y contenido en JSON. La contraseña no se guarda. Al reiniciar vuelves a H2. Los historiales quedan separados. Para copiar una carta, ábrela, cambia de base y guárdala.

## IntelliJ IDEA
Abre pom.xml como proyecto Maven. Selecciona JDK 21 o posterior (probado en JDK 26) y sincroniza las dependencias. Ejecuta com.toyoloco.Main o usa el panel Maven, Execute Maven Goal, javafx:run. IntelliJ incluye Maven. En una terminal con Maven configurado se usa mvn javafx:run. Para las pruebas usa mvn test. Para compilar el JAR usa mvn package.

Editor.java construye los controles JavaFX en Java y aplica estilo.css. Carta.java contiene los datos y precios. Historial.java maneja JDBC. Impresion.java produce la vista previa, el PDF y la impresión. Las plantillas están en src/main/resources/menus.json. El QR local src/main/resources/yape.png está excluido de Git. No publiques el ejecutable personalizado.

El ejecutable es una copia compilada. Para probar cambios usa IntelliJ. Para generar otra copia ejecuta el objetivo Maven package dependency:copy-dependencies -DincludeScope=runtime y después los siguientes comandos de PowerShell desde la raíz del proyecto con el JDK en PATH y un destino nuevo.

    Copy-Item target/cartas-1.0.jar target/dependency/
    jpackage --type app-image --name CartasToyoLoco --dest target/paquete --input target/dependency --main-jar cartas-1.0.jar --main-class com.toyoloco.Main --java-options "--enable-native-access=ALL-UNNAMED"
