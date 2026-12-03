package com.course.library;

import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.util.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;

/** 无第三方依赖的骨架契约测试；业务阶段再加入JUnit及数据库集成测试。 */
public final class CoreContractTest {
    private static int passed;
    public static void main(String[] args) throws Exception {
        PageQuery page = new PageQuery(Integer.MAX_VALUE, 20);
        check(page.getOffset() == 42949672920L, "分页offset不能int溢出");
        expectIllegal(() -> new PageQuery(0, 10));
        expectIllegal(() -> new PageQuery(1, 7));
        PageResult<String> empty = new PageResult<>(new PageQuery(1, 10), 0, List.of());
        check(empty.getTotalPages() == 0 && empty.getItems().isEmpty(), "空列表页数为零");
        PageResult<String> outside = new PageResult<>(new PageQuery(4, 5), 15, List.of());
        check(outside.getTotal() == 15 && outside.getTotalPages() == 3, "越末页保留真实总数");
        LocalDate due = LocalDate.of(2026, 12, 3);
        check(BorrowPolicy.overdueDays(due, due) == 0, "应还当天不逾期");
        check(BorrowPolicy.overdueDays(due, due.plusDays(5)) == 5, "自然日逾期计算");
        check(BorrowPolicy.estimatedFine(true, new BigDecimal("0.20"), 5).equals(new BigDecimal("1.00")), "金额精度");
        check(BorrowPolicy.estimatedFine(false, new BigDecimal("0.20"), 5).equals(new BigDecimal("0.00")), "禁用金额为零");
        check(BorrowPolicy.effectiveQuota(null, 5) == 5 && BorrowPolicy.effectiveQuota(2, 5) == 2, "额度覆盖优先");
        String one = CsrfUtil.newToken(), two = CsrfUtil.newToken();
        check(!one.equals(two) && CsrfUtil.matches(one, one) && !CsrfUtil.matches(one, two)
                && !CsrfUtil.matches(null, null) && !CsrfUtil.matches("", ""), "随机token与缺失拒绝");
        ApiResponse<Object> error = ApiResponse.error("INTERNAL_ERROR", "功能尚未接入");
        check(error.getData() == null && !error.getCode().equals("OK"), "未实现不伪造成功");
        Path directory = Files.createTempDirectory(Path.of(args[0]), "config-test-");
        Path configFile = directory.resolve("application.properties");
        Files.writeString(configFile, "runtime.root=" + directory.toString().replace('\\', '/') + "\n", StandardCharsets.UTF_8);
        AppConfig config = AppConfig.load(configFile);
        check(config.getRuntimeRoot().equals(directory.toAbsolutePath().normalize()), "UTF8配置及运行根目录");
        try { config.getRequired("db.username"); throw new AssertionError("缺少配置应失败"); }
        catch (IllegalArgumentException expected) { passed++; }
        check(new BorrowRule().getMaxBorrow() == 5 && new BorrowRule().getBorrowDays() == 30, "默认规则与设计一致");
        System.out.println("PASS: " + passed + " skeleton contract checks");
    }
    private static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
        passed++;
    }
    private static void expectIllegal(Runnable action) {
        try { action.run(); throw new AssertionError("Expected IllegalArgumentException"); }
        catch (IllegalArgumentException expected) { passed++; }
    }
}
