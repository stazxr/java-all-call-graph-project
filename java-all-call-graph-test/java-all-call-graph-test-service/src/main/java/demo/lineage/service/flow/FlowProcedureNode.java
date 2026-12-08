package demo.lineage.service.flow;

import com.yomahub.liteflow.core.NodeComponent;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import org.springframework.stereotype.Component;
import demo.lineage.service.JdbcScenarioService;

@LiteflowComponent("lfProcedure")
public class FlowProcedureNode extends NodeComponent {
    private final JdbcScenarioService service;

    public FlowProcedureNode(JdbcScenarioService service) {
        this.service = service;
    }

    @Override
    public void process() throws Exception {
        service.jdbcCallable(1L);
    }
}
