package demo.lineage;

public class DemoProvider {
    public static String sql() {
        return "SELECT count(*) FROM a_provider";
    }
}