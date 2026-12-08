package demo.lineage.controller.flow;

import com.yomahub.liteflow.core.FlowExecutor;
import com.yomahub.liteflow.flow.LiteflowResponse;
import javax.servlet.http.HttpServletRequest;

public abstract class BaseFlowController<T> {
    protected final FlowExecutor executor;
    protected BaseFlowController(FlowExecutor executor) { this.executor = executor; }
    protected LiteflowResponse execute(String chainId, T request, HttpServletRequest servletRequest) {
        return executor.execute2Resp(chainId, request);
    }
}
