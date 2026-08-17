package com.example.playermus;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class MusicService extends Service {

    private MediaPlayer mediaPlayer;
    private static final String CHANNEL_ID = "music_channel";
    private static final int NOTIFICATION_ID = 1;
    private ArrayList<Integer> trackList = new ArrayList<>();
    private ArrayList<Integer> coverList = new ArrayList<>();
    // Список треков
    //private int[] trackList = {R.raw.music, R.raw.m1, R.raw.m2, R.raw.m3, R.raw.m4,R.raw.m5, R.raw.m6, R.raw.m7, R.raw.m8,R.raw.m9, R.raw.m10,R.raw.m11, R.raw.m12, R.raw.m13, R.raw.m14,R.raw.m15, R.raw.m16, R.raw.m17, R.raw.m18,R.raw.m19, R.raw.m20,R.raw.m21, R.raw.m22, R.raw.m23, R.raw.m24,R.raw.m25, R.raw.m26, R.raw.m27, R.raw.m28,R.raw.m29, R.raw.m30,R.raw.m31};
    //private int[] coverList = {R.drawable.p, R.drawable.p1,R.drawable.p2,R.drawable.p3,R.drawable.p4,R.drawable.p5,R.drawable.p6,R.drawable.p7,R.drawable.p8,R.drawable.p9,R.drawable.p10,R.drawable.p11,R.drawable.p12,R.drawable.p13,R.drawable.p14,R.drawable.p15,R.drawable.p16,R.drawable.p17,R.drawable.p18,R.drawable.p19,R.drawable.p20,R.drawable.p21,R.drawable.p22,R.drawable.p23,R.drawable.p24,R.drawable.p25,R.drawable.p26,R.drawable.p27,R.drawable.p28,R.drawable.p29,R.drawable.p30,R.drawable.p31};
    private int currentTrackIndex = 0;
    public static int currentCoverImage = R.drawable.p;
    // Actions для управления
    public static final String ACTION_PLAY = "com.example.playermus.PLAY";
    public static final String ACTION_PAUSE = "com.example.playermus.PAUSE";
    public static final String ACTION_STOP = "com.example.playermus.STOP";
    public static final String ACTION_NEXT = "com.example.playermus.NEXT";
    public static final String ACTION_PREVIOUS = "com.example.playermus.PREVIOUS";

    @SuppressLint("ForegroundServiceType")
    @Override
    public void onCreate() {
        super.onCreate();
        loadAllTracks();
        initializeMediaPlayer();
        startForeground(NOTIFICATION_ID, createNotification());
    }

    private void loadAllTracks() {
        trackList.clear();
        coverList.clear();

        // Встроенные треки
        int[] builtInTracks = {R.raw.music, R.raw.m1, R.raw.m2, R.raw.m3, R.raw.m4,R.raw.m5, R.raw.m6, R.raw.m7, R.raw.m8,R.raw.m9, R.raw.m10,R.raw.m11, R.raw.m12, R.raw.m13, R.raw.m14,R.raw.m15, R.raw.m16, R.raw.m17, R.raw.m18,R.raw.m19, R.raw.m20,R.raw.m21, R.raw.m22, R.raw.m23, R.raw.m24,R.raw.m25, R.raw.m26, R.raw.m27, R.raw.m28,R.raw.m29, R.raw.m30,R.raw.m31};
        int[] builtInCovers = {R.drawable.p, R.drawable.p1,R.drawable.p2,R.drawable.p3,R.drawable.p4,R.drawable.p5,R.drawable.p6,R.drawable.p7,R.drawable.p8,R.drawable.p9,R.drawable.p10,R.drawable.p11,R.drawable.p12,R.drawable.p13,R.drawable.p14,R.drawable.p15,R.drawable.p16,R.drawable.p17,R.drawable.p18,R.drawable.p19,R.drawable.p20,R.drawable.p21,R.drawable.p22,R.drawable.p23,R.drawable.p24,R.drawable.p25,R.drawable.p26,R.drawable.p27,R.drawable.p28,R.drawable.p29,R.drawable.p30,R.drawable.p31};

        for (int i = 0; i < builtInTracks.length; i++) {
            trackList.add(builtInTracks[i]);
            coverList.add(builtInCovers[i]);
        }

        // сохраненные треки из папки raw
        File rawDirectory = new File(getFilesDir(), "raw");
        if (rawDirectory.exists() && rawDirectory.isDirectory()) {
            File[] musicFiles = rawDirectory.listFiles((dir, name) -> name.endsWith(".mp3"));

            if (musicFiles != null) {
                for (File musicFile : musicFiles) {
                    // Для сохраненных треков используем стандартную обложку R.drawable.p
                    trackList.add(-1); // -1 означает что это файл, а не ресурс
                    coverList.add(R.drawable.main1); // Стандартная обложка
                }
            }
        }
    }

    private void initializeMediaPlayer() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }

        if (trackList.isEmpty()) return;

        createMediaPlayerForCurrentTrack();
    }

    private void createMediaPlayerForCurrentTrack() {
        int currentTrack = trackList.get(currentTrackIndex);

        mediaPlayer = new MediaPlayer();
        mediaPlayer.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);

        try {
            if (currentTrack == -1) {
                // Это сохраненный файл
                File rawDirectory = new File(getFilesDir(), "raw");
                File[] musicFiles = rawDirectory.listFiles((dir, name) -> name.endsWith(".mp3"));
                if (musicFiles != null && currentTrackIndex - 31 < musicFiles.length) {
                    int fileIndex = currentTrackIndex - 31; // Вычитаем количество встроенных треков
                    if (fileIndex >= 0 && fileIndex < musicFiles.length) {
                        mediaPlayer.setDataSource(musicFiles[fileIndex].getAbsolutePath());
                        mediaPlayer.prepare();
                    }
                }
            } else {
                // Встроенный трек
                Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + currentTrack);
                mediaPlayer.setDataSource(this, uri);
                mediaPlayer.prepare();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        currentCoverImage = coverList.get(currentTrackIndex);

        mediaPlayer.setOnCompletionListener(mp -> {
            playNextTrack();
        });
    }
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            String action = intent.getAction();

            switch (action) {
                case ACTION_PLAY:
                    playMusic();
                    break;
                case ACTION_PAUSE:
                    pauseMusic();
                    break;
                case ACTION_STOP:
                    stopMusic();
                    break;
                case ACTION_NEXT:
                    playNextTrack();
                    break;
                case ACTION_PREVIOUS:
                    playPreviousTrack();
                    break;
            }
        } else {
            playMusic();
        }

        return START_STICKY;
    }

    private void playMusic() {
        if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
            mediaPlayer.start();
            updateNotification("\t( ˘ ɜ˘) ♬♪♫ Музыка играет...");
        }
    }

    private void pauseMusic() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            updateNotification("\t.｡･ﾟﾟ･(＞_＜)･ﾟﾟ･｡. Музыка на паузе");
            currentCoverImage = coverList.get(currentTrackIndex);
        }
    }

    private void stopMusic() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            try {
                mediaPlayer.prepare();
            } catch (IOException e) {
                e.printStackTrace();
            }
            updateNotification("｡･ﾟﾟ*(>д<)*ﾟﾟ･｡ Остановлено ｡･ﾟﾟ*(>д<)*ﾟﾟ･｡");
        }
    }

    private void playNextTrack() {
        if (mediaPlayer != null) {
            boolean wasPlaying = mediaPlayer.isPlaying();

            currentTrackIndex++;
            if (currentTrackIndex >= trackList.size()) {
                currentTrackIndex = 0;
            }

            mediaPlayer.release();
            createMediaPlayerForCurrentTrack();

            if (wasPlaying) {
                mediaPlayer.start();
            }

            updateNotification("♪ ヽ(ˇ∀ˇ )ゞ сейчас играет песенка, идущая в плейлисте под номером  " + (currentTrackIndex + 1) + " └(＾＾)┐");
        }
    }

    private void playPreviousTrack() {
        if (mediaPlayer != null) {
            boolean wasPlaying = mediaPlayer.isPlaying();

            currentTrackIndex--;
            if (currentTrackIndex < 0) {
                currentTrackIndex = trackList.size() - 1;
            }

            mediaPlayer.release();
            createMediaPlayerForCurrentTrack();

            if (wasPlaying) {
                mediaPlayer.start();
            }

            updateNotification("▒░(°◡°)░▒▓ Сейчас играет песенка, идущая в плейлисте под номером  " + (currentTrackIndex + 1) + " └(＾＾)┐");
        }
    }

    private void updateNotification(String text) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.notify(NOTIFICATION_ID, createNotification(text));
    }

    private Notification createNotification() {
        return createNotification("☆⌒ヽ(*'､^*)chu Музыка играет (ᵔ◡ᵔ)");
    }

    private Notification createNotification(String contentText) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "▒ Прогулочный плеер \t( ´ ꒳ ` ) ♡",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("▒░(°◡°)░▒▓ Прогулочный плеер")
                .setContentText(contentText)
                .setSmallIcon(R.drawable.main1)
                .setColor(Color.rgb(70,77,60))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();
    }

    @Override
    public void onDestroy() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}