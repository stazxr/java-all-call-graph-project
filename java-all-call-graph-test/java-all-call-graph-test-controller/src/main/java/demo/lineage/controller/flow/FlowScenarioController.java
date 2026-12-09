package demo.lineage.controller.flow;

import com.yomahub.liteflow.core.FlowExecutor;
import com.yomahub.liteflow.flow.LiteflowResponse;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/demo/flow")
public class FlowScenarioController extends BaseFlowController<Long> {
    public FlowScenarioController(FlowExecutor executor) {
        super(executor);
    }

    @PostMapping("/direct")
    public LiteflowResponse direct(@RequestParam Long id, HttpServletRequest request) {
        return executor.execute2Resp("lfDirect", id);
    }

    @PostMapping("/nested")
    public LiteflowResponse nested(@RequestParam Long id, HttpServletRequest request) {
        return super.execute("lfNested", id, request);
    }

    @PostMapping("/parallel")
    public LiteflowResponse parallel(@RequestParam Long id, HttpServletRequest request) {
        return super.execute("lfParallel", id, request);
    }

    @PostMapping("/conditional")
    public LiteflowResponse conditional(@RequestParam Long id, HttpServletRequest request) {
        return super.execute("lfConditional", id, request);
    }

    @PostMapping("/lifecycle")
    public LiteflowResponse lifecycle(@RequestParam Long id, HttpServletRequest request) {
        return super.execute("lfLifecycle", id, request);
    }

    @PostMapping("/all")
    public LiteflowResponse all(@RequestParam Long id, HttpServletRequest request) {
        return super.execute("lfAllResources", id, request);
    }

    @PostMapping("/dynamic")
    public LiteflowResponse dynamic(@RequestParam String chainId, @RequestParam Long id, HttpServletRequest request) {
        return super.execute(chainId, id, request);
    }

    @PostMapping("/missing")
    public LiteflowResponse missing(@RequestParam Long id, HttpServletRequest request) {
        return super.execute("lfMissingChain", id, request);
    }

    @PostMapping("/forwarded")
    public LiteflowResponse forwarded(@RequestParam Long id, HttpServletRequest request) {
        return relay("lfDirect", id, request);
    }

    private LiteflowResponse relay(String chainId, Long id, HttpServletRequest request) {
        return super.execute(chainId, id, request);
    }
}
