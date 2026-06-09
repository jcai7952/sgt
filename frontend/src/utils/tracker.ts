// 埋点工具函数
// 自动从 localStorage 读取 userId，无需每次传入
import { reportBehavior } from '../services/behavior';
import type { UserBehavior } from '../types';

/** 从 JWT token 中解析 userId（不验证签名，仅读取 payload）*/
function getUserId(): number {
  try {
    const token = localStorage.getItem('token');
    if (!token) return 0;
    const payload = JSON.parse(atob(token.split('.')[1]));
    return payload.userId ?? 0;
  } catch {
    return 0;
  }
}

let behaviorQueue: UserBehavior[] = [];
let flushTimer: ReturnType<typeof setTimeout> | null = null;
const FLUSH_INTERVAL = 2000; // 2秒批量上报

// 记录用户行为
export function trackBehavior(
  itemId: number,
  behaviorType: number,
  extra?: { page?: string; position?: number }
): void {
  const behavior: UserBehavior = {
    userId: getUserId(),
    itemId,
    behaviorType,
    timestamp: new Date().toISOString(),
    ...extra,
  };

  behaviorQueue.push(behavior);

  if (!flushTimer) {
    flushTimer = setTimeout(() => {
      flushTimer = null;
      const batch = [...behaviorQueue];
      behaviorQueue = [];
      batch.forEach((b) => reportBehavior(b));
    }, FLUSH_INTERVAL);
  }
}

// 商品曝光埋点
export function trackExposure(itemId: number, position?: number, page?: string): void {
  trackBehavior(itemId, 1, { page, position });
}

// 商品点击埋点
export function trackClick(itemId: number, position?: number, page?: string): void {
  trackBehavior(itemId, 2, { page, position });
}

// 商品收藏埋点
export function trackFavorite(itemId: number, page?: string): void {
  trackBehavior(itemId, 3, { page });
}

// 加购埋点
export function trackAddCart(itemId: number, page?: string): void {
  trackBehavior(itemId, 4, { page });
}

// 购买埋点
export function trackPurchase(itemId: number, page?: string): void {
  trackBehavior(itemId, 5, { page });
}
