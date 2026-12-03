package com.besome.sketch.help;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceFragmentCompat;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.PreferenceActivityBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class StorageSettingActivity extends BaseAppCompatActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        var binding = PreferenceActivityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.topAppBar.setTitle(R.string.main_drawer_title_storage_settings);
        binding.topAppBar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));
        getSupportFragmentManager().beginTransaction()
                .replace(binding.fragmentContainer.getId(), new PreferenceFragment())
                .commit();

        {
            View view1 = binding.appBarLayout;
            int left = view1.getPaddingLeft();
            int top = view1.getPaddingTop();
            int right = view1.getPaddingRight();
            int bottom = view1.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, insets) -> {
                Insets systemInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left + systemInsets.left, top + systemInsets.top, right + systemInsets.right, bottom + systemInsets.bottom);
                return insets;
            });
        }

        {
            View view1 = binding.fragmentContainer;
            int left = view1.getPaddingLeft();
            int top = view1.getPaddingTop();
            int right = view1.getPaddingRight();
            int bottom = view1.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, insets) -> {
                Insets systemInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left, top, right + systemInsets.right, bottom + systemInsets.bottom);
                return insets;
            });
        }
    }

    public static class PreferenceFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
            getPreferenceManager().setSharedPreferencesName("P19");
            setPreferencesFromResource(R.xml.preferences_storage_settings, rootKey);

            findPreference("P19I1").setOnPreferenceClickListener(preference -> {
                confirmCleanTempFiles();
                return true;
            });
        }

        private void confirmCleanTempFiles() {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(Helper.getResString(R.string.design_clean_temp_files))
                    .setMessage(R.string.app_settings_clean_temp_files_message)
                    .setPositiveButton(R.string.common_word_delete, (dialog, which) -> startCleanTempFiles())
                    .setNegativeButton(R.string.common_word_cancel, null)
                    .show();
        }

        private void startCleanTempFiles() {
            View progressRoot = getLayoutInflater().inflate(R.layout.build_progress_msg_box, null, false);
            ((TextView) progressRoot.findViewById(R.id.tv_progress)).setText(R.string.app_settings_cleaning_temp_files);
            AlertDialog progressDialog = new MaterialAlertDialogBuilder(requireContext())
                    .setView(progressRoot)
                    .setCancelable(false)
                    .create();
            progressDialog.show();

            new Thread(() -> {
                FileUtil.cleanAllMyScFiles(null);
                requireActivity().runOnUiThread(() -> {
                    progressDialog.dismiss();
                    SketchwareUtil.toast(Helper.getResString(R.string.design_done_cleaning_temp_files));
                });
            }).start();
        }
    }
}
