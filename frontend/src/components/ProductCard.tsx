import { Link } from 'react-router-dom';
import type { Product } from '../types';

interface ProductCardProps {
  product: Product;
  index?: number;
  /** 商品点击回调，用于埋点 */
  onClick?: (product: Product, index: number) => void;
  /** 展示模式：grid（方形卡片）| list（横向条目） */
  mode?: 'grid' | 'list';
  /** 是否在左上角显示角标（前3个展示"热卖"） */
  showHotBadge?: boolean;
}

function RatingStars({ rating = 0 }: { rating?: number }) {
  return (
    <div className="flex items-center gap-0.5">
      {Array.from({ length: 5 }).map((_, i) => (
        <span key={i} className={`text-xs ${i < Math.round(rating) ? 'text-[#F59E0B]' : 'text-gray-300'}`}>
          ★
        </span>
      ))}
    </div>
  );
}

export default function ProductCard({
  product,
  index = 0,
  onClick,
  mode = 'grid',
  showHotBadge = false,
}: ProductCardProps) {
  if (mode === 'list') {
    return (
      <Link
        to={`/product/${product.id}`}
        onClick={() => onClick?.(product, index)}
        className="flex gap-3 bg-white rounded-xl p-3 hover:shadow-md transition-shadow group"
      >
        <div className="w-20 h-20 rounded-lg overflow-hidden bg-gray-100 flex-shrink-0">
          <img
            src={product.imageUrl}
            alt={product.name}
            className="w-full h-full object-cover group-hover:scale-110 transition-transform duration-500"
            loading="lazy"
          />
        </div>
        <div className="flex-1 min-w-0">
          <h3 className="text-sm font-medium text-[#1A1A2E] line-clamp-2 mb-1 group-hover:text-[#FF6B35] transition-colors">
            {product.name}
          </h3>
          <RatingStars rating={product.rating} />
          <div className="flex items-baseline gap-1 mt-1">
            <span className="text-base font-bold text-[#FF6B35]">¥{product.price}</span>
            <span className="text-xs text-gray-400">已售{product.salesCount}</span>
          </div>
        </div>
      </Link>
    );
  }

  return (
    <Link
      to={`/product/${product.id}`}
      onClick={() => onClick?.(product, index)}
      className="product-card-hover bg-white rounded-xl overflow-hidden group cursor-pointer block"
    >
      <div className="relative aspect-square overflow-hidden bg-gray-100">
        <img
          src={product.imageUrl}
          alt={product.name}
          className="w-full h-full object-cover group-hover:scale-110 transition-transform duration-500"
          loading="lazy"
        />
        {showHotBadge && index < 3 && (
          <span className="absolute top-2 left-2 px-2 py-0.5 text-[10px] font-semibold rounded-full bg-gradient-to-r from-[#FF6B35] to-[#F59E0B] text-white">
            热卖
          </span>
        )}
        {product.rating && product.rating >= 4.8 && (
          <span className="absolute top-2 right-2 px-2 py-0.5 text-[10px] font-semibold rounded-full bg-[#10B981] text-white">
            好评
          </span>
        )}
      </div>
      <div className="p-3">
        <h3 className="text-sm font-medium text-[#1A1A2E] line-clamp-2 mb-1 group-hover:text-[#FF6B35] transition-colors">
          {product.name}
        </h3>
        <div className="flex items-center gap-1 mb-1.5">
          <RatingStars rating={product.rating} />
          <span className="text-xs text-gray-400 ml-1">已售{product.salesCount}</span>
        </div>
        <div className="flex items-baseline gap-1">
          <span className="text-lg font-bold text-[#FF6B35]">¥{product.price}</span>
          {product.price > 1000 && (
            <span className="text-xs text-gray-400 line-through">¥{Math.round(product.price * 1.3)}</span>
          )}
        </div>
      </div>
    </Link>
  );
}
