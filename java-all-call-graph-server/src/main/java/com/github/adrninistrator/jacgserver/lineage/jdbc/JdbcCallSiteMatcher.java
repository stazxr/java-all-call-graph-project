package com.github.adrninistrator.jacgserver.lineage.jdbc;

import java.util.*;

/**
 * Conservative candidate refinement; never uses call ID ordering.
 */
public final class JdbcCallSiteMatcher {
    private JdbcCallSiteMatcher() {
    }

    /**
     * Only accept mutually unique candidates after independent evidence filtering.
     */
    public static Map<Integer, Integer> match(boolean hashMatch, List<Site> sites) {
        Map<Integer, Integer> result = new TreeMap<>();
        if (!hashMatch) return result;
        Map<Integer, Integer> counts = new HashMap<>();
        Set<Integer> offsets = new HashSet<>();
        for (Site s : sites) {
            if (!offsets.add(s.offset)) throw new IllegalArgumentException("Duplicate offset");
            for (Integer id : s.candidates) counts.merge(id, 1, Integer::sum);
        }
        for (Site s : sites)
            if (s.candidates.size() == 1) {
                int id = s.candidates.iterator().next();
                if (counts.get(id) == 1) result.put(s.offset, id);
            }
        return result;
    }

    public static final class Site {
        public final int offset;
        public final Set<Integer> candidates;
        public final String evidence;

        public Site(int offset, Collection<Integer> candidates, String evidence) {
            this.offset = offset;
            this.candidates = new TreeSet<>(candidates);
            this.evidence = evidence;
        }
    }
}
