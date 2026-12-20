# ShiftTracker — proyecto Android para GitHub Actions

Este paquete combina:
- Los 10 archivos Kotlin del ZIP `SHIFTTRACKER_ZT.zip`.
- La infraestructura Android/Gradle y recursos del proyecto base `Shift_Tracker_1.0.0_Android_Project.zip`.
- Un workflow `.github/workflows/android-apk.yml` para compilar una APK debug en GitHub Actions.

## Compilación
1. Sube el contenido de esta carpeta a la raíz de un repositorio GitHub.
2. Abre la pestaña **Actions**.
3. Ejecuta **Build ShiftTracker APK** o haz push a `main`/`master`.
4. Descarga el artefacto `ShiftTracker-debug` cuando termine.

## Estado técnico importante
Este es un ensamblado inicial, no una compilación verificada. Los archivos de soporte heredados
(`Entities.kt`, `ShiftDao.kt`, `ShiftDatabase.kt`, `SettingsDataStore.kt`, `ExcelExporter.kt`
y `ShiftTrackerApp.kt`) pertenecen a la versión anterior. Los nuevos archivos Kotlin esperan
modelos y operaciones adicionales (trabajos, pagos, asignaciones FIFO, etiquetas y resumen de
pagos) que no existen en esa capa antigua. Por eso puede fallar la compilación hasta adaptar
esos archivos de soporte al contrato de los 10 archivos nuevos.

No se han inventado modelos vacíos ni se afirma que la APK ya compile. El workflow permite
obtener el primer registro real de errores de GitHub Actions para terminar la adaptación.
