package demo.lineage.service.flow;

import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeBooleanComponent;

@LiteflowComponent("lfChoice")
public class FlowChoiceNode extends NodeBooleanComponent {
    @Override
    public boolean processBoolean() {
        return System.nanoTime() > 0;
    }
}
