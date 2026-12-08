package demo.lineage.service.flow;

import com.yomahub.liteflow.core.NodeComponent;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import org.springframework.stereotype.Component;
import demo.lineage.service.CacheScenarioService;

@Component("lfCache")
public class FlowCacheNode extends NodeComponent {
    private final CacheScenarioService service;

    public FlowCacheNode(CacheScenarioService service) {
        this.service = service;
    }

    @Override
    public void process() throws Exception {
        service.cacheRead("lf:sample");
    }
}
