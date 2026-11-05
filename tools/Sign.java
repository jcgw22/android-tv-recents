// SPDX-License-Identifier: GPL-3.0-or-later
import com.android.apksig.ApkSigner;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Collections;

/** Usage: Sign keystore.p12 in.apk out.apk, with the password in SIGNING_PASSWORD. */
public class Sign {
    public static void main(String[] args) throws Exception {
        char[] password = System.getenv("SIGNING_PASSWORD").toCharArray();
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = new FileInputStream(args[0])) {
            store.load(in, password);
        }
        PrivateKey key = (PrivateKey) store.getKey("tvrecents", password);
        X509Certificate cert = (X509Certificate) store.getCertificate("tvrecents");
        ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder(
                "tvrecents", key, Collections.singletonList(cert)).build();
        new ApkSigner.Builder(Collections.singletonList(signer))
                .setInputApk(new File(args[1]))
                .setOutputApk(new File(args[2]))
                .setMinSdkVersion(24)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .build()
                .sign();
    }
}
