/*
 * SPDX-FileCopyrightText: 2026 TidePipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Opt-in remote AI client for TidePipe.
 *
 * Speaks the OpenAI-compatible /chat/completions protocol to the endpoint
 * the USER configured in Settings > TidePipe AI. There is no default
 * endpoint, no TidePipe-operated server, and no request is ever made unless
 * the user enables remote AI and provides a base URL + model (see
 * TideAiSettings.isRemoteConfigured). Plain HTTP is rejected except for
 * loopback development endpoints (localhost / 127.0.0.1 / 10.0.2.2).
 */

package org.schabi.newpipe.tideai

import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class RemoteAiClient(
    baseUrl: String,
    private val apiKey: String,
    private val model: String
) {
    private val endpoint: String = normalizeEndpoint(baseUrl)

    // A dedicated client (not the app downloader): no cookies, no shared
    // interceptors, no app-wide request state can leak into AI requests.
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    /**
     * Sends a chat completion request. Blocking: call off the main thread.
     * @return the assistant's reply text
     */
    fun chat(prompt: String, context: String? = null): String {
        val messages = JSONArray()
        messages.put(
            JSONObject()
                .put("role", "system")
                .put(
                    "content",
                    "You are a concise assistant inside TidePipe, a privacy-focused " +
                        "video app. Answer helpfully and briefly."
                )
        )
        val userContent = buildString {
            if (!context.isNullOrBlank()) {
                append("Context:\n")
                append(context.trim())
                append("\n\nQuestion:\n")
            }
            append(prompt.trim())
        }
        messages.put(JSONObject().put("role", "user").put("content", userContent))

        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.3)
            .toString()

        val requestBuilder = Request.Builder()
            .url(endpoint)
            .post(body.toRequestBody("application/json".toMediaType()))
        if (apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer $apiKey")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Remote AI endpoint returned HTTP ${response.code}")
            }
            val choices = JSONObject(responseBody).optJSONArray("choices")
            val content = choices
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) {
                throw IOException("Remote AI endpoint returned an empty reply")
            }
            return content
        }
    }

    companion object {
        /**
         * Accepts a base URL like `https://host/v1`, `https://host/v1/` or a
         * full `.../chat/completions` URL and returns the POST endpoint.
         * Rejects non-HTTPS URLs (except loopback) so API keys and prompts
         * are never sent in cleartext to the network.
         */
        fun normalizeEndpoint(baseUrl: String): String {
            val trimmed = baseUrl.trim().trimEnd('/')
            require(trimmed.isNotEmpty()) { "Remote AI base URL is empty" }
            val uri = try {
                URI(trimmed)
            } catch (e: Exception) {
                throw IllegalArgumentException("Invalid remote AI base URL", e)
            }
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
            require(scheme == "https" || (scheme == "http" && isLoopback)) {
                "Remote AI base URL must use HTTPS (HTTP is only allowed for localhost)"
            }
            return if (trimmed.endsWith("/chat/completions")) {
                trimmed
            } else {
                "$trimmed/chat/completions"
            }
        }
    }
}
