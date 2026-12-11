package org.schabi.newpipe.settings;

import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import org.schabi.newpipe.R;
import org.schabi.newpipe.tideai.TideAiActivity;

/**
 * TidePipe AI settings: everything is off by default and remote access is
 * opt-in only. See docs/AI.md for the privacy contract.
 */
public class TideAiSettingsFragment extends BasePreferenceFragment {

    private SwitchPreferenceCompat masterSwitch;
    private SwitchPreferenceCompat remoteSwitch;
    private Preference baseUrlPreference;
    private Preference modelPreference;
    private Preference apiKeyPreference;

    @Override
    public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
        addPreferencesFromResourceRegistry();

        masterSwitch = requirePreference(R.string.tide_ai_enabled_key);
        remoteSwitch = requirePreference(R.string.tide_ai_remote_enabled_key);
        baseUrlPreference = requirePreference(R.string.tide_ai_remote_base_url_key);
        modelPreference = requirePreference(R.string.tide_ai_remote_model_key);
        apiKeyPreference = requirePreference(R.string.tide_ai_remote_api_key_key);

        masterSwitch.setOnPreferenceChangeListener((preference, newValue) -> {
            updateRemoteDependencies((Boolean) newValue);
            return true;
        });
        remoteSwitch.setOnPreferenceChangeListener((preference, newValue) -> {
            updateRemoteFieldDependencies((Boolean) newValue);
            return true;
        });

        requirePreference(R.string.tide_ai_open_assistant_key)
                .setOnPreferenceClickListener(preference -> {
                    TideAiActivity.open(requireContext(), null, null, null);
                    return true;
                });

        updateRemoteDependencies(masterSwitch.isChecked());
    }

    private void updateRemoteDependencies(final boolean masterEnabled) {
        remoteSwitch.setEnabled(masterEnabled);
        updateRemoteFieldDependencies(remoteSwitch.isChecked());
        for (final Preference preference : getPreferenceScreen().getPreferences()) {
            if (preference instanceof SwitchPreferenceCompat
                    && preference != remoteSwitch
                    && preference != masterSwitch) {
                preference.setEnabled(masterEnabled);
            }
        }
    }

    private void updateRemoteFieldDependencies(final boolean remoteEnabled) {
        final boolean fieldsEnabled = remoteSwitch.isEnabled() && remoteEnabled;
        baseUrlPreference.setEnabled(fieldsEnabled);
        modelPreference.setEnabled(fieldsEnabled);
        apiKeyPreference.setEnabled(fieldsEnabled);
    }
}
