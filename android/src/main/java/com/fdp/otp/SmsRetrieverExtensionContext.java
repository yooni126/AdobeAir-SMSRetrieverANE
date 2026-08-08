package com.fdp.otp;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;

import com.adobe.fre.FREContext;
import com.adobe.fre.FREFunction;
import com.adobe.fre.FREObject;
import com.google.android.gms.auth.api.phone.SmsRetriever;
import com.google.android.gms.auth.api.phone.SmsRetrieverClient;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SmsRetrieverExtensionContext extends FREContext {
    private Context applicationContext;
    private BroadcastReceiver receiver;
    private boolean receiverRegistered;

    @Override
    public Map<String, FREFunction> getFunctions() {
        Map<String, FREFunction> functions = new HashMap<>();
        functions.put("start", new StartFunction());
        functions.put("stop", new StopFunction());
        functions.put("getPackageName", new GetPackageNameFunction());
        functions.put("getAppHashes", new GetAppHashesFunction());
        return functions;
    }

    @Override
    public void dispose() {
        stopReceiver(false);
        applicationContext = null;
    }

    private boolean startRetriever() {
        final Activity activity = getActivity();
        if (activity == null) {
            dispatchError("AIR activity is unavailable.");
            return false;
        }

        stopReceiver(false);
        applicationContext = activity.getApplicationContext();

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null ||
                        !SmsRetriever.SMS_RETRIEVED_ACTION.equals(intent.getAction())) {
                    return;
                }

                Bundle extras = intent.getExtras();
                if (extras == null) {
                    dispatchError("SMS Retriever broadcast has no extras.");
                    stopReceiver(false);
                    return;
                }

                Object statusObject = extras.get(SmsRetriever.EXTRA_STATUS);
                if (!(statusObject instanceof Status)) {
                    dispatchError("SMS Retriever broadcast has no valid status.");
                    stopReceiver(false);
                    return;
                }

                Status status = (Status) statusObject;
                int statusCode = status.getStatusCode();

                if (statusCode == CommonStatusCodes.SUCCESS) {
                    String message = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE);
                    dispatchStatusEventAsync(
                            SmsRetrieverEvents.MESSAGE,
                            message == null ? "" : message
                    );
                    stopReceiver(false);
                    return;
                }

                if (statusCode == CommonStatusCodes.TIMEOUT) {
                    dispatchStatusEventAsync(
                            SmsRetrieverEvents.TIMEOUT,
                            "SMS Retriever timed out after five minutes."
                    );
                    stopReceiver(false);
                    return;
                }

                dispatchError("SMS Retriever status code: " + statusCode);
                stopReceiver(false);
            }
        };

        try {
            IntentFilter filter = new IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION);

            // The broadcast is sent by Google Play services, so on Android 13+
            // the dynamic receiver must be exported. SEND_PERMISSION ensures that
            // only Google Play services can send this broadcast to the receiver.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                applicationContext.registerReceiver(
                        receiver,
                        filter,
                        SmsRetriever.SEND_PERMISSION,
                        null,
                        Context.RECEIVER_EXPORTED
                );
            } else {
                applicationContext.registerReceiver(
                        receiver,
                        filter,
                        SmsRetriever.SEND_PERMISSION,
                        null
                );
            }
            receiverRegistered = true;
        } catch (Exception error) {
            dispatchError("Unable to register SMS receiver: " + error.getMessage());
            stopReceiver(false);
            return false;
        }

        try {
            SmsRetrieverClient client = SmsRetriever.getClient(activity);
            client.startSmsRetriever()
                    .addOnSuccessListener(unused ->
                            dispatchStatusEventAsync(
                                    SmsRetrieverEvents.STARTED,
                                    "SMS Retriever started."
                            ))
                    .addOnFailureListener(error -> {
                        dispatchError("Unable to start SMS Retriever: " + error.getMessage());
                        stopReceiver(false);
                    });
            return true;
        } catch (Exception error) {
            dispatchError("Unable to create SMS Retriever client: " + error.getMessage());
            stopReceiver(false);
            return false;
        }
    }

    private void stopReceiver(boolean dispatchStopped) {
        if (applicationContext != null && receiverRegistered && receiver != null) {
            try {
                applicationContext.unregisterReceiver(receiver);
            } catch (IllegalArgumentException ignored) {
                // Receiver was already unregistered.
            }
        }

        receiverRegistered = false;
        receiver = null;

        if (dispatchStopped) {
            dispatchStatusEventAsync(
                    SmsRetrieverEvents.STOPPED,
                    "SMS Retriever stopped."
            );
        }
    }

    private void dispatchError(String message) {
        dispatchStatusEventAsync(
                SmsRetrieverEvents.ERROR,
                message == null ? "Unknown SMS Retriever error." : message
        );
    }

    private FREObject booleanResult(boolean value) {
        try {
            return FREObject.newObject(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private FREObject stringResult(String value) {
        try {
            return FREObject.newObject(value == null ? "" : value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private final class StartFunction implements FREFunction {
        @Override
        public FREObject call(FREContext context, FREObject[] args) {
            return booleanResult(startRetriever());
        }
    }

    private final class StopFunction implements FREFunction {
        @Override
        public FREObject call(FREContext context, FREObject[] args) {
            stopReceiver(true);
            return booleanResult(true);
        }
    }

    private final class GetPackageNameFunction implements FREFunction {
        @Override
        public FREObject call(FREContext context, FREObject[] args) {
            Activity activity = getActivity();
            return stringResult(activity == null ? "" : activity.getPackageName());
        }
    }

    private final class GetAppHashesFunction implements FREFunction {
        @Override
        public FREObject call(FREContext context, FREObject[] args) {
            Activity activity = getActivity();
            if (activity == null) {
                return stringResult("");
            }

            List<String> hashes = AppSignatureHelper.getAppSignatures(
                    activity.getApplicationContext()
            );
            return stringResult(android.text.TextUtils.join(",", hashes));
        }
    }
}
