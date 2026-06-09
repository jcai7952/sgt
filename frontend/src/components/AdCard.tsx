import { ExternalLink } from 'lucide-react';
import { Link } from 'react-router-dom';

interface AdCardProps {
  id: number;
  productId: number;
  title: string;
  imageUrl: string;
  targetUrl?: string;
  position?: 'banner' | 'feed' | 'sidebar';
}

/** 广告卡片 - 展示搜索/推荐中的植入广告 */
export default function AdCard({ id, productId, title, imageUrl, targetUrl, position = 'feed' }: AdCardProps) {
  const href = targetUrl || `/product/${productId}`;

  const containerClass = position === 'banner'
    ? 'relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#FF6B35] to-[#F59E0B] p-6 text-white h-48 flex items-center'
    : position === 'sidebar'
      ? 'relative bg-white rounded-xl border-2 border-dashed border-[#FF6B35]/20 hover:border-[#FF6B35]/40 transition-colors p-4'
      : 'relative bg-white rounded-xl border-2 border-dashed border-[#FF6B35]/15 hover:border-[#FF6B35]/30 transition-all hover:shadow-md p-4';

  return (
    <Link to={href} className={`${containerClass} block group cursor-pointer`}>
      {/* 广告标签 */}
      <span className="absolute top-2 left-2 z-10 px-2 py-0.5 text-[10px] font-medium bg-[#FF6B35]/90 text-white rounded-md backdrop-blur-sm">
        广告
      </span>

      {position === 'banner' ? (
        <div className="flex items-center justify-between w-full">
          <div>
            <h3 className="text-xl font-bold mb-1">{title}</h3>
            <p className="text-white/70 text-sm mb-3">点击查看详情</p>
            <span className="inline-flex items-center gap-1.5 px-4 py-2 bg-white/20 rounded-full text-sm font-medium backdrop-blur-sm group-hover:bg-white/30 transition-colors">
              立即查看 <ExternalLink className="w-3.5 h-3.5" />
            </span>
          </div>
          {imageUrl && (
            <img src={imageUrl} alt={title} className="w-32 h-32 object-cover rounded-xl opacity-90" />
          )}
        </div>
      ) : (
        <div className={position === 'sidebar' ? '' : 'flex gap-3'}>
          {imageUrl && (
            <img src={imageUrl} alt={title} className="w-16 h-16 rounded-lg object-cover flex-shrink-0" />
          )}
          <div className="flex-1 min-w-0">
            <h4 className="text-sm font-semibold text-gray-800 group-hover:text-[#FF6B35] transition-colors truncate">
              {title}
            </h4>
            <p className="text-xs text-gray-400 mt-1">赞助商品</p>
            <span className="inline-flex items-center gap-1 text-xs text-[#FF6B35] mt-2 font-medium">
              查看详情 <ExternalLink className="w-3 h-3" />
            </span>
          </div>
        </div>
      )}
    </Link>
  );
}
