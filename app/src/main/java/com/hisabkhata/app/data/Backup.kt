package com.hisabkhata.app.data

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.hisabkhata.app.R
import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.FinanceTx
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.domain.formatBanglaDate
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId

/**
 * Export / backup / restore.
 * JSON backup is versioned and every record carries a UUID, so restoring the
 * same backup twice does not create duplicates.
 */
object Backup {

    const val BACKUP_VERSION = 1

    // ---------- CSV ----------
    fun buildCsv(
        transactions: List<LedgerTransaction>,
        shops: List<Shop>,
        persons: List<Person>,
        categories: List<Category>
    ): String {
        val shopName = shops.associate { it.id to it.name }
        val personName = persons.associate { it.id to it.name }
        val categoryName = categories.associate { it.id to it.name }
        fun esc(s: String): String =
            if (s.contains(',') || s.contains('"') || s.contains('\n'))
                "\"" + s.replace("\"", "\"\"") + "\"" else s
        val sb = StringBuilder()
        sb.append("\uFEFF") // UTF-8 BOM so Excel renders Bangla correctly
        sb.appendLine("তারিখ,ধরন,পরিমাণ (টাকা),দোকান,ব্যক্তি,বিভাগ,মাধ্যম,শেষ তারিখ,নোট")
        for (tx in transactions.sortedBy { it.epochDay }) {
            val typeLabel = runCatching { TxType.valueOf(tx.type).banglaLabel }
                .getOrDefault(tx.type)
            val taka = tx.amountPoisha / 100.0
            sb.appendLine(
                listOf(
                    LocalDate.ofEpochDay(tx.epochDay).toString(),
                    esc(typeLabel),
                    "%.2f".format(taka),
                    esc(tx.shopId?.let { shopName[it] } ?: ""),
                    esc(tx.personId?.let { personName[it] } ?: ""),
                    esc(tx.categoryId?.let { categoryName[it] } ?: ""),
                    esc(tx.paymentMethod),
                    tx.dueEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
                    esc(tx.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    // ---------- JSON backup ----------
    suspend fun buildJson(repo: Repository): String {
        val root = JSONObject()
        root.put("app", "HISABKHATA")
        root.put("backupVersion", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("shops", JSONArray().apply {
            repo.allShops().forEach { s ->
                put(JSONObject().apply {
                    put("uuid", s.uuid); put("name", s.name); put("ownerName", s.ownerName)
                    put("phone", s.phone); put("address", s.address); put("note", s.note)
                    put("createdAt", s.createdAt)
                })
            }
        })
        root.put("persons", JSONArray().apply {
            repo.allPersons().forEach { p ->
                put(JSONObject().apply {
                    put("uuid", p.uuid); put("name", p.name); put("phone", p.phone)
                    put("address", p.address); put("relation", p.relation)
                    put("note", p.note); put("createdAt", p.createdAt)
                })
            }
        })
        root.put("categories", JSONArray().apply {
            repo.allCategories().forEach { c ->
                put(JSONObject().apply {
                    put("uuid", c.uuid); put("name", c.name); put("kind", c.kind)
                    put("isDefault", c.isDefault); put("createdAt", c.createdAt)
                })
            }
        })
        val itemsByTx = repo.allItems().groupBy { it.transactionId }
        root.put("transactions", JSONArray().apply {
            repo.allTransactions().forEach { tx ->
                put(JSONObject().apply {
                    put("uuid", tx.uuid); put("type", tx.type)
                    put("amountPoisha", tx.amountPoisha); put("epochDay", tx.epochDay)
                    put("shopUuid", JSONObject.NULL); put("personUuid", JSONObject.NULL)
                    put("categoryUuid", JSONObject.NULL)
                    put("paymentMethod", tx.paymentMethod); put("note", tx.note)
                    put("dueEpochDay", tx.dueEpochDay ?: JSONObject.NULL)
                    put("createdAt", tx.createdAt); put("updatedAt", tx.updatedAt)
                    put("items", JSONArray().apply {
                        (itemsByTx[tx.id] ?: emptyList()).forEach { item ->
                            put(JSONObject().apply {
                                put("uuid", item.uuid); put("name", item.name)
                                put("quantity", item.quantity); put("unit", item.unit)
                                put("unitPricePoisha", item.unitPricePoisha)
                                put("totalPoisha", item.totalPoisha)
                            })
                        }
                    })
                })
            }
        })
        // Fill in foreign-key UUIDs (ids are device-local, UUIDs are portable).
        val shopUuid = repo.allShops().associate { it.id to it.uuid }
        val personUuid = repo.allPersons().associate { it.id to it.uuid }
        val categoryUuid = repo.allCategories().associate { it.id to it.uuid }
        val txArray = root.getJSONArray("transactions")
        val txList = repo.allTransactions()
        for (i in 0 until txArray.length()) {
            val obj = txArray.getJSONObject(i)
            val tx = txList[i]
            tx.shopId?.let { shopUuid[it]?.let { u -> obj.put("shopUuid", u) } }
            tx.personId?.let { personUuid[it]?.let { u -> obj.put("personUuid", u) } }
            tx.categoryId?.let { categoryUuid[it]?.let { u -> obj.put("categoryUuid", u) } }
        }
        root.put("reminders", JSONArray().apply {
            repo.allReminders().forEach { r ->
                put(JSONObject().apply {
                    put("uuid", r.uuid); put("title", r.title); put("note", r.note)
                    put("triggerAtMillis", r.triggerAtMillis)
                    put("advanceDays", r.advanceDays)
                    put("shopUuid", r.shopId?.let { shopUuid[it] } ?: JSONObject.NULL)
                    put("personUuid", r.personId?.let { personUuid[it] } ?: JSONObject.NULL)
                    put("isDone", r.isDone); put("createdAt", r.createdAt)
                })
            }
        })
        return root.toString(2)
    }

    data class ImportResult(
        val shops: Int, val persons: Int, val categories: Int,
        val transactions: Int, val reminders: Int, val skippedDuplicates: Int
    )

    /**
     * Validates and restores a JSON backup. Existing UUIDs are skipped
     * (duplicate detection), everything else is inserted in one DB transaction.
     * Throws IllegalArgumentException with a Bangla message on invalid files.
     */
    suspend fun importJson(repo: Repository, text: String): ImportResult {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("ফাইলটি সঠিক ব্যাকআপ ফাইল নয়।")
        }
        if (root.optString("app") != "HISABKHATA") {
            throw IllegalArgumentException("এটি হিসাবখাতার ব্যাকআপ ফাইল নয়।")
        }
        val version = root.optInt("backupVersion", -1)
        if (version < 1 || version > BACKUP_VERSION) {
            throw IllegalArgumentException("ব্যাকআপের সংস্করণ সমর্থিত নয় (সংস্করণ: $version)।")
        }
        val db = repo.database()
        var shops = 0; var persons = 0; var categories = 0
        var transactions = 0; var reminders = 0; var skipped = 0

        repo.inTransaction {
            val shopIdByUuid = HashMap<String, Long>()
            val shopsArr = root.optJSONArray("shops") ?: JSONArray()
            for (i in 0 until shopsArr.length()) {
                val o = shopsArr.getJSONObject(i)
                val uuid = o.getString("uuid")
                val existing = db.shopDao().byUuid(uuid)
                if (existing != null) {
                    shopIdByUuid[uuid] = existing.id; skipped++
                } else {
                    val id = db.shopDao().insert(
                        Shop(
                            uuid = uuid, name = o.getString("name"),
                            ownerName = o.optString("ownerName"), phone = o.optString("phone"),
                            address = o.optString("address"), note = o.optString("note"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    shopIdByUuid[uuid] = id; shops++
                }
            }
            val personIdByUuid = HashMap<String, Long>()
            val personsArr = root.optJSONArray("persons") ?: JSONArray()
            for (i in 0 until personsArr.length()) {
                val o = personsArr.getJSONObject(i)
                val uuid = o.getString("uuid")
                val existing = db.personDao().byUuid(uuid)
                if (existing != null) {
                    personIdByUuid[uuid] = existing.id; skipped++
                } else {
                    val id = db.personDao().insert(
                        Person(
                            uuid = uuid, name = o.getString("name"),
                            phone = o.optString("phone"), address = o.optString("address"),
                            relation = o.optString("relation"), note = o.optString("note"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    personIdByUuid[uuid] = id; persons++
                }
            }
            val categoryIdByUuid = HashMap<String, Long>()
            val catArr = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until catArr.length()) {
                val o = catArr.getJSONObject(i)
                val uuid = o.getString("uuid")
                val existing = db.categoryDao().byUuid(uuid)
                if (existing != null) {
                    categoryIdByUuid[uuid] = existing.id; skipped++
                } else {
                    val id = db.categoryDao().insert(
                        Category(
                            uuid = uuid, name = o.getString("name"),
                            kind = o.getString("kind"),
                            isDefault = o.optBoolean("isDefault"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    categoryIdByUuid[uuid] = id; categories++
                }
            }
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                val uuid = o.getString("uuid")
                if (db.transactionDao().byUuid(uuid) != null) { skipped++; continue }
                val amount = o.getLong("amountPoisha")
                require(amount > 0) { "ব্যাকআপে ভুল পরিমাণ পাওয়া গেছে।" }
                val type = o.getString("type")
                require(runCatching { TxType.valueOf(type) }.isSuccess) {
                    "ব্যাকআপে অজানা লেনদেনের ধরন পাওয়া গেছে।"
                }
                val txId = db.transactionDao().insert(
                    LedgerTransaction(
                        uuid = uuid, type = type, amountPoisha = amount,
                        epochDay = o.getLong("epochDay"),
                        shopId = o.optString("shopUuid").takeIf { it.isNotBlank() }
                            ?.let { shopIdByUuid[it] },
                        personId = o.optString("personUuid").takeIf { it.isNotBlank() }
                            ?.let { personIdByUuid[it] },
                        categoryId = o.optString("categoryUuid").takeIf { it.isNotBlank() }
                            ?.let { categoryIdByUuid[it] },
                        paymentMethod = o.optString("paymentMethod", "নগদ"),
                        note = o.optString("note"),
                        dueEpochDay = if (o.isNull("dueEpochDay")) null
                            else o.optLong("dueEpochDay"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                val itemsArr = o.optJSONArray("items") ?: JSONArray()
                val items = (0 until itemsArr.length()).map { j ->
                    val io = itemsArr.getJSONObject(j)
                    TransactionItem(
                        uuid = io.optString("uuid", newUuid()),
                        transactionId = txId,
                        name = io.getString("name"),
                        quantity = io.optDouble("quantity", 1.0),
                        unit = io.optString("unit"),
                        unitPricePoisha = io.optLong("unitPricePoisha"),
                        totalPoisha = io.optLong("totalPoisha")
                    )
                }
                if (items.isNotEmpty()) db.transactionDao().insertItems(items)
                transactions++
            }
            val remArr = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until remArr.length()) {
                val o = remArr.getJSONObject(i)
                val uuid = o.getString("uuid")
                if (db.reminderDao().byUuid(uuid) != null) { skipped++; continue }
                db.reminderDao().insert(
                    Reminder(
                        uuid = uuid, title = o.getString("title"),
                        note = o.optString("note"),
                        triggerAtMillis = o.getLong("triggerAtMillis"),
                        advanceDays = o.optInt("advanceDays"),
                        shopId = o.optString("shopUuid").takeIf { it.isNotBlank() }
                            ?.let { shopIdByUuid[it] },
                        personId = o.optString("personUuid").takeIf { it.isNotBlank() }
                            ?.let { personIdByUuid[it] },
                        isDone = o.optBoolean("isDone"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                reminders++
            }
        }
        repo.auditImport("shops=$shops persons=$persons tx=$transactions skipped=$skipped")
        return ImportResult(shops, persons, categories, transactions, reminders, skipped)
    }

    // ---------- PDF report (Bangla via bundled Hind Siliguri) ----------
    fun buildPdf(
        context: Context,
        transactions: List<LedgerTransaction>,
        shops: List<Shop>,
        persons: List<Person>,
        categories: List<Category>,
        banglaDigits: Boolean
    ): ByteArray {
        val shopName = shops.associate { it.id to it.name }
        val personName = persons.associate { it.id to it.name }
        val categoryName = categories.associate { it.id to it.name }
        val financeTxs = transactions.mapNotNull { tx ->
            runCatching {
                FinanceTx(
                    TxType.valueOf(tx.type), tx.amountPoisha, tx.epochDay,
                    tx.shopId, tx.personId, tx.categoryId
                )
            }.getOrNull()
        }
        val today = LocalDate.now(ZoneId.of("Asia/Dhaka"))
        val lines = mutableListOf<Pair<String, Float>>() // text to textSize
        lines += "হিসাবখাতা — হিসাবের প্রতিবেদন" to 20f
        lines += "তৈরির তারিখ: ${formatBanglaDate(today, banglaDigits)}" to 12f
        lines += "" to 12f
        val minDay = transactions.minOfOrNull { it.epochDay } ?: today.toEpochDay()
        val maxDay = transactions.maxOfOrNull { it.epochDay } ?: today.toEpochDay()
        fun fmt(poisha: Long) = Money.formatPoisha(poisha, banglaDigits)
        lines += "মোট আয়: ${fmt(Finance.totalIncome(financeTxs, minDay, maxDay))}" to 14f
        lines += "মোট খরচ (দোকানের কেনাকাটাসহ): ${fmt(Finance.totalExpense(financeTxs, minDay, maxDay))}" to 14f
        lines += "নেট নগদ প্রবাহ: ${fmt(Finance.netCashFlow(financeTxs, minDay, maxDay))}" to 14f
        lines += "দোকানে মোট বাকি: ${fmt(Finance.totalShopDue(financeTxs))}" to 14f
        lines += "মোট পাওনা (ধার দেওয়া + অন্য পাওনা): ${fmt(Finance.totalReceivableAll(financeTxs))}" to 14f
        lines += "মোট দেনা (ধার নেওয়া + অন্য দেনা): ${fmt(Finance.totalPayableAll(financeTxs))}" to 14f
        lines += "" to 12f
        lines += "সব লেনদেন" to 16f
        for (tx in transactions.sortedByDescending { it.epochDay }) {
            val typeLabel = runCatching { TxType.valueOf(tx.type).banglaLabel }
                .getOrDefault(tx.type)
            val who = tx.shopId?.let { shopName[it] }
                ?: tx.personId?.let { personName[it] }
                ?: tx.categoryId?.let { categoryName[it] } ?: ""
            val note = if (tx.note.isNotBlank()) " — ${tx.note}" else ""
            lines += "${formatBanglaDate(LocalDate.ofEpochDay(tx.epochDay), banglaDigits)} | " +
                "$typeLabel | $who | ${fmt(tx.amountPoisha)}$note" to 11f
        }
        if (transactions.isEmpty()) lines += "এখনো কোনো লেনদেন নেই।" to 12f

        val typeface: Typeface = ResourcesCompat.getFont(context, R.font.hind_siliguri_regular)
            ?: Typeface.DEFAULT
        val boldTypeface: Typeface =
            ResourcesCompat.getFont(context, R.font.hind_siliguri_bold) ?: typeface

        val document = PdfDocument()
        val pageWidth = 595; val pageHeight = 842 // A4 at 72dpi
        val margin = 40f
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = margin + 10f
        val paint = Paint().apply { isAntiAlias = true; color = 0xFF17251F.toInt() }
        for ((text, size) in lines) {
            val lineHeight = size * 1.7f
            if (y + lineHeight > pageHeight - margin) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = page.canvas
                y = margin + 10f
            }
            paint.textSize = size
            paint.typeface = if (size >= 16f) boldTypeface else typeface
            if (text.isNotEmpty()) {
                // Simple word-wrap for long lines
                var remaining = text
                while (remaining.isNotEmpty()) {
                    val maxWidth = pageWidth - margin * 2
                    var count = paint.breakText(remaining, true, maxWidth, null)
                    if (count <= 0) count = remaining.length
                    if (count < remaining.length) {
                        val space = remaining.lastIndexOf(' ', count)
                        if (space > 0) count = space
                    }
                    canvas.drawText(remaining.substring(0, count).trim(), margin, y, paint)
                    remaining = remaining.substring(count).trim()
                    y += lineHeight
                    if (remaining.isNotEmpty() && y + lineHeight > pageHeight - margin) {
                        document.finishPage(page)
                        pageNumber++
                        page = document.startPage(
                            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        )
                        canvas = page.canvas
                        y = margin + 10f
                    }
                }
            } else {
                y += lineHeight
            }
        }
        document.finishPage(page)
        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }
}
