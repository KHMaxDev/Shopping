package com.app.compras

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.compras.domain.shopping.parseTicket
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class DeviceOcrTest {
    @Test fun bundledModelReadsPrintedTicket() {
        val args = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        if (args.getString("receiptExample") == "paired") {
            val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
            val file = java.io.File(context.cacheDir,"ocr-regression-pair.jpg")
            val photo = InputImage.fromFilePath(context,android.net.Uri.fromFile(file))
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { reader ->

                for ((region,expected) in listOf("Ticket izquierdo" to 8900L,"Ticket derecho" to 5500L)) {
                    val rows = com.app.compras.feature.scan.readTicketImage(reader,photo,region)
                    val draft = parseTicket(rows,"test")
                    assertEquals(rows,expected,com.app.compras.data.local.amount(draft.total))
                    assertEquals(rows,expected,draft.lines.sumOf { com.app.compras.data.local.subtotal(it.quantity,it.unitCents) })
                }
            }
        }
        val image = Bitmap.createBitmap(960,600,Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 46f }
        listOf("Mercado Centro","28/11/2026","Arroz 25.00","TOTAL 25.00").forEachIndexed { i,row ->
            canvas.drawText(row,45f,75f + i * 95f,paint)
        }
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use {
            val read = Tasks.await(it.process(InputImage.fromBitmap(image,0)),60,TimeUnit.SECONDS)
            val draft = parseTicket(read.text,"synthetic")
            assertEquals("25.00",draft.total)
            assertEquals("2026-11-28",draft.date)
            assertEquals(2500L,draft.lines.single().unitCents)
        }
    }
}


