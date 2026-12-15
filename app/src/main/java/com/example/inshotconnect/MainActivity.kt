package com.example.inshotconnect

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Transformer
import java.io.File

class MainActivity : Activity() {
    private var videoUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var startSeconds: EditText
    private lateinit var endSeconds: EditText
    private lateinit var exportButton: Button
    private var exporting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 38, 36, 30)
            setBackgroundColor(0xFF10101A.toInt())
        }
        fun heading(value: String, size: Float = 18f) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(0xFFF4F0FF.toInt())
            setPadding(0, 12, 0, 10)
        }
        content.addView(heading("BILLU CREATOR STUDIO", 25f))
        content.addView(heading("Standalone video editor • No InShot required", 14f))
        content.addView(heading("PLAY.BILLUSMP.FUN", 21f))
        content.addView(makeButton("Visit Billu SMP") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.billusmp.fun")))
        })
        content.addView(heading("1. Choose your video"))
        content.addView(makeButton("Choose video") { chooseVideo() })
        status = heading("No video selected", 14f)
        content.addView(status)

        content.addView(heading("2. Trim your video"))
        content.addView(TextView(this).apply {
            text = "Enter start and end time in seconds. Example: 0 and 15"
            textSize = 13f
            setTextColor(0xFFBDB8CC.toInt())
        })
        val times = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        startSeconds = EditText(this).apply {
            hint = "Start (sec)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine()
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFBDB8CC.toInt())
        }
        endSeconds = EditText(this).apply {
            hint = "End (sec)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine()
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFBDB8CC.toInt())
        }
        times.addView(startSeconds, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        times.addView(endSeconds, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(times)

        content.addView(heading("3. Export"))
        exportButton = makeButton("Export trimmed video") { exportVideo() }
        content.addView(exportButton)
        content.addView(heading("More editing tools are planned: filters, captions, music and transitions.", 13f))
        content.addView(makeButton("Share Billu SMP") {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Join Billu SMP: https://play.billusmp.fun")
            }
            startActivity(Intent.createChooser(send, "Share server"))
        })
        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun chooseVideo() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, PICK_VIDEO)
    }

    @Deprecated("Deprecated API retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_VIDEO && resultCode == RESULT_OK) {
            videoUri = data?.data
            data?.data?.let { uri ->
                try {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { }
            }
            status.text = if (videoUri != null) "Video selected and ready to trim" else "No video selected"
        }
    }

    private fun exportVideo() {
        val source = videoUri
        if (source == null) {
            toast("Choose a video first")
            return
        }
        val start = startSeconds.text.toString().toDoubleOrNull() ?: 0.0
        val end = endSeconds.text.toString().toDoubleOrNull()
        if (start < 0 || end == null || end <= start) {
            toast("Enter a valid start and end time. End must be greater than start.")
            return
        }
        if (exporting) return

        val folder = File(cacheDir, "exports").apply { mkdirs() }
        val output = File(folder, "billu_edit_${System.currentTimeMillis()}.mp4")
        val clippedMedia = MediaItem.Builder()
            .setUri(source)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs((start * 1000).toLong())
                    .setEndPositionMs((end * 1000).toLong())
                    .build()
            )
            .build()
        val editedItem = EditedMediaItem.Builder(clippedMedia).build()

        exporting = true
        exportButton.isEnabled = false
        status.text = "Exporting video… keep the app open."
        val transformer = Transformer.Builder(this)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: androidx.media3.transformer.ExportResult
                ) {
                    exporting = false
                    exportButton.isEnabled = true
                    status.text = "Export complete! Your trimmed video is ready."
                    shareExport(output)
                }

                override fun onError(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: androidx.media3.transformer.ExportResult,
                    exportException: androidx.media3.transformer.ExportException
                ) {
                    exporting = false
                    exportButton.isEnabled = true
                    status.text = "Export failed. Try another clip or shorter trim."
                    toast("Export failed: ${exportException.errorCodeName}")
                }
            })
            .build()
        try {
            transformer.start(editedItem, output.absolutePath)
        } catch (error: Exception) {
            exporting = false
            exportButton.isEnabled = true
            status.text = "Could not start export."
            toast(error.message ?: "Could not start export")
        }
    }

    private fun shareExport(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", file)
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(share, "Share exported video"))
        } catch (error: Exception) {
            toast("Video exported in app storage, but sharing failed.")
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        private const val PICK_VIDEO = 100
    }
}
