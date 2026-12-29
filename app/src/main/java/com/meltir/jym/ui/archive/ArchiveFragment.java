package com.meltir.jym.ui.archive;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.meltir.jym.MainActivity;
import com.meltir.jym.R;
import com.meltir.jym.util.Backup;

/** Экран «Архив»: экспорт и импорт всех данных. */
public class ArchiveFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_archive, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        view.findViewById(R.id.button_export).setOnClickListener(v -> activity.exportArchive());
        view.findViewById(R.id.button_import).setOnClickListener(v -> activity.importArchive());

        View undo = view.findViewById(R.id.button_undo_import);
        if (Backup.safetyCopy(activity).exists()) {
            undo.setVisibility(View.VISIBLE);
            undo.setOnClickListener(v ->
                    activity.confirmImport(Uri.fromFile(Backup.safetyCopy(activity))));
        }
        return view;
    }
}
