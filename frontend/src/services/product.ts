import { get, post } from './api';
import type { Product, ApiResponse } from '../types';

// 商品搜索（调用后端 POST /search）
export function searchProducts(params: {
  keyword?: string;
  page?: number;
  pageSize?: number;
  category?: string;
  minPrice?: number;
  maxPrice?: number;
  sort?: string;
}): Promise<ApiResponse<{
  total: number;
  page: number;
  pageSize: number;
  records: Product[];
}>> {
  return post('/search', {
    keyword: params.keyword || '',
    page: params.page || 1,
    pageSize: params.pageSize || 20,
    category: params.category || undefined,
    priceMin: params.minPrice || undefined,
    priceMax: params.maxPrice || undefined,
    sortBy: params.sort || '_score',
    sortOrder: 'desc',
  });
}

// 商品详情
export function getProductDetail(id: number): Promise<ApiResponse<Product>> {
  return get(`/products/${id}`);
}

// 搜索建议
export function getSearchSuggestions(keyword: string): Promise<ApiResponse<string[]>> {
  return get('/search/suggest', { keyword });
}
