package com.example.drynks;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import com.example.drynks.drinks.api.TokenStore;
import com.google.android.material.snackbar.Snackbar;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.navigation.fragment.NavHostFragment;

import com.example.drynks.databinding.ActivityMainBinding;

import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.example.drynks.network.AuthStore;

public class MainActivity extends AppCompatActivity {
    private static final String LOCAL_NETWORK_PERMISSION =
            Manifest.permission.ACCESS_LOCAL_NETWORK;
    private Bundle pendingSavedInstanceState;
    private boolean contentInitialized;
    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});
    private final ActivityResultLauncher<String> localNetworkPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                initializeContent(pendingSavedInstanceState);
                pendingSavedInstanceState = null;
                if (!granted) showLocalNetworkPermissionDenied();
            });
    private AppBarConfiguration appBarConfiguration;
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        if (Build.VERSION.SDK_INT >= 37 && ContextCompat.checkSelfPermission(this,
                LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            pendingSavedInstanceState = savedInstanceState;
            requestLocalNetworkPermission();
            return;
        }
        initializeContent(savedInstanceState);
    }

    private void requestLocalNetworkPermission() {
        if (shouldShowRequestPermissionRationale(LOCAL_NETWORK_PERMISSION)) {
            new AlertDialog.Builder(this)
                    .setTitle("Acesso à rede local")
                    .setMessage("O Drynks precisa da rede local para carregar e publicar bebidas.")
                    .setPositiveButton("Continuar", (dialog, which) ->
                            localNetworkPermission.launch(LOCAL_NETWORK_PERMISSION))
                    .setNegativeButton("Agora não", (dialog, which) -> {
                        initializeContent(pendingSavedInstanceState);
                        showLocalNetworkPermissionDenied();
                    })
                    .show();
        } else {
            localNetworkPermission.launch(LOCAL_NETWORK_PERMISSION);
        }
    }

    private void initializeContent(Bundle savedInstanceState) {
        if (contentInitialized) return;
        contentInitialized = true;
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        setSupportActionBar(binding.toolbar);

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_content_main);
        NavController navController = navHost.getNavController();

        appBarConfiguration = new AppBarConfiguration.Builder(R.id.FeedFragment, R.id.favoritesFragment,
                R.id.inboxFragment, R.id.dashboardFragment, R.id.profileFragment).build();
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.bottomNavigation, navController);

        binding.fab.setOnClickListener(v -> {
            if (new TokenStore(this).get() == null)
                Snackbar.make(v, "Inicia sessão para publicar.", Snackbar.LENGTH_SHORT)
                        .setAnchorView(R.id.fab).show();
            else
                navController.navigate(R.id.PublishFragment);
        });
        navController.addOnDestinationChangedListener((c, dest, a) -> {
            if (dest.getId() == R.id.FeedFragment) binding.fab.show(); else binding.fab.hide();
        });
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void showLocalNetworkPermissionDenied() {
        if (shouldShowRequestPermissionRationale(LOCAL_NETWORK_PERMISSION)) {
            Snackbar.make(binding.getRoot(),
                    "O acesso à rede local é necessário para comunicar com o servidor.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Acesso à rede local necessário")
                .setMessage("Ativa o acesso à rede local nas definições para carregar e publicar bebidas.")
                .setPositiveButton("Abrir definições", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", getPackageName(), null));
                    startActivity(intent);
                })
                .setNegativeButton("Mais tarde", null)
                .show();
    }

    private void showTokenDialog() {
        EditText input = new EditText(this);
        input.setHint("JWT sem o prefixo Bearer");
        input.setText(new AuthStore(this).getToken());
        new AlertDialog.Builder(this)
                .setTitle("Sessão")
                .setView(input)
                .setPositiveButton("Guardar", (dialog, which) ->
                        new AuthStore(this).setToken(input.getText().toString()))
                .setNeutralButton("Limpar", (dialog, which) ->
                        new AuthStore(this).setToken(""))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_token) {
            showTokenDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_content_main);
        boolean handled = false;
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            handled = NavigationUI.navigateUp(navController, appBarConfiguration);
        }
        return handled || super.onSupportNavigateUp();
    }
}