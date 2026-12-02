---
name: mibondimgp-android
description: Guía de arquitectura, API municipal de Mar del Plata (webWS.php), manejo de sesión Cloudflare y convenciones de desarrollo y documentación para la app Android MiBondiMGP.
---

# MiBondiMGP — Skill del Proyecto

## 1. Propósito
**MiBondiMGP** es una aplicación nativa para Android (Kotlin + Jetpack Compose) orientada a consultar recorridos, calles, intersecciones, paradas y próximos arribos de colectivos en **Mar del Plata** osea, es un drop-in replacement para *"¿Cuándo llega?"*.

## 2. API Municipal (Sacado de Network Inspection)
- **Endpoint upstream:** `https://appsl.mardelplata.gob.ar/app_cuando_llega/webWS.php`
- **Referer / Base web:** `https://appsl.mardelplata.gob.ar/app_cuando_llega/web/cuando.php`
- **URL observada en la app oficial (Cordova):** `https://appsl.mardelplata.gob.ar/apps/app_cuando_llegaV670/`
- **Método:** `POST` con `Content-Type: application/x-www-form-urlencoded; charset=UTF-8`, `X-Requested-With: XMLHttpRequest`, `Origin: https://appsl.mardelplata.gob.ar`.

### Acciones soportadas (`accion`)
| Caso de uso | `accion` | Parámetros |
|---|---|---|
| Calles principales por línea | `RecuperarCallesPrincipalPorLinea` | `codLinea` |
| Intersecciones por línea y calle | `RecuperarInterseccionPorLineaYCalle` | `codLinea`, `codCalle` |
| Paradas por línea, calle e intersección | `RecuperarParadasConBanderaPorLineaCalleEInterseccion` | `codLinea`, `codCalle`, `codInterseccion` |
| Recorrido para mapa | `RecuperarRecorridoParaMapaAbrevYAmpliPorEntidadYLinea` | `codLinea`, `isSublinea` (default `"0"`) |
| Próximos arribos en parada | `RecuperarProximosArribosW` | `identificadorParada`, `codigoLineaParada` |

### Protección Cloudflare (HTTP 403)
- Las peticiones directas sin cookies de navegador reciben `HTTP 403` con desafío de Cloudflare (`challenges.cloudflare.com`).
- **Estrategia en Android:**
  1. Usar un `WebView` integrado (visible solo cuando se requiera validar sesión) conectado a `android.webkit.CookieManager`.
  2. Persistir y compartir las cookies resultantes (`cf_clearance`, `PHPSESSID`, etc.) y el mismo `User-Agent` con el cliente HTTP (`OkHttp`) mediante un `CookieJar`.
  3. Nunca automatizar ni evadir CAPTCHAs o desafíos anti-bot: si Cloudflare pide verificación interactiva, mostrar el `WebView` al usuario para que la complete directamente.
  4. Respetar un caché local mínimo (p. ej. 10 segundos para arribos; caché persistente para calles, intersecciones y recorridos) para evitar sobrecargar el servidor municipal.

## 3. Reglas de Desarrollo
- **Lenguaje y UI:** Kotlin, Jetpack Compose (Material 3), arquitectura MVVM con capa de datos (`Repository` + `OkHttp`/`Retrofit` + `Room`/DataStore para favoritos y caché).
- **Mapa:** OpenStreetMap (`osmdroid` o `MapLibre`) para no depender de claves pagas de Google Maps al mostrar recorridos y paradas.
- **No inventar contratos JSON:** Antes de definir los DTOs finales de cada `accion`, validar la respuesta real obtenida mediante sesión válida o capturar un ejemplo real.
- **Estilo de comentarios:** Usar siempre comentarios de línea `//` y evitar anotaciones `//` dentro del cuerpo de las funciones.
- **Nomenclatura de código:** Las clases, archivos Kotlin y símbolos van en inglés (`ArrivalsScreen`, `RoutesScreen`, `StarScreen`, `ConnectionScreen`), manteniendo los textos visibles para el usuario en español.
- **Anti-Hardcoding**: Esta totalmente prohibido tener identificadores sueltos, de ser necesarios que sean declarados constantes o enumeradores.