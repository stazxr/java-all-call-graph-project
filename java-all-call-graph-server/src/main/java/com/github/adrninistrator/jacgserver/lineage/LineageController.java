package com.github.adrninistrator.jacgserver.lineage;

import java.util.*;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;

@RestController
@RequestMapping("/api/v1/lineage")
public class LineageController {
    private final LineageService service;

    public LineageController(LineageService service) {
        this.service = service;
    }

    @GetMapping("/methods")
    public List<Map<String, Object>> methods(@RequestParam("projectId") String project, @RequestParam("method") String method) {
        return service.search(project, method);
    }

    @GetMapping("/query")
    public Map<String, Object> query(@RequestParam("projectId") String project, @RequestParam("method") String method, @RequestParam(value = "depth", defaultValue = "15") int depth) {
        return service.query(project, method, depth);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, Object>> error(RuntimeException e) {
        return ResponseEntity.badRequest().body(LineageService.map("message", e.getMessage()));
    }
}
