package com.sgt.ad.controller;

import com.sgt.ad.service.AdService;
import com.sgt.ad.vo.AdDisplayResult;
import com.sgt.common.entity.AdSlot;
import com.sgt.common.vo.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ad")
@RequiredArgsConstructor
public class AdController {

    private final AdService adService;

    /**
     * 获取广告位展示广告
     * GET /api/ad/slot?slotCode=home_banner&userId=1
     */
    @GetMapping("/slot")
    public Result<List<AdDisplayResult>> getSlotAds(
            @RequestParam String slotCode,
            @RequestParam(required = false) Long userId) {
        List<AdDisplayResult> ads = adService.getAds(slotCode, userId);
        return Result.ok(ads);
    }

    /**
     * 获取所有广告位配置
     * GET /api/ad/slots
     */
    @GetMapping("/slots")
    public Result<List<AdSlot>> getSlots() {
        List<AdSlot> slots = adService.getSlots();
        return Result.ok(slots);
    }
}
