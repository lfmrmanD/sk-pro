package com.besome.sketch.help;

import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.view.View;
import android.widget.LinearLayout;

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

        prefs = new DB(this, StorageConstants.NAME);
        boolean autoDeleteEnabled = prefs.c(StorageConstants.AUTO_DELETE_ENABLED);
        binding.autoDeleteSwitch.setChecked(autoDeleteEnabled);
        binding.autoDeleteAfterRow.setVisibility(autoDeleteEnabled ? View.VISIBLE : View.GONE);
        binding.autoDeleteSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.b.putBoolean(StorageConstants.AUTO_DELETE_ENABLED, isChecked).apply();
            binding.autoDeleteAfterRow.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        updateAutoDeleteValue();
        binding.autoDeleteRow.setOnClickListener(v -> binding.autoDeleteSwitch.toggle());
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
        int days = prefs.d(StorageConstants.AUTO_DELETE_AFTER_DAYS);
        return days == 0 ? StorageConstants.DEFAULT_DAYS : days;
    }

    private void updateAutoDeleteValue() {
        int days = autoDeleteDays();
        binding.autoDeleteValue.setText(days == 7 ? R.string.storage_auto_delete_7_days
                : days == StorageConstants.BUILD_SUCCESS ? R.string.storage_auto_delete_build_success
                : R.string.storage_auto_delete_3_days);
    }

    private void showAutoDeleteAfterDialog() {
        int days = autoDeleteDays();
        int checked = days == 7 ? 1 : days == StorageConstants.BUILD_SUCCESS ? 2 : 0;
        CharSequence[] options = new CharSequence[]{
                getString(R.string.storage_auto_delete_3_days),
                getString(R.string.storage_auto_delete_7_days),
                getString(R.string.storage_auto_delete_build_success)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.storage_auto_delete_after)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    int value = which == 2 ? StorageConstants.BUILD_SUCCESS : which == 1 ? 7 : StorageConstants.DEFAULT_DAYS;
                    prefs.b.putInt(StorageConstants.AUTO_DELETE_AFTER_DAYS, value).apply();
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
            long sketchwareFolderSize = FileUtil.getFileSize(new File(wq.q()));
            long appFilesSize = FileUtil.getFileSize(getFilesDir());
            long appDatabasesSize = FileUtil.getFileSize(new File(getFilesDir().getParentFile(), "databases"));
            long sketchwareSize = sketchwareFolderSize + appFilesSize + appDatabasesSize + cacheSize;
            long otherSize = Math.max(0, used - sketchwareSize);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                renderSizes(total, sketchwareSize, free, otherSize, tempSize, cacheSize,
                        sketchwareFolderSize, appFilesSize, appDatabasesSize);
            });
        });
    }

    private void renderSizes(long total, long sketchwareSize, long free, long otherSize, long tempSize, long cacheSize,
                             long sketchwareFolderSize, long appFilesSize, long appDatabasesSize) {
        setSegmentWeight(binding.progressOther, otherSize, total);
        setSegmentWeight(binding.progressSketchware, sketchwareSize, total);
        setSegmentWeight(binding.progressFree, free, total);
        binding.otherSize.setText(FileUtil.formatFileSize(otherSize));
        binding.sketchwareSize.setText(FileUtil.formatFileSize(sketchwareSize));
        binding.freeSize.setText(FileUtil.formatFileSize(free));
        binding.usedFolderSize.setText(FileUtil.formatFileSize(sketchwareFolderSize));
        binding.usedFilesSize.setText(FileUtil.formatFileSize(appFilesSize));
        binding.usedDatabasesSize.setText(FileUtil.formatFileSize(appDatabasesSize));
        binding.usedCacheSize.setText(FileUtil.formatFileSize(cacheSize));
        binding.cacheSize.setText(FileUtil.formatFileSize(cacheSize));
        binding.tempSize.setText(FileUtil.formatFileSize(tempSize));
    }

    private void setSegmentWeight(View segment, long value, long total) {
        int weight = total > 0 ? Math.max(1, (int) (value * 100 / total)) : 1;
        ((LinearLayout.LayoutParams) segment.getLayoutParams()).weight = weight;
        segment.requestLayout();
    }
}
