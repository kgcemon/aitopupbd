package com.gamebazar.topup.activity.home;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.gamebazar.topup.R;
import com.gamebazar.topup.databinding.ActivityMainBinding;
import com.gamebazar.topup.db.PreferenceManager;
import com.gamebazar.topup.fragments.HomeFragment;
import com.gamebazar.topup.helper.insets.SystemBarsHelper;
import com.gamebazar.topup.fragments.MyOrderFragment;
import com.bumptech.glide.Glide;
import com.gamebazar.topup.utilities.api.ApiHelper;
import com.gamebazar.topup.utilities.common.Constants;
import com.gamebazar.topup.utilities.common.Links;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.Objects;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {
    ActivityMainBinding binding;
    private PreferenceManager preferenceManager;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SystemBarsHelper.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarsHelper.applyInsets(binding.getRoot());

        //inti db
        preferenceManager = new PreferenceManager(MainActivity.this);

        //bottom nav
        bottomNavigation();
        replaceFragment(new HomeFragment());

        //store device id
        String deviceID = getDeviceId(MainActivity.this);
        if (preferenceManager != null)
            preferenceManager.putString(Constants.KEY_DEVICE_ID, Objects.requireNonNullElseGet(deviceID, () -> UUID.randomUUID().toString()));

        //fcm
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(s -> preferenceManager.putString(Constants.KEY_FCM_TOKEN, s));

        //header logo: last one the site sent, else the site's default logo
        String cachedLogo = preferenceManager.getString(Constants.KEY_LOGO_URL);
        setLogo(cachedLogo != null && !cachedLogo.isEmpty() ? cachedLogo : ApiHelper.KEY_IMAGE_URL + "images/logo.png");

        //wp btn — admin's support number from the site, old hard-coded one as fallback
        binding.wpBtn.setOnClickListener(v -> {
            String number = preferenceManager.getString(Constants.KEY_WHATSAPP);
            Links.openWhatsapp(this, number != null && !number.isEmpty() ? number : "01650114036");
        });
        //more img
        binding.moreImg.setOnClickListener(this::showPopupMenu);

    }

    public void setLogo(String url) {
        if (url == null || url.isEmpty() || isDestroyed()) return;
        Glide.with(this).load(url).into(binding.logoImg);
    }
    private void showPopupMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(this, view);
        popupMenu.getMenuInflater().inflate(R.menu.popup_menu, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.item1) {
                openBrowser(); //privacy policy
                return true;
            }
            return false;
        });

        popupMenu.show();
    }



    void openBrowser() {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW);
            browserIntent.setData(Uri.parse("https://gamezobd.com/privacy-policy"));
            startActivity(browserIntent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }


    public static String getDeviceId(Context context) {
        String androidId = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ANDROID_ID
        );
        return androidId;
    }

    private void bottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();
            if (id == R.id.home) {
                selectedFragment = new HomeFragment();
            } else if (id == R.id.order) {
                selectedFragment = new MyOrderFragment();
            }

            // Replace the fragment if it's not null
            if (selectedFragment != null) {
                replaceFragment(selectedFragment);
                return true; // Indicate the event is handled
            }

            return false; // Indicate the event is not handled
        });
    }

    private void replaceFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.frameLayout, fragment)
                .commit();
    }

}