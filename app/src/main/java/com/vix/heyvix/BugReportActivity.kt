
package com.vix.heyvix

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.Executors

class BugReportActivity : Activity() {

    private val bg = Color.rgb(12, 12, 16)
    private val panel = Color.rgb(28, 28, 36)
    private val red = Color.rgb(255, 55, 65)
    private val white = Color.rgb(245, 245, 248)
    private val muted = Color.rgb(165, 165, 175)

    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var titleInput: EditText
    private lateinit var descriptionInput: EditText
    private lateinit var categorySpinner: Spinner
    private lateinit var screenshotLabel: TextView
    private lateinit var submitButton: Button

    private var screenshotUri: Uri? = null

    private val categories = arrayOf(
        "Bug",
        "Crash",
        "Login",
        "Performance",
        "Feature request",
        "Other"
    )

    companion object {
        private const val PICK_SCREENSHOT = 8101
        private const val MAX_SCREENSHOT_BYTES = 5 * 1024 * 1024
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SupabaseAuth.isLoggedIn(this)) {
            finish()
            return
        }

        window.statusBarColor = bg
        window.navigationBarColor = bg

        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(18), dp(14), dp(18), dp(18))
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
            text = "REPORT A BUG"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(dp(14), 0, 0, 0)
        })

        root.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(18), 0, dp(10))
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(TextView(this).apply {
            text = "Something not working?"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        })

        content.addView(TextView(this).apply {
            text = "Tell the VIX team what happened. Your report will be sent directly to the administrators."
            textSize = 14f
            setTextColor(muted)
            setPadding(0, dp(8), 0, dp(22))
        })

        addLabel(content, "REPORT CATEGORY")

        categorySpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@BugReportActivity,
                android.R.layout.simple_spinner_dropdown_item,
                categories
            )
            background = rounded(panel, 12)
        }

        content.addView(
            categorySpinner,
            LinearLayout.LayoutParams(-1, dp(52)).apply {
                bottomMargin = dp(18)
            }
        )

        addLabel(content, "SHORT TITLE")

        titleInput = EditText(this).apply {
            hint = "Example: App closes when I open settings"
            textSize = 14f
            setTextColor(white)
            setHintTextColor(muted)
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel, 12)
        }

        content.addView(
            titleInput,
            LinearLayout.LayoutParams(-1, dp(54)).apply {
                bottomMargin = dp(18)
            }
        )

        addLabel(content, "WHAT HAPPENED?")

        descriptionInput = EditText(this).apply {
            hint = "Explain what you were doing, what happened, and what you expected to happen..."
            textSize = 14f
            setTextColor(white)
            setHintTextColor(muted)
            gravity = Gravity.TOP
            minLines = 6
            maxLines = 12
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(panel, 12)
        }

        content.addView(
            descriptionInput,
            LinearLayout.LayoutParams(-1, dp(170)).apply {
                bottomMargin = dp(18)
            }
        )

        addLabel(content, "SCREENSHOT (OPTIONAL)")

        val screenshotButton = Button(this).apply {
            text = "＋  Attach screenshot"
            isAllCaps = false
            setTextColor(white)
            background = rounded(panel, 12)
            setOnClickListener { pickScreenshot() }
        }

        content.addView(
            screenshotButton,
            LinearLayout.LayoutParams(-1, dp(50))
        )

        screenshotLabel = TextView(this).apply {
            text = "No screenshot attached"
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(4), dp(8), 0, dp(18))
        }

        content.addView(screenshotLabel)

        content.addView(TextView(this).apply {
            text = "Please don't include passwords, verification codes or other private information in your report."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(4), dp(8), dp(4), dp(16))
        })

        submitButton = Button(this).apply {
            text = "Submit bug report"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = rounded(red, 14)
            setOnClickListener { submitReport() }
        }

        root.addView(
            submitButton,
            LinearLayout.LayoutParams(-1, dp(54))
        )

        setContentView(root)
    }

    private fun addLabel(parent: LinearLayout, value: String) {
        parent.addView(TextView(this).apply {
            text = value
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(red)
            setPadding(dp(3), 0, 0, dp(8))
        })
    }

    private fun pickScreenshot() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }

        startActivityForResult(intent, PICK_SCREENSHOT)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != PICK_SCREENSHOT || resultCode != RESULT_OK) return

        val uri = data?.data ?: return

        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }

        val size = contentResolver.openAssetFileDescriptor(uri, "r")
            ?.use { it.length } ?: -1L

        if (size > MAX_SCREENSHOT_BYTES) {
            Toast.makeText(
                this,
                "Screenshot must be 5 MB or smaller.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        screenshotUri = uri
        screenshotLabel.text = "Screenshot attached ✓"
        screenshotLabel.setTextColor(Color.rgb(100, 220, 130))
    }

    private fun submitReport() {
        val title = titleInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()
        val category = categorySpinner.selectedItem.toString()

        if (title.length < 4) {
            titleInput.error = "Enter at least 4 characters."
            return
        }

        if (title.length > 120) {
            titleInput.error = "Keep the title under 120 characters."
            return
        }

        if (description.length < 10) {
            descriptionInput.error = "Please explain the issue in more detail."
            return
        }

        if (description.length > 5000) {
            descriptionInput.error = "Description is too long."
            return
        }

        submitButton.isEnabled = false
        submitButton.text = "Submitting..."

        executor.execute {
            val result = try {
                val token = SupabaseAuth.accessToken(this)
                    ?: throw Exception("Your session expired. Log in again.")

                var screenshotPath: String? = null

                screenshotUri?.let { uri ->
                    screenshotPath = uploadScreenshot(token, uri)
                }

                val payload = JSONObject()
                    .put("user_id", SupabaseAuth.userId(this))
                    .put("category", category)
                    .put("title", title)
                    .put("description", description)

                if (screenshotPath != null) {
                    payload.put("screenshot_path", screenshotPath)
                }

                val response = api(
                    "POST",
                    "/rest/v1/vix_bug_reports?select=id",
                    token,
                    body = payload.toString(),
                    headers = mapOf("Prefer" to "return=representation")
                )

                if (response.first !in 200..299) {
                    throw Exception(response.second)
                }

                val rows = JSONArray(response.second)
                val reportId = rows.optJSONObject(0)?.optString("id")
                    ?: throw Exception("Report was saved but its ID was not returned.")

                // Push notification is best-effort. Saving the report
                // must not fail just because a notification could not send.
                try {
                    api(
                        "POST",
                        "/functions/v1/vix-push",
                        token,
                        body = JSONObject()
                            .put("action", "bug_report")
                            .put("report_id", reportId)
                            .toString()
                    )
                } catch (_: Exception) {
                }

                Pair(true, reportId)

            } catch (e: Exception) {
                Pair(false, e.message ?: "Could not submit the report.")
            }

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread

                if (result.first) {
                    AlertDialog.Builder(this)
                        .setTitle("Report submitted")
                        .setMessage(
                            "Your report has been sent to the VIX administrators.\n\n" +
                                "Report ID:\n${result.second}"
                        )
                        .setPositiveButton("Done") { _, _ -> finish() }
                        .setCancelable(false)
                        .show()
                } else {
                    submitButton.isEnabled = true
                    submitButton.text = "Submit bug report"

                    Toast.makeText(
                        this,
                        "Submission failed: ${result.second.take(220)}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun uploadScreenshot(token: String, uri: Uri): String {
        val bytes = contentResolver.openInputStream(uri)?.use {
            it.readBytes()
        } ?: throw Exception("Could not read the screenshot.")

        if (bytes.isEmpty() || bytes.size > MAX_SCREENSHOT_BYTES) {
            throw Exception("Screenshot must be between 1 byte and 5 MB.")
        }

        val mime = contentResolver.getType(uri)
            ?: "image/jpeg"

        if (mime !in listOf("image/jpeg", "image/png", "image/webp")) {
            throw Exception("Use a JPG, PNG or WebP screenshot.")
        }

        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }

        val path = "${SupabaseAuth.userId(this)}/${UUID.randomUUID()}.$extension"

        val encodedPath = path.split("/")
            .joinToString("/") { URLEncoder.encode(it, "UTF-8") }

        val connection = URL(
            SupabaseConfig.URL +
                "/storage/v1/object/vix-bug-screenshots/$encodedPath"
        ).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.doOutput = true

            connection.setRequestProperty(
                "apikey",
                SupabaseConfig.PUBLISHABLE_KEY
            )
            connection.setRequestProperty(
                "Authorization",
                "Bearer $token"
            )
            connection.setRequestProperty("Content-Type", mime)
            connection.setRequestProperty("x-upsert", "false")

            connection.outputStream.use { it.write(bytes) }

            if (connection.responseCode !in 200..299) {
                val error = connection.errorStream
                    ?.bufferedReader()?.use { it.readText() }
                    .orEmpty()

                throw Exception("Screenshot upload failed: $error")
            }
        } finally {
            connection.disconnect()
        }

        return path
    }

    private fun api(
        method: String,
        path: String,
        token: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val connection = URL(SupabaseConfig.URL + path)
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 30000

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

            headers.forEach { (key, value) ->
                connection.setRequestProperty(key, value)
            }

            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )
                connection.outputStream.use {
                    it.write(body.toByteArray(StandardCharsets.UTF_8))
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val text = stream?.bufferedReader()?.use {
                it.readText()
            }.orEmpty()

            return Pair(code, text)
        } finally {
            connection.disconnect()
        }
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
