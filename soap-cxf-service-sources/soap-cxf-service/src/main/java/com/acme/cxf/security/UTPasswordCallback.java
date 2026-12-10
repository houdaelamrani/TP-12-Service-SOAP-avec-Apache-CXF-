package com.acme.cxf.security;

import java.util.Map;
import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.UnsupportedCallbackException;
import org.apache.wss4j.common.ext.WSPasswordCallback;

public final class UTPasswordCallback implements CallbackHandler {
    private final Map<String, String> users;

    public UTPasswordCallback(Map<String, String> users) {
        this.users = Map.copyOf(users);
    }

    @Override
    public void handle(Callback[] callbacks) throws UnsupportedCallbackException {
        for (Callback callback : callbacks) {
            if (!(callback instanceof WSPasswordCallback passwordCallback)) {
                throw new UnsupportedCallbackException(callback);
            }
            if (passwordCallback.getIdentifier() != null) {
                passwordCallback.setPassword(users.get(passwordCallback.getIdentifier()));
            }
        }
    }
}
