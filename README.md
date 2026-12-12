# Control LED
Control remoto IR (24 teclas, NEC 38 kHz) sin anuncios. Fondo negro, solo los botones.

1. Sube este proyecto a un repositorio de GitHub.
2. Pestaña **Actions** -> workflow **Build APK** -> espera el check verde.
3. Entra a la ejecucion y descarga el artefacto **ControlLed-apk** (zip con app-debug.apk).
4. Instala el APK en el telefono.

Si la lampara no responde: editar ADDR_LOW / ADDR_HIGH y los comandos en MainActivity.kt.

## Widget
Mantén pulsada la pantalla de inicio -> Widgets -> **Control LED**.
Tres botones: **ON**, **OFF** y **☰** (abre la app). Tocar una zona vacía del widget también abre la app.

## Colores
Al pulsar un color en la app se envía primero ENCENDIDO y luego el color.
