package com.ghostwave.music;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.Manifest;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;

public class MainActivity extends Activity {

    private MediaPlayer player;

    private final ArrayList<Uri> songs = new ArrayList<>();
    private final ArrayList<String> songNames = new ArrayList<>();

    private TextView selectedSong;
    private TextView musicStatus;
    private Button playPause;
    private ListView musicList;

    private int currentSong = 0;

    private static final int AUDIO_PERMISSION = 200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        selectedSong = findViewById(R.id.selectedSong);
        musicStatus = findViewById(R.id.musicStatus);
        playPause = findViewById(R.id.playPause);
        musicList = findViewById(R.id.musicList);

        Button nextMusic = findViewById(R.id.nextMusic);
        Button previousMusic = findViewById(R.id.previousMusic);

        playPause.setOnClickListener(v -> togglePlayback());
        nextMusic.setOnClickListener(v -> changeSong(1));
        previousMusic.setOnClickListener(v -> changeSong(-1));

        musicList.setOnItemClickListener((parent, view, position, id) -> {
            currentSong = position;
            playSong();
        });

        checkAudioPermission();
    }

    private void checkAudioPermission() {
        if (Build.VERSION.SDK_INT < 23) {
            loadMusicLibrary();
            return;
        }

        String permission;

        if (Build.VERSION.SDK_INT >= 33) {
            permission = Manifest.permission.READ_MEDIA_AUDIO;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            loadMusicLibrary();
        } else {
            musicStatus.setText("Solicitando permiso para acceder a tu música...");

            requestPermissions(
                new String[]{permission},
                AUDIO_PERMISSION
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        );

        if (requestCode == AUDIO_PERMISSION) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadMusicLibrary();
            } else {
                musicStatus.setText("No se concedió acceso a la música.");
                Toast.makeText(
                    this,
                    "Activa el permiso Música y audio en Ajustes.",
                    Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void loadMusicLibrary() {
        songs.clear();
        songNames.clear();

        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        String[] projection = {
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        };

        String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

        try (Cursor cursor = getContentResolver().query(
                collection,
                projection,
                null,
                null,
                sortOrder)) {

            if (cursor != null) {
                int idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media._ID
                );

                int titleColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.TITLE
                );

                int artistColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ARTIST
                );

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idColumn);

                    String title = cursor.getString(titleColumn);
                    String artist = cursor.getString(artistColumn);

                    if (title == null || title.trim().isEmpty()) {
                        title = "Canción desconocida";
                    }

                    if (artist == null || artist.trim().isEmpty()
                            || artist.equals("<unknown>")) {
                        artist = "Artista desconocido";
                    }

                    Uri songUri = ContentUris.withAppendedId(
                        collection, id
                    );

                    songs.add(songUri);
                    songNames.add(title + "\n" + artist);
                }
            }

        } catch (Exception e) {
            musicStatus.setText("Error al leer la biblioteca musical.");
            return;
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_list_item_1,
                songNames) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent) {

                TextView item = (TextView) super.getView(
                    position, convertView, parent
                );

                item.setTextColor(Color.WHITE);
                item.setTextSize(15);
                item.setPadding(16, 18, 16, 18);

                return item;
            }
        };

        musicList.setAdapter(adapter);

        if (songs.isEmpty()) {
            musicStatus.setText(
                "No se encontraron canciones en el teléfono."
            );
        } else {
            musicStatus.setText(
                songs.size() + " canciones encontradas 🎵"
            );
        }
    }

    private void playSong() {
        if (songs.isEmpty()) return;

        releasePlayer();

        selectedSong.setText(songNames.get(currentSong));
        musicStatus.setText("Cargando música...");

        try {
            player = new MediaPlayer();
            player.setDataSource(this, songs.get(currentSong));

            player.setOnPreparedListener(mp -> {
                mp.start();
                playPause.setText("Ⅱ");
                musicStatus.setText("Reproduciendo ahora 🎵");
            });

            player.setOnCompletionListener(mp -> changeSong(1));

            player.setOnErrorListener((mp, what, extra) -> {
                musicStatus.setText("No se pudo reproducir esta canción.");
                playPause.setText("▶");
                return true;
            });

            player.prepareAsync();

        } catch (IOException | IllegalArgumentException e) {
            musicStatus.setText("Error al abrir la canción.");
            playPause.setText("▶");
            releasePlayer();
        }
    }

    private void togglePlayback() {
        if (player == null) {
            if (!songs.isEmpty()) {
                playSong();
            } else {
                Toast.makeText(
                    this,
                    "No hay canciones para reproducir.",
                    Toast.LENGTH_SHORT
                ).show();
            }
            return;
        }

        if (player.isPlaying()) {
            player.pause();
            playPause.setText("▶");
            musicStatus.setText("En pausa");
        } else {
            player.start();
            playPause.setText("Ⅱ");
            musicStatus.setText("Reproduciendo ahora 🎵");
        }
    }

    private void changeSong(int direction) {
        if (songs.isEmpty()) return;

        currentSong = (currentSong + direction + songs.size())
                % songs.size();

        playSong();
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}
