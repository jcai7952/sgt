package com.sgt.recommend.controller;

import com.sgt.common.entity.UserProfile;
import com.sgt.common.vo.Result;
import com.sgt.recommend.service.RecommendService;
import com.sgt.recommend.service.UserProfileService;
import com.sgt.recommend.vo.RecommendItem;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;
    private final UserProfileService userProfileService;

    /**
     * 首页个性化推荐
     * GET /api/recommend/home?userId=1&limit=10
     */
    @GetMapping("/home")
    public Result<List<RecommendItem>> homeRecommend(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        List<RecommendItem> items = recommendService.recommendForHome(userId, limit);
        return Result.ok(items);
    }

    /**
     * 商品详情页 - 相似推荐
     * GET /api/recommend/similar?productId=5&limit=8
     */
    @GetMapping("/similar")
    public Result<List<RecommendItem>> similarRecommend(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "8") int limit) {
        List<RecommendItem> items = recommendService.recommendSimilar(productId, limit);
        return Result.ok(items);
    }

    /**
     * 混合推荐
     * GET /api/recommend/hybrid?userId=1&limit=10
     */
    @GetMapping("/hybrid")
    public Result<List<RecommendItem>> hybridRecommend(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        List<RecommendItem> items = recommendService.recommendHybrid(userId, limit);
        return Result.ok(items);
    }

    /**
     * 重建推荐矩阵
     * POST /api/recommend/rebuild
     */
    @PostMapping("/rebuild")
    public Result<String> rebuild() {
        String msg = recommendService.rebuild();
        return Result.ok(msg);
    }

    // ========== 用户画像 ==========

    /**
     * 获取用户画像
     * GET /api/recommend/profile?userId=1
     */
    @GetMapping("/profile")
    public Result<Map<String, Object>> profile(@RequestParam Long userId) {
        UserProfile profile = userProfileService.getProfile(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        if (profile != null) {
            data.put("userId", profile.getUserId());
            data.put("categoryPreference", profile.getCategoryPreference());
            data.put("brandPreference", profile.getBrandPreference());
            data.put("avgPrice", profile.getAvgPrice());
            data.put("behaviorCount", profile.getBehaviorCount());
            data.put("lastActiveTime", profile.getLastActiveTime() != null
                    ? profile.getLastActiveTime().toString() : null);
            data.put("activityScore", userProfileService.getActivityScore(userId));
            data.put("topCategories", userProfileService.getTopCategories(userId, 8));
        }
        return Result.ok(data);
    }
}
