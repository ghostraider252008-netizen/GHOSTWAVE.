
package com.ghostwave.music;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.Manifest;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends Activity {

    private MediaPlayer player;

    private final ArrayList<Uri> songs = new ArrayList<>();
    private final ArrayList<String> songNames = new ArrayList<>();
    private final ArrayList<Uri> visibleSongs = new ArrayList<>();
    private final ArrayList<String> visibleNames = new ArrayList<>();
    private final Set<String> favorites = new HashSet<>();

    private TextView selectedSong;
    private TextView musicStatus;
    private TextView favoritesStatus;
    private TextView miniSongTitle;
    private TextView miniSongArtist;
private ImageView albumCover;
private ImageView miniSongCover;
    private Button playPause;
    private Button miniPlayPause;
    private Button settingsButton;
    private Button chooseBackground;
    private ImageView themePreview;
    private static final int PICK_BACKGROUND = 1001;

    private ListView musicList;
    private EditText searchMusic;

    private View libraryScreen;
    private View playerScreen;
    private View miniPlayer;
private void updateAlbumCover(Uri songUri) {
    MediaMetadataRetriever retriever = new MediaMetadataRetriever();

    try {
        retriever.setDataSource(this, songUri);

        byte[] artwork = retriever.getEmbeddedPicture();

        if (artwork != null) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(
                    artwork, 0, artwork.length
            );

            if (bitmap != null) {
                albumCover.setImageBitmap(bitmap);
                miniSongCover.setImageBitmap(bitmap);
                return;
            }
        }

        albumCover.setImageDrawable(null);
        miniSongCover.setImageDrawable(null);

    } catch (Exception e) {
        albumCover.setImageDrawable(null);
        miniSongCover.setImageDrawable(null);
    } finally {
        try {
            retriever.release();
        } catch (Exception ignored) {
        }
    }
}
    private SharedPreferences preferences;

    private int currentSong = 0;
    private boolean showingFavorites = false;

    private static final int AUDIO_PERMISSION = 200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        libraryScreen = findViewById(R.id.libraryScreen);
        playerScreen = findViewById(R.id.playerScreen);
        miniPlayer = findViewById(R.id.miniPlayer);

        selectedSong = findViewById(R.id.selectedSong);
        musicStatus = findViewById(R.id.musicStatus);
        favoritesStatus = findViewById(R.id.favoritesStatus);
        miniSongTitle = findViewById(R.id.miniSongTitle);
        miniSongArtist = findViewById(R.id.miniSongArtist);
albumCover = findViewById(R.id.albumCover);
miniSongCover = findViewById(R.id.miniSongCover);
        playPause = findViewById(R.id.playPause);
        miniPlayPause = findViewById(R.id.miniPlayPause);
        settingsButton = findViewById(R.id.settingsButton);
        View settingsScreen = findViewById(R.id.settingsScreen);
        View themeScreen = findViewById(R.id.themeScreen);
        Button backFromSettings = findViewById(R.id.backFromSettings);
        Button openTheme = findViewById(R.id.openTheme);
        Button backFromTheme = findViewById(R.id.backFromTheme);

        chooseBackground = findViewById(R.id.chooseBackground);
        themePreview = findViewById(R.id.themePreview);

        chooseBackground.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_BACKGROUND);
        });

        settingsButton.setOnClickListener(v -> {
            libraryScreen.setVisibility(View.GONE);
            settingsScreen.setVisibility(View.VISIBLE);
        });

        backFromSettings.setOnClickListener(v -> {
            settingsScreen.setVisibility(View.GONE);
            libraryScreen.setVisibility(View.VISIBLE);
        });

        openTheme.setOnClickListener(v -> {
            settingsScreen.setVisibility(View.GONE);
            themeScreen.setVisibility(View.VISIBLE);
        });

        backFromTheme.setOnClickListener(v -> {
            themeScreen.setVisibility(View.GONE);
            settingsScreen.setVisibility(View.VISIBLE);
        });


        musicList = findViewById(R.id.musicList);
        searchMusic = findViewById(R.id.searchMusic);

        preferences = getSharedPreferences("ghostwave_data", MODE_PRIVATE);
        favorites.addAll(
                preferences.getStringSet("favorites", new HashSet<>())
        );

        Button nextMusic = findViewById(R.id.nextMusic);
        Button previousMusic = findViewById(R.id.previousMusic);
        Button backToLibrary = findViewById(R.id.backToLibrary);

        playPause.setOnClickListener(v -> togglePlayback());
        miniPlayPause.setOnClickListener(v -> togglePlayback());

        nextMusic.setOnClickListener(v -> changeSong(1));
        previousMusic.setOnClickListener(v -> changeSong(-1));

        backToLibrary.setOnClickListener(v -> showLibrary());

        miniPlayer.setOnClickListener(v -> showPlayer());

        musicList.setOnItemClickListener((parent, view, position, id) -> {
            currentSong = songs.indexOf(visibleSongs.get(position));

            if (currentSong >= 0) {
                playSong();
            }
        });

        searchMusic.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterSongs(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        favoritesStatus.setOnClickListener(v -> {
            showingFavorites = !showingFavorites;
            updateSongList(searchMusic.getText().toString());

            favoritesStatus.setText(showingFavorites
                    ? "♥ MOSTRANDO FAVORITOS · TOCA PARA VER TODAS"
                    : "♥ MIS FAVORITOS · TOCA PARA VER");
        });

        checkAudioPermission();
    }

    private void showPlayer() {
        libraryScreen.setVisibility(View.GONE);
        playerScreen.setVisibility(View.VISIBLE);
    }

    private void showLibrary() {
        playerScreen.setVisibility(View.GONE);
        libraryScreen.setVisibility(View.VISIBLE);
    }

    private void updateMiniPlayer() {
        if (currentSong < 0 || currentSong >= songNames.size()) return;

        String[] parts = songNames.get(currentSong).split("\n", 2);

        miniSongTitle.setText(parts[0]);
        miniSongArtist.setText(
                parts.length > 1 ? parts[1] : "Artista desconocido"
        );

        miniPlayer.setVisibility(View.VISIBLE);
        updatePlaybackButtons();
    }

    private void updatePlaybackButtons() {
        boolean playing = player != null && player.isPlaying();

        playPause.setText(playing ? "Ⅱ" : "▶");
        miniPlayPause.setText(playing ? "Ⅱ" : "▶");
    }

    private void checkAudioPermission() {
        if (Build.VERSION.SDK_INT < 23) {
            loadMusicLibrary();
            return;
        }

        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            loadMusicLibrary();
        } else {
            musicStatus.setText(
                    "Solicitando permiso para acceder a tu música..."
            );
            requestPermissions(
                    new String[]{permission}, AUDIO_PERMISSION
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults
        );

        if (requestCode == AUDIO_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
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

        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
        String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

        try (Cursor cursor = getContentResolver().query(
                collection, projection, selection, null, sortOrder)) {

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

                    Uri songUri = ContentUris.withAppendedId(collection, id);

                    songs.add(songUri);
                    songNames.add(title + "\n" + artist);
                }
            }
        } catch (Exception e) {
            musicStatus.setText("Error al leer la biblioteca musical.");
            return;
        }

        filterSongs(searchMusic.getText().toString());
        musicStatus.setText(songs.size() + " canciones encontradas 🎵");
    }

    private void filterSongs(String query) {
        updateSongList(query);
    }

    private void updateSongList(String query) {
        visibleSongs.clear();
        visibleNames.clear();

        String search = query == null ? "" : query.toLowerCase().trim();

        for (int i = 0; i < songs.size(); i++) {
            Uri uri = songs.get(i);
            String name = songNames.get(i);

            boolean matchesSearch = name.toLowerCase().contains(search);
            boolean matchesFavorite = !showingFavorites
                    || favorites.contains(uri.toString());

            if (matchesSearch && matchesFavorite) {
                visibleSongs.add(uri);
                visibleNames.add(name);
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_list_item_1,
                visibleNames
        ) {
            @Override
            public View getView(
                    int position, View convertView, ViewGroup parent) {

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

        favoritesStatus.setText(
                "♥ MIS FAVORITOS (" + favorites.size() + ") · TOCA PARA VER"
        );

        if (visibleSongs.isEmpty()) {
            musicStatus.setText(showingFavorites
                    ? "Todavía no tienes favoritos."
                    : "No se encontraron canciones.");
        } else {
            musicStatus.setText(
                    visibleSongs.size() + " canciones disponibles 🎵"
            );
        }
    }

    private void playSong() {
        if (songs.isEmpty()
                || currentSong < 0
                || currentSong >= songs.size()) return;

        releasePlayer();

        showPlayer();

        selectedSong.setText(songNames.get(currentSong));
        musicStatus.setText("Cargando música...");

        updateMiniPlayer();

        try {
            player = new MediaPlayer();
updateAlbumCover(songs.get(currentSong));
            player.setDataSource(this, songs.get(currentSong));

            player.setOnPreparedListener(mp -> {
                mp.start();
                musicStatus.setText("Reproduciendo ahora 🎵");
                updatePlaybackButtons();
            });

            player.setOnCompletionListener(mp -> changeSong(1));

            player.setOnErrorListener((mp, what, extra) -> {
                musicStatus.setText(
                        "No se pudo reproducir esta canción."
                );
                updatePlaybackButtons();
                return true;
            });

            player.prepareAsync();

        } catch (IOException | IllegalArgumentException e) {
            musicStatus.setText("Error al abrir la canción.");
            updatePlaybackButtons();
            releasePlayer();
        }
    }

    private void togglePlayback() {
        if (player == null) {
            if (!songs.isEmpty()) {
                if (currentSong < 0 || currentSong >= songs.size()) {
                    currentSong = 0;
                }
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
            musicStatus.setText("En pausa");
        } else {
            player.start();
            musicStatus.setText("Reproduciendo ahora 🎵");
        }

        updatePlaybackButtons();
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
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_BACKGROUND && resultCode == RESULT_OK
                && data != null && data.getData() != null) {

            Uri imageUri = data.getData();

            try {
                getContentResolver().takePersistableUriPermission(
                        imageUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

                themePreview.setImageURI(imageUri);
                themePreview.setVisibility(View.VISIBLE);

                getSharedPreferences("ghostwave_data", MODE_PRIVATE)
                        .edit()
                        .putString("theme_background", imageUri.toString())
                        .apply();

            } catch (Exception e) {
                Toast.makeText(this, "No se pudo cargar la imagen",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (playerScreen.getVisibility() == View.VISIBLE) {
            showLibrary();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}

