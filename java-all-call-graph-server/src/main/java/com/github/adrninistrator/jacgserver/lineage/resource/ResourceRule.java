package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

/**
 * Exact owner and method, optionally exact full signature. Argument positions are 1-based.
 */
public final class ResourceRule {
    public final String id, owner, method, signature, operation;
    public final ResourceType type;
    public final Integer resourceArg;

    public ResourceRule(String id, ResourceType type, String owner, String method, String signature, String operation, Integer resourceArg) {
        this.id = required(id);
        this.type = Objects.requireNonNull(type);
        this.owner = required(owner);
        this.method = required(method);
        this.operation = required(operation);
        if (owner.contains("*") || method.contains("*") || owner.contains(":") || method.contains("("))
            throw new IllegalArgumentException("Exact owner/method required");
        if (signature != null && (!signature.startsWith(owner + ":" + method + "(") || !signature.endsWith(")")))
            throw new IllegalArgumentException("Signature mismatch");
        if (resourceArg != null && resourceArg < 1)
            throw new IllegalArgumentException("Argument position must be positive");
        this.signature = signature;
        this.resourceArg = resourceArg;
    }

    static String required(String s) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Blank value");
        return s.trim();
    }

    public boolean matches(ResourceCall call) {
        String s = call.calleeMethod;
        return signature == null ? s.startsWith(owner + ":" + method + "(") : signature.equals(s);
    }
}
