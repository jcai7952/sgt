import { get } from './api';
import type { ApiResponse } from '../types';

interface RecommendItem {
  productId: number;
  productName: string;
  price: number;
  imageUrl: string;
  score: number;
  reason: string;
}

// 获取个性化推荐（首页用）→ GET /api/recommend/home
export function getRecommendations(userId?: number, limit = 10): Promise<ApiResponse<RecommendItem[]>> {
  return get('/recommend/home', { userId: userId || 1, limit });
}

// 相关商品推荐（详情页用）→ GET /api/recommend/similar
export function getRelatedProducts(productId: number, limit = 8): Promise<ApiResponse<RecommendItem[]>> {
  return get('/recommend/similar', { productId, limit });
}
