package demo.lineage;

import java.util.Collections;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/batch-accept")
public class BatchImpactController {
    private final BatchImpactService service;

    public BatchImpactController(BatchImpactService service) {
        this.service = service;
    }

    @GetMapping("/shared")
    public int shared() {
        return service.change(1L) + service.change("name") + service.change(Collections.singletonList(1L));
    }

    @GetMapping("/unknown")
    public int unknown() {
        return service.unknown("name");
    }
}
