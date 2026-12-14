package com.example.drynks.drinks.ui;

import static android.Manifest.permission.ACCESS_COARSE_LOCATION;
import static android.Manifest.permission.ACCESS_FINE_LOCATION;
import static android.Manifest.permission.CAMERA;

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
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.viewmodel.Categories;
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
                    result -> {if (b == null) return; startCameraIfAllowed(); fetchLocation(); });
    private final java.util.concurrent.ExecutorService io =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());

    private final ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> picker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) importFromGallery(uri);
            });


    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentPublishBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        if (!new TokenStore(requireContext()).isAdult()) b.swAlcoholic.setEnabled(false);
        super.onViewCreated(v, s);
        vm = new ViewModelProvider(this).get(DrinksViewModel.class);
        fused = LocationServices.getFusedLocationProviderClient(requireContext());

        String[] labels = new String[CATEGORIES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = Categories.label(CATEGORIES[i]);
        b.spCategory.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, labels));

        permissions.launch(new String[]{CAMERA, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION});

        b.btnCapture.setOnClickListener(x -> {
            if (photoFile == null) takePhoto(); else clearPhoto();
        });
        b.btnGallery.setOnClickListener(x -> picker.launch(
                new androidx.activity.result.PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        b.btnPublish.setOnClickListener(x -> submit());

        vm.loading.observe(getViewLifecycleOwner(), on -> {
            b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
            b.btnPublish.setEnabled(!on);
        });
        vm.error.observe(getViewLifecycleOwner(), msg -> {
            if (msg == null) return;
            toast(msg);
            vm.error.setValue(null);
        });
        vm.published.observe(getViewLifecycleOwner(), d -> {
            if (photoFile != null) photoFile.delete();
            Toast.makeText(requireContext(), "Bebida publicada!", Toast.LENGTH_SHORT).show();
            NavController nav = NavHostFragment.findNavController(this);
            NavBackStackEntry prev = nav.getPreviousBackStackEntry();
            if (prev != null) prev.getSavedStateHandle().set("refresh", true);   // feed reloads itself
            nav.popBackStack();
        });
    }

    // ---- camera ----
    private void startCameraIfAllowed() {
        if (ContextCompat.checkSelfPermission(requireContext(), CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            b.btnCapture.setEnabled(false);
            toast("Precisas de permitir a câmara para publicar.");
            return;
        }
        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(requireContext());
        future.addListener(() -> {
            if (b == null) return;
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


    private void setPhoto(File f) {
        if (photoFile != null && !photoFile.equals(f)) photoFile.delete(); // drop the previous one
        photoFile = f;
        b.preview.setVisibility(View.GONE);
        b.imgThumb.setVisibility(View.VISIBLE);
        Glide.with(this).load(f).into(b.imgThumb);
        b.btnCapture.setText("Descartar foto");
    }

    private void clearPhoto() {
        if (photoFile != null) photoFile.delete();
        photoFile = null;
        b.imgThumb.setVisibility(View.GONE);
        b.preview.setVisibility(View.VISIBLE);   // the camera is still bound, so the preview comes back
        b.btnCapture.setText("Tirar foto");
    }


    private void takePhoto() {
        if (imageCapture == null) return;
        File out = new File(requireContext().getCacheDir(),
                "drink_" + System.currentTimeMillis() + ".jpg");
        imageCapture.takePicture(new ImageCapture.OutputFileOptions.Builder(out).build(),
                ContextCompat.getMainExecutor(requireContext()),
                new ImageCapture.OnImageSavedCallback() {
                    @Override public void onImageSaved(@NonNull ImageCapture.OutputFileResults r) {
                        if (b == null) return;
                        setPhoto(out);
                    }
                    @Override public void onError(@NonNull ImageCaptureException e) {
                        toast("Erro ao tirar a foto.");
                    }
                });
    }

    private boolean granted(String permission) {
        return ContextCompat.checkSelfPermission(requireContext(), permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasLocation() {
        return granted(ACCESS_FINE_LOCATION) || granted(ACCESS_COARSE_LOCATION);
    }



    // ---- GPS ----
    @SuppressLint("MissingPermission")   // hasLocation() checks it
    private void fetchLocation() {
        if (!hasLocation()) {
            b.gpsStatus.setText("Localização: desativada");
            return;
        }
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener(loc -> {
                    if (b == null) return;
                    if (loc == null) {                       // GPS off, indoors, no fix yet
                        b.gpsStatus.setText("Localização: indisponível");
                        return;
                    }
                    lat = loc.getLatitude();
                    lng = loc.getLongitude();
                    b.gpsStatus.setText(String.format(Locale.US, "Localização: %.4f, %.4f", lat, lng));
                })
                .addOnFailureListener(e -> {
                    if (b != null) b.gpsStatus.setText("Localização: indisponível");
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
        vm.publish(photoFile, title, CATEGORIES[b.spCategory.getSelectedItemPosition()],
                ingredients, steps, b.swAlcoholic.isChecked(),
                b.etDescription.getText().toString().trim(), lat, lng);
    }

    private void toast(String m) { Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show(); }

    @Override public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
    @Override public void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }

    private void importFromGallery(android.net.Uri uri) {
        if (b == null) return;
        b.btnGallery.setEnabled(false);
        // capture these now: the background thread must not call requireContext()
        final android.content.Context app = requireContext().getApplicationContext();

        io.execute(() -> {
            File out = null;
            try {
                android.graphics.ImageDecoder.Source src =
                        android.graphics.ImageDecoder.createSource(app.getContentResolver(), uri);

                android.graphics.Bitmap bmp = android.graphics.ImageDecoder.decodeBitmap(src,
                        (decoder, info, s) -> {
                            decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                            int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                            float scale = Math.min(1f, 1600f / Math.max(w, h)); // never upscale
                            if (scale < 1f)
                                decoder.setTargetSize(Math.round(w * scale), Math.round(h * scale));
                        });

                out = new File(app.getCacheDir(), "drink_" + System.currentTimeMillis() + ".jpg");
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, fos);
                }
                bmp.recycle();

                final File result = out;
                main.post(() -> {
                    if (b == null) return;          // fragment view is gone
                    b.btnGallery.setEnabled(true);
                    setPhoto(result);
                });
            } catch (Exception e) {
                if (out != null) out.delete();
                main.post(() -> {
                    if (b == null) return;
                    b.btnGallery.setEnabled(true);
                    toast("Não foi possível abrir a imagem.");
                });
            }
        });
    }
}