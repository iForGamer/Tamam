package com.tamam.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.tamam.app.R;
import com.tamam.app.history.HistoryFilter;
import com.tamam.app.history.HistoryReport;
import com.tamam.app.ui.common.EmptyState;

public class HistoryHeaderAdapter extends RecyclerView.Adapter<HistoryHeaderAdapter.Holder> {

    interface Listener {
        void onFilter(HistoryFilter filter);

        void onShare();
    }

    static class Holder extends RecyclerView.ViewHolder {

        Holder(View view) {
            super(view);
        }
    }

    private static final int[] CHIPS = {R.id.filter_week, R.id.filter_seven,
            R.id.filter_thirty, R.id.filter_custom};

    private final Listener listener;
    private HistoryViewModel.Result result;
    private HistoryFilter filter = HistoryFilter.THIS_WEEK;

    HistoryHeaderAdapter(Listener listener) {
        this.listener = listener;
    }

    void show(HistoryViewModel.Result result, HistoryFilter filter) {
        this.result = result;
        this.filter = filter;
        notifyItemChanged(0);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history_header, parent, false);
        EmptyState.bind(view.findViewById(R.id.empty_state), R.drawable.ic_history,
                R.string.history_empty_title, R.string.history_empty_text);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        View view = holder.itemView;
        for (int i = 0; i < CHIPS.length; i++) {
            HistoryFilter value = HistoryFilter.values()[i];
            Chip chip = view.findViewById(CHIPS[i]);
            chip.setSaveEnabled(false);
            chip.setChecked(value == filter);
            chip.setOnClickListener(pressed -> listener.onFilter(value));
        }
        view.findViewById(R.id.share_button).setOnClickListener(button -> listener.onShare());
        view.findViewById(R.id.share_button).setEnabled(
                result != null && !result.report.getDays().isEmpty());
        if (result == null) {
            view.findViewById(R.id.empty_state).setVisibility(View.GONE);
            return;
        }
        HistoryReport report = result.report;
        HistoryTexts texts = new HistoryTexts(view.getContext());
        ((TextView) view.findViewById(R.id.range_text)).setText(texts.range(report));
        ((TextView) view.findViewById(R.id.checkins_text)).setText(texts.checkins(report));
        ((TextView) view.findViewById(R.id.medicines_text)).setText(texts.medicines(report));
        ((TextView) view.findViewById(R.id.alerts_text)).setText(texts.alerts(report));
        view.findViewById(R.id.empty_state)
                .setVisibility(report.getDays().isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getItemCount() {
        return 1;
    }
}
