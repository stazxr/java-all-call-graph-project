package demo.lineage;

import java.util.Arrays;

public class DemoService {
    private final AnnotationMapper a;
    private final MysqlMapper m;
    private final GaussMapper g;

    public DemoService(AnnotationMapper a, MysqlMapper m, GaussMapper g) {
        this.a = a;
        this.m = m;
        this.g = g;
    }

    public int t01() {
        return a.t01(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t02() {
        return a.t02(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t03() {
        return a.t03(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t04() {
        return a.t04(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t05() {
        return a.t05(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t06() {
        return a.t06(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t07() {
        return a.t07(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t08() {
        return a.t08(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t09() {
        return a.t09(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t10() {
        return a.t10(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t11() {
        return a.t11(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t12() {
        return m.t12(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t13() {
        return m.t13(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t14() {
        return m.t14(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t15() {
        return m.t15(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t16() {
        return m.t16(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t17() {
        return m.t17(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t18() {
        return m.t18(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t19() {
        return m.t19(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t20() {
        return m.t20(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t21() {
        return m.t21(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t22() {
        return m.t22(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t23() {
        return m.t23(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t24() {
        return m.t24(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t25() {
        return m.t25(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t26() {
        return m.t26(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t27() {
        return m.t27(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t28() {
        return m.t28(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t29() {
        return m.t29(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t30() {
        return g.t30(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t31() {
        return g.t31(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t32() {
        return g.t32(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t33() {
        return g.t33(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t34() {
        return g.t34(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t35() {
        return g.t35(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t36() {
        return g.t36(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t37() {
        return g.t37(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t38() {
        return m.t38(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t39() {
        return m.t39(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int t40() {
        return m.t40(1L, "x", Arrays.asList(1L, 2L), "x");
    }

    public int mixed() {
        return t01() + t12() + t22();
    }
}