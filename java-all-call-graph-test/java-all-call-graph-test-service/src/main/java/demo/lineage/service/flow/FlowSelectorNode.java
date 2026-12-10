package demo.lineage.service.flow;

import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeSwitchComponent;

@LiteflowComponent("lfSelector")
public class FlowSelectorNode extends NodeSwitchComponent {
    @Override
    public String processSwitch() {
        return "lfRead";
    }
}
