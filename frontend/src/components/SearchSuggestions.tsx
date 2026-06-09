import { useState, useEffect, useRef } from 'react';
import { Search, TrendingUp, History } from 'lucide-react';
import { getSuggestions, getHotWords } from '../services/search';
import type { HotWord } from '../types';

interface Props {
  keyword: string;
  visible: boolean;
  onSelect: (keyword: string) => void;
  onClose: () => void;
}

export default function SearchSuggestions({ keyword, visible, onSelect, onClose }: Props) {
  const [suggestions, setSuggestions] = useState<string[]>([]);
  const [hotWords, setHotWords] = useState<HotWord[]>([]);
  const panelRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!visible) return;

    if (keyword.trim().length > 0) {
      getSuggestions(keyword).then(res => {
        if (res.data && Array.isArray(res.data)) {
          setSuggestions(res.data.slice(0, 8));
        }
      }).catch(() => setSuggestions([]));
    } else {
      setSuggestions([]);
      getHotWords(8).then(res => {
        if (res.data && Array.isArray(res.data)) {
          setHotWords(res.data);
        }
      }).catch(() => setHotWords([]));
    }
  }, [keyword, visible]);

  // 点击外部关闭
  useEffect(() => {
    function handleClick(e: MouseEvent) {
      if (panelRef.current && !panelRef.current.contains(e.target as Node)) {
        onClose();
      }
    }
    if (visible) document.addEventListener('mousedown', handleClick);
    return () => document.removeEventListener('mousedown', handleClick);
  }, [visible, onClose]);

  if (!visible) return null;

  return (
    <div
      ref={panelRef}
      className="absolute top-full left-0 right-0 mt-2 bg-white rounded-xl shadow-2xl border border-gray-100 overflow-hidden z-50 animate-in slide-in-from-top-2 duration-150"
    >
      {suggestions.length > 0 ? (
        /* 自动补全 */
        <div className="py-2">
          <div className="px-4 py-1.5 text-xs text-gray-400 font-medium flex items-center gap-1.5">
            <Search className="w-3.5 h-3.5" /> 搜索建议
          </div>
          {suggestions.map((s, i) => (
            <button
              key={i}
              onClick={() => onSelect(s)}
              className="w-full text-left px-4 py-2.5 text-sm text-gray-700 hover:bg-[#FFF5F0] hover:text-[#FF6B35] transition-colors flex items-center gap-2.5"
            >
              <Search className="w-3.5 h-3.5 text-gray-300 flex-shrink-0" />
              <span className="truncate">{s}</span>
            </button>
          ))}
        </div>
      ) : hotWords.length > 0 ? (
        /* 热搜词 */
        <div className="py-2">
          <div className="px-4 py-1.5 text-xs text-gray-400 font-medium flex items-center gap-1.5">
            <TrendingUp className="w-3.5 h-3.5" /> 热门搜索
          </div>
          {hotWords.map((w) => (
            <button
              key={w.rank}
              onClick={() => onSelect(w.keyword)}
              className="w-full text-left px-4 py-2.5 text-sm hover:bg-[#FFF5F0] transition-colors flex items-center gap-3"
            >
              <span className={`w-5 h-5 rounded-md flex items-center justify-center text-xs font-bold flex-shrink-0 ${
                w.rank <= 3 ? 'bg-[#FF6B35] text-white' : 'bg-gray-100 text-gray-400'
              }`}>
                {w.rank}
              </span>
              <span className="text-gray-700 truncate">{w.keyword}</span>
              <span className="ml-auto text-xs text-gray-400 flex-shrink-0">{w.score.toLocaleString()}次</span>
            </button>
          ))}
        </div>
      ) : null}
    </div>
  );
}
