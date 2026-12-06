package demo.lineage.interfaces.enterprise;

/**
 * Demo-only enterprise message model.
 */
public class RequestHeader {
    private String traceId;
    private String appCode;

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getAppCode() {
        return appCode;
    }

    public void setAppCode(String appCode) {
        this.appCode = appCode;
    }
}
