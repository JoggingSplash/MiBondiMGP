package com.mibondimgp.app.core

// Constantes (TEAM NO HARDCODING)
object AppConstants {

    object Api {
        const val BASE_ORIGIN = "https://appsl.mardelplata.gob.ar"
        const val MUNI_BASE_URL = "$BASE_ORIGIN/app_cuando_llega/web/cuando.php"
        const val MUNI_APP_URL = "$BASE_ORIGIN/apps/app_cuando_llegaV670/"
        const val MUNI_WS_URL = "$BASE_ORIGIN/app_cuando_llega/webWS.php"

        const val DEFAULT_USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

        const val HEADER_ACCEPT = "Accept"
        const val HEADER_ACCEPT_VALUE = "application/json, text/javascript, */*; q=0.01"
        const val HEADER_CONTENT_TYPE = "Content-Type"
        const val HEADER_CONTENT_TYPE_VALUE = "application/x-www-form-urlencoded; charset=UTF-8"
        const val HEADER_ORIGIN = "Origin"
        const val HEADER_REFERER = "Referer"
        const val HEADER_USER_AGENT = "User-Agent"
        const val HEADER_X_REQUESTED_WITH = "X-Requested-With"
        const val HEADER_X_REQUESTED_WITH_VALUE = "XMLHttpRequest"

        // SON UNOS GENIOSSSSSSSSSS
        const val ACTION_PARAM = "accion"
        const val ACTION_LINES = "RecuperarLineaPorCuandoLlega"
        const val ACTION_STREETS = "RecuperarCallesPrincipalPorLinea"
        const val ACTION_INTERSECTIONS = "RecuperarInterseccionPorLineaYCalle"
        const val ACTION_STOPS = "RecuperarParadasConBanderaPorLineaCalleEInterseccion"
        const val ACTION_ROUTE_STOPS = "RecuperarParadasConBanderaYDestinoPorLinea"
        const val ACTION_ROUTE = "RecuperarRecorridoParaMapaAbrevYAmpliPorEntidadYLinea"
        const val ACTION_ARRIVALS = "RecuperarProximosArribosW"

        const val PARAM_LINE_CODE = "codLinea"
        const val PARAM_STREET_CODE = "codCalle"
        const val PARAM_INTERSECTION_CODE = "codInterseccion"
        const val PARAM_IS_SUBLINE = "isSublinea"
        const val PARAM_STOP_ID = "identificadorParada"
        const val PARAM_ARRIVAL_LINE_CODE = "codigoLineaParada"

        const val COOKIE_CF_CLEARANCE = "cf_clearance"
        const val COOKIE_PHP_SESSION = "PHPSESSID"
        const val CLOUDFLARE_CHALLENGE_MARKER = "challenges.cloudflare.com"

        const val ARRIVAL_CACHE_MS = 10_000L
        const val STATIC_CACHE_MS = 300_000L
        const val HTTP_TIMEOUT_SECONDS = 15L
    }

    object Defaults {
        const val DEFAULT_LINE_CODE = "511"
        const val DEFAULT_STOP_CODE = "P4281"
        const val SUBLINE_OUTBOUND = "0"
        const val SUBLINE_INBOUND = "1"
        const val FALLBACK_COMPANY = "MGP"
        const val FALLBACK_COLOR_HEX = 0xFF00B4D8L

        const val MDP_CENTER_LAT = -38.0055 // gps
        const val MDP_CENTER_LON = -57.5426 // gps
        const val MAP_DEFAULT_ZOOM = 13.8
        const val MAP_MIN_LAT = -38.30
        const val MAP_MAX_LAT = -37.80
        const val MAP_MIN_LON = -57.95
        const val MAP_MAX_LON = -57.45

        const val DATASTORE_NAME = "mibondimgp_prefs"
        const val KEY_FAVORITES_JSON = "favorites_json"
        const val KEY_DEMO_MODE = "demo_mode_enabled"
        const val KEY_HAS_CHOSEN_MODE = "has_chosen_mode"

        const val ROUTE_ANIMATION_DURATION_MS = 2_400_000
        const val ARRIVAL_TICK_MS = 1_000L

        // jeje
        val BRANCH_PALETTE = listOf(
            0xFF00B4D8L,
            0xFFFFB703L,
            0xFF06D6A0L,
            0xFFEF476FL,
            0xFF8338ECL
        )
    }

    object Sections {
        const val ARRIVALS = "Arribos"
        const val STOPS = "Paradas"
        const val ROUTES = "Recorridos"
        const val CONNECTION = "Conexión"
        const val FAVORITES = "Favoritos"
    }

    object Routing {
        const val MAX_WALK_RADIUS_METERS = 500.0
        const val MAX_TRANSFER_DISTANCE_METERS = 200.0
        const val MAX_TRANSFERS = 2
        const val URBAN_BUS_SPEED_MPS = 5.5
        const val WALKING_SPEED_MPS = 1.35
        const val STOP_DWELL_MINUTES = 0.25
        const val TRANSFER_PENALTY_MINUTES = 10.0
        const val EARTH_RADIUS_METERS = 6_371_000.0
        const val MAX_ROUTE_SEGMENT_JUMP_DEGREES = 0.035
    }

    object Messages {
        const val APP_TITLE = "MiBondiMGP"
        const val DEMO_BADGE = "MODO DEMO"
        const val CONNECT_LIVE_BUTTON = "Conectarse"

        const val BUS_LINES_TITLE = "Líneas de Colectivo"
        const val QUERY_CARD_TITLE = "Buscar Colectivo"
        const val SEARCH_MODE_CODE = "Código de parada"
        const val SEARCH_MODE_ROUTE = "Línea · Ramal · Calle"
        const val STOP_CODE_LABEL = "Código de parada (ej. P4281)"
        const val BRANCH_LABEL = "Ramal"
        const val STREET_LABEL = "Calle principal"
        const val STREET_PLACEHOLDER = "Buscar calle..."
        const val INTERSECTION_LABEL = "Intersección"
        const val INTERSECTION_PLACEHOLDER = "Buscar intersección..."
        const val STOP_LABEL = "Parada / Bandera"
        const val STOP_PLACEHOLDER = "Seleccionar parada..."
        const val DIRECT_STOP_FALLBACK = "Parada directa"
        const val MINI_MAP_OPEN_STOPS = "Ver en Paradas"
        const val MINI_MAP_USER_LOCATION = "Tu ubicación"

        const val STOPS_TITLE = "Paradas"
        const val STOPS_SUBTITLE = "Explorá paradas por línea o código"
        const val STOPS_FILTER_PLACEHOLDER = "Filtrar por calle, barrio o código..."
        const val STOPS_VIEW_ARRIVALS = "Ver arribos"
        const val STOPS_OPEN_MAP = "Ver en mapa"
        const val STOPS_MAP_TITLE = "Elegir parada en el mapa"
        const val STOPS_MAP_SELECT_BUTTON = "Seleccionar"
        const val STOPS_MAP_HINT = "Tocá una parada en el mapa"
        const val STOPS_MAP_NO_MATCHING = "No hay paradas registradas sobre el trazado de este ramal."
        const val STOPS_MAP_LOADING = "Cargando todas las paradas de la línea..."
        const val STOPS_MAP_COUNT_FORMAT = "%d paradas disponibles para este ramal"
        const val STOPS_MAP_ERROR_FORMAT = "No se pudieron cargar todas las paradas: %s"
        const val STOPS_CLOSE_MAP = "Cerrar"

        const val UPCOMING_ARRIVALS_TITLE = "Próximos Arribos"
        const val NO_ARRIVALS_FORMAT = "No hay arribos próximos informados para %s."

        const val CLOUDFLARE_TITLE = "Validación de sesión requerida"
        const val CLOUDFLARE_BODY = "El servicio municipal pidió confirmar tu sesión para mostrar datos en vivo."
        const val CLOUDFLARE_ACTION_VALIDATE = "Validar sesión"
        const val CLOUDFLARE_ACTION_DEMO = "Usar Modo Demo"
        const val CLOUDFLARE_DIALOG_TITLE = "Portal Municipal"
        const val CLOUDFLARE_LOADING = "Cargando portal municipal..."
        const val CLOUDFLARE_READY = "Sesión lista. Podés continuar."
        const val CLOUDFLARE_PROMPT = "Si aparece verificación, completala y tocá Listo."
        const val CLOUDFLARE_CLOSE = "Cerrar"
        const val CLOUDFLARE_DONE = "Listo, usar sesión"

        const val ROUTES_TITLE = "Recorridos"
        const val ROUTES_SUBTITLE_FALLBACK = "Trazado en tiempo real"
        const val ROUTES_OUTBOUND_LABEL = "Recorrido Ida"
        const val ROUTES_INBOUND_LABEL = "Recorrido Vuelta"
        const val ROUTES_BRANCHES_TITLE = "Ramales disponibles"
        const val ROUTES_EMPTY = "Sin puntos de recorrido disponibles."
        const val ROUTES_STOPS_TITLE = "Paradas del Recorrido"
        const val ROUTES_BUS_ACTIVE = "Posición aproximada en tiempo real"
        const val ROUTES_BUS_MARKER_TITLE = "Bondi en tiempo real"

        const val STARTUP_TITLE = "¿Cómo querés iniciar MiBondiMGP?"
        const val STARTUP_BODY = "Elegí si querés conectarte en vivo al servicio municipal o explorar primero con datos de demostración."
        const val STARTUP_CONNECT_BUTTON = "Conectarme al servicio"
        const val STARTUP_DEMO_BUTTON = "Usar Modo Demo (offline)"

        const val FAVORITES_TITLE = "Paradas Favoritas"
        const val FAVORITES_SUBTITLE = "Tocá una parada para consultar sus arribos al instante"
        const val FAVORITES_EMPTY_TITLE = "Todavía no guardaste paradas"
        const val FAVORITES_EMPTY_BODY = "En la sección Arribos tocá la estrella para sumar tus paradas habituales."

        const val CONNECTION_TITLE = "Conexión"
        const val CONNECTION_SUBTITLE = "Estado frente a appsl.mardelplata.gob.ar"
        const val DEMO_MODE_TITLE = "Modo Demo"
        const val DEMO_MODE_BODY = "Usa datos locales realistas para probar arribos, recorridos y el bondi animado."
        const val MUNICIPAL_SESSION_TITLE = "Sesión Municipal"
        const val SESSION_ACTIVE = "Sesión Activa"
        const val SESSION_CHALLENGE = "Requiere Cloudflare"
        const val SESSION_ERROR = "Error de red"
        const val SESSION_UNKNOWN = "Sin verificar"
        const val NO_COOKIES = "Sin cookies guardadas"
        const val ACTIVE_COOKIES_PREFIX = "Cookies activas: "
        const val OPEN_WEBVIEW = "Abrir WebView"
        const val CLEAR_COOKIES = "Borrar cookies"
        const val CLEAR_CACHE = "Limpiar caché local"
        const val ACTIONS_CARD_TITLE = "Acciones integradas"

        const val ERROR_CLOUDFLARE_TEMPLATE = "Cloudflare solicitó validación de sesión (%d)."
        const val ERROR_HTTP_TEMPLATE = "El servidor respondió HTTP %d"
        const val ERROR_NETWORK_PREFIX = "Error de conexión: "
        const val ERROR_UNKNOWN = "desconocido"

        const val PLANNER_TITLE = "Conexión A → B"
        const val PLANNER_SUBTITLE = "Tocá dos puntos en el mapa (radio 500 m)"
        const val PLANNER_PICK_ORIGIN = "Elegir Origen"
        const val PLANNER_PICK_DESTINATION = "Elegir Destino"
        const val PLANNER_CLEAR = "Limpiar"
        const val PLANNER_SHOW_MST = "Red" // AGM queda mal
        const val PLANNER_LOADING = "Calculando red de recorridos..."
        const val PLANNER_HINT = "Tocá el mapa para marcar Origen y Destino."
        const val PLANNER_NO_CONNECTION = "No hay colectivos que conecten esos puntos con ≤ 2 transbordos (radio 500 m)."
    }
}
