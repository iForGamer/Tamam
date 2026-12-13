package com.tamam.app.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.tamam.app.R;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.Contact;
import com.tamam.app.ui.common.ConfirmDialogFragment;
import com.tamam.app.ui.common.EmptyState;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.AppExecutors;

public class ContactsFragment extends Fragment implements ContactAdapter.Listener, SetupStep {

    private static final String REQUEST_DELETE = "delete_contact";

    private ContactsViewModel viewModel;

    public ContactsFragment() {
        super(R.layout.fragment_contacts);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ContactsViewModel.class);
        view.findViewById(R.id.hint_text).setVisibility(
                requireActivity() instanceof SetupActivity ? View.VISIBLE : View.GONE);
        ContactAdapter adapter = new ContactAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setAdapter(adapter);
        View emptyState = view.findViewById(R.id.empty_state);
        EmptyState.bind(emptyState, R.drawable.ic_person, R.string.contacts_empty);
        View addButton = view.findViewById(R.id.add_button);
        addButton.setOnClickListener(button -> addContact());
        EmptyState.addAction(emptyState, R.string.contacts_add, this::addContact);
        viewModel.getContacts().observe(getViewLifecycleOwner(), contacts -> {
            adapter.setContacts(contacts);
            emptyState.setVisibility(contacts.isEmpty() ? View.VISIBLE : View.GONE);
            addButton.setVisibility(contacts.isEmpty() ? View.GONE : View.VISIBLE);
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Messages.show(view, message);
                viewModel.messageShown();
            }
        });
        getParentFragmentManager().setFragmentResultListener(REQUEST_DELETE,
                getViewLifecycleOwner(), (key, result) -> viewModel.delete(
                        result.getLong(ConfirmDialogFragment.RESULT_ITEM_ID)));
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    @Override
    public void onEdit(Contact contact) {
        startActivity(ContactEditActivity.intent(requireContext(), contact.getId()));
    }

    @Override
    public void onDelete(Contact contact) {
        ConfirmDialogFragment.show(getParentFragmentManager(), REQUEST_DELETE,
                getString(R.string.contact_delete_title, contact.getName()),
                getString(R.string.contact_delete_message), R.string.action_delete,
                contact.getId());
    }

    private void addContact() {
        startActivity(ContactEditActivity.intent(requireContext(), 0));
    }

    @Override
    public void onNext(Runnable proceed) {
        Context context = requireContext().getApplicationContext();
        AppExecutors.disk(() -> {
            boolean hasContact = new ContactDao(DbHelper.get(context)).count() > 0;
            AppExecutors.main(() -> {
                if (!isAdded()) {
                    return;
                }
                if (hasContact) {
                    proceed.run();
                } else {
                    Messages.show(requireView(), R.string.error_contact_required);
                }
            });
        });
    }
}
