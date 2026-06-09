package com.sgt.admin.controller;

import com.sgt.admin.service.ABTestService;
import com.sgt.admin.service.CampaignService;
import com.sgt.admin.service.DashboardService;
import com.sgt.admin.service.ReportService;
import com.sgt.common.entity.ABTest;
import com.sgt.common.entity.Ad;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.vo.PageResult;
import com.sgt.common.vo.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdMapper adMapper;
    private final ReportService reportService;
    private final ABTestService abTestService;
    private final CampaignService campaignService;
    private final DashboardService dashboardService;

    // ========== 广告管理 CRUD ==========

    @GetMapping("/ads")
    public Result<PageResult<Ad>> listAds(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        Page<Ad> result = adMapper.selectPage(
                new Page<>(page, pageSize),
                new LambdaQueryWrapper<Ad>().orderByDesc(Ad::getCreateTime));
        return Result.ok(new PageResult<>(result.getTotal(), (int) result.getCurrent(), (int) result.getSize(), result.getRecords()));
    }

    @GetMapping("/ads/{id}")
    public Result<Ad> getAd(@PathVariable Long id) {
        return Result.ok(adMapper.selectById(id));
    }

    @PostMapping("/ads")
    public Result<Ad> createAd(@RequestBody Ad ad) {
        adMapper.insert(ad);
        return Result.ok(ad);
    }

    @PutMapping("/ads/{id}")
    public Result<Ad> updateAd(@PathVariable Long id, @RequestBody Ad ad) {
        ad.setId(id);
        adMapper.updateById(ad);
        return Result.ok(ad);
    }

    @DeleteMapping("/ads/{id}")
    public Result<String> deleteAd(@PathVariable Long id) {
        adMapper.deleteById(id);
        return Result.ok("ok");
    }

    // ========== 数据报表 ==========

    @GetMapping("/report/metrics")
    public Result<Map<String, Object>> getMetrics(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(reportService.getCoreMetrics(startDate, endDate));
    }

    @GetMapping("/report/ads")
    public Result<List<Map<String, Object>>> getAdReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(reportService.getAdReport(startDate, endDate));
    }

    @GetMapping("/report/trend")
    public Result<List<Map<String, Object>>> getDailyTrend(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        return Result.ok(reportService.getDailyTrend(startDate, endDate));
    }

    // ========== A/B 测试 ==========

    @GetMapping("/abtests")
    public Result<List<ABTest>> listTests() {
        return Result.ok(abTestService.listAll());
    }

    @GetMapping("/abtests/{id}")
    public Result<ABTest> getTest(@PathVariable Long id) {
        return Result.ok(abTestService.getById(id));
    }

    @PostMapping("/abtests")
    public Result<ABTest> createTest(@RequestBody ABTest test) {
        return Result.ok(abTestService.create(test));
    }

    @PutMapping("/abtests/{id}")
    public Result<ABTest> updateTest(@PathVariable Long id, @RequestBody ABTest test) {
        test.setId(id);
        return Result.ok(abTestService.update(test));
    }

    @DeleteMapping("/abtests/{id}")
    public Result<String> deleteTest(@PathVariable Long id) {
        abTestService.delete(id);
        return Result.ok("ok");
    }

    @PostMapping("/abtests/{id}/start")
    public Result<String> startTest(@PathVariable Long id) {
        abTestService.start(id);
        return Result.ok("ok");
    }

    @PostMapping("/abtests/{id}/stop")
    public Result<String> stopTest(@PathVariable Long id) {
        abTestService.stop(id);
        return Result.ok("ok");
    }

    // ========== 推广计划 ==========

    @GetMapping("/campaigns")
    public Result<List<Map<String, Object>>> listCampaigns(
            @RequestParam(required = false) Integer status) {
        return Result.ok(campaignService.listCampaigns(status));
    }

    @GetMapping("/campaigns/{id}")
    public Result<Map<String, Object>> getCampaign(@PathVariable Long id) {
        return Result.ok(campaignService.getCampaignDetail(id));
    }

    @PostMapping("/campaigns")
    public Result<Map<String, Object>> createCampaign(@RequestBody Map<String, Object> body) {
        Long productId = Long.valueOf(body.get("productId").toString());
        BigDecimal bid = new BigDecimal(body.get("bid").toString());
        BigDecimal dailyBudget = body.containsKey("dailyBudget")
                ? new BigDecimal(body.get("dailyBudget").toString()) : BigDecimal.ZERO;
        int priority = body.containsKey("priority") ? Integer.parseInt(body.get("priority").toString()) : 0;

        com.sgt.common.entity.Ad ad = new com.sgt.common.entity.Ad();
        ad.setProductId(productId);
        ad.setBid(bid);
        com.sgt.common.entity.Ad result = campaignService.createCampaign(ad, dailyBudget, priority);
        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("id", result.getId());
        data.put("bid", result.getBid());
        return Result.ok(data);
    }

    @PutMapping("/campaigns/{id}")
    public Result<Map<String, Object>> updateCampaign(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        BigDecimal newBudget = new BigDecimal(body.get("bid").toString());
        com.sgt.common.entity.Ad result = campaignService.adjustBudget(id, newBudget);
        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("id", result.getId());
        data.put("bid", result.getBid());
        return Result.ok(data);
    }

    @GetMapping("/campaigns/{id}/suggestions")
    public Result<List<Map<String, Object>>> getCampaignSuggestions(@PathVariable Long id) {
        return Result.ok(campaignService.getOptimizationSuggestions(id));
    }

    @GetMapping("/campaigns/{id}/hourly")
    public Result<Map<Integer, Long>> getCampaignHourly(
            @PathVariable Long id,
            @RequestParam(required = false) String date) {
        java.time.LocalDate d = date != null ? java.time.LocalDate.parse(date) : java.time.LocalDate.now();
        return Result.ok(campaignService.getHourlyDistribution(id, d));
    }

    // ========== 仪表盘 ==========

    @GetMapping("/dashboard/overview")
    public Result<Map<String, Object>> getDashboardOverview() {
        return Result.ok(dashboardService.getOverview());
    }

    @GetMapping("/dashboard/trend")
    public Result<List<Map<String, Object>>> getDashboardTrend(
            @RequestParam(defaultValue = "7") int days) {
        return Result.ok(dashboardService.getTrend(days));
    }

    @GetMapping("/dashboard/realtime")
    public Result<Map<String, Object>> getDashboardRealtime() {
        return Result.ok(dashboardService.getRealtimeStats());
    }

    @GetMapping("/dashboard/top-products")
    public Result<List<Map<String, Object>>> getTopProducts(
            @RequestParam(defaultValue = "10") int topN,
            @RequestParam(defaultValue = "7d") String period) {
        return Result.ok(dashboardService.getTopProducts(topN, period));
    }

    @GetMapping("/dashboard/top-categories")
    public Result<List<Map<String, Object>>> getTopCategories(
            @RequestParam(defaultValue = "10") int topN,
            @RequestParam(defaultValue = "7d") String period) {
        return Result.ok(dashboardService.getTopCategories(topN, period));
    }
}
