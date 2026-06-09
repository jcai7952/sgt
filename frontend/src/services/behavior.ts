import { get, post } from './api';
import type { UserBehavior, ApiResponse } from '../types';

// 上报用户行为（使用 sendBeacon 异步上报）
export function reportBehavior(behavior: UserBehavior): void {
  const data = JSON.stringify(behavior);
  if (navigator.sendBeacon) {
    navigator.sendBeacon('/api/behavior/track', data);
  } else {
    post('/behavior/track', behavior).catch(console.error);
  }
}

// 批量上报
export function batchReportBehaviors(behaviors: UserBehavior[]): Promise<ApiResponse<null>> {
  return post('/behavior/batch', behaviors);
}

// ========== 行为分析 API ==========

/** 转化漏斗 */
export function getFunnel(startDate?: string, endDate?: string): Promise<ApiResponse<FunnelStage[]>> {
  return get('/behavior/analytics/funnel', { startDate, endDate });
}

/** 日活跃用户数 */
export function getDAU(date?: string): Promise<ApiResponse<DAUData>> {
  return get('/behavior/analytics/dau', { date });
}

/** 活跃度热力图（按小时） */
export function getHeatmap(date?: string): Promise<ApiResponse<HeatmapItem[]>> {
  return get('/behavior/analytics/heatmap', { date });
}

/** 商品热度排行 */
export function getHotItems(date?: string, limit?: number): Promise<ApiResponse<HotItemData[]>> {
  return get('/behavior/analytics/hot-items', { date, limit: limit || 20 });
}

/** RFM 用户分层 */
export function getSegments(topN?: number): Promise<ApiResponse<SegmentData[]>> {
  return get('/behavior/analytics/segments', { topN: topN || 20 });
}

/** 行为趋势对比 */
export function getTrend(p1s: string, p1e: string, p2s: string, p2e: string): Promise<ApiResponse<Record<string, TrendDetail>>> {
  return get('/behavior/analytics/trend', { p1s, p1e, p2s, p2e });
}

/** 用户点击流 */
export function getClickstream(userId: number, date?: string, limit?: number): Promise<ApiResponse<ClickStreamItem[]>> {
  return get('/behavior/clickstream', { userId, date, limit: limit || 50 });
}

/** 页面跳转路径 */
export function getPaths(date?: string, topN?: number): Promise<ApiResponse<PathItem[]>> {
  return get('/behavior/analytics/paths', { date, topN: topN || 10 });
}

/** 跳出率 */
export function getBounceRate(date?: string): Promise<ApiResponse<BounceRateData>> {
  return get('/behavior/analytics/bounce-rate', { date });
}

/** 平均停留时长 */
export function getDwellTime(date?: string): Promise<ApiResponse<Record<string, number>>> {
  return get('/behavior/analytics/dwell-time', { date });
}

// ========== 类型定义 ==========

export interface FunnelStage {
  stage: string;
  type: number;
  count: number;
  conversionRate: string;
}

export interface DAUData {
  date: string;
  dau: number;
}

export interface HeatmapItem {
  hour: string;
  count: number;
}

export interface HotItemData {
  itemId: number;
  score: number;
}

export interface SegmentData {
  userId: number;
  recency: number;
  frequency: number;
  monetary: number;
  segment: string;
}

export interface TrendDetail {
  period1: number;
  period2: number;
  change: number;
  changeRate: string;
}

export interface ClickStreamItem {
  timestamp: string;
  itemId: number;
  behaviorType: string;
  pageType: string;
  sessionId: string;
}

export interface PathItem {
  path: string;
  count: number;
}

export interface BounceRateData {
  totalSessions: number;
  bounceSessions: number;
  bounceRate: string;
}
