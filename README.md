# EC Call Shield (Android)

Proyecto nativo Android/Kotlin. Min SDK 26 (Android 8.0), target SDK 35.

## Abrir y compilar
1. Abre la carpeta del proyecto en Android Studio.
2. Espera la sincronización de Gradle.
3. Ejecuta `Build > Build Bundle(s) / APK(s) > Build APK(s)`.

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions compila el APK automáticamente al subir cambios a `main` y también permite ejecución manual desde Actions.

## Activación
Abre la app y pulsa **Convertir en filtro de llamadas de Android**. Acepta el rol de filtrado de llamadas del sistema.

## Funciones incluidas
- Lista local de patrones y lista blanca.
- Bloqueo exacto y similitud de hasta 2 dígitos distintos, solo entre números de igual longitud.
- Historial local de llamadas evaluadas.
- Ajustes de protección y aprendizaje local.
- Aprendizaje inicial de familias después de observar al menos 3 números agregados manualmente con prefijo/sufijo compartido.

## Limitaciones
- Esta versión no incluye una base comunitaria/global de reputación spam ni consulta de números en Internet.
- El aprendizaje es heurístico y local; no es una red neuronal ni identifica automáticamente fraude por el mero aspecto del número.
- El modo agresivo puede bloquear llamadas legítimas. Añade números importantes a la lista blanca.
- El usuario debe conceder el rol Android `ROLE_CALL_SCREENING`.
- Código fuente inicial; el APK debe compilarse y probarse en dispositivos reales antes de distribuirse.

## Próximas mejoras
- Base comunitaria con reportes y reputación verificados.
- Reglas configurables por prefijo, sufijo y posiciones variables.
- Importación/exportación cifrada y pruebas en distintos fabricantes Android.
