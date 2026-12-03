package com.mibondimgp.app.data.remote

import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.IntersectionOption
import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.data.model.StreetOption
import com.mibondimgp.app.domain.routing.PublicBranchAliases
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

// Parser para las respuestas JSON (todo (no list) salio de scanear el network de la municipalidad 'cuando_llega.php' y salio webWS.php)
object MuniJsonParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseLines(raw: String): List<BusLine> {
        val palette = AppConstants.Defaults.BRANCH_PALETTE
        return extractObjects(raw).mapIndexedNotNull { idx, obj ->
            val code = obj.firstString("CodigoLineaParada", "codLinea", "codigo", "id")
                ?: return@mapIndexedNotNull null
            val name = obj.firstString("Descripcion", "descripcionLinea", "nombre", "linea")
                ?: code
            val company = obj.firstString("Entidad", "empresa", "nombreEntidad")
                ?: AppConstants.Defaults.FALLBACK_COMPANY
            BusLine(
                code = code.trim(),
                name = name.trim(),
                company = company.trim(),
                colorHex = palette[idx % palette.size]
            )
        }
    }

    private fun isValidRouteCoordinate(lat: Double, lon: Double): Boolean {
        return lat in AppConstants.Defaults.MAP_MIN_LAT..AppConstants.Defaults.MAP_MAX_LAT &&
        lon in AppConstants.Defaults.MAP_MIN_LON..AppConstants.Defaults.MAP_MAX_LON
    }

    fun parseStreets(raw: String): List<StreetOption> {
        return extractObjects(raw).mapNotNull { obj ->
            val code = obj.firstString("codCalle", "codigo", "id", "cod", "value") ?: return@mapNotNull null
            val name = obj.firstString("descripcion", "nombre", "calle", "label", "desc") ?: code
            StreetOption(code = code.trim(), name = stripCitySuffix(name))
        }
    }

    fun parseIntersections(raw: String): List<IntersectionOption> {
        return extractObjects(raw).mapNotNull { obj ->
            val code = obj.firstString("codInterseccion", "codCalle", "codigo", "id", "cod", "value")
                ?: return@mapNotNull null
            val name = obj.firstString("descripcion", "nombre", "interseccion", "calle", "label", "desc")
                ?: code
            IntersectionOption(code = code.trim(), name = stripCitySuffix(name))
        }
    }

    fun parseStops(raw: String): List<StopOption> {
        return extractStopObjects(raw).mapNotNull { obj ->
            val id = obj.firstString(
                "identificadorParada",
                "identificador",
                "codParada",
                "codigo",
                "parada",
                "id"
            ) ?: return@mapNotNull null
            val name = obj.firstString("descripcion", "nombre", "ubicacion", "direccion") ?: "Parada $id"
            val abbreviatedFlag = obj.firstString("AbreviaturaBandera")
            val expandedFlag = obj.firstString("AbreviaturaAmpliadaBandera")
            val flag = expandedFlag ?: abbreviatedFlag ?: obj.firstString(
                "DescripcionBandera",
                "DescripcionCortaBandera",
                "bandera",
                "ramal",
                "sentido",
                "linea"
            ) ?: ""
            val branchKey = municipalBranchKey(abbreviatedFlag, expandedFlag) ?: flag
            val lat = obj.firstDouble("LatitudParada", "latitud", "lat", "y")
            val lon = obj.firstDouble("LongitudParada", "longitud", "lon", "lng", "x")
            StopOption(
                id = id.trim(),
                name = stripCitySuffix(name),
                flag = flag.trim(),
                lat = lat,
                lon = lon,
                branchKey = branchKey.trim()
            )
        }
    }

    private fun municipalBranchKey(abbreviatedFlag: String?, expandedFlag: String?): String? {
        val destination = expandedFlag?.takeIf { it.isNotBlank() }
            ?: abbreviatedFlag?.takeIf { it.isNotBlank() }
            ?: return null
        val origin = abbreviatedFlag?.takeIf { it.isNotBlank() }
        return if (origin == null || origin.startsWith("-")) destination else "$destination por $origin"
    }

    private fun stripCitySuffix(value: String): String {
        return value
            .replace(Regex("\\s*-\\s*MAR DEL PLATA$", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun parseArrivals(
        raw: String,
        fallbackLineCode: String
    ): List<ArrivalInfo> {
        return extractObjects(raw).mapNotNull { obj ->
            val etaText = obj.firstString(
                "arribo",
                "tiempoRestante",
                "tiempo",
                "minutos",
                "demora",
                "descripcionArribo"
            ) ?: return@mapNotNull null
            val lineCode = obj.firstString("codigoLinea", "linea", "codLinea") ?: fallbackLineCode
            val lineName = obj.firstString("descripcionLinea", "nombreLinea", "lineaNombre")
                ?: "Línea $lineCode"
            val rawDestination = obj.firstString(
                "DescripcionBandera",
                "DescripcionCortaBandera",
                "AbreviaturaAmpliadaBandera",
                "DescripcionCartel",
                "Cartel",
                "bandera",
                "destino",
                "ramal",
                "sentido",
                "cabecera"
            )
            val branchName = obj.firstString(
                "ramal",
                "sublinea",
                "codigoBandera",
                "codRamal",
                "idRamal",
                "IdRecorrido",
                "bandera"
            )?.takeIf { it.isNotBlank() } ?: rawDestination
            val destination = rawDestination ?: "Ramal $lineCode"
            val unitId = obj.firstString("interno", "coche", "unidad", "idCoche")
            val etaMinutes = parseMinutesFromText(etaText)
            val distance = obj.firstDouble("distancia", "metros")?.toInt()
            val rawLat = obj.firstDouble("latitud", "lat", "y")
            val rawLon = obj.firstDouble("longitud", "lon", "lng", "x")
            val (lat, lon) = if (rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) {
                if (rawLat < -50.0 && rawLon > -45.0) rawLon to rawLat else rawLat to rawLon
            } else {
                null to null
            }
            ArrivalInfo(
                lineCode = lineCode.trim(),
                lineName = lineName.trim(),
                destination = destination.trim(),
                branchName = branchName?.trim(),
                etaText = etaText.trim(),
                etaMinutes = etaMinutes,
                distanceMeters = distance,
                unitId = unitId?.trim(),
                lat = lat,
                lon = lon
            )
        }
    }

    fun parseRoute(raw: String, lineCode: String, subline: String): RouteTrack {
        val rawObjects = extractRouteObjects(raw, subline)
        val dirKeys = arrayOf("sentido", "sublinea", "esVuelta", "idaVuelta", "direccion")
        val hasExplicitDirection = rawObjects.any { obj ->
            val dir = obj.firstString(*dirKeys)
            matchesSubline(dir, subline) == true
        }
        val objects = if (hasExplicitDirection) {
            rawObjects.filter { obj ->
                val dir = obj.firstString(*dirKeys)
                matchesSubline(dir, subline) != false
            }
        } else {
            rawObjects
        }

        val groupedPoints = linkedMapOf<String, MutableList<RoutePoint>>()
        val groupedStops = linkedMapOf<String, MutableList<RoutePoint>>()
        val groupedBranchKeys = linkedMapOf<String, String>()
        var autoSegment = 1
        var lastLat: Double? = null
        var lastLon: Double? = null
        var lastOrder: Int? = null
        var lastRawBranch: String? = null
        var lastBranchCode: String? = null

        for (obj in objects) {
            val semicolonDesc = obj.firstString("Descripcion")?.takeIf { it.contains(";") }
            val semicolonParts = semicolonDesc?.split(";")?.map { it.trim() }
            val parsedDescAbbreviatedFlag = semicolonParts?.getOrNull(1)?.takeIf { it.isNotBlank() }
            val parsedDescName = semicolonParts?.let { parts ->
                parts.getOrNull(2)?.takeIf { it.isNotBlank() }
                    ?: parts.getOrNull(1)?.takeIf { it.isNotBlank() }
            }
            val parsedDescBranchKey = if (semicolonParts?.getOrNull(2).isNullOrBlank()) {
                parsedDescName
            } else {
                municipalBranchKey(parsedDescAbbreviatedFlag, parsedDescName)
            }
            val parsedDescCode = semicolonParts?.firstOrNull()?.takeIf { it.isNotBlank() }

            val branchLabel = obj.firstString(
                "DescripcionBandera",
                "DescripcionCortaBandera",
                "AbreviaturaAmpliadaBandera",
                "nombreBandera",
                "ramal",
                "bandera",
                "nombreRamal"
            ) ?: parsedDescBranchKey ?: parsedDescName ?: obj.firstString("AbreviaturaBanderaSMP")
            val branchKey = if (branchLabel == parsedDescName) {
                parsedDescBranchKey ?: branchLabel
            } else {
                branchLabel
            }
            val branchCode = obj.firstString(
                "IdRecorrido",
                "codigoRecorrido",
                "codigoBandera",
                "codBandera",
                "idBandera",
                "codRamal",
                "idRamal"
            ) ?: parsedDescCode ?: obj.firstString("AbreviaturaBanderaSMP")
            val rawBranch = branchLabel ?: branchCode
            val rawLat = obj.firstDouble("latitud", "lat", "y")
            val rawLon = obj.firstDouble("longitud", "lon", "lng", "x")
            if (rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) {
                val (lat, lon) = if (rawLat < -50.0 && rawLon > -45.0) rawLon to rawLat else rawLat to rawLon
                if (!isValidRouteCoordinate(lat, lon)) continue
                val order = obj.firstDouble("orden", "secuencia", "nroOrden", "idOrden")?.toInt()
                val baseLabel = rawBranch ?: lastRawBranch
                val hasMonotonicOrder = (order != null && lastOrder != null && order >= lastOrder)
                val majorJump = !hasMonotonicOrder && (lastLat != null && lastLon != null &&
                    (kotlin.math.abs(lat - lastLat) > AppConstants.Routing.MAX_ROUTE_SEGMENT_JUMP_DEGREES ||
                        kotlin.math.abs(lon - lastLon) > AppConstants.Routing.MAX_ROUTE_SEGMENT_JUMP_DEGREES))
                val orderReset = (!(order == null || lastOrder == null || order >= lastOrder))
                val codeChanged = (branchCode != null && lastBranchCode != null && branchCode != lastBranchCode)
                if (majorJump || orderReset || codeChanged) {
                    if (rawBranch == null || rawBranch == lastRawBranch) {
                        autoSegment++
                    } else {
                        autoSegment = 1
                    }
                }
                val branchName = when {
                    baseLabel != null && autoSegment > 1 -> "$baseLabel · Ramal ${'A' + ((autoSegment - 1) % 26)}"
                    baseLabel != null -> baseLabel
                    else -> "Ramal ${'A' + ((autoSegment - 1) % 26)}"
                }
                if (!groupedBranchKeys.containsKey(branchName)) {
                    groupedBranchKeys[branchName] = branchKey ?: branchCode ?: branchName
                }
                lastLat = lat
                lastLon = lon
                lastOrder = order
                lastRawBranch = baseLabel
                if (branchCode != null) lastBranchCode = branchCode

                val label = if (semicolonDesc != null) null else obj.firstString("descripcion", "nombre", "parada", "calle")
                val isStop = obj.firstBoolean("IsPuntoPaso") == true ||
                    obj.firstString("esParada", "parada", "identificadorParada") != null ||
                    obj.firstString("tipo")?.contains("parada", ignoreCase = true) == true
                val pt = RoutePoint(lat = lat, lon = lon, label = label, isStop = isStop)
                if (pt.lat != groupedPoints[branchName]?.lastOrNull()?.lat ||
                    pt.lon != groupedPoints[branchName]?.lastOrNull()?.lon ||
                    pt.isStop
                ) {
                    groupedPoints.getOrPut(branchName) { mutableListOf() }.add(pt)
                }
                if (isStop) groupedStops.getOrPut(branchName) { mutableListOf() }.add(pt)
            } else {
                val branchName = rawBranch ?: "Ramal A"
                val encoded = obj.firstString("recorrido", "puntos", "coordenadas", "traza")
                if (encoded != null) {
                    groupedPoints.getOrPut(branchName) { mutableListOf() }
                        .addAll(parseCoordinateString(encoded))
                }
            }
        }

        val palette = AppConstants.Defaults.BRANCH_PALETTE
        val branches = groupedPoints.entries.mapIndexed { index, (name, pts) ->
            val rawStops = groupedStops[name].orEmpty()
            val resolvedStops = if (rawStops.isNotEmpty()) rawStops else pts.filterIndexed { i, _ -> i % 2 == 0 }
            val branchKey = groupedBranchKeys[name] ?: name
            RouteBranch(
                id = "branch_$index",
                name = PublicBranchAliases.displayName(lineCode, branchKey, name),
                colorHex = palette[index % palette.size],
                points = pts,
                stops = resolvedStops,
                branchKey = branchKey
            )
        }
        val primary = branches.firstOrNull()
        return RouteTrack(
            lineCode = lineCode,
            subline = subline,
            title = if (subline == AppConstants.Defaults.SUBLINE_OUTBOUND) {
                "Línea $lineCode · Recorrido Ida"
            } else {
                "Línea $lineCode · Recorrido Vuelta"
            },
            points = primary?.points.orEmpty(),
            stops = primary?.stops.orEmpty(),
            branches = branches
        )
    }

    private fun matchesSubline(dirValue: String?, subline: String): Boolean? {
        val norm = dirValue?.trim()?.lowercase() ?: return null
        val isInboundValue = norm == "1" ||
            norm == "v" ||
            norm == "true" ||
            norm == "si" ||
            norm == "sí" ||
            norm.contains("vuelta") ||
            norm.contains("regreso") ||
            norm.contains("retorno") ||
            norm.contains("inbound")
        val isOutboundValue = norm == "0" ||
            norm == "i" ||
            norm == "false" ||
            norm == "no" ||
            norm.contains("ida") ||
            norm.contains("outbound")
        if (!isInboundValue && !isOutboundValue) return null
        return if (subline == AppConstants.Defaults.SUBLINE_INBOUND) {
            isInboundValue && !isOutboundValue
        } else {
            isOutboundValue && !isInboundValue
        }
    }

    private fun extractRouteObjects(raw: String, subline: String): List<JsonObject> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return emptyList()
        if (root is JsonObject) {
            val dirKeys = if (subline == AppConstants.Defaults.SUBLINE_INBOUND) {
                listOf("vuelta", "recorridoVuelta", "inbound")
            } else {
                listOf("ida", "recorridoIda", "outbound")
            }
            for (key in dirKeys) {
                val child = root.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
                if (child != null) {
                    val unwrapped = unwrapObjects(child)
                    if (unwrapped.isNotEmpty()) return unwrapped
                }
            }
        }
        return unwrapObjects(root)
    }

    private fun parseCoordinateString(encoded: String): List<RoutePoint> {
        return encoded.split(";", "|", "\n", " ")
            .mapNotNull { pair ->
                val parts = pair.trim().split(",")
                if (parts.size >= 2) {
                    val rawLat = parts[0].trim().toDoubleOrNull()
                    val rawLon = parts[1].trim().toDoubleOrNull()
                    if (rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) {
                        val (lat, lon) = if (rawLat < -50.0 && rawLon > -45.0) rawLon to rawLat else rawLat to rawLon
                        if (isValidRouteCoordinate(lat, lon)) RoutePoint(lat, lon) else null
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
    }

    internal fun parseMinutesFromText(text: String): Int? {
        val lower = text.lowercase()
        if (lower.contains("llegando") || lower.contains("arribando") || lower.contains("en parada")) {
            return 0
        }
        val match = Regex("(\\d+)").find(lower) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private fun extractObjects(raw: String): List<JsonObject> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return emptyList()
        return unwrapObjects(root)
    }

    private fun extractStopObjects(raw: String): List<JsonObject> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return emptyList()
        val groupedStops = (root as? JsonObject)?.entries
            ?.firstOrNull { it.key.equals("paradas", ignoreCase = true) }
            ?.value
            ?: return unwrapObjects(root)

        return when (groupedStops) {
            is JsonObject -> {
                if (groupedStops.keys.any { it.equals("Identificador", ignoreCase = true) }) {
                    listOf(groupedStops)
                } else {
                    groupedStops.values.flatMap { unwrapObjects(it) }
                }
            }
            else -> unwrapObjects(groupedStops)
        }
    }

    private fun unwrapObjects(element: JsonElement): List<JsonObject> {
        return when (element) {
            is JsonArray -> element.flatMap { unwrapObjects(it) }
            is JsonObject -> {
                val wrapperKeys = listOf(
                    "d", "data", "resultado", "items", "lista",
                    "lineas", "calles", "intersecciones", "paradas",
                    "banderas", "ramales", "sublineas",
                    "arribos", "recorrido", "puntos", "coordenadas"
                )
                for (key in wrapperKeys) {
                    val child = element.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
                    if (child != null) {
                        if (child is JsonArray) return unwrapObjects(child)
                        if (child is JsonPrimitive && child.isString) {
                            val nested = runCatching { json.parseToJsonElement(child.content) }.getOrNull()
                            if (nested != null) return unwrapObjects(nested)
                        }
                    }
                }
                listOf(element)
            }
            is JsonPrimitive -> {
                if (element.isString) {
                    val nested = runCatching { json.parseToJsonElement(element.content) }.getOrNull()
                    if (nested != null) unwrapObjects(nested) else emptyList()
                } else {
                    emptyList()
                }
            }
        }
    }

    private fun JsonObject.firstString(vararg keys: String): String? {
        for (key in keys) {
            val entry = entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: continue
            val prim = entry.value as? JsonPrimitive ?: continue
            val content = prim.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
            if (content != null) return content
        }
        return null
    }

    private fun JsonObject.firstBoolean(vararg keys: String): Boolean? {
        for (key in keys) {
            val entry = entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: continue
            val prim = entry.value as? JsonPrimitive ?: continue
            val norm = prim.contentOrNull?.trim()?.lowercase() ?: continue
            when (norm) {
                "true", "1", "si", "sí" -> return true
                "false", "0", "no" -> return false
            }
        }
        return null
    }

    private fun JsonObject.firstDouble(vararg keys: String): Double? {
        for (key in keys) {
            val entry = entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: continue
            val prim = entry.value as? JsonPrimitive ?: continue
            val num = prim.doubleOrNull ?: prim.contentOrNull?.replace(",", ".")?.toDoubleOrNull()
            if (num != null) return num
        }
        return null
    }
}
