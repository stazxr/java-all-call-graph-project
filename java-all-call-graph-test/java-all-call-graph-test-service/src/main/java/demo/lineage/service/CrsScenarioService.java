package demo.lineage.service;

import demo.lineage.service.crs.MockCrsClient;
import org.springframework.stereotype.Service;

@Service
public class CrsScenarioService {
    private final MockCrsClient client = new MockCrsClient();

    public void crsRead(String key) {
        client.get(key);
    }

    public void crsWrite(String key, String value) {
        client.put(key, value);
    }

    public void crsDelete(String key) {
        client.delete(key);
    }

    public void crsMixed(String key, String value) {
        String current = client.get(key);
        client.put(key, current == null ? value : current + value);
        client.delete(key + ":old");
    }
}
