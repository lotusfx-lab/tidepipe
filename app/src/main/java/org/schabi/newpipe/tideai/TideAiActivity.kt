/*
 * SPDX-FileCopyrightText: 2026 TidePipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * TidePipe AI assistant screen.
 *
 * Local tools (extractive summary, keywords) run entirely on-device and
 * only when enabled in Settings > TidePipe AI. The remote tool sends the
 * prompt (+ optional video context passed via extras) exclusively to the
 * endpoint the user configured, and only when remote AI is enabled and
 * fully configured. Nothing runs by default. See docs/AI.md.
 */

package org.schabi.newpipe.tideai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.method.ScrollingMovementMethod
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors
import org.schabi.newpipe.R

class TideAiActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var statusView: TextView
    private lateinit var inputView: EditText
    private lateinit var outputView: TextView
    private lateinit var localSummaryButton: Button
    private lateinit var localKeywordsButton: Button
    private lateinit var remoteButton: Button

    private var contextTitle: String = ""
    private var contextDescription: String = ""
    private var contextUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.tide_ai_settings_title)

        contextTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        contextDescription = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        contextUrl = intent.getStringExtra(EXTRA_URL).orEmpty()

        val padding = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        if (contextTitle.isNotBlank()) {
            root.addView(
                TextView(this).apply {
                    text = contextTitle
                    textSize = 18f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                }
            )
        }

        statusView = TextView(this).apply {
            textSize = 14f
            setPadding(0, padding / 2, 0, padding / 2)
        }
        root.addView(statusView)

        inputView = EditText(this).apply {
            hint = getString(R.string.tide_ai_input_hint)
            minLines = 3
            gravity = android.view.Gravity.TOP
        }
        root.addView(inputView)

        localSummaryButton = actionButton(R.string.tide_ai_summarize_local) {
            runLocal { text -> LocalSummarizer.summarize(text) }
        }
        localKeywordsButton = actionButton(R.string.tide_ai_keywords_local) {
            runLocal { text ->
                LocalSummarizer.keywords(text).joinToString(", ")
            }
        }
        remoteButton = actionButton(R.string.tide_ai_ask_remote) {
            runRemote()
        }
        root.addView(localSummaryButton)
        root.addView(localKeywordsButton)
        root.addView(remoteButton)

        outputView = TextView(this).apply {
            textSize = 16f
            setTextIsSelectable(true)
            movementMethod = ScrollingMovementMethod.getInstance()
            setPadding(0, padding, 0, padding)
        }
        root.addView(
            outputView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(ScrollView(this).apply { addView(root) })
        refreshAvailability()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun actionButton(labelRes: Int, onClick: () -> Unit): Button = Button(this).apply {
        text = getString(labelRes)
        setOnClickListener { onClick() }
    }

    private fun refreshAvailability() {
        val localEnabled = TideAiSettings.isLocalEnabled(this)
        val remoteConfigured = TideAiSettings.isRemoteConfigured(this)
        localSummaryButton.isEnabled = localEnabled
        localKeywordsButton.isEnabled = localEnabled
        remoteButton.isEnabled = remoteConfigured
        statusView.text = when {
            !TideAiSettings.isEnabled(this) ->
                getString(R.string.tide_ai_disabled_message)

            !localEnabled && !remoteConfigured ->
                getString(R.string.tide_ai_nothing_enabled_message)

            remoteConfigured ->
                getString(R.string.tide_ai_remote_ready_message, TideAiSettings.remoteModel(this))

            else ->
                getString(R.string.tide_ai_local_ready_message)
        }
    }

    /** Text the local tools operate on: video description, else the input field. */
    private fun sourceText(): String = contextDescription.ifBlank { inputView.text.toString() }

    private fun runLocal(transform: (String) -> String) {
        if (!TideAiSettings.isLocalEnabled(this)) {
            toast(R.string.tide_ai_local_not_enabled_message)
            return
        }
        val text = sourceText()
        if (text.isBlank()) {
            toast(R.string.tide_ai_empty_text_message)
            return
        }
        setRunning(true)
        executor.execute {
            val result = runCatching { transform(text) }
            mainHandler.post {
                setRunning(false)
                result.fold(
                    onSuccess = { outputView.text = it.ifBlank { getString(R.string.tide_ai_no_result_message) } },
                    onFailure = { outputView.text = it.message ?: getString(R.string.tide_ai_no_result_message) }
                )
            }
        }
    }

    private fun runRemote() {
        if (!TideAiSettings.isRemoteConfigured(this)) {
            toast(R.string.tide_ai_remote_not_configured_message)
            return
        }
        val prompt = inputView.text.toString().ifBlank {
            getString(R.string.tide_ai_default_prompt)
        }
        val context = buildString {
            if (contextTitle.isNotBlank()) appendLine("Title: $contextTitle")
            if (contextDescription.isNotBlank()) {
                appendLine("Description: ${contextDescription.take(MAX_CONTEXT_CHARS)}")
            }
            if (contextUrl.isNotBlank()) appendLine("URL: $contextUrl")
        }.ifBlank { null }

        setRunning(true)
        executor.execute {
            val result = runCatching {
                RemoteAiClient(
                    baseUrl = TideAiSettings.remoteBaseUrl(this),
                    apiKey = TideAiSettings.remoteApiKey(this),
                    model = TideAiSettings.remoteModel(this)
                ).chat(prompt, context)
            }
            mainHandler.post {
                setRunning(false)
                result.fold(
                    onSuccess = { outputView.text = it },
                    onFailure = {
                        outputView.text = getString(
                            R.string.tide_ai_remote_failed_message,
                            it.message ?: it.javaClass.simpleName
                        )
                    }
                )
            }
        }
    }

    private fun setRunning(running: Boolean) {
        localSummaryButton.isEnabled = !running && TideAiSettings.isLocalEnabled(this)
        localKeywordsButton.isEnabled = !running && TideAiSettings.isLocalEnabled(this)
        remoteButton.isEnabled = !running && TideAiSettings.isRemoteConfigured(this)
        if (running) {
            outputView.text = getString(R.string.tide_ai_running_message)
        }
    }

    private fun toast(messageRes: Int) = Toast.makeText(this, messageRes, Toast.LENGTH_LONG).show()

    companion object {
        const val EXTRA_TITLE = "org.schabi.newpipe.tideai.TITLE"
        const val EXTRA_DESCRIPTION = "org.schabi.newpipe.tideai.DESCRIPTION"
        const val EXTRA_URL = "org.schabi.newpipe.tideai.URL"

        private const val MAX_CONTEXT_CHARS = 8_000

        // @JvmStatic so Java callers (settings fragment, VideoDetailFragment)
        // can call TideAiActivity.open(...) directly.
        @JvmStatic
        fun open(context: Context, title: String?, description: String?, url: String?) {
            context.startActivity(
                Intent(context, TideAiActivity::class.java).apply {
                    putExtra(EXTRA_TITLE, title.orEmpty())
                    putExtra(EXTRA_DESCRIPTION, description.orEmpty())
                    putExtra(EXTRA_URL, url.orEmpty())
                }
            )
        }
    }
}
