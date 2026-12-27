package com.jeremykenedy.aquasurfacedrift;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

public final class SettingsActivity extends Activity {
  private SharedPreferences preferences;

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    preferences = PreferenceManager.getDefaultSharedPreferences(this);
    ScrollView scroll = new ScrollView(this);
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    content.setPadding(56, 32, 56, 32);
    scroll.addView(content);
    TextView title = new TextView(this);
    title.setText("Aqua Surface Drift settings");
    title.setTextSize(28);
    title.setPadding(0, 0, 0, 20);
    content.addView(title);
    Button preview = new Button(this);
    preview.setText("Preview animation");
    preview.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View view) {
            startActivity(new Intent(SettingsActivity.this, PreviewActivity.class));
          }
        });
    content.addView(preview);
    addChoice(
        content,
        "Water environment",
        "water",
        new String[] {"ocean", "lagoon", "pool", "random"},
        new String[] {"Open ocean", "Lagoon", "Still pool", "Random"},
        "ocean");
    addChoice(
        content,
        "Light",
        "time",
        new String[] {"day", "dusk", "night", "random"},
        new String[] {"Daylight", "Dusk", "Night", "Random"},
        "day");
    addChoice(
        content,
        "Ripple density",
        "ripples",
        new String[] {"calm", "natural", "lively", "random"},
        new String[] {"Calm", "Natural", "Lively", "Random"},
        "natural");
    addChoice(
        content,
        "Water movement",
        "speed",
        new String[] {"slow", "natural", "quick", "random"},
        new String[] {"Slow", "Natural", "Quick", "Random"},
        "natural");
    addChoice(
        content,
        "Sunlight shimmer",
        "shimmer",
        new String[] {"off", "soft", "bright", "random"},
        new String[] {"Off", "Soft", "Bright", "Random"},
        "soft");
    addChoice(
        content,
        "View",
        "view",
        new String[] {"close", "wide", "random"},
        new String[] {"Close surface", "Wide surface", "Random"},
        "wide");
    addChoice(
        content,
        "Water depth",
        "depth",
        new String[] {"shallow", "medium", "deep"},
        new String[] {"Shallow clear water", "Medium depth", "Deep water"},
        "medium");
    addChoice(
        content,
        "Wave height",
        "wave_height",
        new String[] {"low", "natural", "high"},
        new String[] {"Low", "Natural", "High swell"},
        "natural");
    addChoice(
        content,
        "Sky reflection",
        "reflection",
        new String[] {"soft", "natural", "mirror"},
        new String[] {"Soft", "Natural", "Mirror"},
        "natural");
    addChoice(
        content,
        "Underwater light",
        "caustics",
        new String[] {"off", "natural", "bright"},
        new String[] {"Off", "Natural caustics", "Bright caustics"},
        "natural");
    addChoice(
        content,
        "Rendering",
        "quality",
        new String[] {"balanced", "detail", "smooth"},
        new String[] {"Balanced 720p at 30 fps", "Detail 1080p at 30 fps", "Smooth 720p at 60 fps"},
        "balanced");
    CheckBox showClock = new CheckBox(this);
    showClock.setText("Show clock");
    showClock.setTextSize(18);
    showClock.setChecked(preferences.getBoolean("show_clock", false));
    showClock.setOnCheckedChangeListener(
        new android.widget.CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(android.widget.CompoundButton button, boolean checked) {
            preferences.edit().putBoolean("show_clock", checked).apply();
          }
        });
    content.addView(showClock);
    CheckBox randomize = new CheckBox(this);
    randomize.setText("Randomize scene settings each time the screensaver starts");
    randomize.setTextSize(18);
    randomize.setChecked(preferences.getBoolean("randomize_all", false));
    randomize.setOnCheckedChangeListener(
        new android.widget.CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(android.widget.CompoundButton button, boolean checked) {
            preferences.edit().putBoolean("randomize_all", checked).apply();
          }
        });
    content.addView(randomize);
    setContentView(scroll);
  }

  private void addChoice(
      LinearLayout content,
      String title,
      String key,
      String[] values,
      String[] labels,
      String fallback) {
    TextView label = new TextView(this);
    label.setText(title);
    label.setTextSize(18);
    label.setPadding(0, 16, 0, 4);
    content.addView(label);
    Spinner spinner = new Spinner(this);
    spinner.setFocusable(true);
    spinner.setFocusableInTouchMode(true);
    spinner.setGravity(Gravity.CENTER_VERTICAL);
    ArrayAdapter<String> adapter =
        new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinner.setAdapter(adapter);
    String selected = preferences.getString(key, fallback);
    int selection = 0;
    for (int i = 0; i < values.length; i++) if (values[i].equals(selected)) selection = i;
    spinner.setSelection(selection);
    spinner.setOnItemSelectedListener(
        new android.widget.AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(
              android.widget.AdapterView<?> parent, View view, int position, long id) {
            preferences.edit().putString(key, values[position]).apply();
          }

          @Override
          public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    content.addView(spinner);
  }
}
