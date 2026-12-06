package demo.lineage.interfaces.enterprise;

/**
 * Demo-only enterprise message model.
 */
public class OrderBo {
    private Long id;
    private String payload;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }
}
