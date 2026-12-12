package com.example.drynks.drinks.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.example.drynks.drinks.viewmodel.DrinksViewModel;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.common.util.concurrent.ListenableFuture;
import com.example.drynks.databinding.FragmentPublishBinding;

import java.io.File;
import java.util.Locale;

public class PublishFragment extends Fragment {
    private FragmentPublishBinding b;
    private DrinksViewModel vm;
    private ImageCapture imageCapture;
    private FusedLocationProviderClient fused;
    private File photoFile;
    private Double lat, lng;

    private static final String[] CATEGORIES =
            {"COCKTAIL", "COFFEE", "TEA", "SMOOTHIE", "SOFT_DRINK", "OTHER"};

    private final ActivityResultLauncher<String[]> permissions =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> { startCameraIfAllowed(); fetchLocation(); });

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentPublishBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        vm = new ViewModelProvider(this).get(DrinksViewModel.class);
        fused = LocationServices.getFusedLocationProviderClient(requireContext());

        b.spCategory.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, CATEGORIES));

        permissions.launch(new String[]{Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION});

        b.btnCapture.setOnClickListener(x -> takePhoto());
        b.btnPublish.setOnClickListener(x -> submit());

        vm.loading.observe(getViewLifecycleOwner(), on -> {
            b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
            b.btnPublish.setEnabled(!on);
        });
        vm.error.observe(getViewLifecycleOwner(), msg ->
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show());
        vm.published.observe(getViewLifecycleOwner(), d -> {
            Toast.makeText(requireContext(), "Bebida publicada!", Toast.LENGTH_SHORT).show();
            NavController nav = NavHostFragment.findNavController(this);
            NavBackStackEntry prev = nav.getPreviousBackStackEntry();
            if (prev != null) prev.getSavedStateHandle().set("refresh", true);   // feed reloads itself
            nav.popBackStack();
        });
    }

    // ---- camera ----
    private void startCameraIfAllowed() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            b.btnCapture.setEnabled(false);
            toast("Precisas de permitir a câmara para publicar.");
            return;
        }
        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(requireContext());
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(b.preview.getSurfaceProvider());
                ResolutionSelector rs = new ResolutionSelector.Builder()
                        .setResolutionStrategy(new ResolutionStrategy(new Size(1600, 1200),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
                        .build();
                imageCapture = new ImageCapture.Builder()
                        .setResolutionSelector(rs).setJpegQuality(80).build();
                provider.unbindAll();
                provider.bindToLifecycle(getViewLifecycleOwner(),
                        CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture);
            } catch (Exception e) {
                toast("Não foi possível abrir a câmara.");
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void takePhoto() {
        if (imageCapture == null) return;
        File out = new File(requireContext().getCacheDir(),
                "drink_" + System.currentTimeMillis() + ".jpg");
        imageCapture.takePicture(new ImageCapture.OutputFileOptions.Builder(out).build(),
                ContextCompat.getMainExecutor(requireContext()),
                new ImageCapture.OnImageSavedCallback() {
                    @Override public void onImageSaved(@NonNull ImageCapture.OutputFileResults r) {
                        photoFile = out;
                        b.preview.setVisibility(View.GONE);
                        b.imgThumb.setVisibility(View.VISIBLE);
                        Glide.with(PublishFragment.this).load(out).into(b.imgThumb);
                        b.btnCapture.setOnClickListener(x -> {
                            if (photoFile == null) takePhoto();
                            else {                                   // retake
                                photoFile = null;
                                b.imgThumb.setVisibility(View.GONE);
                                b.preview.setVisibility(View.VISIBLE);
                                b.btnCapture.setText("Tirar foto");
                            }
                        });
                    }
                    @Override public void onError(@NonNull ImageCaptureException e) {
                        toast("Erro ao tirar a foto.");
                    }
                });
    }

    // ---- GPS ----
    @SuppressLint("MissingPermission")
    private void fetchLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            b.gpsStatus.setText("Localização: desativada");
            return;
        }
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener(loc -> {
                    if (b == null || loc == null) return;
                    lat = loc.getLatitude();
                    lng = loc.getLongitude();
                    b.gpsStatus.setText(String.format(Locale.US, "Localização: %.4f, %.4f", lat, lng));
                });
    }

    // ---- submit ----
    private void submit() {
        String title = b.etTitle.getText().toString().trim();
        String ingredients = b.etIngredients.getText().toString().trim();
        String steps = b.etSteps.getText().toString().trim();
        if (photoFile == null) { toast("Tira uma foto primeiro."); return; }
        if (title.isEmpty() || ingredients.isEmpty() || steps.isEmpty()) {
            toast("Preenche nome, ingredientes e passos."); return;
        }
        vm.publish(photoFile, title, (String) b.spCategory.getSelectedItem(),
                ingredients, steps, b.swAlcoholic.isChecked(),
                b.etDescription.getText().toString().trim(), lat, lng);
    }

    private void toast(String m) { Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show(); }

    @Override public void onDestroyView() { super.onDestroyView(); b = null; }
}