package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.owpengram.OwpengramServer;
import org.telegram.owpengram.OwpengramServers;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class AuthTokensHelper {
    private static final String SCOPED_FILE = "ruigram_server_tokens";
    private static final int LIMIT = 20;

    // Legacy tokens have no trustworthy origin. Only use tokens stored for this
    // exact endpoint and pinned public key, even if an account slot is reused.
    public static String scope(int account) {
        OwpengramServer server = OwpengramServers.getServerForAccount(account);
        if (server == null || server.isTelegram || server.host == null ||
                server.rsaPublicKey == null || server.rsaPublicKey.trim().isEmpty()) {
            return null;
        }
        String endpoint = server.host.trim().toLowerCase(java.util.Locale.US) + ":" + server.port;
        String identity = endpoint + "\n" + server.rsaPublicKey.trim().replace("\r", "");
        return Utilities.bytesToHex(Utilities.computeSHA256(identity.getBytes(StandardCharsets.UTF_8))) + "_";
    }

    private static SharedPreferences preferences() {
        return ApplicationLoader.applicationContext.getSharedPreferences(SCOPED_FILE, Context.MODE_PRIVATE);
    }


    public static ArrayList<TLRPC.TL_auth_loggedOut> getSavedLogOutTokens(String scope) {
        if (scope == null) return null;
        SharedPreferences preferences = preferences();
        int count = Math.min(LIMIT, preferences.getInt(scope + "logout_count", 0));

        if (count == 0) {
            return null;
        }

        ArrayList<TLRPC.TL_auth_loggedOut> tokens = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String value = preferences.getString(scope + "log_out_token_" + i, "");
            try {
                SerializedData serializedData = new SerializedData(Utilities.hexToBytes(value));
                TLRPC.TL_auth_loggedOut token = TLRPC.TL_auth_loggedOut.TLdeserialize(serializedData, serializedData.readInt32(true), true);
                if (token != null && token.future_auth_token != null) tokens.add(token);
            } catch (RuntimeException ignored) {
                // A damaged optional re-login receipt must not block code login.
            }
        }

        return tokens;
    }

    private static void saveLogOutTokens(String scope, ArrayList<TLRPC.TL_auth_loggedOut> tokens) {
        if (scope == null) return;
        SharedPreferences preferences = preferences();
        ArrayList<TLRPC.TL_auth_loggedOut> activeTokens = new ArrayList<>();
        SharedPreferences.Editor editor = preferences.edit();
        for (int i = tokens.size(); i < LIMIT; i++) {
            editor.remove(scope + "log_out_token_" + i);
        }
        for (int i = 0; i < Math.min(LIMIT, tokens.size()); i++) {
            activeTokens.add(tokens.get(i));
        }
        editor.putInt(scope + "logout_count", activeTokens.size());
        if (!activeTokens.isEmpty()) {
            for (int i = 0; i < activeTokens.size(); i++) {
                SerializedData data = new SerializedData(activeTokens.get(i).getObjectSize());
                activeTokens.get(i).serializeToStream(data);
                editor.putString(scope + "log_out_token_" + i, Utilities.bytesToHex(data.toByteArray()));
            }
        }
        editor.apply();
    }

    public static ArrayList<TLRPC.TL_auth_authorization> getSavedLogInTokens(String scope) {
        if (scope == null) return null;
        SharedPreferences preferences = preferences();
        int count = Math.min(LIMIT, preferences.getInt(scope + "login_count", 0));

        if (count == 0) {
            return null;
        }

        ArrayList<TLRPC.TL_auth_authorization> tokens = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String value = preferences.getString(scope + "log_in_token_" + i, "");
            try {
                SerializedData serializedData = new SerializedData(Utilities.hexToBytes(value));
                TLRPC.auth_Authorization token = TLRPC.auth_Authorization.TLdeserialize(serializedData, serializedData.readInt32(true), true);
                if (token instanceof TLRPC.TL_auth_authorization) {
                    tokens.add((TLRPC.TL_auth_authorization) token);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        return tokens;
    }

    public static synchronized void saveLogInToken(String scope, TLRPC.TL_auth_authorization token) {
        if (scope == null || token == null || token.future_auth_token == null) return;
        ArrayList<TLRPC.TL_auth_authorization> tokens = getSavedLogInTokens(scope);
        if (tokens == null) {
            tokens = new ArrayList<>();
        }
        tokens.add(0, token);
        saveLogInTokens(scope, tokens);
    }

    private static void saveLogInTokens(String scope, ArrayList<TLRPC.TL_auth_authorization> tokens) {
        if (scope == null) return;
        SharedPreferences preferences = preferences();
        ArrayList<TLRPC.TL_auth_authorization> activeTokens = new ArrayList<>();
        SharedPreferences.Editor editor = preferences.edit();
        for (int i = tokens.size(); i < LIMIT; i++) {
            editor.remove(scope + "log_in_token_" + i);
        }
        for (int i = 0; i < Math.min(LIMIT, tokens.size()); i++) {
            activeTokens.add(tokens.get(i));
        }
        editor.putInt(scope + "login_count", activeTokens.size());
        if (!activeTokens.isEmpty()) {
            for (int i = 0; i < activeTokens.size(); i++) {
                SerializedData data = new SerializedData(activeTokens.get(i).getObjectSize());
                activeTokens.get(i).serializeToStream(data);
                editor.putString(scope + "log_in_token_" + i, Utilities.bytesToHex(data.toByteArray()));
            }
        }
        editor.apply();
    }

    public static synchronized void addLogOutToken(String scope, TLRPC.TL_auth_loggedOut response) {
        if (scope == null || response == null || response.future_auth_token == null) return;
        ArrayList<TLRPC.TL_auth_loggedOut> tokens = getSavedLogOutTokens(scope);
        if (tokens == null) tokens = new ArrayList<>();
        tokens.add(0, response);
        saveLogOutTokens(scope, tokens);
    }

    public static synchronized void clearLogInTokens() {
        preferences().edit().clear().apply();
        ApplicationLoader.applicationContext.getSharedPreferences("saved_tokens_login", Context.MODE_PRIVATE).edit().clear().apply();
        ApplicationLoader.applicationContext.getSharedPreferences("saved_tokens", Context.MODE_PRIVATE).edit().clear().apply();
    }
}
