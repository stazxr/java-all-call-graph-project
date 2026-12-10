package demo.lineage.service.flow;

import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeForComponent;

@LiteflowComponent("lfCount")
public class FlowCountNode extends NodeForComponent {
    @Override
    public int processFor() {
        return 2;
    }
}
