// 商品
export interface Product {
  id: number;
  name: string;
  description: string;
  price: number;
  category: string;
  imageUrl: string;
  stock: number;
  salesCount?: number;
  rating?: number;
}

// 广告
export interface Ad {
  id: number;
  productId: number;
  title: string;
  imageUrl: string;
  bid: number;
  pCtr: number;
  eCpm: number;
  status: number; // 0-待审核 1-投放中 2-暂停 3-结束
  position: string; // banner / feed / sidebar
  startTime: string;
  endTime: string;
  product?: Product;
}

// 推荐结果
export interface RecommendItem {
  product: Product;
  score: number;
  reason: string;
}

// 用户行为
export interface UserBehavior {
  id?: number;
  userId: number;
  itemId: number;
  behaviorType: number; // 1-曝光 2-点击 3-收藏 4-加购 5-购买
  timestamp?: string;
  page?: string;
  position?: number;
}

// 搜索结果
export interface SearchResult {
  products: Product[];
  total: number;
  page: number;
  pageSize: number;
  took: number;
  suggestions: string[];
  ads: Ad[];
}

// 分页参数
export interface PageParams {
  page: number;
  pageSize: number;
}

// 通用响应
export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

// 报表数据
export interface ReportData {
  exposureCount: number;
  clickCount: number;
  ctr: number;
  avgEcpm: number;
  totalCost: number;
  dailyStats: DailyStat[];
}

export interface DailyStat {
  date: string;
  exposure: number;
  click: number;
  ctr: number;
  ecpm: number;
}

// AB 测试
export interface ABTest {
  id: number;
  name: string;
  status: number; // 0-草稿 1-运行中 2-已结束
  groupA: ExperimentGroup;
  groupB: ExperimentGroup;
  trafficRatio: number; // A组流量比例
  startTime: string;
  endTime: string;
}

export interface ExperimentGroup {
  name: string;
  adStrategy: string;
  bidRatio: number;
  exposure: number;
  click: number;
  ctr: number;
  ecpm: number;
}

// ========== 搜索扩展 ==========

/** 搜索建议（关联词聚合） */
export interface SearchSuggestions {
  categories: string[];
  brands: string[];
}

/** 热搜词 */
export interface HotWord {
  rank: number;
  keyword: string;
  score: number;
}

/** 搜索分析数据 */
export interface SearchAnalytics {
  hotWordCount: number;
  zeroResultCount: number;
}

/** 搜索筛选条件 */
export interface SearchFilters {
  category: string;
  brand: string;
  minPrice: number | undefined;
  maxPrice: number | undefined;
  sort: string;
}

// ========== 购物车/订单 ==========

/** 购物车项 */
export interface CartItem {
  id: number;
  productId: number;
  productName: string;
  price: number;
  imageUrl: string;
  quantity: number;
  checked: boolean;
  stock: number;
}

/** 订单摘要 */
export interface OrderInfo {
  id: number;
  orderNo: string;
  totalAmount: number;
  status: number;
  statusText: string;
  address: string;
  payType: string;
  payTime: string;
  createTime: string;
}

/** 订单详情 */
export interface OrderDetail extends OrderInfo {
  items: OrderItemInfo[];
}

/** 订单商品项 */
export interface OrderItemInfo {
  id: number;
  productId: number;
  productName: string;
  price: number;
  quantity: number;
  imageUrl?: string;
}

// ========== 管理后台扩展 ==========

/** 推广计划 */
export interface Campaign {
  id: number;
  productId: number;
  bid: number;
  status: number;
  statusText: string;
  startTime: string;
  endTime: string;
  dailyBudget?: number;
  priority?: number;
  performance?: CampaignPerformance;
}

/** 推广计划效果 */
export interface CampaignPerformance {
  impressions: number;
  clicks: number;
  ctr: number;
  cvr: number;
  cost: number;
}

/** 仪表盘核心指标 */
export interface DashboardMetrics {
  totalProducts: number;
  totalOrders: number;
  totalRevenue: number;
  totalUsers: number;
  todayExposure: number;
  todayClick: number;
  todayCtr: number;
  todayEcpm: number;
  searchCount: number;
  conversionRate: number;
}

/** 搜索词排名项 */
export interface KeywordRank {
  keyword: string;
  count: number;
  ctr: number;
}

// ========== 用户 ==========

/** 用户画像数据 */
export interface UserProfileInfo {
  tagVector: Record<string, number>;
  preferCategories: string[];
  categoryPreference: Record<string, number>;
  brandPreference: Record<string, number>;
  avgPrice: number;
  behaviorCount: number;
  lastActiveTime: string;
}
