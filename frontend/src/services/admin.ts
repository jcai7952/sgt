import { get, post, put, del } from './api';
import type { Ad, ApiResponse, ReportData, ABTest, Campaign, DashboardMetrics, KeywordRank } from '../types';

// ========== 广告管理 ==========

export function getAds(): Promise<ApiResponse<Ad[]>> {
  return get('/admin/ads');
}

export function createAd(data: Partial<Ad>): Promise<ApiResponse<Ad>> {
  return post('/admin/ads', data);
}

export function updateAd(id: number, data: Partial<Ad>): Promise<ApiResponse<Ad>> {
  return put(`/admin/ads/${id}`, data);
}

export function deleteAd(id: number): Promise<ApiResponse<null>> {
  return del(`/admin/ads/${id}`);
}

// ========== 推广计划 ==========

export function getCampaigns(status?: number): Promise<ApiResponse<Campaign[]>> {
  return get('/admin/campaigns', status !== undefined ? { status } : {});
}

export function createCampaign(data: {
  productId: number;
  bid: number;
  startTime?: string;
  endTime?: string;
}): Promise<ApiResponse<{ id: number; bid: number }>> {
  return post('/admin/campaigns', data);
}

export function updateCampaign(id: number, data: {
  bid?: number;
  status?: number;
}): Promise<ApiResponse<{ id: number; bid: number }>> {
  return put(`/admin/campaigns/${id}`, data);
}

export function getCampaignDetail(id: number): Promise<ApiResponse<Campaign>> {
  return get(`/admin/campaigns/${id}`);
}

export function getCampaignSuggestions(id: number): Promise<ApiResponse<{ type: string; severity: string; message: string }[]>> {
  return get(`/admin/campaigns/${id}/suggestions`);
}

// ========== 仪表盘 ==========

export function getDashboardOverview(): Promise<ApiResponse<Record<string, unknown>>> {
  return get('/admin/dashboard/overview');
}

export function getDashboardTrend(days?: number): Promise<ApiResponse<Record<string, unknown>[]>> {
  return get('/admin/dashboard/trend', { days: days || 7 });
}

export function getDashboardRealtime(): Promise<ApiResponse<Record<string, unknown>>> {
  return get('/admin/dashboard/realtime');
}

export function getTopProducts(topN?: number, period?: string): Promise<ApiResponse<KeywordRank[]>> {
  return get('/admin/dashboard/top-products', { topN: topN || 10, period: period || '7d' });
}

export function getTopCategories(topN?: number, period?: string): Promise<ApiResponse<KeywordRank[]>> {
  return get('/admin/dashboard/top-categories', { topN: topN || 10, period: period || '7d' });
}

// ========== 数据报表 ==========

/** 获取核心指标 → GET /api/admin/report/metrics */
export function getReportMetrics(startDate?: string, endDate?: string): Promise<ApiResponse<ReportData>> {
  return get('/admin/report/metrics', startDate ? { startDate, endDate } : {});
}

/** 获取每日趋势 → GET /api/admin/report/trend */
export function getReportTrend(startDate: string, endDate: string): Promise<ApiResponse<DailyStat[]>> {
  return get('/admin/report/trend', { startDate, endDate });
}

// 保留兼容旧调用
import type { DailyStat } from '../types';
export type { DailyStat };

// ========== A/B 测试 ==========

export function getABTests(): Promise<ApiResponse<ABTest[]>> {
  return get('/admin/abtests');
}

export function createABTest(data: Partial<ABTest>): Promise<ApiResponse<ABTest>> {
  return post('/admin/abtests', data);
}

export function updateABTest(id: number, data: Partial<ABTest>): Promise<ApiResponse<ABTest>> {
  return put(`/admin/abtests/${id}`, data);
}

export function deleteABTest(id: number): Promise<ApiResponse<null>> {
  return del(`/admin/abtests/${id}`);
}

/** 启动 A/B 测试 */
export function startABTest(id: number): Promise<ApiResponse<string>> {
  return post(`/admin/abtests/${id}/start`);
}

/** 停止 A/B 测试 */
export function stopABTest(id: number): Promise<ApiResponse<string>> {
  return post(`/admin/abtests/${id}/stop`);
}

/** 获取单个 A/B 测试详情 */
export function getABTestDetail(id: number): Promise<ApiResponse<ABTest>> {
  return get(`/admin/abtests/${id}`);
}

/** 获取单个广告详情 */
export function getAdDetail(id: number): Promise<ApiResponse<Ad>> {
  return get(`/admin/ads/${id}`);
}

/** 获取推广计划小时分布 */
export function getCampaignHourly(id: number, date?: string): Promise<ApiResponse<Record<number, number>>> {
  return get(`/admin/campaigns/${id}/hourly`, date ? { date } : {});
}

/** 获取广告维度报表 */
export function getAdReport(startDate?: string, endDate?: string): Promise<ApiResponse<Record<string, unknown>[]>> {
  return get('/admin/report/ads', startDate ? { startDate, endDate } : {});
}
