package demo.lineage.service.flow;

import com.yomahub.liteflow.core.NodeComponent;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import org.springframework.stereotype.Component;
import demo.lineage.service.MybatisScenarioService;

@LiteflowComponent("lfRead")
public class FlowReadNode extends NodeComponent {
    private final MybatisScenarioService service;

    public FlowReadNode(MybatisScenarioService service) {
        this.service = service;
    }

    @Override
    public void process() throws Exception {
        service.mybatisRead(1L);
    }
}
