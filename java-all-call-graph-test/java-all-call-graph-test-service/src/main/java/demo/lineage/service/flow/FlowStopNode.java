package demo.lineage.service.flow;

import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeBooleanComponent;

@LiteflowComponent("lfStop")
public class FlowStopNode extends NodeBooleanComponent {
    @Override
    public boolean processBoolean() {
        return false;
    }
}
