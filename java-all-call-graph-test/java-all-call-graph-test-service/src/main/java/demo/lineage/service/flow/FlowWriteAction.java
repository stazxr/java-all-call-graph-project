package demo.lineage.service.flow;

import com.yomahub.liteflow.core.NodeComponent;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import org.springframework.stereotype.Component;
import demo.lineage.service.MybatisScenarioService;

@Component("lfWrite")
public class FlowWriteAction extends AbstractBusinessAction<Long> {
    private final MybatisScenarioService service;

    public FlowWriteAction(MybatisScenarioService service) {
        this.service = service;
    }

    @Override
    public void execute() throws Exception {
        service.mybatisWrite(1L);
    }
}
