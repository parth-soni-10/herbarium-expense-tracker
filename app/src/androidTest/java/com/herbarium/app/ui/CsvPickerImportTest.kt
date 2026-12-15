package com.herbarium.app.ui

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.herbarium.app.HerbariumApp
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.ui.vm.SettingsEvent
import com.herbarium.app.ui.vm.SettingsViewModel
import com.herbarium.app.util.Dates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Imports real CSV files from the emulator's Downloads folder through the same
 * SettingsViewModel.importCsv call that the OpenDocument picker result feeds.
 */
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.Q)
@RunWith(AndroidJUnit4::class)
class CsvPickerImportTest {

    private val app: HerbariumApp = ApplicationProvider.getApplicationContext()
    private val container get() = app.container
    private val resolver get() = app.contentResolver

    private fun putCsvInDownloads(name: String, bytes: ByteArray): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not put $name in Downloads")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
            ?: error("Could not write $name in Downloads")
        return uri
    }

    private fun importCsv(name: String, bytes: ByteArray): SettingsEvent.Message {
        val uri = putCsvInDownloads(name, bytes)
        try {
            val vm = SettingsViewModel(container)
            val event = CoroutineScope(Dispatchers.IO).async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(15_000) { vm.events.first() }
            }
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                vm.importCsv(resolver, uri)
            }
            return runBlocking { event.await() } as SettingsEvent.Message
        } finally {
            resolver.delete(uri, null, null)
        }
    }

    private fun importRows(prefix: String): List<ExpenseEntity> = runBlocking {
        container.database.expenseDao().all().filter { it.note.startsWith(prefix) }
    }

    private fun deleteRows(prefix: String) = runBlocking {
        container.database.expenseDao().all()
            .filter { it.note.startsWith(prefix) }
            .forEach { container.database.expenseDao().deleteById(it.id) }
    }

    private fun expenseCount(): Int = runBlocking {
        container.database.expenseDao().all().size
    }

    @Test
    fun aRealCsvFromDownloadsImportsRowsAndTotals() {
        val tag = "device-csv-${System.nanoTime()}"
        val csv = buildString {
            append("date,category,amount,currency,note,income\n")
            append("2024-01-15,Food,12.50,INR,$tag lunch,0\n")
            append("2024-01-15,Transport,45.00,INR,$tag bus,0\n")
            append("2024-01-16,Salary,900.00,INR,$tag payday,1\n")
        }
        try {
            val event = importCsv("herbarium-$tag.csv", csv.toByteArray(Charsets.UTF_8))
            assertEquals("CSV merged: 3 added, 0 kept.", event.text)

            val rows = importRows(tag)
            assertEquals(3, rows.size)

            val lunch = rows.single { it.note == "$tag lunch" }
            assertEquals(1_250L, lunch.amountMinor)
            assertEquals(Dates.parseIsoDate("2024-01-15"), lunch.epochDay)
            assertEquals(false, lunch.isIncome)

            val bus = rows.single { it.note == "$tag bus" }
            assertEquals(4_500L, bus.amountMinor)

            val salary = rows.single { it.note == "$tag payday" }
            assertEquals(90_000L, salary.amountMinor)
            assertEquals(true, salary.isIncome)

            val categories = runBlocking {
                container.database.categoryDao().all().associateBy { it.id }
            }
            assertEquals("Food", categories[lunch.categoryId]?.name)
            assertEquals("Transport", categories[bus.categoryId]?.name)
            assertEquals("Other", categories[salary.categoryId]?.name)

            assertEquals(5_750L, rows.filter { !it.isIncome }.sumOf { it.amountMinor })
            assertEquals(90_000L, rows.filter { it.isIncome }.sumOf { it.amountMinor })
            assertEquals(95_750L, rows.sumOf { it.amountMinor })
        } finally {
            deleteRows(tag)
        }
    }

    @Test
    fun aCsvWithBomAndWindowsLineEndingsImportsCleanly() {
        val tag = "device-bom-${System.nanoTime()}"
        val text = "date,category,amount,currency,note,income\r\n" +
            "2024-02-03,Shopping,100.50,INR,\"$tag quote, tea\",0\r\n" +
            "2024-02-04,Bills,200.25,INR,$tag bill,0\r\n"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            text.toByteArray(Charsets.UTF_8)
        try {
            val event = importCsv("herbarium-$tag.csv", bytes)
            assertEquals("CSV merged: 2 added, 0 kept.", event.text)

            val rows = importRows(tag)
            assertEquals(2, rows.size)
            val tea = rows.single { it.note == "$tag quote, tea" }
            assertEquals(10_050L, tea.amountMinor)
            assertEquals(Dates.parseIsoDate("2024-02-03"), tea.epochDay)
            val bill = rows.single { it.note == "$tag bill" }
            assertEquals(20_025L, bill.amountMinor)
            assertEquals(30_075L, rows.sumOf { it.amountMinor })
        } finally {
            deleteRows(tag)
        }
    }

    @Test
    fun anEmptyCsvShowsAnErrorAndImportsNothing() {
        val before = expenseCount()
        val event = importCsv("herbarium-empty.csv", byteArrayOf())
        assertEquals("That file is not a Herbarium CSV.", event.text)
        assertEquals(before, expenseCount())
    }

    @Test
    fun aWrongHeaderShowsAnErrorAndImportsNothing() {
        val before = expenseCount()
        val wrong = "name,age\nMei,20\n"
        val event = importCsv("herbarium-wrong.csv", wrong.toByteArray(Charsets.UTF_8))
        assertEquals("That file is not a Herbarium CSV.", event.text)
        assertEquals(before, expenseCount())
    }
}
