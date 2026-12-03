package com.besome.sketch.help;

import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;

import a.a.a.DB;
import a.a.a.wq;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.ActivityStorageBinding;
import pro.sketchware.dialogs.ProgressDialog;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class StorageActivity extends BaseAppCompatActivity {

    private ActivityStorageBinding binding;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private DB prefs;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStorageBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.main_drawer_title_storage);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());

        prefs = new DB(this, "P19");
        binding.autoDeleteSwitch.setChecked(prefs.c("P19I0"));
        binding.autoDeleteSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> prefs.a("P19I0", isChecked));
        updateAutoDeleteValue();
        binding.autoDeleteAfterRow.setOnClickListener(v -> showAutoDeleteAfterDialog());
        binding.btnClean.setOnClickListener(v -> confirmClean());
        refreshSizes();
    }

    @Override
    public void onDestroy() {
        ioExecutor.shutdownNow();
        super.onDestroy();
    }

    private int autoDeleteDays() {
        int days = prefs.d("P19I2");
        return days == 0 ? 3 : days;
    }

    private void updateAutoDeleteValue() {
        int days = autoDeleteDays();
        binding.autoDeleteValue.setText(days == 7 ? R.string.storage_auto_delete_7_days
                : days == -1 ? R.string.storage_auto_delete_build_success
                : R.string.storage_auto_delete_3_days);
    }

    private void showAutoDeleteAfterDialog() {
        int days = autoDeleteDays();
        int checked = days == 7 ? 1 : days == -1 ? 2 : 0;
        CharSequence[] options = new CharSequence[]{
                getString(R.string.storage_auto_delete_3_days),
                getString(R.string.storage_auto_delete_7_days),
                getString(R.string.storage_auto_delete_build_success)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.storage_auto_delete_after)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    prefs.a("P19I2", which == 2 ? -1 : which == 1 ? 7 : 3);
                    updateAutoDeleteValue();
                    dialog.dismiss();
                })
                .show();
    }

    private void confirmClean() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.storage_clean)
                .setMessage(R.string.storage_clean_message)
                .setPositiveButton(R.string.common_word_delete, (dialog, which) -> startClean())
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private void startClean() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage(Helper.getResString(R.string.storage_cleaning));
        progressDialog.setCancelable(false);
        progressDialog.show();

        ioExecutor.execute(() -> {
            FileUtil.cleanAllMyScFiles(null);
            File cacheDir = getCacheDir();
            File[] cacheFiles = cacheDir.listFiles();
            if (cacheFiles != null) {
                for (File cacheFile : cacheFiles) {
                    FileUtil.deleteFile(cacheFile.getAbsolutePath());
                }
            }
            runOnUiThread(() -> {
                progressDialog.dismiss();
                SketchwareUtil.toast(Helper.getResString(R.string.storage_clean_done));
                refreshSizes();
            });
        });
    }

    private void refreshSizes() {
        ioExecutor.execute(() -> {
            StatFs statFs = new StatFs(Environment.getExternalStorageDirectory().getPath());
            long total = statFs.getTotalBytes();
            long free = statFs.getAvailableBytes();
            long used = total - free;

            long tempSize = FileUtil.getMyScTempSize();
            long cacheSize = FileUtil.getFileSize(getCacheDir());
            long appDataSize = cacheSize
                    + FileUtil.getFileSize(getFilesDir())
                    + FileUtil.getFileSize(new File(getFilesDir().getParentFile(), "databases"));
            long sketchwareSize = FileUtil.getFileSize(new File(wq.q())) + appDataSize;
            long otherSize = Math.max(0, used - sketchwareSize);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                renderSizes(total, sketchwareSize, free, otherSize, tempSize, cacheSize);
            });
        });
    }

    private void renderSizes(long total, long sketchwareSize, long free, long otherSize, long tempSize, long cacheSize) {
        binding.storageProgress.setProgress(total > 0 ? (int) (sketchwareSize * 100 / total) : 0);
        binding.otherSize.setText(FileUtil.formatFileSize(otherSize));
        binding.sketchwareSize.setText(FileUtil.formatFileSize(sketchwareSize));
        binding.freeSize.setText(FileUtil.formatFileSize(free));
        binding.cacheSize.setText(FileUtil.formatFileSize(cacheSize));
        binding.tempSize.setText(FileUtil.formatFileSize(tempSize));
    }
}
