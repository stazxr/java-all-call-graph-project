package demo.lineage.service.flow;

import com.yomahub.liteflow.core.NodeComponent;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import org.springframework.stereotype.Component;
import demo.lineage.service.ComprehensiveScenarioService;
import demo.lineage.interfaces.enterprise.Request;
import demo.lineage.interfaces.enterprise.OrderBo;

@Component("lfAll")
public class FlowAllAction extends AbstractBusinessAction<Long> {
    private final ComprehensiveScenarioService service;

    public FlowAllAction(ComprehensiveScenarioService service) {
        this.service = service;
    }

    @Override
    public void execute() throws Exception {
        service.all(request());
    }

    private Request<OrderBo> request() {
        OrderBo body = new OrderBo();
        body.setId(1L);
        body.setPayload("lf-demo");
        Request<OrderBo> request = new Request<>();
        request.setBody(body);
        return request;
    }
}
