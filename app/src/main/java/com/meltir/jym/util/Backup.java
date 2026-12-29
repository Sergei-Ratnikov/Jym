package com.meltir.jym.util;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.meltir.jym.data.AppDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Экспорт и импорт всех данных: таблицы базы + настройки и черновик тренировки. */
public class Backup {
    private static final String ENTRY = "jym_backup.json";
    private static final String[] TABLES = {"exercises", "sets", "set_exercises",
            "workouts", "workout_exercises", "set_custom_exercises"};
    private static final String[] PREFS = {"jym_prefs", "jym_draft"};

    public static void exportTo(Context context, Uri uri) throws Exception {
        AppDatabase room = AppDatabase.getInstance(context);
        SupportSQLiteDatabase db = room.getOpenHelper().getWritableDatabase();
        JSONObject root = new JSONObject();
        root.put("dbVersion", db.getVersion());
        root.put("created", System.currentTimeMillis());

        JSONObject tables = new JSONObject();
        room.beginTransaction();
        try {
            for (String table : TABLES) {
                JSONArray rows = new JSONArray();
                try (Cursor c = db.query("SELECT * FROM `" + table + "`")) {
                    while (c.moveToNext()) {
                        JSONObject row = new JSONObject();
                        for (int i = 0; i < c.getColumnCount(); i++) {
                            Object value;
                            if (c.getType(i) == Cursor.FIELD_TYPE_NULL) value = JSONObject.NULL;
                            else if (c.getType(i) == Cursor.FIELD_TYPE_INTEGER) value = c.getLong(i);
                            else value = c.getString(i);
                            row.put(c.getColumnName(i), value);
                        }
                        rows.put(row);
                    }
                }
                tables.put(table, rows);
            }
            room.setTransactionSuccessful();
        } finally {
            room.endTransaction();
        }
        root.put("tables", tables);

        JSONObject prefs = new JSONObject();
        for (String name : PREFS) {
            JSONObject file = new JSONObject();
            for (Map.Entry<String, ?> e : context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    .getAll().entrySet()) {
                Object v = e.getValue();
                String type = v instanceof Boolean ? "b" : v instanceof Integer ? "i"
                        : v instanceof Long ? "l" : v instanceof Float ? "f"
                        : v instanceof Set ? "a" : "s";
                file.put(e.getKey(), new JSONObject().put("t", type)
                        .put("v", v instanceof Set ? new JSONArray((Set<?>) v) : v));
            }
            prefs.put(name, file);
        }
        root.put("prefs", prefs);

        try (OutputStream out = context.getContentResolver().openOutputStream(uri, "wt");
             ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(ENTRY));
            zip.write(root.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
    }

    /** Копия данных, которые были до последнего импорта. */
    public static File safetyCopy(Context context) {
        return new File(context.getFilesDir(), "before_import.zip");
    }

    /** Дата архива и число тренировок — для окна подтверждения. */
    public static String describe(Context context, Uri uri) throws Exception {
        JSONObject root = read(context, uri);
        long created = root.optLong("created");
        String date = created == 0 ? "неизвестна" : new java.text.SimpleDateFormat(
                "dd.MM.yyyy HH:mm", Locale.getDefault()).format(new Date(created));
        return "Дата архива: " + date + "\nТренировок: "
                + root.getJSONObject("tables").getJSONArray("workouts").length();
    }

    private static JSONObject read(Context context, Uri uri) throws Exception {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!ENTRY.equals(entry.getName())) continue;
                byte[] buffer = new byte[8192];
                for (int n; (n = zip.read(buffer)) > 0; ) data.write(buffer, 0, n);
            }
        }
        if (data.size() == 0) throw new IOException("это не архив Jym");

        return new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
    }

    public static void importFrom(Context context, Uri uri) throws Exception {
        JSONObject root = read(context, uri);
        AppDatabase room = AppDatabase.getInstance(context);
        SupportSQLiteDatabase db = room.getOpenHelper().getWritableDatabase();
        if (root.getInt("dbVersion") > db.getVersion()) {
            throw new IOException("архив создан более новой версией программы");
        }
        JSONObject tables = root.getJSONObject("tables");
        JSONObject prefs = root.getJSONObject("prefs");
        for (String table : TABLES) tables.getJSONArray(table);

        // Сначала во временный файл, чтобы сбой не испортил прежнюю копию.
        File temp = new File(context.getFilesDir(), "before_import.tmp");
        exportTo(context, Uri.fromFile(temp));
        if (!temp.renameTo(safetyCopy(context))) {
            throw new IOException("не удалось сохранить копию текущих данных");
        }

        // Одна транзакция: при любой ошибке старые данные остаются на месте.
        room.beginTransaction();
        try {
            for (String table : TABLES) {
                db.execSQL("DELETE FROM `" + table + "`");
                JSONArray rows = tables.getJSONArray(table);
                for (int r = 0; r < rows.length(); r++) {
                    JSONObject row = rows.getJSONObject(r);
                    ContentValues values = new ContentValues();
                    for (Iterator<String> it = row.keys(); it.hasNext(); ) {
                        String key = it.next();
                        Object v = row.get(key);
                        if (v == JSONObject.NULL) values.putNull(key);
                        else if (v instanceof Number) values.put(key, ((Number) v).longValue());
                        else values.put(key, v.toString());
                    }
                    db.insert(table, SQLiteDatabase.CONFLICT_ABORT, values);
                }
            }
            room.setTransactionSuccessful();
        } finally {
            room.endTransaction();
        }

        for (String name : PREFS) {
            SharedPreferences.Editor ed = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    .edit().clear();
            JSONObject file = prefs.optJSONObject(name);
            if (file != null) {
                for (Iterator<String> it = file.keys(); it.hasNext(); ) {
                    String key = it.next();
                    put(ed, key, file.getJSONObject(key));
                }
            }
            ed.commit();
        }
    }

    private static void put(SharedPreferences.Editor ed, String key, JSONObject o) throws JSONException {
        switch (o.getString("t")) {
            case "b": ed.putBoolean(key, o.getBoolean("v")); break;
            case "i": ed.putInt(key, o.getInt("v")); break;
            case "l": ed.putLong(key, o.getLong("v")); break;
            case "f": ed.putFloat(key, (float) o.getDouble("v")); break;
            case "a":
                Set<String> set = new HashSet<>();
                JSONArray a = o.getJSONArray("v");
                for (int i = 0; i < a.length(); i++) set.add(a.getString(i));
                ed.putStringSet(key, set);
                break;
            default: ed.putString(key, o.getString("v"));
        }
    }
}
