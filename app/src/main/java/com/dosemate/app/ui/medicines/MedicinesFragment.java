package com.dosemate.app.ui.medicines;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dosemate.app.R;
import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.util.Prefs;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

public class MedicinesFragment extends Fragment {

    private MedicineAdapter adapter;
    private View emptyView, searchBox;
    private TextView tvEmptyTitle, tvEmptyText;
    private RecyclerView recycler;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_medicines, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        recycler = view.findViewById(R.id.recycler);
        emptyView = view.findViewById(R.id.emptyView);
        searchBox = view.findViewById(R.id.tilSearch);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptyText = view.findViewById(R.id.tvEmptyText);
        TextInputEditText etSearch = view.findViewById(R.id.etSearch);
        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabAdd);

        adapter = new MedicineAdapter(m -> {
            Intent i = new Intent(requireContext(), AddEditMedicineActivity.class);
            i.putExtra(AddEditMedicineActivity.EXTRA_ID, m.id);
            startActivity(i);
        });
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 8) fab.shrink();
                else if (dy < -8) fab.extend();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                adapter.filter(s.toString());
                updateEmpty();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        fab.setOnClickListener(v -> startActivity(new Intent(requireContext(), AddEditMedicineActivity.class)));

        long userId = Prefs.getUserId(requireContext());
        AppDatabase.get(requireContext()).medicineDao().observeAll(userId)
                .observe(getViewLifecycleOwner(), list -> {
                    adapter.submit(list);
                    updateEmpty();
                });
    }

    private void updateEmpty() {
        boolean noMeds = !adapter.hasAny();
        boolean empty = adapter.isFilteredEmpty();
        searchBox.setVisibility(noMeds ? View.GONE : View.VISIBLE);
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (noMeds) {
            tvEmptyTitle.setText(R.string.empty_meds_title);
            tvEmptyText.setText(R.string.empty_meds_text);
        } else {
            tvEmptyTitle.setText(R.string.empty_search_title);
            tvEmptyText.setText(R.string.empty_search_text);
        }
    }
}
