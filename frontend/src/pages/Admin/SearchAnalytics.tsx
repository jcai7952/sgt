import { useEffect, useState } from 'react';
import { Search, TrendingUp, AlertTriangle, PieChart, BarChart3 } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, PieChart as RePieChart, Pie, Cell, Legend } from 'recharts';
import * as searchService from '../../services/search';

const COLORS = ['#FF6B35', '#F59E0B', '#10B981', '#3B82F6', '#8B5CF6', '#EC4899', '#14B8A6'];

export default function SearchAnalytics() {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [stats, setStats] = useState<{ hotWordCount: number; zeroResultCount: number }>({ hotWordCount: 0, zeroResultCount: 0 });
  const [hotWords, setHotWords] = useState<searchService.HotWord[]>([]);
  const [zeroResultWords, setZeroResultWords] = useState<searchService.HotWord[]>([]);
  const [categoryDist, setCategoryDist] = useState<Record<string, number>>({});
  const [tab, setTab] = useState<'hotwords' | 'zero' | 'category'>('hotwords');

  const fetchAll = async () => {
    setLoading(true);
    setError('');
    try {
      const [statsRes, hotRes, zeroRes, catRes] = await Promise.all([
        searchService.getSearchStats(),
        searchService.getTopHotWords(20),
        searchService.getZeroResultWords(20),
        searchService.getCategoryDistribution(),
      ]);
      setStats(statsRes.data);
      setHotWords(hotRes.data);
      setZeroResultWords(zeroRes.data);
      setCategoryDist(catRes.data);
    } catch (e) {
      setError('加载搜索分析数据失败，请确保后端服务已启动');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchAll(); }, []);

  const categoryChartData = Object.entries(categoryDist)
    .map(([name, value]) => ({ name, value }))
    .sort((a, b) => b.value - a.value);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-10 w-10 border-2 border-[#FF6B35] border-t-transparent" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="text-center py-16">
        <div className="text-5xl mb-4">🔍</div>
        <p className="text-gray-500 text-lg mb-4">{error}</p>
        <button onClick={fetchAll} className="px-6 py-2.5 bg-[#FF6B35] text-white rounded-lg hover:bg-[#E55A2B] transition-colors">
          重试
        </button>
      </div>
    );
  }

  return (
    <div className="p-6 space-y-6">
      {/* 标题 */}
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-[#1A1A2E]">搜索分析</h1>
        <button onClick={fetchAll} className="flex items-center gap-2 px-4 py-2 text-sm text-gray-500 hover:text-[#FF6B35] transition-colors">
          <Search className="w-4 h-4" /> 刷新数据
        </button>
      </div>

      {/* 核心指标卡片 */}
      <div className="grid grid-cols-4 gap-4">
        <div className="bg-white rounded-xl p-5 border border-gray-100 shadow-sm">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-lg bg-green-50 flex items-center justify-center">
              <TrendingUp className="w-5 h-5 text-green-500" />
            </div>
            <span className="text-sm text-gray-500">热搜词总数</span>
          </div>
          <p className="text-3xl font-bold text-[#1A1A2E]">{stats.hotWordCount}</p>
        </div>
        <div className="bg-white rounded-xl p-5 border border-gray-100 shadow-sm">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-lg bg-red-50 flex items-center justify-center">
              <AlertTriangle className="w-5 h-5 text-red-500" />
            </div>
            <span className="text-sm text-gray-500">零结果词数</span>
          </div>
          <p className="text-3xl font-bold text-[#1A1A2E]">{stats.zeroResultCount}</p>
        </div>
        <div className="bg-white rounded-xl p-5 border border-gray-100 shadow-sm">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-lg bg-blue-50 flex items-center justify-center">
              <Search className="w-5 h-5 text-blue-500" />
            </div>
            <span className="text-sm text-gray-500">热词搜索量</span>
          </div>
          <p className="text-3xl font-bold text-[#1A1A2E]">
            {hotWords.reduce((s, w) => s + w.score, 0).toFixed(0)}
          </p>
        </div>
        <div className="bg-white rounded-xl p-5 border border-gray-100 shadow-sm">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-lg bg-purple-50 flex items-center justify-center">
              <PieChart className="w-5 h-5 text-purple-500" />
            </div>
            <span className="text-sm text-gray-500">涉及类目数</span>
          </div>
          <p className="text-3xl font-bold text-[#1A1A2E]">{Object.keys(categoryDist).length}</p>
        </div>
      </div>

      {/* Tab 切换 */}
      <div className="flex border-b border-gray-200">
        {([
          { key: 'hotwords' as const, label: '热搜词榜', icon: TrendingUp },
          { key: 'zero' as const, label: '零结果词', icon: AlertTriangle },
          { key: 'category' as const, label: '类目分布', icon: PieChart },
        ]).map(({ key, label, icon: Icon }) => (
          <button
            key={key}
            onClick={() => setTab(key)}
            className={`flex items-center gap-2 px-5 py-3 text-sm font-medium border-b-2 transition-all ${
              tab === key
                ? 'border-[#FF6B35] text-[#FF6B35]'
                : 'border-transparent text-gray-500 hover:text-gray-700'
            }`}
          >
            <Icon className="w-4 h-4" /> {label}
          </button>
        ))}
      </div>

      {/* Tab 内容 */}
      {tab === 'hotwords' && (
        <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
          <h3 className="text-lg font-semibold text-[#1A1A2E] mb-4">热门搜索词 TOP 20</h3>
          {hotWords.length === 0 ? (
            <div className="text-center py-12 text-gray-400">暂无热搜数据</div>
          ) : (
            <div className="h-80">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={hotWords} layout="vertical" margin={{ top: 0, right: 20, left: 80, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                  <XAxis type="number" fontSize={12} tickLine={false} axisLine={false} />
                  <YAxis dataKey="keyword" type="category" fontSize={12} tickLine={false} axisLine={false} width={80} />
                  <Tooltip
                    formatter={(value) => [`搜索量: ${Number(value).toFixed(0)}`, '']}
                    contentStyle={{ borderRadius: 8, border: '1px solid #e5e7eb' }}
                  />
                  <Bar dataKey="score" fill="#FF6B35" radius={[0, 4, 4, 0]} barSize={18} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      )}

      {tab === 'zero' && (
        <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
          <h3 className="text-lg font-semibold text-[#1A1A2E] mb-4">零结果搜索词 TOP 20</h3>
          {zeroResultWords.length === 0 ? (
            <div className="text-center py-12 text-gray-400">🎉 暂无零结果词，搜索覆盖良好</div>
          ) : (
            <div className="h-80">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={zeroResultWords} layout="vertical" margin={{ top: 0, right: 20, left: 80, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                  <XAxis type="number" fontSize={12} tickLine={false} axisLine={false} />
                  <YAxis dataKey="keyword" type="category" fontSize={12} tickLine={false} axisLine={false} width={80} />
                  <Tooltip
                    formatter={(value) => [`零结果次数: ${Number(value).toFixed(0)}`, '']}
                    contentStyle={{ borderRadius: 8, border: '1px solid #e5e7eb' }}
                  />
                  <Bar dataKey="score" fill="#EF4444" radius={[0, 4, 4, 0]} barSize={18} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      )}

      {tab === 'category' && (
        <div className="grid grid-cols-2 gap-6">
          <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
            <h3 className="text-lg font-semibold text-[#1A1A2E] mb-4">搜索类目分布</h3>
            {categoryChartData.length === 0 ? (
              <div className="text-center py-12 text-gray-400">暂无类目数据</div>
            ) : (
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <RePieChart>
                    <Pie
                      data={categoryChartData}
                      cx="50%"
                      cy="50%"
                      innerRadius={60}
                      outerRadius={110}
                      paddingAngle={3}
                      dataKey="value"
                    >
                      {categoryChartData.map((_, idx) => (
                        <Cell key={idx} fill={COLORS[idx % COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip formatter={(value) => [Number(value).toFixed(0), '搜索次数']} />
                    <Legend />
                  </RePieChart>
                </ResponsiveContainer>
              </div>
            )}
          </div>
          <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
            <h3 className="text-lg font-semibold text-[#1A1A2E] mb-4">类目占比详情</h3>
            {categoryChartData.length === 0 ? (
              <div className="text-center py-12 text-gray-400">暂无类目数据</div>
            ) : (
              <div className="space-y-3 max-h-72 overflow-auto">
                {categoryChartData.map((item, idx) => {
                  const total = categoryChartData.reduce((s, i) => s + i.value, 0);
                  const pct = total > 0 ? ((item.value / total) * 100).toFixed(1) : '0';
                  return (
                    <div key={idx} className="flex items-center gap-3">
                      <span className="w-3 h-3 rounded-full flex-shrink-0" style={{ backgroundColor: COLORS[idx % COLORS.length] }} />
                      <span className="text-sm text-gray-700 flex-1">{item.name}</span>
                      <span className="text-sm text-gray-500">{item.value}</span>
                      <div className="w-24 bg-gray-100 rounded-full h-2">
                        <div className="h-2 rounded-full" style={{ width: `${pct}%`, backgroundColor: COLORS[idx % COLORS.length] }} />
                      </div>
                      <span className="text-xs text-gray-400 w-12 text-right">{pct}%</span>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
