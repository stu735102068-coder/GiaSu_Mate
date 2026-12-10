package com.example.giasumate.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.giasumate.R;

public class PlaceholderFragment extends Fragment {

    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_DESCRIPTION = "arg_description";
    private static final String ARG_ICON_RES = "arg_icon_res";

    public static PlaceholderFragment newInstance(String title, String description, int iconResId) {
        PlaceholderFragment fragment = new PlaceholderFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putString(ARG_DESCRIPTION, description);
        args.putInt(ARG_ICON_RES, iconResId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_placeholder, container, false);

        TextView tvTitle = view.findViewById(R.id.tvPlaceholderTitle);
        TextView tvDescription = view.findViewById(R.id.tvPlaceholderDescription);
        ImageView imgIcon = view.findViewById(R.id.imgPlaceholderIcon);

        if (getArguments() != null) {
            String title = getArguments().getString(ARG_TITLE, "Tính năng");
            String description = getArguments().getString(ARG_DESCRIPTION, "Đang được phát triển.");
            int iconRes = getArguments().getInt(ARG_ICON_RES, R.drawable.ic_nav_student);

            tvTitle.setText(title);
            tvDescription.setText(description);
            imgIcon.setImageResource(iconRes);
        }

        return view;
    }
}