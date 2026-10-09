package com.meltir.jym.ui.exercises;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.meltir.jym.R;
import com.meltir.jym.data.entity.Exercise;

import java.util.ArrayList;
import java.util.List;

/**
 * Адаптер списка упражнений.
 * - Тап по названию → редактирование (или восстановление, если упражнение в архиве).
 * - Кнопка 🗑 (красная) → удаление/архивация.
 * - Иконок типов нет, тип показывается текстом под названием.
 */
public class ExercisesAdapter extends RecyclerView.Adapter<ExercisesAdapter.VH> {

    public interface Listener {
        void onEdit(Exercise exercise);
        void onDelete(Exercise exercise);
    }

    private List<Exercise> items = new ArrayList<>();
    private final Listener listener;

    public ExercisesAdapter(Listener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<Exercise> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_exercise, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Название типа для отображения. */
    public static String getTypeName(int type) {
        return switch (type) {
            case 1 -> "Масса + повторения + подходы";
            case 2 -> "Повторения + подходы";
            case 3 -> "Время + подходы";
            case 4 -> "Расстояние + время + нагрузка";
            default -> "";
        };
    }

    class VH extends RecyclerView.ViewHolder {
        android.widget.ImageView icon;
        TextView name, type;
        MaterialButton delete;

        VH(View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.icon);
            name = itemView.findViewById(R.id.text_name);
            type = itemView.findViewById(R.id.text_type);
            delete = itemView.findViewById(R.id.button_delete);
        }

        void bind(Exercise e) {
            // Название с пометкой для архивных.
            name.setText(e.archived ? e.name + " (архив)" : e.name);
            type.setText(getTypeName(e.type));

            // Иконка по типу.
            icon.setImageResource(iconForType(e.type));

            // Архивные — полупрозрачные.
            itemView.setAlpha(e.archived ? 0.55f : 1f);

            // Клик по НАЗВАНИЮ → редактирование/восстановление.
            name.setOnClickListener(v -> listener.onEdit(e));

            // Кнопка удаления.
            delete.setOnClickListener(v -> listener.onDelete(e));
        }
    }

    /**
     * Возвращает ID иконки для типа упражнения.
     * Иконки лежат в res/drawable/.
     */
    public static int iconForType(int type) {
        return switch (type) {
            case 1 -> R.drawable.ic_do_heavy;   // вес + повторы
            case 2 -> R.drawable.ic_do_body;    // без веса
            case 3 -> R.drawable.ic_do_time;    // время
            case 4 -> R.drawable.ic_do_length;  // расстояние
            default -> R.drawable.ic_do_heavy;
        };
    }
}