package com.tamam.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.tamam.app.R;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.history.HistoryDay;
import com.tamam.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class HistoryDayAdapter extends RecyclerView.Adapter<HistoryDayAdapter.Holder> {

    static class Holder extends RecyclerView.ViewHolder {

        Holder(View view) {
            super(view);
        }
    }

    private List<HistoryDay> days = new ArrayList<>();

    void setDays(List<HistoryDay> days) {
        this.days = days;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history_day, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        HistoryDay day = days.get(position);
        View view = holder.itemView;
        Context context = view.getContext();
        ((TextView) view.findViewById(R.id.date_text))
                .setText(new HistoryTexts(context).day(day.getDay()));
        bindStatus(view.findViewById(R.id.status_chip), day.getCheckin());
        ViewGroup lines = view.findViewById(R.id.lines);
        lines.removeAllViews();
        for (DoseLog dose : day.getDoses()) {
            addLine(lines, context.getString(R.string.history_dose_line,
                            DateUtils.displayTime(dose.getScheduledAt()), dose.getMedicineName(),
                            context.getString(HistoryTexts.doseStatus(dose.getStatus()))),
                    doseIcon(dose.getStatus()));
        }
        for (AlertLog alert : day.getAlerts()) {
            addLine(lines, context.getString(R.string.history_alert_line,
                            DateUtils.displayTime(alert.getCreatedAt()),
                            context.getString(HistoryTexts.alertType(alert.getType())),
                            context.getString(HistoryTexts.alertOutcome(alert.getOutcome()))),
                    R.drawable.ic_warning);
        }
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    private void bindStatus(TextView chip, Checkin checkin) {
        Context context = chip.getContext();
        String text = context.getString(R.string.status_none);
        int color = R.color.secondary;
        int icon = R.drawable.ic_clock;
        if (checkin != null && checkin.getStatus() == CheckinStatus.CHECKED_IN) {
            boolean late = checkin.isLate();
            text = context.getString(late ? R.string.status_late : R.string.status_checked_in,
                    DateUtils.displayTime(checkin.getCheckedInAt()));
            color = late ? R.color.warning : R.color.success;
            icon = late ? R.drawable.ic_warning : R.drawable.ic_check;
        } else if (checkin != null && checkin.getStatus() == CheckinStatus.MISSED) {
            text = context.getString(R.string.status_missed);
            color = R.color.danger;
            icon = R.drawable.ic_error;
        } else if (checkin != null) {
            text = context.getString(R.string.status_pending);
        }
        chip.setText(text);
        chip.setBackgroundTintList(colors(context, color));
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(chip,
                colors(context, R.color.on_primary));
    }

    private void addLine(ViewGroup lines, String text, @DrawableRes int icon) {
        TextView line = (TextView) LayoutInflater.from(lines.getContext())
                .inflate(R.layout.item_history_line, lines, false);
        line.setText(text);
        line.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        lines.addView(line);
    }

    @DrawableRes
    private int doseIcon(DoseStatus status) {
        if (status == DoseStatus.TAKEN) {
            return R.drawable.ic_check;
        }
        if (status == DoseStatus.MISSED) {
            return R.drawable.ic_error;
        }
        return R.drawable.ic_clock;
    }

    private ColorStateList colors(Context context, @ColorRes int color) {
        return ColorStateList.valueOf(ContextCompat.getColor(context, color));
    }
}
