package local.tts;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;
import java.io.IOException;
import java.security.Provider;
import java.security.Security;
import javax.net.ssl.SSLContext;

/** Narrow adapter for MicroG's TLS provider. Does not change TLS trust policy. */
public final class MicrogTls {
    private static final String TAG = "TtsMicrogTls";
    private static final String PROVIDER = "GmsCore_OpenSSL";
    // Morphe MicroG 8 or newer first, then MicroG-RE 7. Both can be installed side by side.
    private static final String[] PACKAGES = {"app.morphe.android.gms", "app.revanced.android.gms"};
    // SHA-256 of MorpheApp's signing certificate. The provider's code runs inside this app, so load it
    // only from a MicroG they signed. Android asks for the same certificate on every MicroG update.
    private static final String SIGNER =
            "0b6c9515afb195fac59601696ba0a7907a0b217ccf720b43148427ccf64343e7";
    private static boolean ready;

    public static synchronized void install(Context caller) throws IOException {
        if (ready && Security.getProvider(PROVIDER) != null) return;
        Throwable failure = new IOException("No MicroG signed by MorpheApp is installed");
        for (String name : PACKAGES) {
            try {
                if (!signedByMorpheApp(caller.getPackageManager(), name)) continue;
                load(caller, name);
                ready = true;
                Log.i(TAG, "MicroG Conscrypt ready from " + name
                        + "; platform trust and hostname checks retained");
                return;
            } catch (Exception | LinkageError e) {
                Log.w(TAG, "TLS provider of " + name + " failed", e);
                failure = e;
                // A half-installed provider would keep the next MicroG from installing its own.
                Security.removeProvider(PROVIDER);
            }
        }
        Log.e(TAG, "SSL provider initialization failed", failure);
        throw new IOException("MicroG SSL provider unavailable", failure);
    }

    private static boolean signedByMorpheApp(PackageManager packages, String name) {
        byte[] signer = new byte[SIGNER.length() / 2];
        for (int i = 0; i < signer.length; i++) {
            signer[i] = (byte) Integer.parseInt(SIGNER.substring(2 * i, 2 * i + 2), 16);
        }
        // Also false when the package is not installed.
        return packages.hasSigningCertificate(name, signer, PackageManager.CERT_INPUT_SHA256);
    }

    private static void load(Context caller, String name) throws Exception {
        Context remote = caller.createPackageContext(name,
                Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY);
        remote.getClassLoader()
                .loadClass("com.google.android.gms.providerinstaller.ProviderInstallerImpl")
                .getMethod("insertProvider", Context.class).invoke(null, remote);
        Provider provider = Security.getProvider(PROVIDER);
        // microG catches initialization errors internally: a normal return is insufficient.
        if (provider == null || !provider.getClass().getName()
                .startsWith("com.google.android.gms.org.conscrypt.")) {
            throw new IOException("MicroG Conscrypt provider was not installed");
        }
        if (!PROVIDER.equals(SSLContext.getDefault().getProvider().getName())) {
            throw new IOException("Default TLS context did not select MicroG Conscrypt");
        }
    }
}
