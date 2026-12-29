package com.meltir.jym;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.meltir.jym.util.Backup;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.meltir.jym.data.Repository;
import com.meltir.jym.ui.exercises.ExercisesFragment;
import com.meltir.jym.ui.history.HistoryFragment;
import com.meltir.jym.ui.sets.SetEditorFragment;
import com.meltir.jym.ui.sets.SetsFragment;
import com.meltir.jym.ui.statistics.StatisticsFragment;
import com.meltir.jym.ui.training.TrainingFragment;
import com.meltir.jym.ui.welcome.WelcomeFragment;

/**
 * Главная (и единственная) Activity приложения.
 * Здесь:
 *  - FrameLayout, в который подставляются фрагменты (экраны).
 *  - Кнопка «Меню» внизу, которая открывает BottomSheet со списком экранов.
 * Такой подход называется Single Activity Architecture.
 * Все экраны — это фрагменты, которые заменяют друг друга в этом контейнере.
 */
public class MainActivity extends AppCompatActivity {

    /**
     * Перечисление всех экранов приложения.
     * Используется в меню для навигации.
     */
    public enum Screen {
        WELCOME,      // экран приветствия
        TRAINING,     // экран тренировки
        EXERCISES,    // экран упражнений
        SETS,         // экран сетов
        HISTORY,      // экран истории
        STATISTICS,   // экран статистики
        ARCHIVE       // экспорт и импорт
    }

    /** Текущий открытый экран. Нужен, чтобы подсветить его в меню как «активный». */
    private Screen currentScreen = Screen.TRAINING;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Отступы под шторку, вырез камеры, системные кнопки и клавиатуру.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        // При первом запуске добавляем базовые упражнения.
        // При последующих — ничего не делается.
        Repository.getInstance(this).addDefaultExercisesIfNeeded();

        // Кнопка «Меню». По нажатию открываем BottomSheet.
        Button buttonMenu = findViewById(R.id.button_menu);
        buttonMenu.setOnClickListener(v -> openMenu());

        // При первом запуске: если надо — показываем приветствие,
        // иначе — сразу экран тренировки.
        if (savedInstanceState == null) {
            if (WelcomeFragment.shouldShow(this)) {
                showScreen(Screen.WELCOME);
            } else {
                showScreen(Screen.TRAINING);
            }
        }
    }

    private final ActivityResultLauncher<String> exportLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/zip"),
            uri -> { if (uri != null) runBackup(uri, false); });

    private final ActivityResultLauncher<String[]> importLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) confirmImport(uri);
            });

    public void confirmImport(Uri uri) {
        Context app = getApplicationContext();
        new Thread(() -> {
            try {
                String info = Backup.describe(app, uri);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    new AlertDialog.Builder(this)
                            .setMessage(info + "\n\nТекущие данные будут заменены. Продолжить?")
                            .setPositiveButton("Импортировать", (d, w) -> runBackup(uri, true))
                            .setNegativeButton("Отмена", null)
                            .show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(app, "Не удалось прочитать архив",
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    public void exportArchive() {
        String date = new SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(new Date());
        exportLauncher.launch("Jym_" + date + ".zip");
    }

    public void importArchive() {
        importLauncher.launch(new String[]{"application/zip", "application/octet-stream"});
    }

    private void runBackup(Uri uri, boolean isImport) {
        Context app = getApplicationContext();
        new Thread(() -> {
            try {
                if (isImport) Backup.importFrom(app, uri);
                else Backup.exportTo(app, uri);
                runOnUiThread(() -> {
                    Toast.makeText(app, isImport ? "Данные восстановлены" : "Архив сохранён",
                            Toast.LENGTH_LONG).show();
                    if (isImport) {
                        // Полный перезапуск, чтобы старое состояние из памяти не затёрло импорт.
                        startActivity(new Intent(app, MainActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                        Runtime.getRuntime().exit(0);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(app, "Ошибка: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    /**
     * Открывает нижнее меню (BottomSheet).
     * Передаём туда текущий экран, чтобы его можно было отобразить серым.
     */
    private void openMenu() {
        MenuBottomSheet menu = new MenuBottomSheet(currentScreen, this::showScreen);
        menu.show(getSupportFragmentManager(), "menu");
    }

    /**
     * Переключает фрагмент в контейнере.
     * Заменяет текущий фрагмент на новый.
     */
    public void showScreen(Screen screen) {
        currentScreen = screen;

        Fragment fragment;
        switch (screen) {
            case WELCOME:
                fragment = new WelcomeFragment();
                break;
            case EXERCISES:
                fragment = new ExercisesFragment();
                break;
            case SETS:
                fragment = new SetsFragment();
                break;
            case HISTORY:
                fragment = new HistoryFragment();
                break;
            case STATISTICS:
                fragment = new StatisticsFragment();
                break;
            case ARCHIVE:
                fragment = new com.meltir.jym.ui.archive.ArchiveFragment();
                break;
            case TRAINING:
            default:
                fragment = new TrainingFragment();
                break;
        }

        // Скрываем нижнюю панель с меню на экране приветствия.
        View bottomPanel = findViewById(R.id.bottom_panel);
        if (bottomPanel != null) {
            bottomPanel.setVisibility(
                    screen == Screen.WELCOME ? View.GONE : View.VISIBLE);
        }

        // Заменяем содержимое контейнера на новый фрагмент.
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }


    /**
     * Открыть редактор сета.
     * Используется, когда пользователь тапает на сет в списке.
     */
    public void openSetEditor(int setId) {
        SetEditorFragment fragment = SetEditorFragment.newInstance(setId);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null) // ← позволяет вернуться системной кнопкой «Назад»
                .commit();
    }

}