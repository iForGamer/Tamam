package com.tamam.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.tamam.app.R;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.Holder> {

    interface Listener {
        void onEdit(Medicine medicine);

        void onDelete(Medicine medicine);

        void onTaken(DoseLog dose);
    }

    static class Holder extends RecyclerView.ViewHolder {

        Holder(View view) {
            super(view);
        }
    }

    private final Listener listener;
    private List<MedicinesViewModel.Row> rows = new ArrayList<>();

    MedicineAdapter(Listener listener) {
        this.listener = listener;
    }

    void setRows(List<MedicinesViewModel.Row> rows) {
        this.rows = rows;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medicine, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        MedicinesViewModel.Row row = rows.get(position);
        Medicine medicine = row.medicine;
        View view = holder.itemView;
        Context context = view.getContext();
        ((TextView) view.findViewById(R.id.name_text)).setText(medicine.getName());
        TextView dosage = view.findViewById(R.id.dosage_text);
        dosage.setText(medicine.getDosage());
        dosage.setVisibility(medicine.getDosage() == null ? View.GONE : View.VISIBLE);
        showTimes(view.findViewById(R.id.times_group), medicine);
        ((TextView) view.findViewById(R.id.next_text)).setText(row.nextAt == -1
                ? context.getString(R.string.medicine_no_next)
                : context.getString(R.string.medicine_next, nextLabel(context, row.nextAt)));
        // A dose that is waiting can be marked as taken here, not only from the notification.
        DoseLog dose = row.openDose;
        TextView due = view.findViewById(R.id.due_text);
        View taken = view.findViewById(R.id.taken_button);
        due.setVisibility(dose == null ? View.GONE : View.VISIBLE);
        taken.setVisibility(dose == null ? View.GONE : View.VISIBLE);
        if (dose != null) {
            due.setText(context.getString(R.string.medicine_due,
                    DateUtils.displayTime(dose.getScheduledAt())));
            taken.setContentDescription(
                    context.getString(R.string.medicine_mark_taken) + " " + medicine.getName());
            taken.setOnClickListener(button -> listener.onTaken(dose));
        }
        View edit = view.findViewById(R.id.edit_button);
        edit.setContentDescription(
                context.getString(R.string.action_edit) + " " + medicine.getName());
        edit.setOnClickListener(button -> listener.onEdit(medicine));
        View delete = view.findViewById(R.id.delete_button);
        delete.setContentDescription(
                context.getString(R.string.action_delete) + " " + medicine.getName());
        delete.setOnClickListener(button -> listener.onDelete(medicine));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    private void showTimes(ViewGroup group, Medicine medicine) {
        group.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(group.getContext());
        for (MedicineSchedule schedule : medicine.getSchedules()) {
            TextView chip = (TextView) inflater.inflate(R.layout.item_time_label, group, false);
            chip.setText(DateUtils.displayTime(schedule.getTimeOfDay()));
            group.addView(chip);
        }
    }

    private String nextLabel(Context context, long time) {
        if (DateUtils.dayOf(time).equals(DateUtils.today())) {
            return DateUtils.displayTime(time);
        }
        return DateUtils.displayDateTime(time,
                context.getResources().getConfiguration().getLocales().get(0));
    }
}
