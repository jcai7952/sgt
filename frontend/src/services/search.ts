import { get, post } from './api';
import type { ApiResponse, SearchSuggestions, HotWord, SearchAnalytics } from '../types';

export type { HotWord };

/** 搜索建议（自动补全） */
export function getSuggestions(keyword: string): Promise<ApiResponse<string[]>> {
  return get('/search/suggest', { keyword });
}

/** 热门搜索词 */
export function getHotWords(limit?: number): Promise<ApiResponse<HotWord[]>> {
  return get('/search/hotwords', { limit: limit || 10 });
}

/** 拼写纠错 */
export function spellCheck(keyword: string): Promise<ApiResponse<{ original: string; corrected: string }>> {
  return get('/search/spellcheck', { keyword });
}

/** 关联搜索词 */
export function getRelatedTerms(keyword: string): Promise<ApiResponse<SearchSuggestions>> {
  return get('/search/related', { keyword });
}

/** 搜索分析：热搜榜 */
export function getTopHotWords(limit?: number): Promise<ApiResponse<HotWord[]>> {
  return get('/search/analytics/hotwords', { limit: limit || 20 });
}

/** 搜索分析：零结果词 */
export function getZeroResultWords(limit?: number): Promise<ApiResponse<HotWord[]>> {
  return get('/search/analytics/zero-results', { limit: limit || 20 });
}

/** 搜索分析：统计摘要 */
export function getSearchStats(): Promise<ApiResponse<SearchAnalytics>> {
  return get('/search/analytics/stats');
}

/** 搜索分析：类目分布 */
export function getCategoryDistribution(keyword?: string): Promise<ApiResponse<Record<string, number>>> {
  return get('/search/analytics/category-dist', { keyword: keyword || '' });
}
