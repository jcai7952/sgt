import { useState } from 'react';
import { SlidersHorizontal, ChevronDown } from 'lucide-react';
import type { SearchFilters } from '../types';

interface Props {
  filters: SearchFilters;
  onChange: (filters: SearchFilters) => void;
  total: number;
}

const CATEGORIES = ['全部', '手机数码', '电脑办公', '家用电器', '服饰鞋包', '美妆护肤', '食品生鲜', '图书文娱', '运动户外'];
const BRANDS = ['全部', 'Apple', '华为', '小米', '三星', '联想', '戴尔', '索尼', '美的'];
const SORT_OPTIONS = [
  { value: '_score', label: '综合排序' },
  { value: 'price_asc', label: '价格从低到高' },
  { value: 'price_desc', label: '价格从高到低' },
  { value: 'sales_desc', label: '销量优先' },
  { value: 'rating_desc', label: '评分优先' },
];

export default function FilterPanel({ filters, onChange, total }: Props) {
  const [expanded, setExpanded] = useState(false);
  const [sortOpen, setSortOpen] = useState(false);

  const currentSort = SORT_OPTIONS.find(s => s.value === filters.sort) || SORT_OPTIONS[0];

  return (
    <div className="bg-white rounded-xl border border-gray-100 shadow-sm">
      {/* 顶部栏：结果数 + 排序 */}
      <div className="flex items-center justify-between px-4 py-3 border-b border-gray-50">
        <span className="text-sm text-gray-500">
          共 <strong className="text-[#FF6B35] font-semibold">{total}</strong> 件商品
        </span>

        <div className="flex items-center gap-3">
          {/* 排序下拉 */}
          <div className="relative">
            <button
              onClick={() => setSortOpen(!sortOpen)}
              className="flex items-center gap-1.5 px-3 py-1.5 text-sm text-gray-600 bg-gray-50 rounded-lg hover:bg-gray-100 transition-colors"
            >
              {currentSort.label}
              <ChevronDown className={`w-3.5 h-3.5 transition-transform ${sortOpen ? 'rotate-180' : ''}`} />
            </button>
            {sortOpen && (
              <div className="absolute right-0 top-full mt-1 bg-white rounded-lg shadow-lg border border-gray-100 py-1 z-20 min-w-[140px]">
                {SORT_OPTIONS.map(opt => (
                  <button
                    key={opt.value}
                    onClick={() => { onChange({ ...filters, sort: opt.value }); setSortOpen(false); }}
                    className={`w-full text-left px-3 py-2 text-sm transition-colors ${
                      filters.sort === opt.value ? 'text-[#FF6B35] bg-[#FFF5F0] font-medium' : 'text-gray-600 hover:bg-gray-50'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* 筛选按钮 */}
          <button
            onClick={() => setExpanded(!expanded)}
            className={`flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-lg transition-colors ${
              expanded ? 'bg-[#FF6B35] text-white' : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
            }`}
          >
            <SlidersHorizontal className="w-3.5 h-3.5" />
            筛选
          </button>
        </div>
      </div>

      {/* 展开的筛选项 */}
      {expanded && (
        <div className="px-4 py-4 space-y-4 animate-in slide-in-from-top-2 duration-200">
          {/* 类目筛选 */}
          <div>
            <h4 className="text-xs font-medium text-gray-400 mb-2">商品类目</h4>
            <div className="flex flex-wrap gap-2">
              {CATEGORIES.map(cat => (
                <button
                  key={cat}
                  onClick={() => onChange({ ...filters, category: cat === '全部' ? '' : cat })}
                  className={`px-3 py-1.5 text-xs rounded-full transition-all ${
                    (cat === '全部' && !filters.category) || filters.category === cat
                      ? 'bg-[#FF6B35] text-white shadow-sm'
                      : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          {/* 品牌筛选 */}
          <div>
            <h4 className="text-xs font-medium text-gray-400 mb-2">品牌</h4>
            <div className="flex flex-wrap gap-2">
              {BRANDS.map(b => (
                <button
                  key={b}
                  onClick={() => onChange({ ...filters, brand: b === '全部' ? '' : b })}
                  className={`px-3 py-1.5 text-xs rounded-full transition-all ${
                    (b === '全部' && !filters.brand) || filters.brand === b
                      ? 'bg-[#FF6B35] text-white shadow-sm'
                      : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
                  }`}
                >
                  {b}
                </button>
              ))}
            </div>
          </div>

          {/* 价格区间 */}
          <div>
            <h4 className="text-xs font-medium text-gray-400 mb-2">价格区间</h4>
            <div className="flex items-center gap-2">
              <input
                type="number"
                placeholder="最低价"
                value={filters.minPrice ?? ''}
                onChange={e => onChange({ ...filters, minPrice: e.target.value ? Number(e.target.value) : undefined })}
                className="w-28 px-3 py-1.5 text-sm border border-gray-200 rounded-lg focus:outline-none focus:border-[#FF6B35] focus:ring-1 focus:ring-[#FF6B35]"
              />
              <span className="text-gray-300">—</span>
              <input
                type="number"
                placeholder="最高价"
                value={filters.maxPrice ?? ''}
                onChange={e => onChange({ ...filters, maxPrice: e.target.value ? Number(e.target.value) : undefined })}
                className="w-28 px-3 py-1.5 text-sm border border-gray-200 rounded-lg focus:outline-none focus:border-[#FF6B35] focus:ring-1 focus:ring-[#FF6B35]"
              />
            </div>
          </div>

          {/* 清除 */}
          <button
            onClick={() => onChange({ category: '', brand: '', minPrice: undefined, maxPrice: undefined, sort: '_score' })}
            className="text-xs text-gray-400 hover:text-[#FF6B35] transition-colors"
          >
            清除所有筛选
          </button>
        </div>
      )}
    </div>
  );
}
