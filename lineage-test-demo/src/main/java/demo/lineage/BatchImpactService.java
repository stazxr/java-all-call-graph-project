package demo.lineage;

import java.util.List;

public class BatchImpactService {
    private final BatchImpactMapper mapper;

    public BatchImpactService(BatchImpactMapper mapper) {
        this.mapper = mapper;
    }

    public int change(Long value) {
        return mapper.read(value); // CASE_READ
    }

    public int change(String value) {
        return mapper.update(value); // CASE_UPDATE
    }

    public int change(List<Long> value) {
        return mapper.remove(); // CASE_DELETE
    }

    public <T> int unknown(T value) {
        return mapper.remove(); // CASE_UNKNOWN
    }
}
