package demo.lineage.interfaces.enterprise;

/**
 * Demo-only enterprise message model.
 */
public class Response<T> {
    private ResponseHeader responseHeader;
    private T body;
    private java.util.Map<String, Object> param;

    public ResponseHeader getResponseHeader() {
        return responseHeader;
    }

    public void setResponseHeader(ResponseHeader responseHeader) {
        this.responseHeader = responseHeader;
    }

    public T getBody() {
        return body;
    }

    public void setBody(T body) {
        this.body = body;
    }

    public java.util.Map<String, Object> getParam() {
        return param;
    }

    public void setParam(java.util.Map<String, Object> param) {
        this.param = param;
    }
}
