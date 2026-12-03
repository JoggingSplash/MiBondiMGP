package com.mibondimgp.app.domain.routing

import java.util.Locale

internal object PublicBranchAliases {
    fun displayName(lineCode: String, branchKey: String, originalName: String): String {
        val key = branchKey.uppercase(Locale.ROOT)
        val alias = when (lineCode) {
            "511" -> when {
                "RONDIN" in key || "SERENA" in key -> "511 Rond\u00edn (Serena)"
                "CHAPADMALAL" in key || "BRUSQUITAS" in key -> "511CH (Chapadmalal)"
                "ACANTILADOS" in key || "EDISON" in key || hasTerminalCode(key, "AC") || hasTerminalCode(key, "ED") ->
                    "511E (Acantilados x Edison)"
                "ALFAR" in key || hasTerminalCode(key, "AL") -> "511A (Alfar)"
                hasTerminalCode(key, "BR") -> "511B (Alfar)"
                "FARO" in key || hasTerminalCode(key, "FA") -> "511F (Faro)"
                "PUERTO" in key || hasTerminalCode(key, "PU") -> "511P (Puerto)"
                else -> null
            }
            "512" -> when {
                "512B" in key || hasTerminalCode(key, "B") -> "512B"
                else -> "512"
            }
            "552" -> when {
                "180" in key -> "552A (Las Avenidas)"
                "PUERTO" in key -> "552 (Puerto)"
                else -> null
            }
            "563" -> when {
                hasTerminalCode(key, "A") -> "563A"
                hasTerminalCode(key, "B") -> "563B"
                else -> null
            }
            "571" -> when {
                hasTerminalCode(key, "A") -> "571A"
                hasTerminalCode(key, "B") -> "571B"
                else -> null
            }
            "573" -> when {
                hasTerminalCode(key, "BP") -> "573BP"
                hasTerminalCode(key, "A") -> "573A"
                hasTerminalCode(key, "B") -> "573B"
                else -> null
            }
            "591" -> when {
                hasTerminalCode(key, "A") -> "591A"
                hasTerminalCode(key, "B") -> "591B"
                else -> null
            }
            "593" -> when {
                "PUERTO" in key -> "593A (Puerto)"
                "REGIONAL" in key -> "593B (Casino)"
                else -> null
            }
            "717" -> when {
                "COLINAS" in key -> "717 (Colinas Verdes)"
                "SIERRA" in key -> "717 (Sierra)"
                "LAGUNA" in key -> "717 (Laguna)"
                else -> null
            }
            "720" -> when {
                "COLMENAR" in key -> "720 (Colmenar)"
                "PENAL" in key -> "720 (Penal)"
                "POLOLA" in key -> "720 (Polola)"
                "ESTACION" in key || "FERROAUTOMOTORA" in key -> "720 (Estaci\u00f3n)"
                else -> null
            }
            else -> null
        }
        return alias?.let { "$it \u00b7 $originalName" } ?: originalName
    }

    private fun hasTerminalCode(key: String, code: String): Boolean =
        key.contains(" X $code") || key.contains(" $code POR ") ||
            (" POR " in key && key.endsWith(" $code"))
}
