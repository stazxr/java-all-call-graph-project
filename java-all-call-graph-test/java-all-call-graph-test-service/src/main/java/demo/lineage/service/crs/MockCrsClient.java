package demo.lineage.service.crs;

/**
 * Local CRS-like client used only to exercise project-specific method rules.
 */
public class MockCrsClient {
    public String get(String key) {
        return "value";
    }

    public void put(String key, Object value) {
    }

    public void delete(String key) {
    }
}
