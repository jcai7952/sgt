import { useState, useEffect } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Heart, ShoppingCart, Star, Shield, Truck, RefreshCw } from 'lucide-react';
import { getProductDetail } from '../../services/product';
import { getRelatedProducts } from '../../services/recommend';
import { trackExposure, trackFavorite, trackAddCart, trackPurchase, trackClick } from '../../utils/tracker';
import { LoadingSkeleton, ProductCard } from '../../components';
import type { Product } from '../../types';

export default function ProductDetail() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [product, setProduct] = useState<Product | null>(null);
  const [relatedProducts, setRelatedProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [quantity, setQuantity] = useState(1);
  const [selectedImage, setSelectedImage] = useState(0);
  const [liked, setLiked] = useState(false);

  useEffect(() => {
    if (!id) return;

    setLoading(true);
    const pid = parseInt(id);

    // 获取商品详情
    getProductDetail(pid)
      .then(res => {
        const data = res.data;
        if (data) {
          setProduct(data);
        }
      })
      .catch(() => {
        setProduct(null);
      });

    // 获取相关推荐
    getRelatedProducts(pid)
      .then(res => {
        const data = res.data;
        if (data && Array.isArray(data)) {
          // 将 RecommendItem 映射为 Product
          const mapped = data.map((item: { productId: number; productName: string; price: number; imageUrl: string; score: number; reason: string }) => ({
            id: item.productId,
            name: item.productName,
            description: item.reason || '',
            price: item.price,
            category: '',
            imageUrl: item.imageUrl || '',
            stock: 0,
            salesCount: 0,
            rating: item.score || 0,
          }));
          setRelatedProducts(mapped);
        }
      })
      .catch(() => {
        setRelatedProducts([]);
      })
      .finally(() => setLoading(false));
  }, [id]);

  // 商品详情加载后触发浏览曝光埋点
  useEffect(() => {
    if (product) {
      trackExposure(product.id, 0, 'detail');
    }
  }, [product]);

  if (loading) {
    return (
      <div className="min-h-screen bg-[#F8F9FA]">
        <LoadingSkeleton mode="detail" />
      </div>
    );
  }

  if (!product) {
    return (
      <div className="min-h-screen bg-[#F8F9FA] flex items-center justify-center">
        <div className="text-center">
          <p className="text-gray-400 text-lg mb-4">商品未找到</p>
          <Link to="/" className="text-[#FF6B35] hover:underline">返回首页</Link>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#F8F9FA]">
      {/* 顶部导航 */}
      <header className="sticky top-0 z-50 bg-white/95 backdrop-blur-md border-b border-gray-100 shadow-sm">
        <div className="max-w-6xl mx-auto px-4 h-14 flex items-center gap-4">
          <button onClick={() => navigate(-1)} className="p-1.5 hover:bg-gray-100 rounded-full transition-colors">
            <ArrowLeft className="w-5 h-5" />
          </button>
          <Link to="/" className="text-lg font-bold bg-gradient-to-r from-[#FF6B35] to-[#1A1A2E] text-transparent bg-clip-text">
            SGT商城
          </Link>
        </div>
      </header>

      <div className="max-w-6xl mx-auto px-4 py-8">
        <div className="flex flex-col lg:flex-row gap-8">
          {/* 左侧 - 商品图 */}
          <div className="lg:w-[450px] flex-shrink-0">
            <div className="sticky top-24">
              <div className="bg-white rounded-2xl overflow-hidden mb-3 shadow-sm">
                <img
                  src={product.imageUrl}
                  alt={product.name}
                  className="w-full aspect-square object-cover"
                />
              </div>
              <div className="flex gap-2">
                {[0, 1, 2, 3].map((i) => (
                  <button
                    key={i}
                    onClick={() => setSelectedImage(i)}
                    className={`w-20 h-20 rounded-lg overflow-hidden border-2 transition-all ${
                      selectedImage === i ? 'border-[#FF6B35]' : 'border-gray-200'
                    }`}
                  >
                    <img src={product.imageUrl} alt="" className="w-full h-full object-cover" />
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* 右侧 - 商品信息 */}
          <div className="flex-1 min-w-0">
            <div className="bg-white rounded-2xl p-6 shadow-sm">
              {/* 标题和标签 */}
              <div className="flex items-start gap-3 mb-3">
                <h1 className="text-2xl font-bold text-[#1A1A2E] flex-1">{product.name}</h1>
                <button
                  onClick={() => {
                    setLiked(!liked);
                    if (!liked && product) trackFavorite(product.id, 'detail');
                  }}
                  className={`p-2 rounded-full transition-all ${liked ? 'text-red-500 bg-red-50' : 'text-gray-300 hover:text-red-400'}`}
                >
                  <Heart className={`w-5 h-5 ${liked ? 'fill-red-500' : ''}`} />
                </button>
              </div>

              <div className="flex items-center gap-3 mb-4">
                <div className="flex items-center gap-1">
                  {Array.from({ length: 5 }).map((_, i) => (
                    <Star
                      key={i}
                      className={`w-4 h-4 ${i < Math.round(product.rating || 0) ? 'text-[#F59E0B] fill-[#F59E0B]' : 'text-gray-200'}`}
                    />
                  ))}
                </div>
                <span className="text-sm text-gray-500">已售 {product.salesCount}</span>
              </div>

              {/* 价格 */}
              <div className="bg-gradient-to-r from-[#FFF5F0] to-[#FFF8F5] rounded-xl p-4 mb-5">
                <div className="flex items-baseline gap-2">
                  <span className="text-3xl font-bold text-[#FF6B35]">¥{product.price}</span>
                  <span className="text-sm text-gray-400 line-through">¥{Math.round(product.price * 1.3)}</span>
                  <span className="text-xs text-white bg-[#FF6B35] px-2 py-0.5 rounded-full">直降30%</span>
                </div>
              </div>

              {/* 描述 */}
              <p className="text-sm text-gray-600 leading-relaxed mb-6">{product.description}</p>

              {/* 服务保障 */}
              <div className="flex gap-6 mb-6 pb-6 border-b border-gray-100">
                <div className="flex items-center gap-1.5 text-xs text-gray-500">
                  <Shield className="w-4 h-4 text-[#10B981]" /> 正品保障
                </div>
                <div className="flex items-center gap-1.5 text-xs text-gray-500">
                  <Truck className="w-4 h-4 text-[#10B981]" /> 包邮
                </div>
                <div className="flex items-center gap-1.5 text-xs text-gray-500">
                  <RefreshCw className="w-4 h-4 text-[#10B981]" /> 7天无理由
                </div>
              </div>

              {/* 数量 + 购买 */}
              <div className="flex items-center gap-3">
                <div className="flex items-center border border-gray-200 rounded-lg">
                  <button
                    onClick={() => setQuantity(Math.max(1, quantity - 1))}
                    className="w-9 h-9 flex items-center justify-center text-gray-500 hover:bg-gray-50 transition-colors"
                  >
                    -
                  </button>
                  <span className="w-12 h-9 flex items-center justify-center text-sm font-medium">{quantity}</span>
                  <button
                    onClick={() => setQuantity(Math.min(product.stock, quantity + 1))}
                    className="w-9 h-9 flex items-center justify-center text-gray-500 hover:bg-gray-50 transition-colors"
                  >
                    +
                  </button>
                </div>
                <span className="text-xs text-gray-400">库存 {product.stock} 件</span>
              </div>

              <div className="flex gap-3 mt-4">
                <button
                  onClick={() => product && trackPurchase(product.id, 'detail')}
                  className="flex-1 h-12 bg-gradient-to-r from-[#FF6B35] to-[#E55A2B] text-white font-semibold rounded-xl hover:shadow-lg hover:scale-[1.02] transition-all"
                >
                  立即购买
                </button>
                <button
                  onClick={() => product && trackAddCart(product.id, 'detail')}
                  className="flex items-center gap-2 px-6 h-12 border-2 border-[#FF6B35] text-[#FF6B35] font-semibold rounded-xl hover:bg-[#FF6B35]/5 transition-all"
                >
                  <ShoppingCart className="w-5 h-5" />
                  加入购物车
                </button>
              </div>
            </div>

            {/* 详情页广告位 */}
            <div className="mt-4 bg-gradient-to-r from-[#16213E] to-[#1A1A2E] rounded-xl p-4 flex items-center gap-4">
              <span className="text-3xl">🎧</span>
              <div className="flex-1">
                <div className="flex items-center gap-2 mb-1">
                  <span className="ad-badge">广告</span>
                  <span className="text-sm font-medium text-white">无线降噪耳机Pro版</span>
                </div>
                <p className="text-xs text-white/60">ANC主动降噪 · 40小时续航 · 新品首发立减100</p>
              </div>
              <Link
                to="/product/3"
                className="px-4 py-1.5 text-xs font-medium bg-white text-[#16213E] rounded-full hover:bg-gray-100 transition-colors"
              >
                去看看
              </Link>
            </div>
          </div>
        </div>

        {/* 相关推荐 */}
        <section className="mt-12">
          <h2 className="text-lg font-bold text-[#1A1A2E] mb-4">相关推荐</h2>
          <div className="flex gap-3 overflow-x-auto pb-3 scrollbar-hide">
            {relatedProducts.map((item, index) => (
              <div key={item.id} className="flex-shrink-0 w-40">
                <ProductCard
                  product={item}
                  index={index}
                  onClick={(p, i) => trackClick(p.id, i, 'detail_related')}
                />
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
