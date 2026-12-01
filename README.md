# Widget Maker

Proyecto Android nativo inicial para crear widgets de foto, video, archivo, música, texto y HTML.

## Funciones
- Widget redimensionable en ambos ejes (el tamaño mínimo y máximo disponible depende del launcher Android).
- Al añadir un widget, muestra “Haz clic para configurar”; al tocarlo se abre su configuración individual.
- La app muestra únicamente instancias ya configuradas para editarlas.
- Foto con vista previa; video/audio/archivo abren el elemento con una app compatible; texto se abre en una vista desplazable; HTML se muestra en WebView al abrirlo.
- GitHub Actions compila el APK debug y lo publica como artifact al hacer push o ejecutar manualmente el workflow.

## APK
En GitHub abre **Actions → Build Android APK → Run workflow**. Descarga `widget-maker-debug-apk` desde la ejecución terminada.
