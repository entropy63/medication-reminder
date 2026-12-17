package io.github.entropy63.medreminder.ui;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import io.github.entropy63.medreminder.R;
import io.github.entropy63.medreminder.reminders.NotificationHelper;
import io.github.entropy63.medreminder.reminders.ReminderScheduler;

public class MainActivity extends AppCompatActivity {
    private View permissionBanner;
    private android.widget.TextView permissionText;
    private MaterialButton permissionButton;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> updatePermissionBanner());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setSupportActionBar(findViewById(R.id.toolbar));

        permissionBanner = findViewById(R.id.permission_banner);
        permissionText = findViewById(R.id.permission_text);
        permissionButton = findViewById(R.id.permission_button);

        ExtendedFloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v -> startActivity(new Intent(this, EditMedicationActivity.class)));

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment f;
            if (id == R.id.nav_meds) {
                f = new MedicationsFragment();
                setTitle(R.string.tab_medications);
            } else if (id == R.id.nav_history) {
                f = new HistoryFragment();
                setTitle(R.string.tab_history);
            } else {
                f = new TodayFragment();
                setTitle(R.string.tab_today);
            }
            getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
            return true;
        });
        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_today);
            askForNotificationPermission();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionBanner();
        ReminderScheduler.rescheduleAllAsync(this);
    }

    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /** Shows a banner when reminders can't fire reliably, with a button to fix it. */
    private void updatePermissionBanner() {
        if (!NotificationHelper.canPost(this)) {
            permissionText.setText(R.string.banner_notifications_off);
            permissionButton.setOnClickListener(v -> openNotificationSettings());
            permissionBanner.setVisibility(View.VISIBLE);
        } else if (Build.VERSION.SDK_INT >= 31
                && !getSystemService(AlarmManager.class).canScheduleExactAlarms()) {
            permissionText.setText(R.string.banner_exact_alarms_off);
            permissionButton.setOnClickListener(v -> startActivity(
                    new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName()))));
            permissionBanner.setVisibility(View.VISIBLE);
        } else {
            permissionBanner.setVisibility(View.GONE);
        }
    }

    private void openNotificationSettings() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
    }
}
