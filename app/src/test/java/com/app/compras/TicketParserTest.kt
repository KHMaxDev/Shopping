package com.app.compras

import com.app.compras.navigation.parseTicket
import org.junit.Assert.*
import org.junit.Test

class TicketParserTest {
    @Test fun recognizesDatedItemsAndPrintedTotalWithoutCountingTender() {
        val ticket = parseTicket("Mercado Centro\n28/11/2026\nArroz 0.5 x 20.00 10.00\n2 x Leche 12.50 25.00\nSubtotal 35.00\nTOTAL $35.00\nEFECTIVO 50.00\nCAMBIO 15.00","abc")
        assertEquals("Mercado Centro",ticket.store)
        assertEquals("2026-11-28",ticket.date)
        assertEquals("35.00",ticket.total)
        assertEquals(listOf("Arroz","Leche"),ticket.lines.map { it.product })
        assertEquals(listOf("0.5","2"),ticket.lines.map { it.quantity })
        assertEquals(listOf(2000L,1250L),ticket.lines.map { it.unitCents })
    }

    @Test fun restaurantSubtotalCardAndIncludedTaxAreNotProducts() {
        val draft = parseTicket("ORD: #235\nRESTAURANTES ADMX\nFecha: 26/11/2026\nCAN DESCR TOTAL\n01 APP BM+Pap MD 89.00\n01 SIN BEBIDA\nSubTota] 89.00\nTotal Llevar c/IVA 89.00\nTC (89.00) 89.00\nTOTAL IVA 8.00% 6.59\nTOTAL c/IVA: 89.00","abc")
        assertEquals("89.00",draft.total)
        assertEquals("APP BM+Pap MD",draft.lines.single().product)
        assertEquals(8900L,draft.lines.single().unitCents)
    }

    @Test fun columnsWithWholePesosAndModifierExcludeCashAndTax() {
        val draft = parseTicket("BABU\n26 Nov 2026\nCant Artículos P.U. Monto\n1 Nieve Fresa 45 45\n· Mediano 10\nTotal 55\nPagos Monto\nEfectivo 55\nRecibido 70\nCambio 15\n1.V.A. (Inciuido): 7.59","abc")
        assertEquals("2026-11-26",draft.date)
        assertEquals("55",draft.total)
        assertEquals(listOf("Nieve Fresa","Mediano"),draft.lines.map { it.product })
        assertEquals(listOf(4500L,1000L),draft.lines.map { it.unitCents })
    }

    @Test fun incompleteTicketLeavesUnknownFieldsBlankAndRejectsInconsistentLine() {
        val ticket = parseTicket("31/02/2026\nArroz 2 x 10.00 30.00\nSubtotal 30.00","abc")
        assertTrue(ticket.lines.isEmpty())
        assertEquals("",ticket.date)
        assertEquals("",ticket.store)
        assertEquals("",ticket.total)
    }
}

