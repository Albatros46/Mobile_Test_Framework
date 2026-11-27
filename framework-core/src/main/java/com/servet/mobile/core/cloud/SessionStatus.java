package com.servet.mobile.core.cloud;

import java.util.LinkedHashMap;
import java.util.Map;

import com.servet.mobile.core.security.Secrets;

import tools.jackson.databind.json.JsonMapper;

/** Dashboard oturumunu passed veya failed işaretleyen browserstack_executor betiğini üretir. */
public final class SessionStatus {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int MAX_REASON = 250;

    private SessionStatus() {
    }

    /** Neden serializer'da JSON-escape edilir, kısaltılır ve verilen gizlerden arındırılır. */
    public static String script(boolean passed, String reason, String... secrets) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("status", passed ? "passed" : "failed");
        arguments.put("reason", clean(reason, secrets));
        Map<String, Object> command = new LinkedHashMap<>();
        command.put("action", "setSessionStatus");
        command.put("arguments", arguments);
        return "browserstack_executor: " + JSON.writeValueAsString(command);
    }

    static String clean(String reason, String... secrets) {
        String text = Secrets.redact(reason, secrets);
        return text.length() > MAX_REASON ? text.substring(0, MAX_REASON) : text;
    }
}
