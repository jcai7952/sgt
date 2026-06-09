import { get } from './api';
import type { Ad, ApiResponse } from '../types';

// 获取广告位广告 → GET /api/ad/slot?slotCode=xxx&userId=xxx
export function getAdsByPosition(slotCode: string, userId?: number): Promise<ApiResponse<Ad[]>> {
  return get('/ad/slot', { slotCode, userId: userId || 1 });
}

// 获取所有广告（管理后台用）→ GET /api/admin/ads
export function getAllAds(): Promise<ApiResponse<Ad[]>> {
  return get('/admin/ads');
}
