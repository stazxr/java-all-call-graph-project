package demo.lineage.interfaces.enterprise;

/**
 * Demo-only enterprise message model.
 */
public class Request<T> {
    private RequestHeader requestHeader;
    private T body;
    private java.util.Map<String, Object> param;

    public RequestHeader getRequestHeader() {
        return requestHeader;
    }

    public void setRequestHeader(RequestHeader requestHeader) {
        this.requestHeader = requestHeader;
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
