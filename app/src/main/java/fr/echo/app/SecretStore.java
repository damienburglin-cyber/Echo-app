package fr.echo.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

/* 0.8: Damien's GlobalExam email and password, kept on this phone only (decision of 29/11, option 2).
   Encrypted with an AES-256-GCM key that lives in the Android Keystore: the key cannot be copied out of the
   phone, so the stored text is useless anywhere else (and app data is excluded from backups, see the manifest).
   Never sent to the Echo page: Echo can only ask the app to sign in, or to open the dialog. */
final class SecretStore {
    private static final String ALIAS = "echo_globalexam_signin";
    private static final String FILE = "echo_secure";

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null)).getSecretKey();
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build());
        return g.generateKey();
    }

    static boolean has(Context c) { return prefs(c).contains("ct"); }

    static void save(Context c, String email, String password) throws Exception {
        Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
        ci.init(Cipher.ENCRYPT_MODE, key());
        String plain = new JSONObject().put("e", email).put("p", password).toString();
        byte[] ct = ci.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        prefs(c).edit().putString("iv", Base64.encodeToString(ci.getIV(), Base64.NO_WRAP)).putString("ct", Base64.encodeToString(ct, Base64.NO_WRAP)).apply();
    }

    /* { email, password }, or null when nothing is saved or the text can't be read any more. */
    static String[] load(Context c) {
        try {
            String iv = prefs(c).getString("iv", null), ct = prefs(c).getString("ct", null);
            if (iv == null || ct == null) return null;
            Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            JSONObject o = new JSONObject(new String(ci.doFinal(Base64.decode(ct, Base64.NO_WRAP)), StandardCharsets.UTF_8));
            return new String[] { o.optString("e"), o.optString("p") };
        } catch (Exception e) {
            return null;
        }
    }

    static String email(Context c) { String[] x = load(c); return x == null ? "" : x[0]; }

    static void clear(Context c) {
        prefs(c).edit().clear().apply();
        try { KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null); ks.deleteEntry(ALIAS); } catch (Exception ignored) { }
    }
}
