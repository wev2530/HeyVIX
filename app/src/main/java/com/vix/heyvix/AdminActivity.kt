
package com.vix.heyvix

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

class AdminActivity : Activity() {

    private val bg = Color.rgb(12, 12, 16)
    private val panel = Color.rgb(28, 28, 36)
    private val red = Color.rgb(255, 55, 65)
    private val white = Color.rgb(245, 245, 248)
    private val muted = Color.rgb(165, 165, 175)

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var usersValue: TextView
    private lateinit var adminsValue: TextView
    private lateinit var devicesValue: TextView
    private lateinit var announcementsValue: TextView
    private lateinit var announcementsBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        showLoading()

        executor.execute {
            val token = SupabaseAuth.accessToken(this)
            val allowed = token != null && checkAdmin(token)

            handler.post {
                if (isFinishing || isDestroyed) return@post

                if (!allowed) {
                    Toast.makeText(
                        this,
                        "Administrator access required.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } else {
                    buildDashboard()
                    refreshDashboard()
                }
            }
        }
    }

    private fun checkAdmin(token: String): Boolean {
        val userId = SupabaseAuth.userId(this)
        if (userId.isBlank()) return false

        val result = api(
            "GET",
            "/rest/v1/user_roles?select=role" +
                "&user_id=eq.$userId&role=eq.admin&limit=1",
            token
        )

        if (result.first !in 200..299) return false

        return try {
            JSONArray(result.second).length() > 0
        } catch (_: Exception) {
            false
        }
    }

    private fun showLoading() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(bg)
        }

        layout.addView(TextView(this).apply {
            text = "VIX ADMIN"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(red)
        })

        layout.addView(TextView(this).apply {
            text = "Verifying administrator access..."
            textSize = 14f
            setTextColor(muted)
            setPadding(0, dp(12), 0, 0)
        })

        setContentView(layout)
    }

    private fun buildDashboard() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(16), dp(12), dp(16), dp(16))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val back = TextView(this).apply {
            text = "‹"
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = rounded(panel, 14)
            setOnClickListener { finish() }
        }

        header.addView(back, LinearLayout.LayoutParams(dp(46), dp(46)))

        header.addView(TextView(this).apply {
            text = "VIX ADMIN"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(dp(14), 0, 0, 0)
        })

        root.addView(header)

        root.addView(TextView(this).apply {
            text = "Administrator control centre"
            textSize = 13f
            setTextColor(muted)
            setPadding(dp(2), dp(8), 0, dp(16))
        })

        val scroll = ScrollView(this)

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        body.addView(sectionTitle("OVERVIEW"))

        usersValue = addStat(body, "Registered users")
        adminsValue = addStat(body, "Administrators")
        devicesValue = addStat(body, "Registered devices")
        announcementsValue = addStat(body, "Announcements")

        body.addView(sectionTitle("SYSTEM STATUS"))

        status = TextView(this).apply {
            text = "Connecting to VIX services..."
            textSize = 13f
            setTextColor(muted)
            background = rounded(panel, 14)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        body.addView(status)

        val refresh = Button(this).apply {
            text = "Refresh dashboard"
            isAllCaps = false
            setTextColor(white)
            background = rounded(red, 12)
            setOnClickListener { refreshDashboard() }
        }

        body.addView(refresh, LinearLayout.LayoutParams(-1, dp(50)).apply {
            topMargin = dp(12)
        })

        // ADMIN TOOLS

        body.addView(sectionTitle("ADMIN TOOLS"))

        val updateButton = Button(this).apply {
            text = "Check for VIX updates"
            isAllCaps = false
            setTextColor(white)
            background = rounded(panel, 12)
            setOnClickListener { checkForUpdates() }
        }

        body.addView(updateButton, LinearLayout.LayoutParams(-1, dp(50)).apply {
            bottomMargin = dp(10)
        })

        val notificationButton = Button(this).apply {
            text = "Send notifications"
            isAllCaps = false
            setTextColor(white)
            background = rounded(red, 12)
            setOnClickListener { showSendNotificationDialog() }
        }

        body.addView(notificationButton, LinearLayout.LayoutParams(-1, dp(50)))

        body.addView(sectionTitle("RECENT ANNOUNCEMENTS"))

        announcementsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        body.addView(announcementsBox)

        setContentView(root)
    }

    private fun checkForUpdates() {
        Toast.makeText(
            this,
            "Checking GitHub for updates...",
            Toast.LENGTH_SHORT
        ).show()

        UpdateChecker.check(this) { update ->
            if (isFinishing || isDestroyed) return@check

            if (update == null) {
                AlertDialog.Builder(this)
                    .setTitle("VIX update checker")
                    .setMessage(
                        "No newer release was found, or GitHub could not be reached. Try again when your connection is stable."
                    )
                    .setPositiveButton("Check again") { _, _ ->
                        checkForUpdates()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("VIX update available")
                    .setMessage(
                        "A newer VIX release is available:\n\n" +
                            "${update.name}\nBuild ${update.latest}\n\n" +
                            "Would you like to download it?"
                    )
                    .setPositiveButton("Download") { _, _ ->
                        try {
                            startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(UpdateChecker.APK_URL)
                                )
                            )
                        } catch (_: Exception) {
                            Toast.makeText(
                                this,
                                "Could not open the download link.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    .setNegativeButton("Later", null)
                    .show()
            }
        }
    }

    private fun showSendNotificationDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }

        val titleInput = EditText(this).apply {
            hint = "Notification title"
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
        }

        val messageInput = EditText(this).apply {
            hint = "Write your notification message"
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP
            setTextColor(white)
            setHintTextColor(muted)
        }

        form.addView(titleInput, LinearLayout.LayoutParams(-1, -2))

        form.addView(messageInput, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
        })

        val dialog = AlertDialog.Builder(this)
            .setTitle("Send notification to VIX users")
            .setView(form)
            .setPositiveButton("Send", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val title = titleInput.text.toString().trim()
                    val message = messageInput.text.toString().trim()

                    if (title.isBlank() || message.isBlank()) {
                        Toast.makeText(
                            this,
                            "Enter both a title and a message.",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).text = "Sending..."

                    executor.execute {
                        val token = SupabaseAuth.accessToken(this)

                        val result = if (token == null) {
                            ApiResult(401, "Session expired", "")
                        } else {
                            val payload = JSONObject()
                                .put("action", "broadcast")
                                .put("title", title)
                                .put("message", message)

                            api(
                                "POST",
                                "/functions/v1/vix-push",
                                token,
                                extraHeaders = mapOf(
                                    "Content-Type" to "application/json"
                                ),
                                body = payload.toString()
                            )
                        }

                        handler.post {
                            if (isFinishing || isDestroyed) return@post

                            if (result.first in 200..299) {
                                val response = try {
                                    JSONObject(result.second)
                                } catch (_: Exception) {
                                    JSONObject()
                                }

                                val sent = response.optInt("sent", 0)
                                val failed = response.optInt("failed", 0)
                                val saved = response.optBoolean(
                                    "announcement_saved",
                                    false
                                )

                                if (saved || response.optBoolean("success", false)) {
                                    dialog.dismiss()

                                    AlertDialog.Builder(this)
                                        .setTitle("Notification request completed")
                                        .setMessage(
                                            "Announcement saved: Yes\n" +
                                                "Notifications sent: $sent\n" +
                                                "Failed: $failed"
                                        )
                                        .setPositiveButton("OK", null)
                                        .show()

                                    refreshDashboard()
                                } else {
                                    dialog.getButton(
                                        AlertDialog.BUTTON_POSITIVE
                                    ).isEnabled = true

                                    dialog.getButton(
                                        AlertDialog.BUTTON_POSITIVE
                                    ).text = "Send"

                                    Toast.makeText(
                                        this,
                                        "The server did not confirm the notification.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } else {
                                dialog.getButton(
                                    AlertDialog.BUTTON_POSITIVE
                                ).isEnabled = true

                                dialog.getButton(
                                    AlertDialog.BUTTON_POSITIVE
                                ).text = "Send"

                                val detail = try {
                                    JSONObject(result.second)
                                        .optString("error", result.second)
                                } catch (_: Exception) {
                                    result.second
                                }

                                Toast.makeText(
                                    this,
                                    "Send failed: ${detail.take(180)}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
        }

        dialog.show()
    }

    private fun addStat(parent: LinearLayout, label: String): TextView {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 16)
            setPadding(dp(16), dp(13), dp(16), dp(13))
        }

        card.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(muted)
        })

        val value = TextView(this).apply {
            text = "..."
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(5), 0, 0)
        }

        card.addView(value)

        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(10)
        })

        return value
    }

    private fun refreshDashboard() {
        status.text = "Loading dashboard information..."

        executor.execute {
            val token = SupabaseAuth.accessToken(this)

            if (token == null) {
                handler.post {
                    status.text = "Session expired. Please sign in again."
                }
                return@execute
            }

            val users = countRows(
                "/rest/v1/profiles?select=id",
                token
            )

            val admins = countRows(
                "/rest/v1/user_roles?select=user_id&role=eq.admin",
                token
            )

            val devices = countRows(
                "/rest/v1/vix_push_tokens?select=token",
                token
            )

            val announcements = countRows(
                "/rest/v1/announcements?select=id",
                token
            )

            val announcementResult = api(
                "GET",
                "/rest/v1/announcements?select=id,title,message,created_at" +
                    "&order=created_at.desc&limit=15",
                token
            )

            handler.post {
                if (isFinishing || isDestroyed) return@post

                usersValue.text = users
                adminsValue.text = admins
                devicesValue.text = devices
                announcementsValue.text = announcements

                status.text = "VIX services connected."

                showAnnouncements(announcementResult)
            }
        }
    }

    private fun countRows(path: String, token: String): String {
        val result = api(
            "GET",
            path,
            token,
            extraHeaders = mapOf("Prefer" to "count=exact"),
            head = true
        )

        if (result.first !in 200..299) return "Unavailable"

        val count = Regex(
            "(?i)content-range:\\s*[^/]*/(\\d+|\\*)"
        ).find(result.third)?.groupValues?.getOrNull(1)

        return count?.takeIf { it != "*" } ?: "Unavailable"
    }

    private fun showAnnouncements(result: ApiResult) {
        announcementsBox.removeAllViews()

        if (result.first !in 200..299) {
            announcementsBox.addView(TextView(this).apply {
                text = "Could not load announcements."
                setTextColor(muted)
            })
            return
        }

        val rows = try {
            JSONArray(result.second)
        } catch (_: Exception) {
            JSONArray()
        }

        if (rows.length() == 0) {
            announcementsBox.addView(TextView(this).apply {
                text = "No announcements yet."
                textSize = 13f
                setTextColor(muted)
                setPadding(0, dp(10), 0, dp(10))
            })
            return
        }

        for (i in 0 until rows.length()) {
            val item = rows.optJSONObject(i) ?: continue

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(panel, 14)
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }

            card.addView(TextView(this).apply {
                text = item.optString("title", "Announcement")
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(white)
            })

            card.addView(TextView(this).apply {
                text = item.optString("message", "")
                textSize = 13f
                setTextColor(muted)
                setPadding(0, dp(6), 0, 0)
            })

            announcementsBox.addView(
                card,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(9)
                }
            )
        }
    }

    private data class ApiResult(
        val first: Int,
        val second: String,
        val third: String
    )

    private fun api(
        method: String,
        path: String,
        token: String,
        extraHeaders: Map<String, String> = emptyMap(),
        head: Boolean = false,
        body: String? = null
    ): ApiResult {

        val connection = URL(SupabaseConfig.URL + path)
            .openConnection() as HttpURLConnection

        return try {
            connection.requestMethod = if (head) "HEAD" else method
            connection.connectTimeout = 15000
            connection.readTimeout = 20000

            connection.setRequestProperty(
                "apikey",
                SupabaseConfig.PUBLISHABLE_KEY
            )

            connection.setRequestProperty(
                "Authorization",
                "Bearer $token"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            extraHeaders.forEach { (key, value) ->
                connection.setRequestProperty(key, value)
            }

            if (body != null) {
                connection.doOutput = true

                connection.outputStream.use { output ->
                    output.write(
                        body.toByteArray(StandardCharsets.UTF_8)
                    )
                }
            }

            val code = connection.responseCode

            val response = if (head) {
                ""
            } else {
                val stream = if (code in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                stream?.bufferedReader()?.use {
                    it.readText()
                }.orEmpty()
            }

            val headers = connection.headerFields.entries
                .filter { it.key != null }
                .joinToString("\n") {
                    "${it.key}: ${it.value.joinToString()}"
                }

            ApiResult(code, response, headers)

        } catch (e: Exception) {
            ApiResult(
                0,
                e.message ?: "Network error",
                ""
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(red)
        setPadding(dp(2), dp(18), 0, dp(10))
    }

    private fun rounded(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
