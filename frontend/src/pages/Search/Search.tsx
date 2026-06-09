import { useState, useEffect, useCallback, useRef } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { Search, SlidersHorizontal } from 'lucide-react';
import { searchProducts } from '../../services/product';
import { getSuggestions } from '../../services/search';
import { trackClick, trackExposure } from '../../utils/tracker';
import { ProductCard, SearchSuggestions, FilterPanel, LoadingSkeleton } from '../../components';
import type { Product, SearchFilters } from '../../types';

export default function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();

  const [keyword, setKeyword] = useState(searchParams.get('keyword') || '');
  const [results, setResults] = useState<Product[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);

  // 建议词
  const [showSuggest, setShowSuggest] = useState(false);
  const [suggestions, setSuggestions] = useState<string[]>([]);

  // 筛选面板
  const [showFilters, setShowFilters] = useState(false);
  const [filters, setFilters] = useState<SearchFilters>({
    category: '',
    brand: '',
    minPrice: undefined,
    maxPrice: undefined,
    sort: '_score',
  });

  // 执行搜索
  const doSearch = useCallback(() => {
    setLoading(true);
    searchProducts({
      keyword: keyword || undefined,
      page: 1,
      pageSize: 20,
      category: filters.category || undefined,
      minPrice: filters.minPrice,
      maxPrice: filters.maxPrice,
      sort: filters.sort,
    })
      .then(res => {
        const data = res.data;
        if (data && Array.isArray(data.records)) {
          setResults((data.records as any[]).map(mapRecord));
          setTotal(data.total || 0);
        } else {
          setResults([]);
          setTotal(0);
        }
      })
      .catch(() => { setResults([]); setTotal(0); })
      .finally(() => setLoading(false));
  }, [keyword, filters]);

  // 将后端 record 映射为前端 Product（兼容 any 类型后端响应）
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const mapRecord = (rec: any): Product => ({
    id: Number(rec.id) || 0,
    name: String(rec.name || ''),
    description: String(rec.description || ''),
    price: Number(rec.price) || 0,
    category: String(rec.category || ''),
    imageUrl: String(rec.imageUrl || ''),
    stock: Number(rec.stock) || 0,
    salesCount: Number(rec.sales) || 0,
    rating: Number(rec.rating) || 0,
  });

  // 曝光埋点
  useEffect(() => {
    if (!loading && results.length > 0) {
      results.forEach((p, i) => trackExposure(p.id, i, 'search'));
    }
  }, [loading, results]);

  // 搜索建议（实时）
  useEffect(() => {
    if (keyword.trim().length < 1) {
      setSuggestions([]);
      return;
    }
    const timer = setTimeout(() => {
      getSuggestions(keyword).then(res => {
        if (res.data && Array.isArray(res.data)) {
          setSuggestions(res.data.slice(0, 8));
        }
      }).catch(() => setSuggestions([]));
    }, 200);
    return () => clearTimeout(timer);
  }, [keyword]);

  // 初始加载 + 筛选变化
  useEffect(() => {
    doSearch();
  }, [doSearch]);

  // 从 URL 参数同步 keyword
  useEffect(() => {
    const kw = searchParams.get('keyword') || '';
    if (kw !== keyword) setKeyword(kw);
  }, [searchParams]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    setSearchParams(keyword ? { keyword } : {});
    doSearch();
  };

  const handleSuggestSelect = (word: string) => {
    setKeyword(word);
    setShowSuggest(false);
    setSearchParams({ keyword: word });
    // 直接触发搜索
    setLoading(true);
    searchProducts({ keyword: word, page: 1, pageSize: 20 })
      .then(res => {
        const data = res.data;
        if (data && Array.isArray(data.records)) {
          setResults(data.records.map(mapRecord));
          setTotal(data.total || 0);
        }
      })
      .finally(() => setLoading(false));
  };

  // 构建展示列表（每 8 条插入 1 条广告位）
  const displayList: (Product | { _ad: true; _pos: number })[] =
    results.flatMap((p, i) => {
      const list: (Product | { _ad: true; _pos: number })[] = [p];
      if ((i + 1) % 8 === 0) {
        list.push({ _ad: true, _pos: i });
      }
      return list;
    });

  return (
    <div className="min-h-screen bg-[#F8F9FA]">
      {/* 顶部搜索栏 */}
      <header className="sticky top-0 z-50 bg-white/95 backdrop-blur-md border-b border-gray-100 shadow-sm">
        <div className="max-w-6xl mx-auto px-4 h-16 flex items-center gap-4">
          <a href="/" className="text-lg font-bold bg-gradient-to-r from-[#FF6B35] to-[#1A1A2E] text-transparent bg-clip-text flex-shrink-0">
            SGT商城
          </a>

          {/* 搜索框 + 建议下拉 */}
          <div className="flex-1 max-w-xl relative">
            <form onSubmit={handleSearch} className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
              <input
                value={keyword}
                onChange={e => { setKeyword(e.target.value); setShowSuggest(true); }}
                onFocus={() => setShowSuggest(true)}
                placeholder="搜索商品、品牌..."
                className="w-full pl-9 pr-4 py-2 text-sm border border-gray-200 rounded-full focus:outline-none focus:border-[#FF6B35] focus:ring-1 focus:ring-[#FF6B35] transition-all"
              />
              <button
                type="submit"
                className="absolute right-1 top-1/2 -translate-y-1/2 px-3 py-1 bg-[#FF6B35] text-white text-xs rounded-full hover:bg-[#E55A2B] transition-colors"
              >
                搜索
              </button>
            </form>

            {/* 建议下拉面板 */}
            <SearchSuggestions
              keyword={keyword}
              visible={showSuggest}
              onSelect={handleSuggestSelect}
              onClose={() => setShowSuggest(false)}
            />
          </div>
        </div>
      </header>

      <div className="max-w-6xl mx-auto px-4 py-4">
        {/* 筛选面板 */}
        <FilterPanel filters={filters} onChange={setFilters} total={total} />

        {/* 结果统计 */}
        <div className="flex items-center justify-between mb-4">
          <p className="text-sm text-gray-500">
            共 <strong className="text-[#FF6B35]">{total.toLocaleString()}</strong> 件商品
            {keyword && <>, 关键词 "<span className="text-[#FF6B35]">{keyword}</span>"</>}
          </p>
        </div>

        {/* 商品网格 */}
        {loading ? (
          <LoadingSkeleton count={8} />
        ) : (
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {displayList.map((item, idx) => {
              if ('_ad' in item) {
                // 广告占位
                const adIdx = Math.floor(idx / 2) + 1;
                return (
                  <div key={`ad-${idx}`} className="col-span-2 bg-gradient-to-r from-[#FF6B35]/5 to-[#F59E0B]/5 border border-[#FF6B35]/20 rounded-xl p-4 flex items-center gap-4">
                    <div className="w-12 h-12 rounded-lg bg-gradient-to-br from-[#FF6B35] to-[#F59E0B] flex items-center justify-center text-white text-lg flex-shrink-0">
                      🎯
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 mb-1">
                        <span className="ad-badge">广告</span>
                        <span className="text-sm font-medium text-[#1A1A2E] truncate">精选推荐 {adIdx}</span>
                      </div>
                      <p className="text-xs text-gray-500 truncate">优质商品，限时优惠中</p>
                    </div>
                    <button
                      onClick={() => navigate(`/product/${results[idx % results.length]?.id || 1}`)}
                      className="px-4 py-1.5 text-xs font-medium bg-[#FF6B35] text-white rounded-full hover:bg-[#E55A2B] transition-colors flex-shrink-0"
                    >
                      去看看
                    </button>
                  </div>
                );
              }

              return (
                <ProductCard
                  key={(item as Product).id}
                  product={item as Product}
                  index={idx}
                  onClick={(p, i) => trackClick(p.id, i, 'search')}
                />
              );
            })}
          </div>
        )}

        {/* 空状态 */}
        {!loading && results.length === 0 && (
          <div className="text-center py-20">
            <div className="text-6xl mb-4">📦</div>
            <p className="text-gray-400 mb-2">未找到相关商品</p>
            <p className="text-sm text-gray-300">试试其他关键词或调整筛选条件</p>
          </div>
        )}
      </div>
    </div>
  );
}
