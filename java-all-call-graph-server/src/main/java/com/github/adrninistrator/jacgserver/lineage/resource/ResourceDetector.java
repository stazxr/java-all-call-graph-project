package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.List;

public interface ResourceDetector {
    ResourceType getType();

    boolean matches(ResourceCall call);

    List<ResourceEvidence> detect(ResourceCall call);
}
