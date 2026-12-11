/*
 * SPDX-FileCopyrightText: 2026 TidePipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * TidePipe AI settings.
 *
 * Privacy contract (see docs/AI.md):
 *  - Every TidePipe AI feature is OFF by default.
 *  - The master switch must be on before anything runs.
 *  - Local (on-device) features never touch the network.
 *  - Remote features only run when explicitly enabled AND fully configured
 *    (base URL + model), and only talk to the endpoint the user entered.
 */

package org.schabi.newpipe.tideai

import android.content.Context
import androidx.preference.PreferenceManager

object TideAiSettings {

    const val KEY_ENABLED = "tide_ai_enabled_key"
    const val KEY_LOCAL_ENABLED = "tide_ai_local_enabled_key"
    const val KEY_REMOTE_ENABLED = "tide_ai_remote_enabled_key"
    const val KEY_REMOTE_BASE_URL = "tide_ai_remote_base_url_key"
    const val KEY_REMOTE_MODEL = "tide_ai_remote_model_key"
    const val KEY_REMOTE_API_KEY = "tide_ai_remote_api_key_key"

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun isLocalEnabled(context: Context): Boolean =
        isEnabled(context) && prefs(context).getBoolean(KEY_LOCAL_ENABLED, false)

    fun isRemoteEnabled(context: Context): Boolean =
        isEnabled(context) && prefs(context).getBoolean(KEY_REMOTE_ENABLED, false)

    fun remoteBaseUrl(context: Context): String =
        prefs(context).getString(KEY_REMOTE_BASE_URL, "").orEmpty().trim()

    fun remoteModel(context: Context): String =
        prefs(context).getString(KEY_REMOTE_MODEL, "").orEmpty().trim()

    fun remoteApiKey(context: Context): String =
        prefs(context).getString(KEY_REMOTE_API_KEY, "").orEmpty().trim()

    /** Remote AI may only run when enabled and fully configured by the user. */
    fun isRemoteConfigured(context: Context): Boolean =
        isRemoteEnabled(context) &&
            remoteBaseUrl(context).isNotBlank() &&
            remoteModel(context).isNotBlank()

    private fun prefs(context: Context) =
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
}
