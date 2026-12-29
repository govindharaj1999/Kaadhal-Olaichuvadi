package com.aistudio.kaadhalolai.tvmkqz

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {
    private const val VERSION_URL =
        "https://raw.githubusercontent.com/govindharaj1999/Kaadhal-Olaichuvadi/main/version.json"

    fun checkForUpdate(activity: Activity, currentVersionCode: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = URL(VERSION_URL)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                }

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)

                    val latestCode = json.optInt("latestVersionCode", currentVersionCode)
                    val latestName = json.optString("latestVersionName", "")
                    val downloadUrl = json.optString(
                        "downloadUrl",
                        "https://sparkling-math-40e5.govindharaj716.workers.dev/"
                    )
                    val message = json.optString(
                        "message",
                        "புதிய அப்டேட் வந்துள்ளது! இப்போதே டவுன்லோட் செய்யுங்கள்."
                    )

                    if (latestCode > currentVersionCode) {
                        withContext(Dispatchers.Main) {
                            if (!activity.isFinishing && !activity.isDestroyed) {
                                AlertDialog.Builder(activity)
                                    .setTitle("புதிய அப்டேட் தயார் ($latestName)")
                                    .setMessage(message)
                                    .setPositiveButton("அப்டேட் செய்க") { _, _ ->
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl))
                                        activity.startActivity(intent)
                                    }
                                    .setNegativeButton("பின்னர்", null)
                                    .show()
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // இன்டர்நெட் இல்லாவிட்டால் ஆப் எந்தத் தடையுமின்றிச் செயல்படும்
            }
        }
    }
}
