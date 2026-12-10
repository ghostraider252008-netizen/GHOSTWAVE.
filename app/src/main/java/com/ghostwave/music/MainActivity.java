package com.ghostwave.music;

import android.app.Activity;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        EditText searchMusic = findViewById(R.id.searchMusic);
        TextView musicStatus = findViewById(R.id.musicStatus);

        searchMusic.setOnEditorActionListener((view, actionId, event) -> {
            String query = searchMusic.getText().toString().trim();

            if (!query.isEmpty()) {
                musicStatus.setText("Buscando: " + query);
            }

            return true;
        });
    }
}
