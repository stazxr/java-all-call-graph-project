package com.github.adrninistrator.jacgserver.lineage.resource;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression coverage for the two resource-rule matching modes:
 * - signature configured: exact FULL_SIGNATURE matching;
 * - signature omitted: CLASS_METHOD matching across overloads.
 */
class ResourceRuleOverloadMatchingTest {

    private static final String OWNER = "demo.tdmq.TdmqClient";
    private static final String SEND_ONE_ARG = OWNER + ":send(java.lang.String)";
    private static final String SEND_TWO_ARGS = OWNER + ":send(java.lang.String,java.lang.Object)";

    private ResourceCall call(String callee, int callId) {
        return new ResourceCall(ResourceCall.Direction.DOWNSTREAM,
                "demo.service.OrderService:publish()", callee, callId, 10,
                Collections.singletonList(callId));
    }

    @Test
    void fullSignatureMatchesOnlyTheConfiguredOverload() {
        ResourceRule rule = new ResourceRule("tdmq-send-one", ResourceType.TDMQ,
                OWNER, "send", SEND_ONE_ARG, "SEND", 1);

        assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));
        assertFalse(rule.matches(call(SEND_TWO_ARGS, 2)),
                "FULL_SIGNATURE must not match another overload");
        assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),
                "FULL_SIGNATURE must not match the same method on another class");
    }

    @Test
    void classMethodMatchesEveryOverloadOnTheConfiguredClass() {
        ResourceRule rule = new ResourceRule("tdmq-send-all", ResourceType.TDMQ,
                OWNER, "send", null, "SEND", 1);

        assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));
        assertTrue(rule.matches(call(SEND_TWO_ARGS, 2)),
                "CLASS_METHOD must cover all overloads with the same owner and method");
        assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),
                "CLASS_METHOD must still require an exact owner");
        assertFalse(rule.matches(call(OWNER + ":sendAsync(java.lang.String)", 4)),
                "CLASS_METHOD must still require an exact method name");
    }

    @Test
    void fullSignatureDoesNotMatchWhenParameterTypesDiffer() {
        ResourceRule rule = new ResourceRule("tdmq-send-one", ResourceType.TDMQ,
                OWNER, "send", SEND_ONE_ARG, "SEND", 1);

        assertFalse(rule.matches(call(OWNER + ":send(java.lang.Object)", 1)));
        assertFalse(rule.matches(call(OWNER + ":send(java.lang.String,int)", 2)));
    }

    @Test
    void classMethodMatchingCanBeUsedByDetectorForBothOverloads() {
        ResourceRule rule = new ResourceRule("tdmq-send-all", ResourceType.TDMQ,
                OWNER, "send", null, "SEND", 1);
        RuleResourceDetector detector = new RuleResourceDetector(
                ResourceType.TDMQ, Collections.singletonList(rule), (resourceCall, position) -> null);

        assertTrue(detector.matches(call(SEND_ONE_ARG, 1)));
        assertTrue(detector.matches(call(SEND_TWO_ARGS, 2)));
        assertFalse(detector.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)));
    }
}
