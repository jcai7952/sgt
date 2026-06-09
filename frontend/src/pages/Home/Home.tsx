import { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ChevronLeft, ChevronRight, TrendingUp, Sparkles } from 'lucide-react';
import { getRecommendations } from '../../services/recommend';
import { trackExposure, trackClick } from '../../utils/tracker';
import { ProductCard, SearchBar, LoadingSkeleton } from '../../components';
import type { Product } from '../../types';

const BANNER_SLIDES = [
  { id: 1, title: '618年中大促', subtitle: '全场低至5折', bg: 'from-[#FF6B35] to-[#F59E0B]', image: '🏷️' },
  { id: 2, title: '新品首发', subtitle: '最新智能设备上线', bg: 'from-[#16213E] to-[#1A1A2E]', image: '🚀' },
  { id: 3, title: '限时秒杀', subtitle: '每天10点准时开抢', bg: 'from-[#EF4444] to-[#FF6B35]', image: '⚡' },
];

// 将后端推荐项映射为前端商品格式
const mapRecommendItemToProduct = (item: {
  productId: number;
  productName: string;
  price: number;
  imageUrl: string;
  score: number;
  reason: string;
}): Product => ({
  id: item.productId,
  name: item.productName,
  description: item.reason || '',
  price: item.price,
  category: '',
  imageUrl: item.imageUrl || '',
  stock: 0,
  salesCount: 0,
  rating: item.score || 0,
});

export default function Home() {
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState('');
  const [currentSlide, setCurrentSlide] = useState(0);
  const [recommendations, setRecommendations] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const carouselRef = useRef<ReturnType<typeof setInterval>>();

  useEffect(() => {
    setLoading(true);
    getRecommendations()
      .then(res => {
        const data = res.data;
        if (data && Array.isArray(data)) {
          setRecommendations(data.map(mapRecommendItemToProduct));
        } else {
          setRecommendations([]);
        }
      })
      .catch(() => {
        setRecommendations([]);
      })
      .finally(() => setLoading(false));
  }, []);

  // 商品列表加载后触发曝光埋点
  useEffect(() => {
    if (!loading && recommendations.length > 0) {
      recommendations.forEach((product, index) => {
        trackExposure(product.id, index, 'home');
      });
    }
  }, [loading, recommendations]);

  useEffect(() => {
    carouselRef.current = setInterval(() => {
      setCurrentSlide((prev) => (prev + 1) % BANNER_SLIDES.length);
    }, 4000);
    return () => { if (carouselRef.current) clearInterval(carouselRef.current); };
  }, []);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (keyword.trim()) {
      navigate(`/search?keyword=${encodeURIComponent(keyword.trim())}`);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8F9FA]">
      {/* 顶部搜索栏 */}
      <header className="sticky top-0 z-50 bg-white/95 backdrop-blur-md border-b border-gray-100 shadow-sm">
        <div className="max-w-6xl mx-auto px-4 h-16 flex items-center justify-between">
          <Link to="/" className="flex items-center gap-2">
            <div className="w-9 h-9 rounded-lg bg-gradient-to-br from-[#FF6B35] to-[#F59E0B] flex items-center justify-center">
              <Sparkles className="w-5 h-5 text-white" />
            </div>
            <span className="text-xl font-bold bg-gradient-to-r from-[#FF6B35] to-[#1A1A2E] text-transparent bg-clip-text">
              SGT商城
            </span>
          </Link>

          <div className="flex-1 max-w-xl mx-8">
            <SearchBar value={keyword} onChange={setKeyword} onSubmit={handleSearch} />
          </div>

          <Link
            to="/admin"
            className="px-4 py-2 text-sm font-medium text-[#1A1A2E] hover:text-[#FF6B35] transition-colors"
          >
            管理后台
          </Link>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 pt-6 pb-20">
        {/* 广告轮播 */}
        <section className="mb-8 relative overflow-hidden rounded-2xl h-64 group">
          <div className="flex transition-transform duration-500 ease-out h-full" style={{ transform: `translateX(-${currentSlide * 100}%)` }}>
            {BANNER_SLIDES.map((slide) => (
              <div key={slide.id} className={`min-w-full h-full bg-gradient-to-r ${slide.bg} flex items-center px-16 relative overflow-hidden`}>
                <div className="flex-1 z-10">
                  <span className="inline-block px-3 py-1 mb-3 text-xs font-medium text-white/80 bg-white/15 rounded-full">
                    广告
                  </span>
                  <h2 className="text-3xl font-bold text-white mb-2">{slide.title}</h2>
                  <p className="text-lg text-white/80">{slide.subtitle}</p>
                  <button className="mt-4 px-6 py-2 bg-white text-[#FF6B35] text-sm font-semibold rounded-full hover:shadow-xl transition-all">
                    立即抢购
                  </button>
                </div>
                <div className="text-8xl opacity-30 absolute right-16">{slide.image}</div>
              </div>
            ))}
          </div>

          <button
            onClick={() => setCurrentSlide((p) => (p - 1 + BANNER_SLIDES.length) % BANNER_SLIDES.length)}
            className="absolute left-3 top-1/2 -translate-y-1/2 w-9 h-9 bg-white/80 rounded-full flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity shadow-lg"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>
          <button
            onClick={() => setCurrentSlide((p) => (p + 1) % BANNER_SLIDES.length)}
            className="absolute right-3 top-1/2 -translate-y-1/2 w-9 h-9 bg-white/80 rounded-full flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity shadow-lg"
          >
            <ChevronRight className="w-5 h-5" />
          </button>

          <div className="absolute bottom-4 left-1/2 -translate-x-1/2 flex gap-2">
            {BANNER_SLIDES.map((_, i) => (
              <button
                key={i}
                onClick={() => setCurrentSlide(i)}
                className={`w-2 h-2 rounded-full transition-all ${i === currentSlide ? 'bg-white w-6' : 'bg-white/40'}`}
              />
            ))}
          </div>
        </section>

        {/* 热门推荐 */}
        <section>
          <div className="flex items-center gap-2 mb-5">
            <TrendingUp className="w-5 h-5 text-[#FF6B35]" />
            <h2 className="text-xl font-bold text-[#1A1A2E]">为你推荐</h2>
            <span className="text-xs text-gray-400">基于你的浏览偏好</span>
          </div>

          {loading ? (
            <LoadingSkeleton count={8} />
          ) : (
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              {recommendations.map((product, index) => (
                <ProductCard
                  key={product.id}
                  product={product}
                  index={index}
                  showHotBadge
                  onClick={(p, i) => trackClick(p.id, i, 'home')}
                />
              ))}
            </div>
          )}
        </section>
      </main>
    </div>
  );
}
