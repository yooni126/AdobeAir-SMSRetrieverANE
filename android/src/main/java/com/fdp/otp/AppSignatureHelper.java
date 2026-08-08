package com.fdp.otp;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class AppSignatureHelper {
    private static final String HASH_TYPE = "SHA-256";
    private static final int NUM_HASHED_BYTES = 9;
    private static final int NUM_BASE64_CHAR = 11;

    private AppSignatureHelper() {
    }

    static List<String> getAppSignatures(Context context) {
        if (context == null) {
            return Collections.emptyList();
        }

        String packageName = context.getPackageName();

        try {
            Signature[] signatures = getSignatures(context, packageName);
            if (signatures == null || signatures.length == 0) {
                return Collections.emptyList();
            }

            List<String> hashes = new ArrayList<>();
            for (Signature signature : signatures) {
                String hash = hash(packageName, signature.toCharsString());
                if (hash != null && !hashes.contains(hash)) {
                    hashes.add(hash);
                }
            }
            return hashes;
        } catch (PackageManager.NameNotFoundException ignored) {
            return Collections.emptyList();
        }
    }

    @SuppressWarnings("deprecation")
    private static Signature[] getSignatures(Context context, String packageName)
            throws PackageManager.NameNotFoundException {
        PackageManager packageManager = context.getPackageManager();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageInfo packageInfo = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
            );

            if (packageInfo.signingInfo == null) {
                return new Signature[0];
            }

            if (packageInfo.signingInfo.hasMultipleSigners()) {
                return packageInfo.signingInfo.getApkContentsSigners();
            }

            return packageInfo.signingInfo.getSigningCertificateHistory();
        }

        PackageInfo packageInfo = packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_SIGNATURES
        );
        return packageInfo.signatures;
    }

    private static String hash(String packageName, String signature) {
        String appInfo = packageName + " " + signature;

        try {
            MessageDigest messageDigest = MessageDigest.getInstance(HASH_TYPE);
            byte[] digest = messageDigest.digest(
                    appInfo.getBytes(StandardCharsets.UTF_8)
            );
            byte[] truncatedHash = Arrays.copyOfRange(
                    digest,
                    0,
                    NUM_HASHED_BYTES
            );
            String base64Hash = Base64.encodeToString(
                    truncatedHash,
                    Base64.NO_PADDING | Base64.NO_WRAP
            );
            return base64Hash.substring(0, NUM_BASE64_CHAR);
        } catch (NoSuchAlgorithmException | IndexOutOfBoundsException ignored) {
            return null;
        }
    }
}
