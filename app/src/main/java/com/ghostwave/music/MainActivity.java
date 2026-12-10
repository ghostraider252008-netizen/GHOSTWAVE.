package com.ghostwave.music;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.media.MediaPlayer;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;

public class MainActivity extends Activity {

    private MediaPlayer player;
    private ArrayList<Uri> songs = new ArrayList<>();
    private ArrayList<String> songNames = new ArrayList<>();
    private int currentSong = 0;

    private TextView selectedSong;
    private TextView musicStatus;
    private Button playPause;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        selectedSong = findViewById(R.id.selectedSong);
        musicStatus = findViewById(R.id.musicStatus);
        playPause = findViewById(R.id.playPause);

        Button selectMusic = findViewById(R.id.selectMusic);
        Button nextMusic = findViewById(R.id.nextMusic);
        Button previousMusic = findViewById(R.id.previousMusic);

        selectMusic.setOnClickListener(v -> openMusicPicker());

        playPause.setOnClickListener(v -> togglePlayback());

        nextMusic.setOnClickListener(v -> changeSong(1));

        previousMusic.setOnClickListener(v -> changeSong(-1));
    }

    private void openMusicPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != 100 || resultCode != RESULT_OK || data == null) {
            return;
        }

        songs.clear();
        songNames.clear();

        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                Uri uri = data.getClipData().getItemAt(i).getUri();
                addSong(uri);
            }
        } else if (data.getData() != null) {
            addSong(data.getData());
        }

        if (!songs.isEmpty()) {
            currentSong = 0;
            playSong();
        }
    }

    private void addSong(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (SecurityException e) {
            // El permiso puede no estar disponible en algunos selectores.
        }

        songs.add(uri);
        songNames.add(getSongName(uri));
    }

    private String getSongName(Uri uri) {
        String name = "Canción seleccionada";

        try (Cursor cursor = getContentResolver().query(
                uri, null, null, null, null)) {

            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);

                if (index >= 0) {
                    name = cursor.getString(index);
                }
            }
        } catch (Exception e) {
            // Se conserva el nombre predeterminado.
        }

        return name;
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
                musicStatus.setText("No se pudo reproducir este archivo.");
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
            if (!songs.isEmpty()) playSong();
            else Toast.makeText(this, "Primero elige una canción", Toast.LENGTH_SHORT).show();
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

        currentSong = (currentSong + direction + songs.size()) % songs.size();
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
