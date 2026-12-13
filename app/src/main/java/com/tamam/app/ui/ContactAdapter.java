package com.tamam.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.text.BidiFormatter;
import androidx.core.text.TextDirectionHeuristicsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.tamam.app.R;
import com.tamam.app.data.model.Contact;

import java.util.ArrayList;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.Holder> {

    interface Listener {
        void onEdit(Contact contact);

        void onDelete(Contact contact);
    }

    static class Holder extends RecyclerView.ViewHolder {

        Holder(View view) {
            super(view);
        }
    }

    private final Listener listener;
    private List<Contact> contacts = new ArrayList<>();

    ContactAdapter(Listener listener) {
        this.listener = listener;
    }

    void setContacts(List<Contact> contacts) {
        this.contacts = contacts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Contact contact = contacts.get(position);
        View view = holder.itemView;
        Context context = view.getContext();
        ((TextView) view.findViewById(R.id.name_text)).setText(contact.getName());
        String phone = BidiFormatter.getInstance()
                .unicodeWrap(contact.getPhone(), TextDirectionHeuristicsCompat.LTR);
        ((TextView) view.findViewById(R.id.details_text)).setText(
                contact.getRelationship() == null ? phone
                        : contact.getRelationship() + "  •  " + phone);
        view.findViewById(R.id.primary_badge)
                .setVisibility(contact.isPrimary() ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.alerts_text)
                .setVisibility(contact.isReceivesAlerts() ? View.GONE : View.VISIBLE);
        View edit = view.findViewById(R.id.edit_button);
        edit.setContentDescription(
                context.getString(R.string.action_edit) + " " + contact.getName());
        edit.setOnClickListener(button -> listener.onEdit(contact));
        View delete = view.findViewById(R.id.delete_button);
        delete.setContentDescription(
                context.getString(R.string.action_delete) + " " + contact.getName());
        delete.setOnClickListener(button -> listener.onDelete(contact));
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }
}
