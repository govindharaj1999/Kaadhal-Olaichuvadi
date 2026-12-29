package com.aistudio.kaadhalolai.tvmkqz.features.birthdays

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BirthdayEntry(
    val id: String,
    val name: String,
    val dateDdMm: String, // strictly normalized "dd-MM" (e.g., "01-01", "29-12")
    val wishMessage: String,
    val photoPath: String? = null,
    val createdByEmail: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val dobFull: String = "" // optional full "dd-MM-yyyy" when provided
)

data class ParsedBirthdayDate(
    val dateDdMm: String,
    val dobFull: String
)

/**
 * Pure date-matching and midnight-rollover utilities for birthday wishes.
 * Uses local timezone so wishes disappear automatically at local midnight (00:00).
 */
object BirthdayDateMatcher {

    private val DAYS_IN_MONTH = intArrayOf(31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    private fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    /**
     * Parses and validates user input in "DD-MM-YYYY" (preferred) or legacy "dd-MM"
     * format (also accepting '/' separators), validating real calendar days including
     * leap years. Returns null if invalid.
     */
    fun parseDobInput(input: String): ParsedBirthdayDate? {
        val cleaned = input.trim().replace('/', '-')
        val parts = cleaned.split("-")
        return when (parts.size) {
            2 -> {
                val day = parts[0].toIntOrNull() ?: return null
                val month = parts[1].toIntOrNull() ?: return null
                if (month !in 1..12) return null
                if (day !in 1..DAYS_IN_MONTH[month - 1]) return null
                ParsedBirthdayDate(
                    dateDdMm = "%02d-%02d".format(day, month),
                    dobFull = ""
                )
            }
            3 -> {
                val day = parts[0].toIntOrNull() ?: return null
                val month = parts[1].toIntOrNull() ?: return null
                val year = parts[2].toIntOrNull() ?: return null
                if (parts[2].length != 4 || year !in 1900..2100) return null
                if (month !in 1..12) return null
                val maxDay = if (month == 2 && !isLeapYear(year)) 28 else DAYS_IN_MONTH[month - 1]
                if (day !in 1..maxDay) return null
                ParsedBirthdayDate(
                    dateDdMm = "%02d-%02d".format(day, month),
                    dobFull = "%02d-%02d-%04d".format(day, month, year)
                )
            }
            else -> null
        }
    }

    /**
     * Parses and validates user input in "dd-MM", "d-M", or "dd-MM-yyyy" format
     * (also accepting '/' separators) and returns canonical zero-padded "dd-MM",
     * or null if invalid.
     */
    fun normalizeDdMm(input: String): String? = parseDobInput(input)?.dateDdMm

    fun formatTodayDdMm(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        return "%02d-%02d".format(day, month)
    }

    fun formatDisplayDateKey(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return "%02d-%02d-%04d".format(day, month, year)
    }

    fun filterMatchingToday(
        entries: List<BirthdayEntry>,
        todayDdMm: String
    ): List<BirthdayEntry> {
        val normalizedToday = normalizeDdMm(todayDdMm) ?: return emptyList()
        return entries.filter { normalizeDdMm(it.dateDdMm) == normalizedToday }
    }

    /**
     * Computes milliseconds remaining until next local midnight (00:00:00.000),
     * ensuring wishes automatically disappear right as the date changes.
     */
    fun millisUntilNextMidnight(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (cal.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }
}

/**
 * Persistent app-private store for birthday wishes & photos.
 *
 * Kept strictly local inside app-private storage so protected `firestore.rules`
 * and `storage.rules` remain untouched. Mutations are gated by verified owner
 * authorization (`govindharaj716@gmail.com`) in both UI and ViewModel/Activity.
 */
object BirthdayStore {

    private const val PREFS_NAME = "kaadhal_birthdays_store"
    private const val KEY_ENTRIES_JSON = "entries_json"
    private const val PHOTOS_DIR = "birthday_photos"
    private const val MAX_PHOTO_DIM = 720

    private val _entries = MutableStateFlow<List<BirthdayEntry>>(emptyList())
    val entries: StateFlow<List<BirthdayEntry>> = _entries.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (!loaded) {
            reload(context)
        }
    }

    fun reload(context: Context) {
        val raw = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ENTRIES_JSON, "[]")
                .orEmpty()
        }.getOrDefault("[]")
        _entries.value = deserializeList(raw)
        loaded = true
    }

    suspend fun addEntry(
        context: Context,
        name: String,
        dateDdMm: String,
        wishMessage: String,
        photoUri: Uri?,
        createdByEmail: String
    ): Result<BirthdayEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedName = name.trim()
            require(trimmedName.isNotEmpty()) { "பெயரை உள்ளிடவும்." }
            val parsedDate = BirthdayDateMatcher.parseDobInput(dateDdMm)
                ?: throw IllegalArgumentException("சரியான DD-MM-YYYY தேதியை உள்ளிடவும் (எ.கா: 01-01-2000).")
            ensureLoaded(context)
            val isDuplicate = _entries.value.any { existing ->
                existing.name.trim().equals(trimmedName, ignoreCase = true) &&
                    existing.dateDdMm == parsedDate.dateDdMm
            }
            if (isDuplicate) {
                throw IllegalArgumentException("இந்தப் பெயர் மற்றும் பிறந்த தேதி ஏற்கனவே சேர்க்கப்பட்டுள்ளது.")
            }
            val trimmedWish = wishMessage.trim().ifBlank {
                "இனிய பிறந்தநாள் நல்வாழ்த்துகள்! அன்பும் மகிழ்ச்சியும் என்றும் நிலைத்திருக்கட்டும்."
            }
            val id = UUID.randomUUID().toString()
            val savedPhotoPath = if (photoUri != null) {
                savePhotoFromUri(context.applicationContext, id, photoUri).getOrThrow()
            } else {
                null
            }
            val entry = BirthdayEntry(
                id = id,
                name = trimmedName,
                dateDdMm = parsedDate.dateDdMm,
                wishMessage = trimmedWish,
                photoPath = savedPhotoPath,
                createdByEmail = createdByEmail,
                createdAtMs = System.currentTimeMillis(),
                dobFull = parsedDate.dobFull
            )
            val updated = _entries.value + entry
            persist(context.applicationContext, updated)
            _entries.value = updated
            entry
        }
    }

    fun addEntryDirectForTest(
        context: Context,
        entry: BirthdayEntry
    ) {
        ensureLoaded(context)
        val updated = _entries.value.filterNot { it.id == entry.id } + entry
        persist(context.applicationContext, updated)
        _entries.value = updated
    }

    fun deleteEntry(context: Context, entryId: String) {
        ensureLoaded(context)
        val existing = _entries.value.find { it.id == entryId }
        if (existing?.photoPath != null) {
            runCatching { File(existing.photoPath).delete() }
        }
        val updated = _entries.value.filterNot { it.id == entryId }
        persist(context.applicationContext, updated)
        _entries.value = updated
    }

    fun clearAll(context: Context) {
        val dir = File(context.applicationContext.filesDir, PHOTOS_DIR)
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ENTRIES_JSON)
            .apply()
        _entries.value = emptyList()
        loaded = true
    }

    fun decodePhotoBitmap(photoPath: String?, maxDim: Int = 320): Bitmap? {
        if (photoPath.isNullOrBlank()) return null
        val file = File(photoPath)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

    private fun savePhotoFromUri(appContext: Context, entryId: String, uri: Uri): Result<String> {
        return runCatching {
            val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("படத்தைத் திறக்க இயலவில்லை.")
            if (bytes.isEmpty()) throw IllegalStateException("காலியான படக் கோப்பு.")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalStateException("செல்லுபடியாகாத பட வடிவம்.")
            }
            var sample = 1
            while (bounds.outWidth / sample > MAX_PHOTO_DIM * 2 || bounds.outHeight / sample > MAX_PHOTO_DIM * 2) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: throw IllegalStateException("படத்தைப் படிக்க முடியவில்லை.")
            val dir = File(appContext.filesDir, PHOTOS_DIR).apply { mkdirs() }
            val outFile = File(dir, "bday_$entryId.jpg")
            FileOutputStream(outFile).use { stream ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            }
            decoded.recycle()
            outFile.absolutePath
        }
    }

    private fun persist(appContext: Context, list: List<BirthdayEntry>) {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("name", entry.name)
                    put("dateDdMm", entry.dateDdMm)
                    put("wishMessage", entry.wishMessage)
                    put("photoPath", entry.photoPath ?: "")
                    put("createdByEmail", entry.createdByEmail)
                    put("createdAtMs", entry.createdAtMs)
                    put("dobFull", entry.dobFull)
                }
            )
        }
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES_JSON, arr.toString())
            .apply()
    }

    private fun deserializeList(raw: String): List<BirthdayEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val date = BirthdayDateMatcher.normalizeDdMm(o.optString("dateDdMm")) ?: continue
                    val wish = o.optString("wishMessage")
                    val photo = o.optString("photoPath").takeIf { it.isNotBlank() }
                    val email = o.optString("createdByEmail")
                    val created = o.optLong("createdAtMs", 0L)
                    val dobFull = o.optString("dobFull", "")
                    add(BirthdayEntry(id, name, date, wish, photo, email, created, dobFull))
                }
            }
        }.getOrDefault(emptyList())
    }
}
