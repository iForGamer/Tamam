package com.tamam.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.tamam.app.R;
import com.tamam.app.history.HistoryFilter;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.IntentHelper;

public class HistoryFragment extends Fragment implements HistoryHeaderAdapter.Listener {

    private static final String KEY_FILTER = "filter";
    private static final String KEY_FROM = "from";
    private static final String KEY_TO = "to";
    private static final String TAG_RANGE = "range_picker";

    private HistoryViewModel viewModel;
    private HistoryHeaderAdapter header;

    public HistoryFragment() {
        super(R.layout.fragment_history);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        if (savedInstanceState != null && viewModel.getResult().getValue() == null) {
            viewModel.select(
                    HistoryFilter.values()[savedInstanceState.getInt(KEY_FILTER)],
                    savedInstanceState.getString(KEY_FROM),
                    savedInstanceState.getString(KEY_TO));
        }
        header = new HistoryHeaderAdapter(this);
        HistoryDayAdapter days = new HistoryDayAdapter();
        RecyclerView list = view.findViewById(R.id.list);
        list.setItemAnimator(null);
        list.setAdapter(new ConcatAdapter(header, days));
        viewModel.getResult().observe(getViewLifecycleOwner(), result -> {
            header.show(result, viewModel.getFilter());
            days.setDays(result.report.getDays());
        });
        Object picker = getChildFragmentManager().findFragmentByTag(TAG_RANGE);
        if (picker instanceof MaterialDatePicker) {
            connect(rangePicker(picker));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (viewModel != null) {
            outState.putInt(KEY_FILTER, viewModel.getFilter().ordinal());
            outState.putString(KEY_FROM, viewModel.getCustomFrom());
            outState.putString(KEY_TO, viewModel.getCustomTo());
        }
    }

    @Override
    public void onFilter(HistoryFilter filter) {
        if (filter != HistoryFilter.CUSTOM) {
            viewModel.select(filter, null, null);
            return;
        }
        header.show(viewModel.getResult().getValue(), viewModel.getFilter());
        MaterialDatePicker<Pair<Long, Long>> picker =
                MaterialDatePicker.Builder.dateRangePicker().build();
        connect(picker);
        picker.show(getChildFragmentManager(), TAG_RANGE);
    }

    @Override
    public void onShare() {
        HistoryViewModel.Result result = viewModel.getResult().getValue();
        if (result == null) {
            return;
        }
        String text = new HistoryTexts(requireContext())
                .summary(result.report, result.seniorName);
        IntentHelper.safeStart(requireActivity(), new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text));
    }

    @SuppressWarnings("unchecked")
    private MaterialDatePicker<Pair<Long, Long>> rangePicker(Object picker) {
        return (MaterialDatePicker<Pair<Long, Long>>) picker;
    }

    private void connect(MaterialDatePicker<Pair<Long, Long>> picker) {
        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection.first != null && selection.second != null) {
                viewModel.select(HistoryFilter.CUSTOM,
                        DateUtils.fromUtcDate(selection.first),
                        DateUtils.fromUtcDate(selection.second));
            }
        });
    }
}
