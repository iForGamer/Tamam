package com.tamam.app.comms;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.tamam.app.util.IntentHelper;
import com.tamam.app.util.Permissions;

public final class CallHelper {

    private CallHelper() {
    }

    public static boolean call(Context context, String number) {
        String action = Permissions.isGranted(context, Manifest.permission.CALL_PHONE)
                ? Intent.ACTION_CALL : Intent.ACTION_DIAL;
        return IntentHelper.safeStart(context,
                new Intent(action, Uri.fromParts("tel", number, null)));
    }
}
