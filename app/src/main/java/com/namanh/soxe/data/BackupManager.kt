package com.namanh.soxe.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {

    private const val RECEIPTS_DIR = "receipts"
    private const val MAX_ATTACHMENT_BYTES = 25L * 1024L * 1024L
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic")
    private val INTERNAL_PREFIX_REGEX = Regex("""^(rcpt|insp|doc)_\d+_""")

    fun getReceiptsDir(context: Context): File {
        val dir = File(context.filesDir, RECEIPTS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Copies and compresses a picked image URI into internal app storage.
     */
    suspend fun saveReceiptImage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
                val bitmap = BitmapFactory.decodeStream(input)
                input.close()
                if (bitmap == null) return@withContext null

                // Resize if overly large (max 1400px) to keep backups light
                val maxDim = 1400
                val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                    val ratio = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height)
                    Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * ratio).toInt().coerceAtLeast(1),
                        (bitmap.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    bitmap
                }

                val fileName = "rcpt_${System.currentTimeMillis()}.jpg"
                val destFile = File(getReceiptsDir(context), fileName)
                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                destFile.absolutePath
            }.getOrNull()
        }

    fun isImageFile(path: String): Boolean {
        val ext = File(path).extension.lowercase(Locale.ROOT)
        return ext in IMAGE_EXTENSIONS
    }

    fun getDisplayFileName(path: String): String {
        val name = File(path).name
        return name.replace(INTERNAL_PREFIX_REGEX, "").ifBlank { name }
    }

    fun formatFileSize(path: String): String {
        val file = File(path)
        if (!file.exists()) return ""
        val bytes = file.length()
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
    }

    suspend fun saveAttachmentFile(
        context: Context,
        sourceUri: Uri,
        prefix: String = "doc"
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(sourceUri)
            var displayName = ""
            context.contentResolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: ""
                }
            }
            val lowerExt = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (mime?.startsWith("image/") == true || lowerExt in IMAGE_EXTENSIONS) {
                return@withContext saveReceiptImage(context, sourceUri)
            }

            val cleanBase = displayName
                .ifBlank { "tai_lieu" }
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(80)
            val extFromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                ?: if (mime == "application/pdf") "pdf" else null
            val safeName = if (cleanBase.contains('.')) {
                cleanBase
            } else {
                "$cleanBase.${extFromMime ?: "bin"}"
            }

            val destFile = File(getReceiptsDir(context), "${prefix}_${System.currentTimeMillis()}_$safeName")
            val input = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
            var totalBytes = 0L
            BufferedInputStream(input).use { bis ->
                FileOutputStream(destFile).use { fos ->
                    val buf = ByteArray(8192)
                    var read = bis.read(buf)
                    while (read != -1) {
                        totalBytes += read
                        if (totalBytes > MAX_ATTACHMENT_BYTES) {
                            fos.close()
                            destFile.delete()
                            return@withContext null
                        }
                        fos.write(buf, 0, read)
                        read = bis.read(buf)
                    }
                }
            }
            destFile.absolutePath
        }.getOrNull()
    }

    fun openAttachmentFile(context: Context, filePath: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase(Locale.ROOT)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Mở tệp bằng...").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    suspend fun exportBackupZip(
        context: Context,
        targetUri: Uri,
        dao: AppDao,
        settingsStore: SettingsStore
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsStore.settingsFlow.first()
            val categories = dao.getAllCategories()
            val refuels = dao.getAllRefuels()
            val expenses = dao.getAllExpenses()
            val reminders = dao.getAllReminders()
            val savedPlaces = dao.getAllSavedPlaces()

            val root = JSONObject().apply {
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())
                put("settings", JSONObject().apply {
                    put("carName", settings.carName)
                    put("plate", settings.plate)
                    put("fuelType", settings.fuelType)
                    put("currentOdometer", settings.currentOdometer)
                    put("tankCapacity", settings.tankCapacity)
                    put("defaultFuelPrice", settings.defaultFuelPrice)
                    put("fuelRegion", settings.fuelRegion)
                    put("plateColor", settings.plateColor)
                    put("inspectionStamp", settings.inspectionStamp)
                    put("vinLast6", settings.vinLast6)
                    put("inspectionFiles", JSONArray().apply {
                        settings.inspectionFiles.forEach { p -> put(File(p).name) }
                    })
                })
                put("categories", JSONArray().apply {
                    categories.forEach { c ->
                        put(JSONObject().apply {
                            put("name", c.name)
                            put("isDefault", c.isDefault)
                            put("colorHex", c.colorHex)
                        })
                    }
                })
                put("refuels", JSONArray().apply {
                    refuels.forEach { r ->
                        put(JSONObject().apply {
                            put("dateMillis", r.dateMillis)
                            put("odometer", r.odometer)
                            put("liters", r.liters)
                            put("pricePerLiter", r.pricePerLiter)
                            put("totalCost", r.totalCost)
                            put("isFullTank", r.isFullTank)
                            put("station", r.station)
                            put("notes", r.notes)
                            put("latitude", r.latitude ?: JSONObject.NULL)
                            put("longitude", r.longitude ?: JSONObject.NULL)
                        })
                    }
                })
                put("expenses", JSONArray().apply {
                    expenses.forEach { e ->
                        put(JSONObject().apply {
                            put("dateMillis", e.dateMillis)
                            put("odometer", e.odometer)
                            put("categoryName", e.categoryName)
                            put("title", e.title)
                            put("amount", e.amount)
                            put("location", e.location)
                            put("notes", e.notes)
                            put("receiptFileName", e.receiptImagePath?.let { File(it).name } ?: "")
                            put("latitude", e.latitude ?: JSONObject.NULL)
                            put("longitude", e.longitude ?: JSONObject.NULL)
                        })
                    }
                })
                put("reminders", JSONArray().apply {
                    reminders.forEach { rem ->
                        put(JSONObject().apply {
                            put("title", rem.title)
                            put("type", rem.type.name)
                            put("intervalKm", rem.intervalKm ?: JSONObject.NULL)
                            put("lastOdometer", rem.lastOdometer ?: JSONObject.NULL)
                            put("nextOdometer", rem.nextOdometer ?: JSONObject.NULL)
                            put("intervalMonths", rem.intervalMonths ?: JSONObject.NULL)
                            put("lastDateMillis", rem.lastDateMillis ?: JSONObject.NULL)
                            put("nextDateMillis", rem.nextDateMillis ?: JSONObject.NULL)
                            put("notes", rem.notes)
                        })
                    }
                })
                put("savedPlaces", JSONArray().apply {
                    savedPlaces.forEach { sp ->
                        put(JSONObject().apply {
                            put("name", sp.name)
                            put("address", sp.address)
                            put("latitude", sp.latitude ?: JSONObject.NULL)
                            put("longitude", sp.longitude ?: JSONObject.NULL)
                        })
                    }
                })
            }

            val os = context.contentResolver.openOutputStream(targetUri)
                ?: error("Không thể mở tệp đích để ghi.")

            ZipOutputStream(BufferedOutputStream(os)).use { zip ->
                zip.putNextEntry(ZipEntry("backup.json"))
                zip.write(root.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                val receiptsDir = getReceiptsDir(context)
                receiptsDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        zip.putNextEntry(ZipEntry("$RECEIPTS_DIR/${file.name}"))
                        FileInputStream(file).use { fis -> fis.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            Unit
        }
    }

    suspend fun importBackupZip(
        context: Context,
        sourceUri: Uri,
        dao: AppDao,
        settingsStore: SettingsStore
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val ins = context.contentResolver.openInputStream(sourceUri)
                ?: error("Không thể đọc tệp sao lưu.")

            var jsonString: String? = null
            val receiptsDir = getReceiptsDir(context)

            ZipInputStream(BufferedInputStream(ins)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        if (entry.name == "backup.json") {
                            jsonString = zip.readBytes().toString(Charsets.UTF_8)
                        } else if (entry.name.startsWith("$RECEIPTS_DIR/")) {
                            val fileName = File(entry.name).name
                            val dest = File(receiptsDir, fileName)
                            FileOutputStream(dest).use { fos -> zip.copyTo(fos) }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val raw = jsonString ?: error("Tệp sao lưu không hợp lệ (thiếu backup.json).")
            val root = JSONObject(raw)

            root.optJSONObject("settings")?.let { s ->
                settingsStore.updateCarSettings(
                    CarSettings(
                        carName = s.optString("carName", "Ô tô của tôi"),
                        plate = s.optString("plate", "30H-00000"),
                        fuelType = s.optString("fuelType", "Xăng A95"),
                        currentOdometer = s.optLong("currentOdometer", 0L),
                        tankCapacity = s.optDouble("tankCapacity", 50.0),
                        defaultFuelPrice = s.optLong("defaultFuelPrice", 21400L),
                        fuelRegion = s.optInt("fuelRegion", 1),
                        plateColor = s.optString("plateColor", "T"),
                        inspectionStamp = s.optString("inspectionStamp", ""),
                        vinLast6 = s.optString("vinLast6", ""),
                        inspectionFiles = buildList {
                            val arr = s.optJSONArray("inspectionFiles")
                            if (arr != null) {
                                for (i in 0 until arr.length()) {
                                    val fn = arr.optString(i, "")
                                    if (fn.isNotBlank()) add(File(receiptsDir, fn).absolutePath)
                                }
                            }
                        }
                    )
                )
            }

            dao.clearCategories()
            dao.clearRefuels()
            dao.clearExpenses()
            dao.clearReminders()

            val cats = root.optJSONArray("categories")
            if (cats != null && cats.length() > 0) {
                for (i in 0 until cats.length()) {
                    val o = cats.getJSONObject(i)
                    dao.insertCategory(
                        ExpenseCategoryEntity(
                            name = o.getString("name"),
                            isDefault = o.optBoolean("isDefault", false),
                            colorHex = o.optLong("colorHex", 0xFFF57C00L)
                        )
                    )
                }
            } else {
                AppDatabase.DEFAULT_CATEGORIES.forEach {
                    dao.insertCategory(ExpenseCategoryEntity(name = it, isDefault = true))
                }
            }

            val refs = root.optJSONArray("refuels")
            if (refs != null) {
                for (i in 0 until refs.length()) {
                    val o = refs.getJSONObject(i)
                    dao.insertRefuel(
                        RefuelEntity(
                            dateMillis = o.getLong("dateMillis"),
                            odometer = o.getLong("odometer"),
                            liters = o.getDouble("liters"),
                            pricePerLiter = o.getLong("pricePerLiter"),
                            totalCost = o.getLong("totalCost"),
                            isFullTank = o.optBoolean("isFullTank", true),
                            station = o.optString("station", ""),
                            notes = o.optString("notes", ""),
                            latitude = if (o.isNull("latitude")) null else o.optDouble("latitude"),
                            longitude = if (o.isNull("longitude")) null else o.optDouble("longitude")
                        )
                    )
                }
            }

            val exps = root.optJSONArray("expenses")
            if (exps != null) {
                for (i in 0 until exps.length()) {
                    val o = exps.getJSONObject(i)
                    val fileName = o.optString("receiptFileName", "")
                    val path = if (fileName.isNotBlank()) File(receiptsDir, fileName).absolutePath else null
                    dao.insertExpense(
                        ExpenseEntity(
                            dateMillis = o.getLong("dateMillis"),
                            odometer = o.getLong("odometer"),
                            categoryName = o.getString("categoryName"),
                            title = o.getString("title"),
                            amount = o.getLong("amount"),
                            location = o.optString("location", ""),
                            notes = o.optString("notes", ""),
                            receiptImagePath = path,
                            latitude = if (o.isNull("latitude")) null else o.optDouble("latitude"),
                            longitude = if (o.isNull("longitude")) null else o.optDouble("longitude")
                        )
                    )
                }
            }

            val rems = root.optJSONArray("reminders")
            if (rems != null) {
                for (i in 0 until rems.length()) {
                    val o = rems.getJSONObject(i)
                    dao.insertReminder(
                        ReminderEntity(
                            title = o.getString("title"),
                            type = runCatching { ReminderType.valueOf(o.getString("type")) }
                                .getOrDefault(ReminderType.ODOMETER),
                            intervalKm = if (o.isNull("intervalKm")) null else o.getLong("intervalKm"),
                            lastOdometer = if (o.isNull("lastOdometer")) null else o.getLong("lastOdometer"),
                            nextOdometer = if (o.isNull("nextOdometer")) null else o.getLong("nextOdometer"),
                            intervalMonths = if (o.isNull("intervalMonths")) null else o.getInt("intervalMonths"),
                            lastDateMillis = if (o.isNull("lastDateMillis")) null else o.getLong("lastDateMillis"),
                            nextDateMillis = if (o.isNull("nextDateMillis")) null else o.getLong("nextDateMillis"),
                            notes = o.optString("notes", "")
                        )
                    )
                }
            }

            if (root.has("savedPlaces")) {
                dao.clearSavedPlaces()
                val places = root.optJSONArray("savedPlaces")
                if (places != null) {
                    for (i in 0 until places.length()) {
                        val o = places.getJSONObject(i)
                        dao.insertSavedPlace(
                            SavedPlaceEntity(
                                name = o.optString("name", ""),
                                address = o.optString("address", ""),
                                latitude = if (o.isNull("latitude")) null else o.optDouble("latitude"),
                                longitude = if (o.isNull("longitude")) null else o.optDouble("longitude")
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun exportCsv(
        context: Context,
        targetUri: Uri,
        dao: AppDao
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for Excel
            sb.append("Loại,Ngày,ODO (km),Hạng mục / Trạm,Nội dung,Số lít,Thành tiền (VNĐ),Ghi chú\n")

            dao.getAllRefuels().forEach { r ->
                sb.append(
                    listOf(
                        "Đổ xăng",
                        fmt.format(Date(r.dateMillis)),
                        r.odometer.toString(),
                        r.station,
                        if (r.isFullTank) "Đổ đầy bình" else "Đổ một phần",
                        String.format(Locale.US, "%.2f", r.liters),
                        r.totalCost.toString(),
                        r.notes
                    ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
                ).append('\n')
            }

            dao.getAllExpenses().forEach { e ->
                sb.append(
                    listOf(
                        "Chi phí",
                        fmt.format(Date(e.dateMillis)),
                        e.odometer.toString(),
                        e.categoryName,
                        e.title,
                        "",
                        e.amount.toString(),
                        e.notes
                    ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
                ).append('\n')
            }

            val os = context.contentResolver.openOutputStream(targetUri)
                ?: error("Không thể mở tệp CSV để ghi.")
            os.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        }
    }
}
