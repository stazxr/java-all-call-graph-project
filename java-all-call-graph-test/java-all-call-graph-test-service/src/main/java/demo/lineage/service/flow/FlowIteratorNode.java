package demo.lineage.service.flow;

import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeIteratorComponent;

@LiteflowComponent("lfIterator")
public class FlowIteratorNode extends NodeIteratorComponent {
    @Override
    public java.util.Iterator<?> processIterator() {
        return java.util.Arrays.asList(1, 2).iterator();
    }
}
