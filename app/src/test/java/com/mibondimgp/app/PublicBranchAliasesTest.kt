package com.mibondimgp.app

import com.mibondimgp.app.domain.routing.PublicBranchAliases
import org.junit.Assert.assertEquals
import org.junit.Test

class PublicBranchAliasesTest {

    @Test
    fun labelsKnownApiDestinationsWithoutChangingTheirOriginalIdentity() {
        assertEquals(
            "563A \u00b7 A CAMET X A por A CAMET X A",
            PublicBranchAliases.displayName("563", "A CAMET X A por A CAMET X A", "A CAMET X A por A CAMET X A")
        )
        assertEquals(
            "511E (Acantilados x Edison) \u00b7 A LURO Y CARRILLO ED por A LURO Y CARRILLO ED",
            PublicBranchAliases.displayName("511", "A LURO Y CARRILLO ED por A LURO Y CARRILLO ED", "A LURO Y CARRILLO ED por A LURO Y CARRILLO ED")
        )
        assertEquals(
            "717 (Colinas Verdes) \u00b7 A COLINAS DE SHP",
            PublicBranchAliases.displayName("717", "A COLINAS DE SHP", "A COLINAS DE SHP")
        )
    }

    @Test
    fun leavesUnmappedApiNamesIntact() {
        val rawName = "A LURO Y CARRILLO ZZ"

        assertEquals(rawName, PublicBranchAliases.displayName("511", rawName, rawName))
        assertEquals("Ramal A", PublicBranchAliases.displayName("563", "Ramal A", "Ramal A"))
    }
}
