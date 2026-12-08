package demo.lineage.service.flow;

import com.yomahub.liteflow.core.NodeComponent;

public abstract class AbstractBusinessAction<T> extends NodeComponent {
    @Override
    public final void process() throws Exception {
        execute();
    }

    public abstract void execute() throws Exception;
}
