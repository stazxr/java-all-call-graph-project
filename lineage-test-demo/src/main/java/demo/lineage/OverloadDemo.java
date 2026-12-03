package demo.lineage;

import java.util.List;

public class OverloadDemo {
    public int change(Long value) {
        return value.intValue(); // CASE_LONG_1
    }

    public int change(String value) {
        return value.length(); // CASE_STRING
    }

    public int change(List<Long> value) {
        int size = value.size(); // CASE_LIST_1
        return size; // CASE_LIST_2
    }

    public <T> int unknown(T value) {
        return 1; // CASE_UNKNOWN
    }

    public int unknown(String value) {
        return value.length();
    }
}
