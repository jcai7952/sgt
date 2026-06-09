import { Search } from 'lucide-react';

interface SearchBarProps {
  value: string;
  onChange: (value: string) => void;
  onSubmit: (e: React.FormEvent) => void;
  placeholder?: string;
  size?: 'sm' | 'md';
}

export default function SearchBar({
  value,
  onChange,
  onSubmit,
  placeholder = '搜索商品...',
  size = 'md',
}: SearchBarProps) {
  const heightClass = size === 'sm' ? 'h-10' : 'h-11';
  const iconSizeClass = size === 'sm' ? 'w-4 h-4' : 'w-5 h-5';
  const btnClass = size === 'sm'
    ? 'h-8 px-4 text-xs right-1'
    : 'h-8 px-5 text-sm right-1.5';

  return (
    <form onSubmit={onSubmit} className="w-full">
      <div className="relative group">
        <input
          type="text"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          className={`w-full ${heightClass} pl-12 pr-16 rounded-full border-2 border-gray-200 bg-gray-50
            focus:border-[#FF6B35] focus:bg-white focus:outline-none transition-all
            group-hover:border-[#FF6B35]/50 text-sm`}
        />
        <Search
          className={`absolute left-4 top-1/2 -translate-y-1/2 ${iconSizeClass} text-gray-400 group-hover:text-[#FF6B35] transition-colors`}
        />
        <button
          type="submit"
          className={`absolute top-1/2 -translate-y-1/2 ${btnClass} bg-gradient-to-r from-[#FF6B35] to-[#F59E0B] text-white font-medium rounded-full hover:shadow-lg hover:scale-105 transition-all`}
        >
          搜索
        </button>
      </div>
    </form>
  );
}
