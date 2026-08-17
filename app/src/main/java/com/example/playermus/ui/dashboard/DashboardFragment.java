
package com.example.playermus.ui.dashboard;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.playermus.MusicService;
import com.example.playermus.R;
import com.example.playermus.databinding.FragmentDashboardBinding;


import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;


public class DashboardFragment extends Fragment {
    private static final int SELECT_IMAGE = 1;
    private static final int SELECT_MUSIC = 2;
    private boolean isPlaying = false;
    private FragmentDashboardBinding binding;
    private MediaPlayer mediaPlayer;
    private Context applicationContext;
    private ImageView albumCoverImageView;
    private  int click = 0;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        DashboardViewModel dashboardViewModel =
                new ViewModelProvider(this).get(DashboardViewModel.class);

        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        View root = binding.getRoot();
        albumCoverImageView = binding.cover;
        mediaPlayer = MediaPlayer.create(requireContext(), R.raw.music);
        mediaPlayer.setWakeMode(requireContext(), PowerManager.PARTIAL_WAKE_LOCK);
        ImageButton bPlay = binding.stopbut;

        ImageButton bNext = binding.nextbut;
        ImageButton bPrevious = binding.lastbutt;
        loadSavedBackground();

        ImageButton buttonWalp = binding.buttonBC;
        ImageButton button = binding.buttomMA;
        buttonWalp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGallery();
            }
        });
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                OpenMusic();
            }
        });
        bPlay.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(requireContext(), MusicService.class);

            if (isPlaying) {
                serviceIntent.setAction(MusicService.ACTION_PAUSE);
                isPlaying = false;
                bPlay.setImageResource(R.drawable._423);
            } else {
                serviceIntent.setAction(MusicService.ACTION_PLAY);
                click++;
                isPlaying = true;
                bPlay.setImageResource(R.drawable._424);

                if (click == 1) {
                    albumCoverImageView.setImageResource(R.drawable.p);
                }
            }
            requireContext().startService(serviceIntent);
        });

        bNext.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(requireContext(), MusicService.class);
            serviceIntent.setAction(MusicService.ACTION_NEXT);
            requireContext().startService(serviceIntent);
            updateAlbumCoverDelayed();
        });

        bPrevious.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(requireContext(), MusicService.class);
            serviceIntent.setAction(MusicService.ACTION_PREVIOUS);
            requireContext().startService(serviceIntent);
            updateAlbumCoverDelayed();
        });



        return root;

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
    public void updateAlbumCoverDelayed() {
        albumCoverImageView.postDelayed(() ->
                albumCoverImageView.setImageResource(MusicService.currentCoverImage), 100);
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, SELECT_IMAGE);
    }
    private void OpenMusic() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("audio/*");
        startActivityForResult(intent, SELECT_MUSIC);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == SELECT_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            Uri selectedImage = data.getData();
            if (selectedImage != null) {
                saveAndSetAsBackground(selectedImage);
            } else {
                Toast.makeText(getContext(), "Не удалось получить изображение", Toast.LENGTH_SHORT).show();
            }
        }
        else if (requestCode == SELECT_MUSIC && resultCode == Activity.RESULT_OK && data != null) {
            Uri selectedMusic = data.getData();
            if (selectedMusic != null) {
                saveMusic(selectedMusic);
            } else {
                Toast.makeText(getContext(), "Не удалось получить аудио", Toast.LENGTH_SHORT).show(); // Fixed error message
            }
        }
    }

    private void saveAndSetAsBackground(Uri imageUri) {
        try {
            // Получаем ContentResolver
            ContentResolver contentResolver = requireContext().getContentResolver();
            InputStream inputStream = contentResolver.openInputStream(imageUri);

            if (inputStream == null) {
                Toast.makeText(getContext(), "Не удалось открыть файл", Toast.LENGTH_SHORT).show();
                return;
            }

            // Создаём папку и сохраняем файл
            File directory = new File(requireContext().getFilesDir(), "wallpapers");
            if (!directory.exists()) {
                directory.mkdirs();
            }

            String fileName = "wallpaper_" + System.currentTimeMillis() + ".jpg";
            File outputFile = new File(directory, fileName);

            // Сохраняем файл
            OutputStream outputStream = new FileOutputStream(outputFile);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            outputStream.close();
            inputStream.close();

            // Преобразуем файл в Drawable и устанавливаем как фон для корневого View
            android.graphics.drawable.BitmapDrawable drawable = new android.graphics.drawable.BitmapDrawable(
                    getResources(),
                    BitmapFactory.decodeFile(outputFile.getAbsolutePath())
            );

            // Устанавливаем фон для корневого элемента фрагмента.
            binding.getRoot().setBackground(drawable);

            // Сохраняем путь в SharedPreferences (опционально)
            saveWallpaperPath(outputFile.getAbsolutePath());

            Toast.makeText(getContext(), "Обои установлены!", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveMusic(Uri music) {
        try {
            ContentResolver contentResolver = requireContext().getContentResolver();
            InputStream inputStream = contentResolver.openInputStream(music);

            if (inputStream == null) {
                Toast.makeText(getContext(), "Не удалось открыть файл", Toast.LENGTH_SHORT).show();
                return;
            }

            File rawDirectory = new File(requireContext().getFilesDir(), "raw");
            if (!rawDirectory.exists()) {
                rawDirectory.mkdirs();
            }

            String fileName = "m_" + System.currentTimeMillis() + ".mp3";
            File outputFile = new File(rawDirectory, fileName);

            OutputStream outputStream = new FileOutputStream(outputFile);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            outputStream.close();
            inputStream.close();

            // Перезапускаем сервис чтобы он подхватил новую музыку
            Intent serviceIntent = new Intent(requireContext(), MusicService.class);
            requireContext().stopService(serviceIntent);
            requireContext().startService(serviceIntent);

            Toast.makeText(getContext(), "Музыка добавлена!", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(),  e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    private InputStream getMusicAsResource(String musicFileName) {
        try {
            File musicFile = new File(requireContext().getFilesDir(), "raw/" + musicFileName);
            return new FileInputStream(musicFile);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveWallpaperPath(String path) {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE);
        prefs.edit().putString("wallpaper_path", path).apply();
    }
    private void saveMusicPath(String path) {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE);
        prefs.edit().putString("music_path", path).apply();
    }

    // Метод для восстановления фона при перезапуске
    private void loadSavedBackground() {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE);
        String path = prefs.getString("wallpaper_path", null);
        if (path != null) {
            File file = new File(path);
            if (file.exists()) {
                android.graphics.drawable.BitmapDrawable drawable = new android.graphics.drawable.BitmapDrawable(
                        getResources(),
                        BitmapFactory.decodeFile(path)
                );
                binding.getRoot().setBackground(drawable);
            }
        }
    }




}