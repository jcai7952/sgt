import { useState, useEffect } from 'react';
import { Activity, Package, ShoppingCart, Users, TrendingUp, Eye, MousePointerClick, DollarSign } from 'lucide-react';
import {
  LineChart, Line, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from 'recharts';
import { getDashboardOverview, getDashboardTrend, getDashboardRealtime } from '../../services/admin';
import type { DashboardMetrics } from '../../types';

// 指标卡片配置（图标直接用组件引用）
const METRIC_CARDS = [
  { label: '今日曝光', key: 'exposures', Icon: Eye, color: 'text-[#3B82F6]', bg: 'bg-blue-50' },
  { label: '今日点击', key: 'clicks', Icon: MousePointerClick, color: 'text-[#10B981]', bg: 'bg-emerald-50' },
  { label: '今日CTR', key: 'ctr', Icon: TrendingUp, color: 'text-[#FF6B35]', bg: 'bg-orange-50', isPct: true },
  { label: '今日购买', key: 'purchases', Icon: DollarSign, color: 'text-[#F59E0B]', bg: 'bg-amber-50' },
  { label: '商品总数', key: 'totalProducts', Icon: Package, color: 'text-[#8B5CF6]', bg: 'bg-purple-50' },
  { label: '投放广告', key: 'activeAds', Icon: Activity, color: 'text-[#EC4899]', bg: 'bg-pink-50' },
];

interface TrendPoint {
  date: string;
  exposures: number;
  clicks: number;
  ctr: number;
}

export default function Dashboard() {
  const [loading, setLoading] = useState(true);
  const [overview, setOverview] = useState<Record<string, unknown> | null>(null);
  const [trend, setTrend] = useState<TrendPoint[]>([]);
  const [realtime, setRealtime] = useState<Record<string, unknown> | null>(null);

  const fetchOverview = () => {
    setLoading(true);
    getDashboardOverview().then(res => {
      if (res.data) setOverview(res.data as Record<string, unknown>);
    }).finally(() => setLoading(false));
  };

  const fetchTrend = () => {
    getDashboardTrend(7).then(res => {
      if (res.data && Array.isArray(res.data)) {
        setTrend((res.data as Record<string, unknown>[]).map(t => ({
          date: String(t.date || ''),
          exposures: Number(t.exposures) || 0,
          clicks: Number(t.clicks) || 0,
          ctr: Number(t.ctr) || 0,
        })));
      }
    });
  };

  const fetchRealtime = () => {
    getDashboardRealtime().then(res => {
      if (res.data) setRealtime(res.data as Record<string, unknown>);
    });
  };

  useEffect(() => {
    fetchOverview();
    fetchTrend();
    const timer = setInterval(fetchRealtime, 30000);
    return () => clearInterval(timer);
  }, []);

  const today = overview ? (overview['today'] as Record<string, unknown>) || {} : {};
  const yesterday = overview ? (overview['yesterday'] as Record<string, unknown>) || {} : {};
  const system = overview ? (overview['system'] as Record<string, unknown>) || {} : {};
  const changes = overview ? (overview['dayOverDay'] as Record<string, string>) || {} : {};

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold text-[#1A1A2E]">系统仪表盘</h1>
          <p className="text-sm text-gray-500 mt-0.5">核心指标实时监控</p>
        </div>
        <button onClick={fetchOverview} className="px-3 py-1.5 text-xs font-medium border border-gray-200 rounded-lg hover:bg-gray-50 transition-colors">
          刷新数据
        </button>
      </div>

      {loading ? (
        <div className="text-center py-20 text-gray-400">加载中...</div>
      ) : (
        <>
          {/* 指标卡片 */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
            {METRIC_CARDS.map(m => {
              const raw = (today as Record<string, unknown>)?.[m.key];
              const val = m.isPct ? fmtPct(Number(raw) || 0) : num(raw);
              const chg = changes?.[m.key] ?? '';
              return (
                <div key={m.label} className="bg-white rounded-xl p-4 shadow-sm hover:shadow-md transition-shadow">
                  <div className="flex items-center justify-between mb-3">
                    <span className="text-xs font-medium text-gray-400">{m.label}</span>
                    <div className={`w-8 h-8 rounded-lg ${m.bg} flex items-center justify-center`}>
                      <m.Icon className={`w-4 h-4 ${m.color}`} />
                    </div>
                  </div>
                  <div className="flex items-baseline gap-2">
                    <span className="text-2xl font-bold text-[#1A1A2E]">{val}</span>
                    {chg && (
                      <span className={`text-xs font-medium ${chg.startsWith('+') ? 'text-[#10B981]' : chg.startsWith('-') ? 'text-[#EF4444]' : 'text-gray-400'}`}>
                        {chg}
                      </span>
                    )}
                  </div>
                </div>
              );
            })}
          </div>

          {/* 趋势图 */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 mb-6">
            <div className="bg-white rounded-xl p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">曝光 & 点击趋势（近7天）</h3>
              <ResponsiveContainer width="100%" height={250}>
                <LineChart data={trend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F3F4F6" />
                  <XAxis dataKey="date" tick={{ fontSize: 11 }} stroke="#9CA3AF" />
                  <YAxis yAxisId="left" tick={{ fontSize: 11 }} stroke="#9CA3AF" />
                  <YAxis yAxisId="right" orientation="right" tick={{ fontSize: 11 }} stroke="#9CA3AF" />
                  <Tooltip />
                  <Legend />
                  <Line yAxisId="left" type="monotone" dataKey="exposures" name="曝光量" stroke="#3B82F6" strokeWidth={2} dot={{ r: 3 }} />
                  <Line yAxisId="right" type="monotone" dataKey="clicks" name="点击量" stroke="#10B981" strokeWidth={2} dot={{ r: 3 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>

            <div className="bg-white rounded-xl p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">CTR 趋势</h3>
              <ResponsiveContainer width="100%" height={250}>
                <LineChart data={trend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F3F4F6" />
                  <XAxis dataKey="date" tick={{ fontSize: 11 }} stroke="#9CA3AF" />
                  <YAxis tick={{ fontSize: 11 }} stroke="#9CA3AF" tickFormatter={(v: number) => `${(v * 100).toFixed(1)}%`} />
                  <Tooltip formatter={(value) => [`${(Number(value) * 100).toFixed(2)}%`, 'CTR']} />
                  <Line type="monotone" dataKey="ctr" name="CTR" stroke="#FF6B35" strokeWidth={3} dot={{ r: 4, fill: '#FF6B35' }} activeDot={{ r: 6 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          </div>

          {/* 实时指标 */}
          {realtime && (
            <div className="bg-white rounded-xl p-5 shadow-sm mb-6">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">实时指标（最近5分钟）</h3>
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                {[
                  { label: '曝光', key: 'exposures', Icon: Eye, color: 'text-[#3B82F6]' },
                  { label: '点击', key: 'clicks', Icon: MousePointerClick, color: 'text-[#10B981]' },
                  { label: '购买', key: 'purchases', Icon: ShoppingCart, color: 'text-[#FF6B35]' },
                  { label: 'QPS', key: 'qps', Icon: Activity, color: 'text-[#8B5CF6]' },
                ].map(m => (
                  <div key={m.label} className="text-center p-3 bg-gray-50 rounded-lg">
                    <m.Icon className={`w-5 h-5 mx-auto mb-2 ${m.color}`} />
                    <div className="text-xs text-gray-400">{m.label}</div>
                    <div className="text-lg font-bold text-[#1A1A2E]">{num((realtime as Record<string, unknown>)?.[m.key])}</div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}

function fmtPct(v: number): string {
  return `${(v * 100).toFixed(2)}%`;
}

function num(v: unknown): string {
  if (v == null) return '0';
  return Number(v).toLocaleString();
}
