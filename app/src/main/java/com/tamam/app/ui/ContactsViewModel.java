package com.tamam.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.R;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.Contact;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.Prefs;

import java.util.List;

public class ContactsViewModel extends AndroidViewModel {

    private final MutableLiveData<List<Contact>> contacts = new MutableLiveData<>();
    private final MutableLiveData<Integer> message = new MutableLiveData<>();

    public ContactsViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<List<Contact>> getContacts() {
        return contacts;
    }

    LiveData<Integer> getMessage() {
        return message;
    }

    void messageShown() {
        message.setValue(null);
    }

    void load() {
        AppExecutors.disk(() -> contacts.postValue(dao().getAll()));
    }

    void delete(long contactId) {
        AppExecutors.disk(() -> {
            if (new Prefs(getApplication()).isOnboardingDone() && dao().count() == 1) {
                message.postValue(R.string.error_last_contact);
            } else {
                dao().delete(contactId);
            }
            contacts.postValue(dao().getAll());
        });
    }

    private ContactDao dao() {
        return new ContactDao(DbHelper.get(getApplication()));
    }
}
