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
import android.widget.TextView
import android.widget.Toast
import java.net.URLEncoder

class MainActivity : Activity() {
    private var videoUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var brief: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 42, 36, 30)
            gravity = Gravity.TOP
        }
        root.addView(TextView(this).apply {
            text = "InShot AI Connect"
            textSize = 26f
            setPadding(0, 0, 0, 12)
        })
        root.addView(TextView(this).apply {
            text = "Choose a video, describe your edit, and hand it to InShot. This companion app cannot remotely control InShot's internal editing tools."
            textSize = 15f
            setPadding(0, 0, 0, 20)
        })
        root.addView(makeButton("Choose video") { chooseVideo() })
        status = TextView(this).apply {
            text = "No video selected"
            textSize = 14f
            setPadding(0, 12, 0, 12)
        }
        root.addView(status)
        brief = EditText(this).apply {
            hint = "Describe your edit (e.g. gaming montage with captions)"
            minLines = 3
            gravity = Gravity.TOP
        }
        root.addView(brief, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(makeButton("Create editing checklist") { createChecklist() })
        root.addView(makeButton("Open editing brief in ChatGPT") { openChatGpt() })
        root.addView(makeButton("Send video to InShot") { sendToInShot() })
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply { text = label; setOnClickListener { action() } }

    private fun chooseVideo() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, 100)
    }

    @Deprecated("Deprecated API retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            videoUri = data?.data
            status.text = if (videoUri != null) "Video selected" else "No video selected"
        }
    }

    private fun createChecklist() {
        val request = brief.text.toString().trim()
        if (request.isEmpty()) {
            Toast.makeText(this, "Describe the edit first", Toast.LENGTH_SHORT).show()
            return
        }
        val checklist = "EDITING BRIEF\n$request\n\nSuggested workflow:\n" +
            "1. Import the clip.\n2. Trim and split unwanted sections.\n" +
            "3. Add captions and check spelling.\n4. Add music you have permission to use.\n" +
            "5. Apply filters and transitions.\n6. Preview the full video.\n7. Export at your preferred quality."
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, checklist)
        }
        startActivity(Intent.createChooser(share, "Share editing checklist"))
    }

    private fun openChatGpt() {
        val request = brief.text.toString().trim()
        if (request.isEmpty()) {
            Toast.makeText(this, "Describe the edit first", Toast.LENGTH_SHORT).show()
            return
        }
        val prompt = "Act as a short-form video editing assistant. Create a clear, practical editing plan for this request:\n\n$request\n\n" +
            "Include pacing, cuts, captions, music, transitions, and export settings. " +
            "Do not claim that you can edit or upload the video directly."
        val chatGptApp = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, prompt)
            setPackage("com.openai.chatgpt")
        }
        try {
            startActivity(chatGptApp)
        } catch (_: Exception) {
            val encodedPrompt = URLEncoder.encode(prompt, "UTF-8")
            val browser = Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/?prompt=$encodedPrompt"))
            startActivity(Intent.createChooser(browser, "Open ChatGPT"))
        }
    }

    private fun sendToInShot() {
        val uri = videoUri
        if (uri == null) {
            Toast.makeText(this, "Choose a video first", Toast.LENGTH_SHORT).show()
            return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.camerasideas.instashot")
        }
        try {
            startActivity(send)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "video/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(fallback, "Open video with"))
        }
    }
}
