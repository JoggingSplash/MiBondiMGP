package com.mibondimgp.app.data.repository

import android.content.Context
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.IntersectionOption
import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.data.model.StreetOption
import com.mibondimgp.app.data.remote.MuniJsonParser

// Catálogo inicial de líneas de Mar del Plata y datos realistas por línea para Modo Demo.
object DemoTransitData {

    val busLines: List<BusLine> = listOf(
        BusLine("511", "511", "Peralta Ramos", 0xFFFFB703),
        BusLine("512", "512", "Peralta Ramos", 0xFFFB8500),
        BusLine("521", "521", "12 de Octubre", 0xFF06D6A0),
        BusLine("522", "522", "12 de Octubre", 0xFF118AB2),
        BusLine("523", "523", "12 de Octubre", 0xFFEF476F),
        BusLine("531", "531", "25 de Mayo", 0xFF3A86FF),
        BusLine("532", "532", "25 de Mayo", 0xFF8338EC),
        BusLine("533", "533", "25 de Mayo", 0xFFFF006E),
        BusLine("541", "541", "25 de Mayo", 0xFF00B4D8),
        BusLine("542", "542", "25 de Mayo", 0xFF06D6A0),
        BusLine("543", "543", "25 de Mayo", 0xFFFFB703),
        BusLine("551", "551", "25 de Mayo", 0xFF118AB2),
        BusLine("552", "552", "25 de Mayo", 0xFFFB8500),
        BusLine("553", "553", "25 de Mayo", 0xFFEF476F),
        BusLine("554", "554", "25 de Mayo", 0xFF3A86FF),
        BusLine("555", "555", "25 de Mayo", 0xFF8338EC),
        BusLine("562", "562", "Costa Azul", 0xFF00B4D8),
        BusLine("563", "563", "Costa Azul", 0xFF06D6A0),
        BusLine("571", "571", "El Libertador", 0xFFFFB703),
        BusLine("573", "573", "El Libertador", 0xFFFB8500),
        BusLine("581", "581", "12 de Octubre", 0xFF118AB2),
        BusLine("591", "591", "12 de Octubre", 0xFFEF476F),
        BusLine("593", "593", "12 de Octubre", 0xFF3A86FF),
        BusLine("593C", "593C", "12 de Octubre", 0xFF8338EC),
        BusLine("715", "715", "Batán", 0xFF8338EC),
        BusLine("717", "717", "Sierra de los Padres", 0xFF06D6A0),
        BusLine("720", "720", "Batán", 0xFFFFB703)
    )

    // Calles específicas según la línea seleccionada en Mar del Plata.
    fun demoStreets(lineCode: String): List<StreetOption> {
        return when {
            lineCode in listOf("511", "512") -> listOf(
                StreetOption("5110", "Bv. Marítimo Patricio Peralta Ramos"),
                StreetOption("5111", "Av. Colón"),
                StreetOption("5112", "Av. Edison"),
                StreetOption("5113", "Av. Mario Bravo")
            )
            lineCode in listOf("521", "522", "523") -> listOf(
                StreetOption("5210", "Av. 12 de Octubre"),
                StreetOption("5211", "Cerrito"),
                StreetOption("5212", "Av. Juan B. Justo"),
                StreetOption("5213", "Av. Independencia")
            )
            lineCode in listOf("531", "532", "533") -> listOf(
                StreetOption("5310", "Av. Constitución"),
                StreetOption("5311", "Av. Pedro Luro"),
                StreetOption("5312", "Av. Tejedor"),
                StreetOption("5313", "Jara")
            )
            lineCode in listOf("541", "542", "543") -> listOf(
                StreetOption("5410", "Av. Independencia"),
                StreetOption("5411", "Av. Juan B. Justo"),
                StreetOption("5412", "Av. Juan José Paso"),
                StreetOption("5413", "Santa Fe")
            )
            lineCode in listOf("551", "552", "553", "554", "555") -> listOf(
                StreetOption("5510", "Av. Champagnat"),
                StreetOption("5511", "Av. Pedro Luro"),
                StreetOption("5512", "Av. Colón"),
                StreetOption("5513", "Santiago del Estero")
            )
            lineCode in listOf("562", "563") -> listOf(
                StreetOption("5610", "Leandro N. Alem"),
                StreetOption("5611", "Bernardo de Irigoyen"),
                StreetOption("5612", "Av. Patricio Peralta Ramos"),
                StreetOption("5613", "Alvarado")
            )
            lineCode in listOf("571", "573") -> listOf(
                StreetOption("5710", "Av. Libertad"),
                StreetOption("5711", "Av. San Martín"),
                StreetOption("5712", "Av. Félix U. Camet"),
                StreetOption("5713", "Salta")
            )
            lineCode in listOf("581", "591", "593") -> listOf(
                StreetOption("5810", "Av. Martínez de Hoz"),
                StreetOption("5811", "Av. Fortunato de la Plaza"),
                StreetOption("5812", "Av. Peralta Ramos"),
                StreetOption("5813", "Magallanes")
            )
            lineCode in listOf("715", "720") -> listOf(
                StreetOption("7150", "Ruta 88 (Av. Jacinto Peralta Ramos)"),
                StreetOption("7151", "Av. Juan B. Justo"),
                StreetOption("7152", "Av. Champagnat"),
                StreetOption("7153", "Av. Pedro Luro")
            )
            lineCode == "717" -> listOf(
                StreetOption("7170", "Ruta 226 (Av. Luro)"),
                StreetOption("7171", "Av. Arturo Alió"),
                StreetOption("7172", "Av. Independencia"),
                StreetOption("7173", "Acceso Sierra de los Padres")
            )
            else -> listOf(
                StreetOption("5503", "Av. Pedro Luro"),
                StreetOption("5504", "Av. Colón"),
                StreetOption("5505", "Av. Independencia"),
                StreetOption("5506", "San Martín")
            )
        }
    }

    // Intersecciones reales compatibles con la calle y línea seleccionadas.
    fun demoIntersections(lineCode: String, streetCode: String): List<IntersectionOption> {
        val base = when {
            streetCode.startsWith("511") -> listOf("Buenos Aires", "Güemes", "Almafuerte", "Av. Juan B. Justo")
            streetCode.startsWith("521") -> listOf("Edison", "Magallanes", "Av. Martínez de Hoz", "El Cano")
            streetCode.startsWith("531") -> listOf("Carballo", "Patagones", "Av. Champagnat", "20 de Septiembre")
            streetCode.startsWith("541") -> listOf("Av. Colón", "Av. Pedro Luro", "Alvarado", "Garay")
            streetCode.startsWith("551") -> listOf("Rivadavia", "San Martín", "Av. Independencia", "Córdoba")
            streetCode.startsWith("561") -> listOf("Formosa", "Quintana", "Rodríguez Peña", "Av. Juan B. Justo")
            streetCode.startsWith("571") -> listOf("España", "Jujuy", "Av. Jara", "14 de Julio")
            streetCode.startsWith("581") -> listOf("Diagonal Estados Unidos", "El Cano", "Vértiz", "Punta Mogotes")
            streetCode.startsWith("715") -> listOf("Av. Polonia", "Av. Tetamanti", "Calle 134 (Batán)", "Av. Luro")
            streetCode.startsWith("717") -> listOf("Av. Champagnat", "180 (El Coyunco)", "Laguna de los Padres", "Centro")
            else -> listOf("Av. Independencia", "San Luis", "Santiago del Estero", "Córdoba")
        }
        return base.mapIndexed { idx, name ->
            IntersectionOption(code = "${lineCode}_${streetCode}_$idx", name = name)
        }
    }

    fun demoStops(lineCode: String, streetCode: String, intersectionCode: String): List<StopOption> {
        val streetName = demoStreets(lineCode).firstOrNull { it.code == streetCode }?.name ?: "Av. Luro"
        val interName = demoIntersections(lineCode, streetCode).firstOrNull { it.code == intersectionCode }?.name
            ?: "Independencia"
        val stopBaseId = "P${lineCode}${streetCode.takeLast(1)}"
        val branches = demoRoute(lineCode, AppConstants.Defaults.SUBLINE_OUTBOUND).branches
        val streetIndex = demoStreets(lineCode).indexOfFirst { it.code == streetCode }.coerceAtLeast(0)
        val matchingBranches = if (branches.size > 1 && streetIndex % 2 == 0) {
            listOf(branches.first())
        } else {
            branches
        }
        return matchingBranches.mapIndexed { idx, branch ->
            StopOption(
                id = "${stopBaseId}${idx + 1}",
                name = "$streetName y $interName",
                flag = branch.name,
                lat = branch.points.firstOrNull()?.lat ?: -38.0005,
                lon = branch.points.firstOrNull()?.lon ?: -57.5502
            )
        }
    }

    fun demoRouteStops(context: Context, lineCode: String, subline: String): List<StopOption> {
        val directory = "stops"
        val fixture = "stops_${lineCode}_${subline}.json"
        val availableAssets = context.applicationContext.assets.list(directory).orEmpty().toSet()
        if (fixture !in availableAssets) return emptyList()

        val raw = context.applicationContext.assets.open("$directory/$fixture")
            .bufferedReader()
            .use { it.readText() }
        return MuniJsonParser.parseStops(raw)
    }

    fun demoArrivals(lineCode: String, stopId: String): List<ArrivalInfo> {
        val company = busLines.firstOrNull { it.code == lineCode }?.company ?: "MGP"
        return listOf(
            ArrivalInfo(
                lineCode = lineCode,
                lineName = "Línea $lineCode",
                destination = "Ramal A · $company ($stopId)",
                branchName = "Ramal A",
                etaText = "3 min",
                etaMinutes = 3,
                distanceMeters = 420,
                unitId = "Coche 48"
            ),
            ArrivalInfo(
                lineCode = lineCode,
                lineName = "Línea $lineCode",
                destination = "Ramal B · $company",
                branchName = "Ramal B",
                etaText = "11 min",
                etaMinutes = 11,
                distanceMeters = 1850,
                unitId = "Coche 19"
            ),
            ArrivalInfo(
                lineCode = lineCode,
                lineName = "Línea $lineCode",
                destination = "Ramal C · Refuerzo",
                branchName = "Ramal C",
                etaText = "19 min",
                etaMinutes = 19,
                distanceMeters = 3400,
                unitId = "Coche 72"
            )
        )
    }

    fun demoRoute(lineCode: String, subline: String): RouteTrack {
        val isOutbound = subline == AppConstants.Defaults.SUBLINE_OUTBOUND
        val dirSuffix = if (isOutbound) "Ida" else "Vuelta"
        val palette = AppConstants.Defaults.BRANCH_PALETTE

        val branchSpecs: List<Pair<String, List<RoutePoint>>> = when (lineCode) {
            "555" -> listOf(
                "Ramal A · Hospital Regional / Centro ($dirSuffix)" to if (isOutbound) listOf(
                    RoutePoint(-37.9898, -57.5865, "Av. Juan B. Justo y Champagnat", isStop = true),
                    RoutePoint(-37.9942, -57.5735, "Av. Luro y Champagnat", isStop = true),
                    RoutePoint(-37.9985, -57.5612, "Av. Luro y Jara", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true),
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Costa", isStop = true)
                ) else listOf(
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Costa", isStop = true),
                    RoutePoint(-38.0058, -57.5488, "Rivadavia y Santa Fe", isStop = true),
                    RoutePoint(-38.0028, -57.5542, "Belgrano y Salta", isStop = true),
                    RoutePoint(-37.9985, -57.5612, "Av. Luro y Jara", isStop = true),
                    RoutePoint(-37.9942, -57.5735, "Av. Luro y Champagnat", isStop = true),
                    RoutePoint(-37.9898, -57.5865, "Av. Juan B. Justo y Champagnat", isStop = true)
                ),
                "Ramal B · Parque Camet / Puerto ($dirSuffix)" to if (isOutbound) listOf(
                    RoutePoint(-37.9592, -57.5445, "Parque Camet · Félix U. Camet", isStop = true),
                    RoutePoint(-37.9748, -57.5462, "Av. Constitución y Costa", isStop = true),
                    RoutePoint(-37.9896, -57.5471, "La Perla · Bv. Marítimo", isStop = true),
                    RoutePoint(-38.0038, -57.5473, "Catedral / Centro", isStop = true),
                    RoutePoint(-38.0185, -57.5420, "Av. Colón y Güemes", isStop = true),
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true)
                ) else listOf(
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true),
                    RoutePoint(-38.0218, -57.5355, "Leandro N. Alem y Formosa", isStop = true),
                    RoutePoint(-38.0095, -57.5398, "Alvear y Colón", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true),
                    RoutePoint(-37.9592, -57.5445, "Parque Camet · Félix U. Camet", isStop = true)
                )
            )
            "511" -> listOf(
                "Ramal A · Bv. Marítimo / Playa Grande ($dirSuffix)" to if (isOutbound) listOf(
                    RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true),
                    RoutePoint(-37.9958, -57.5469, "Plaza España", isStop = true),
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Casino", isStop = true),
                    RoutePoint(-38.0207, -57.5305, "Playa Chica", isStop = true),
                    RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true)
                ) else listOf(
                    RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true),
                    RoutePoint(-38.0195, -57.5410, "Bernardo de Irigoyen y Quintana", isStop = true),
                    RoutePoint(-38.0092, -57.5445, "Córdoba y Colón", isStop = true),
                    RoutePoint(-37.9998, -57.5480, "Santiago del Estero y Luro", isStop = true),
                    RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true)
                ),
                "Ramal B · Av. Colón / Punta Mogotes ($dirSuffix)" to if (isOutbound) listOf(
                    RoutePoint(-37.9974, -57.5554, "Estación Ferroautomotora", isStop = true),
                    RoutePoint(-38.0068, -57.5522, "Av. Colón e Independencia", isStop = true),
                    RoutePoint(-38.0215, -57.5602, "Av. Edison y 12 de Octubre", isStop = true),
                    RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true)
                ) else listOf(
                    RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true),
                    RoutePoint(-38.0372, -57.5389, "Puerto · Av. Martínez de Hoz", isStop = true),
                    RoutePoint(-38.0185, -57.5572, "Av. Independencia y Juan B. Justo", isStop = true),
                    RoutePoint(-37.9974, -57.5554, "Estación Ferroautomotora", isStop = true)
                )
            )
            in listOf("521", "522") -> listOf(
                "Ramal A · 12 de Octubre / Puerto ($dirSuffix)" to if (isOutbound) listOf(
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0165, -57.5588, "Cerrito y Juan B. Justo", isStop = true),
                    RoutePoint(-38.0268, -57.5515, "Av. 12 de Octubre y Edison", isStop = true),
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true)
                ) else listOf(
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true),
                    RoutePoint(-38.0315, -57.5405, "Av. Juan B. Justo y Alem", isStop = true),
                    RoutePoint(-38.0185, -57.5572, "Av. Juan B. Justo e Independencia", isStop = true),
                    RoutePoint(-38.0028, -57.5542, "Salta y Belgrano", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true)
                ),
                "Ramal B · Cerrito / Centro ($dirSuffix)" to if (isOutbound) listOf(
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true),
                    RoutePoint(-38.0330, -57.5645, "Cerrito Sur", isStop = true),
                    RoutePoint(-38.0245, -57.5610, "Cerrito y 12 de Octubre", isStop = true),
                    RoutePoint(-38.0185, -57.5572, "Av. Juan B. Justo e Independencia", isStop = true),
                    RoutePoint(-38.0068, -57.5522, "Av. Colón e Independencia", isStop = true),
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true)
                ) else listOf(
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true),
                    RoutePoint(-38.0058, -57.5488, "Rivadavia y Santa Fe", isStop = true),
                    RoutePoint(-38.0125, -57.5545, "Av. Independencia y Alvarado", isStop = true),
                    RoutePoint(-38.0225, -57.5625, "Av. Edison y El Cano", isStop = true),
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true)
                )
            )
            in listOf("531", "532", "533") -> listOf(
                "Ramal A · Av. Constitución / Centro ($dirSuffix)" to listOf(
                    RoutePoint(-37.9715, -57.5712, "Av. Constitución y Champagnat", isStop = true),
                    RoutePoint(-37.9788, -57.5592, "Av. Constitución y Tejedor", isStop = true),
                    RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true),
                    RoutePoint(-37.9958, -57.5469, "Plaza España", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true)
                ),
                "Ramal B · Av. Luro / Jara ($dirSuffix)" to listOf(
                    RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                    RoutePoint(-37.9985, -57.5612, "Av. Luro y Jara", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín", isStop = true),
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Costa", isStop = true)
                )
            )
            in listOf("541", "542", "543") -> listOf(
                "Ramal A · Av. Independencia / Centro ($dirSuffix)" to listOf(
                    RoutePoint(-38.0185, -57.5572, "Av. Independencia y Juan B. Justo", isStop = true),
                    RoutePoint(-38.0068, -57.5522, "Av. Independencia y Colón", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Independencia y Luro", isStop = true),
                    RoutePoint(-37.9958, -57.5469, "Plaza España / Costa", isStop = true)
                ),
                "Ramal B · Juan B. Justo / Santa Fe ($dirSuffix)" to listOf(
                    RoutePoint(-38.0110, -57.5715, "Av. Juan B. Justo y Champagnat", isStop = true),
                    RoutePoint(-38.0165, -57.5588, "Av. Juan B. Justo y Cerrito", isStop = true),
                    RoutePoint(-38.0218, -57.5460, "Av. Juan B. Justo y Alem", isStop = true),
                    RoutePoint(-38.0128, -57.5465, "Santa Fe y Alvarado", isStop = true),
                    RoutePoint(-38.0048, -57.5482, "Santa Fe y San Martín", isStop = true)
                )
            )
            in listOf("551", "552", "553", "554") -> listOf(
                "Ramal A · Av. Champagnat / Luro ($dirSuffix)" to listOf(
                    RoutePoint(-37.9865, -57.5750, "Av. Champagnat y Constitución", isStop = true),
                    RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                    RoutePoint(-38.0012, -57.5572, "Av. Luro y Jara", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true)
                ),
                "Ramal B · Av. Colón / Terminal ($dirSuffix)" to listOf(
                    RoutePoint(-37.9974, -57.5554, "Estación Ferroautomotora", isStop = true),
                    RoutePoint(-38.0042, -57.5545, "Av. Colón y Jara", isStop = true),
                    RoutePoint(-38.0068, -57.5522, "Av. Colón e Independencia", isStop = true),
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Casino", isStop = true),
                    RoutePoint(-38.0155, -57.5340, "Bv. Marítimo y Alvear", isStop = true)
                )
            )
            in listOf("562", "563") -> listOf(
                "Ramal A · Alem / Playa Grande ($dirSuffix)" to listOf(
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true),
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Av. Colón"),
                    RoutePoint(-38.0128, -57.5395, "Güemes y Alvarado", isStop = true),
                    RoutePoint(-38.0182, -57.5372, "Leandro N. Alem y Rodríguez Peña"),
                    RoutePoint(-38.0218, -57.5355, "Leandro N. Alem y Formosa", isStop = true),
                    RoutePoint(-38.0260, -57.5342, "Leandro N. Alem y Almafuerte"),
                    RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true)
                ),
                "Ramal B · Bernardo de Irigoyen / Puerto ($dirSuffix)" to listOf(
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón", isStop = true),
                    RoutePoint(-38.0115, -57.5432, "Bernardo de Irigoyen y Alvarado"),
                    RoutePoint(-38.0160, -57.5422, "Bernardo de Irigoyen y Rodríguez Peña"),
                    RoutePoint(-38.0195, -57.5410, "Bernardo de Irigoyen y Quintana", isStop = true),
                    RoutePoint(-38.0245, -57.5408, "Bernardo de Irigoyen y Matheu"),
                    RoutePoint(-38.0315, -57.5405, "Av. Juan B. Justo y Alem", isStop = true),
                    RoutePoint(-38.0350, -57.5396, "Av. Martínez de Hoz y 12 de Octubre"),
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true)
                )
            )
            in listOf("571", "573") -> listOf(
                "Ramal A · Av. Libertad / Centro ($dirSuffix)" to listOf(
                    RoutePoint(-37.9795, -57.5810, "Av. Libertad y Champagnat", isStop = true),
                    RoutePoint(-37.9862, -57.5678, "Av. Libertad y Jara", isStop = true),
                    RoutePoint(-37.9928, -57.5535, "Av. Libertad y Salta", isStop = true),
                    RoutePoint(-37.9958, -57.5469, "Plaza España / Costa", isStop = true)
                ),
                "Ramal B · Av. Félix U. Camet / San Martín ($dirSuffix)" to listOf(
                    RoutePoint(-37.9625, -57.5455, "Av. Félix U. Camet y Parque Camet", isStop = true),
                    RoutePoint(-37.9748, -57.5462, "Av. Félix U. Camet y Estrada", isStop = true),
                    RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true),
                    RoutePoint(-37.9958, -57.5469, "Plaza España", isStop = true),
                    RoutePoint(-38.0038, -57.5473, "Catedral / San Martín", isStop = true)
                )
            )
            in listOf("581", "591", "593") -> listOf(
                "Ramal A · Martínez de Hoz / Punta Mogotes ($dirSuffix)" to listOf(
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Casino", isStop = true),
                    RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true),
                    RoutePoint(-38.0372, -57.5389, "Puerto · Martínez de Hoz", isStop = true),
                    RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true),
                    RoutePoint(-38.0575, -57.5485, "Faro Punta Mogotes", isStop = true)
                ),
                "Ramal B · Fortunato de la Plaza / Mogotes ($dirSuffix)" to listOf(
                    RoutePoint(-38.0110, -57.5715, "Av. Champagnat y Juan B. Justo", isStop = true),
                    RoutePoint(-38.0225, -57.5712, "Av. Fortunato de la Plaza y Polonia", isStop = true),
                    RoutePoint(-38.0320, -57.5560, "Av. Fortunato de la Plaza y Edison", isStop = true),
                    RoutePoint(-38.0395, -57.5480, "Av. Martínez de Hoz y Magallanes", isStop = true),
                    RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true)
                )
            )
            in listOf("715", "720") -> listOf(
                "Ramal A · Ruta 88 / Batán ($dirSuffix)" to listOf(
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                    RoutePoint(-38.0155, -57.5815, "Av. Jacinto Peralta Ramos y Polonia", isStop = true),
                    RoutePoint(-38.0315, -57.6040, "Ruta 88 · Parque Industrial", isStop = true)
                ),
                "Ramal B · Av. Juan B. Justo / Ruta 88 ($dirSuffix)" to listOf(
                    RoutePoint(-38.0285, -57.5338, "Playa Grande / Costa", isStop = true),
                    RoutePoint(-38.0218, -57.5460, "Av. Juan B. Justo y Alem", isStop = true),
                    RoutePoint(-38.0185, -57.5572, "Av. Juan B. Justo e Independencia", isStop = true),
                    RoutePoint(-38.0110, -57.5715, "Av. Juan B. Justo y Champagnat", isStop = true),
                    RoutePoint(-38.0235, -57.5920, "Ruta 88 y Av. Tetamanti", isStop = true)
                )
            )
            "717" -> listOf(
                "Ramal A · Ruta 226 / Sierra de los Padres ($dirSuffix)" to listOf(
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                    RoutePoint(-37.9810, -57.6020, "Ruta 226 · Barrio Hipódromo", isStop = true),
                    RoutePoint(-37.9585, -57.6450, "Ruta 226 · Laguna de los Padres", isStop = true)
                ),
                "Ramal B · Av. Arturo Alió / Centro ($dirSuffix)" to listOf(
                    RoutePoint(-37.9845, -57.5860, "Av. Arturo Alió y Libertad", isStop = true),
                    RoutePoint(-37.9912, -57.5785, "Av. Arturo Alió y Luro", isStop = true),
                    RoutePoint(-37.9985, -57.5612, "Av. Luro y Jara", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true)
                )
            )
            "512", "523", "533", "541", "554", "562", "573", "591", "715", "717", "720" ->
                listOf(branchSpecsForSingleLine(lineCode, isOutbound, dirSuffix))
            else -> listOf(
                "Ramal A · Costa / Centro ($dirSuffix)" to listOf(
                    RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true),
                    RoutePoint(-37.9958, -57.5469, "Plaza España", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0067, -57.5426, "Plaza Colón / Casino", isStop = true),
                    RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true)
                ),
                "Ramal B · Independencia / Puerto ($dirSuffix)" to listOf(
                    RoutePoint(-37.9974, -57.5554, "Estación Ferroautomotora", isStop = true),
                    RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                    RoutePoint(-38.0092, -57.5568, "Av. Independencia y Juan B. Justo", isStop = true),
                    RoutePoint(-38.0215, -57.5602, "Av. Edison y 12 de Octubre", isStop = true),
                    RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true)
                )
            )
        }

        val branches = branchSpecs.mapIndexed { idx, (name, pts) ->
            RouteBranch(
                id = "${lineCode}_$idx",
                name = name,
                colorHex = palette[idx % palette.size],
                points = pts,
                stops = pts.filter { it.isStop }
            )
        }

        return RouteTrack(
            lineCode = lineCode,
            subline = subline,
            title = if (branches.size == 1) {
                "Línea $lineCode · $dirSuffix"
            } else {
                "Línea $lineCode · $dirSuffix (${branches.size} ramales)"
            },
            points = branches.first().points,
            stops = branches.first().stops,
            branches = branches
        )
    }

    fun demoRoute(context: Context, lineCode: String, subline: String): RouteTrack {
        val routeDirectory = "routes"
        val availableAssets = context.applicationContext.assets.list(routeDirectory).orEmpty().toSet()
        val directionalFixture = "route_${lineCode}_${subline}.json"
        val genericFixture = "route_$lineCode.json"
        val fixture = when {
            directionalFixture in availableAssets -> "$routeDirectory/$directionalFixture"
            genericFixture in availableAssets -> "$routeDirectory/$genericFixture"
            else -> return demoRoute(lineCode, subline)
        }
        val raw = context.applicationContext.assets.open(fixture).bufferedReader().use { it.readText() }
        return DemoRouteFixtureParser.parse(raw, lineCode, subline)
    }

    private fun branchSpecsForSingleLine(
        lineCode: String,
        isOutbound: Boolean,
        dirSuffix: String
    ): Pair<String, List<RoutePoint>> {
        return when (lineCode) {
            "512" -> "Ramal Único · Av. Colón / Punta Mogotes ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-37.9974, -57.5554, "Estación Ferroautomotora", isStop = true),
                RoutePoint(-38.0068, -57.5522, "Av. Colón e Independencia", isStop = true),
                RoutePoint(-38.0215, -57.5602, "Av. Edison y 12 de Octubre", isStop = true),
                RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true)
            ) else listOf(
                RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true),
                RoutePoint(-38.0372, -57.5389, "Puerto · Av. Martínez de Hoz", isStop = true),
                RoutePoint(-38.0185, -57.5572, "Av. Independencia y Juan B. Justo", isStop = true),
                RoutePoint(-37.9974, -57.5554, "Estación Ferroautomotora", isStop = true)
            )
            "523" -> "Ramal Único · Cerrito / Centro ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true),
                RoutePoint(-38.0330, -57.5645, "Cerrito Sur", isStop = true),
                RoutePoint(-38.0185, -57.5572, "Av. Juan B. Justo e Independencia", isStop = true),
                RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true)
            ) else listOf(
                RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true),
                RoutePoint(-38.0058, -57.5488, "Rivadavia y Santa Fe", isStop = true),
                RoutePoint(-38.0225, -57.5625, "Av. Edison y El Cano", isStop = true),
                RoutePoint(-38.0372, -57.5389, "Puerto", isStop = true)
            )
            "533" -> "Ramal Único · Av. Luro / Jara ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                RoutePoint(-37.9985, -57.5612, "Av. Luro y Jara", isStop = true),
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                RoutePoint(-38.0067, -57.5426, "Plaza Colón / Costa", isStop = true)
            ) else listOf(
                RoutePoint(-38.0067, -57.5426, "Plaza Colón / Costa", isStop = true),
                RoutePoint(-38.0042, -57.5545, "Av. Colón y Jara", isStop = true),
                RoutePoint(-37.9985, -57.5612, "Av. Luro y Jara", isStop = true),
                RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true)
            )
            "541" -> "Ramal Único · Av. Independencia / Costa ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-38.0185, -57.5572, "Av. Independencia y Juan B. Justo", isStop = true),
                RoutePoint(-38.0068, -57.5522, "Av. Independencia y Colón", isStop = true),
                RoutePoint(-38.0005, -57.5502, "Av. Independencia y Luro", isStop = true),
                RoutePoint(-37.9958, -57.5469, "Plaza España / Costa", isStop = true)
            ) else listOf(
                RoutePoint(-37.9958, -57.5469, "Plaza España / Costa", isStop = true),
                RoutePoint(-38.0028, -57.5542, "Salta y Belgrano", isStop = true),
                RoutePoint(-38.0125, -57.5545, "Av. Independencia y Alvarado", isStop = true),
                RoutePoint(-38.0185, -57.5572, "Av. Independencia y Juan B. Justo", isStop = true)
            )
            "554" -> "Ramal Único · Av. Champagnat / Luro ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-37.9865, -57.5750, "Av. Champagnat y Constitución", isStop = true),
                RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true)
            ) else listOf(
                RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true),
                RoutePoint(-38.0058, -57.5488, "Rivadavia y Santa Fe", isStop = true),
                RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                RoutePoint(-37.9865, -57.5750, "Av. Champagnat y Constitución", isStop = true)
            )
            "562" -> "Ramal Único · Alem / Playa Grande ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true),
                RoutePoint(-38.0128, -57.5395, "Güemes y Alvarado", isStop = true),
                RoutePoint(-38.0218, -57.5355, "Leandro N. Alem y Formosa", isStop = true),
                RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true)
            ) else listOf(
                RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true),
                RoutePoint(-38.0195, -57.5410, "Bernardo de Irigoyen y Quintana", isStop = true),
                RoutePoint(-38.0092, -57.5445, "Córdoba y Colón", isStop = true),
                RoutePoint(-38.0044, -57.5471, "Centro · San Martín y San Luis", isStop = true)
            )
            "573" -> "Ramal Único · Av. Libertad / Centro ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-37.9795, -57.5810, "Av. Libertad y Champagnat", isStop = true),
                RoutePoint(-37.9862, -57.5678, "Av. Libertad y Jara", isStop = true),
                RoutePoint(-37.9928, -57.5535, "Av. Libertad y Salta", isStop = true),
                RoutePoint(-37.9958, -57.5469, "Plaza España / Costa", isStop = true)
            ) else listOf(
                RoutePoint(-37.9958, -57.5469, "Plaza España / Costa", isStop = true),
                RoutePoint(-37.9905, -57.5562, "Balcarce y Jujuy", isStop = true),
                RoutePoint(-37.9862, -57.5678, "Av. Libertad y Jara", isStop = true),
                RoutePoint(-37.9795, -57.5810, "Av. Libertad y Champagnat", isStop = true)
            )
            "591" -> "Ramal Único · Fortunato de la Plaza / Mogotes ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-38.0110, -57.5715, "Av. Champagnat y Juan B. Justo", isStop = true),
                RoutePoint(-38.0225, -57.5712, "Av. Fortunato de la Plaza y Polonia", isStop = true),
                RoutePoint(-38.0320, -57.5560, "Av. Fortunato de la Plaza y Edison", isStop = true),
                RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true)
            ) else listOf(
                RoutePoint(-38.0462, -57.5458, "Punta Mogotes", isStop = true),
                RoutePoint(-38.0372, -57.5389, "Av. Martínez de Hoz y Puerto", isStop = true),
                RoutePoint(-38.0215, -57.5602, "Av. Edison y 12 de Octubre", isStop = true),
                RoutePoint(-38.0110, -57.5715, "Av. Champagnat y Juan B. Justo", isStop = true)
            )
            "715", "720" -> "Ramal Único · Ruta 88 / Batán ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                RoutePoint(-38.0155, -57.5815, "Av. Jacinto Peralta Ramos y Polonia", isStop = true),
                RoutePoint(-38.0315, -57.6040, "Ruta 88 · Parque Industrial", isStop = true)
            ) else listOf(
                RoutePoint(-38.0315, -57.6040, "Ruta 88 · Parque Industrial", isStop = true),
                RoutePoint(-38.0110, -57.5715, "Av. Juan B. Justo y Champagnat", isStop = true),
                RoutePoint(-38.0068, -57.5522, "Av. Colón e Independencia", isStop = true),
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true)
            )
            "717" -> "Ramal Único · Ruta 226 / Sierra ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                RoutePoint(-37.9945, -57.5688, "Av. Champagnat y Luro", isStop = true),
                RoutePoint(-37.9810, -57.6020, "Ruta 226 · Barrio Hipódromo", isStop = true),
                RoutePoint(-37.9585, -57.6450, "Ruta 226 · Laguna de los Padres", isStop = true)
            ) else listOf(
                RoutePoint(-37.9585, -57.6450, "Ruta 226 · Laguna de los Padres", isStop = true),
                RoutePoint(-37.9810, -57.6020, "Ruta 226 · Barrio Hipódromo", isStop = true),
                RoutePoint(-37.9912, -57.5785, "Av. Arturo Alió y Luro", isStop = true),
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true)
            )
            else -> "Ramal Único · Costa / Centro ($dirSuffix)" to if (isOutbound) listOf(
                RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true),
                RoutePoint(-37.9958, -57.5469, "Plaza España", isStop = true),
                RoutePoint(-38.0005, -57.5502, "Av. Luro e Independencia", isStop = true),
                RoutePoint(-38.0067, -57.5426, "Plaza Colón / Casino", isStop = true),
                RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true)
            ) else listOf(
                RoutePoint(-38.0285, -57.5338, "Playa Grande", isStop = true),
                RoutePoint(-38.0195, -57.5410, "Bernardo de Irigoyen y Quintana", isStop = true),
                RoutePoint(-38.0092, -57.5445, "Córdoba y Colón", isStop = true),
                RoutePoint(-37.9958, -57.5469, "Plaza España", isStop = true),
                RoutePoint(-37.9838, -57.5476, "Av. Constitución y Costa", isStop = true)
            )
        }
    }
}
