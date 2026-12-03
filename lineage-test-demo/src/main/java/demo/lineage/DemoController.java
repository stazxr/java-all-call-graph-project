package demo.lineage;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accept")
public class DemoController {
    private final DemoService service;

    public DemoController(DemoService service) {
        this.service = service;
    }

    @GetMapping("/t01")
    public int t01() {
        return service.t01();
    }

    @GetMapping("/t02")
    public int t02() {
        return service.t02();
    }

    @GetMapping("/t03")
    public int t03() {
        return service.t03();
    }

    @GetMapping("/t04")
    public int t04() {
        return service.t04();
    }

    @GetMapping("/t05")
    public int t05() {
        return service.t05();
    }

    @GetMapping("/t06")
    public int t06() {
        return service.t06();
    }

    @GetMapping("/t07")
    public int t07() {
        return service.t07();
    }

    @GetMapping("/t08")
    public int t08() {
        return service.t08();
    }

    @GetMapping("/t09")
    public int t09() {
        return service.t09();
    }

    @GetMapping("/t10")
    public int t10() {
        return service.t10();
    }

    @GetMapping("/t11")
    public int t11() {
        return service.t11();
    }

    @GetMapping("/t12")
    public int t12() {
        return service.t12();
    }

    @GetMapping("/t13")
    public int t13() {
        return service.t13();
    }

    @GetMapping("/t14")
    public int t14() {
        return service.t14();
    }

    @GetMapping("/t15")
    public int t15() {
        return service.t15();
    }

    @GetMapping("/t16")
    public int t16() {
        return service.t16();
    }

    @GetMapping("/t17")
    public int t17() {
        return service.t17();
    }

    @GetMapping("/t18")
    public int t18() {
        return service.t18();
    }

    @GetMapping("/t19")
    public int t19() {
        return service.t19();
    }

    @GetMapping("/t20")
    public int t20() {
        return service.t20();
    }

    @GetMapping("/t21")
    public int t21() {
        return service.t21();
    }

    @GetMapping("/t22")
    public int t22() {
        return service.t22();
    }

    @GetMapping("/t23")
    public int t23() {
        return service.t23();
    }

    @GetMapping("/t24")
    public int t24() {
        return service.t24();
    }

    @GetMapping("/t25")
    public int t25() {
        return service.t25();
    }

    @GetMapping("/t26")
    public int t26() {
        return service.t26();
    }

    @GetMapping("/t27")
    public int t27() {
        return service.t27();
    }

    @GetMapping("/t28")
    public int t28() {
        return service.t28();
    }

    @GetMapping("/t29")
    public int t29() {
        return service.t29();
    }

    @GetMapping("/t30")
    public int t30() {
        return service.t30();
    }

    @GetMapping("/t31")
    public int t31() {
        return service.t31();
    }

    @GetMapping("/t32")
    public int t32() {
        return service.t32();
    }

    @GetMapping("/t33")
    public int t33() {
        return service.t33();
    }

    @GetMapping("/t34")
    public int t34() {
        return service.t34();
    }

    @GetMapping("/t35")
    public int t35() {
        return service.t35();
    }

    @GetMapping("/t36")
    public int t36() {
        return service.t36();
    }

    @GetMapping("/t37")
    public int t37() {
        return service.t37();
    }

    @GetMapping("/t38")
    public int t38() {
        return service.t38();
    }

    @GetMapping("/t39")
    public int t39() {
        return service.t39();
    }

    @GetMapping("/t40")
    public int t40() {
        return service.t40();
    }

    @GetMapping("/mixed")
    public int mixed() {
        return service.mixed();
    }
}