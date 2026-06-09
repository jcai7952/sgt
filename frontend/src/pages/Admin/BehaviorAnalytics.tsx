import { useState, useEffect } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell, Legend, LineChart, Line, AreaChart, Area,
} from 'recharts';
import {
  TrendingUp, Users, MousePointer, Clock, Activity, Funnel, Hash,
} from 'lucide-react';
import {
  getFunnel, getDAU, getHeatmap, getHotItems, getSegments,
  getPaths, getBounceRate, getDwellTime,
  type FunnelStage, type HeatmapItem, type SegmentData, type PathItem, type BounceRateData,
} from '../../services/behavior';

const COLORS = ['#FF6B35', '#F59E0B', '#10B981', '#3B82F6', '#8B5CF6', '#EC4899', '#06B6D4'];

export default function BehaviorAnalytics() {
  const [date, setDate] = useState(new Date().toISOString().split('T')[0]);
  const [loading, setLoading] = useState(true);

  const [funnel, setFunnel] = useState<FunnelStage[]>([]);
  const [dau, setDau] = useState(0);
  const [heatmap, setHeatmap] = useState<HeatmapItem[]>([]);
  const [hotItems, setHotItems] = useState<{ itemId: number; score: number }[]>([]);
  const [segments, setSegments] = useState<SegmentData[]>([]);
  const [paths, setPaths] = useState<PathItem[]>([]);
  const [bounceRate, setBounceRate] = useState<BounceRateData | null>(null);
  const [dwellTime, setDwellTime] = useState<Record<string, number>>({});
  const [tab, setTab] = useState<'overview' | 'funnel' | 'heatmap' | 'segments' | 'paths'>('overview');

  useEffect(() => {
    setLoading(true);
    Promise.all([
      getFunnel(date, date).then(r => setFunnel(r.data || [])).catch(() => {}),
      getDAU(date).then(r => { if (r.data) setDau(r.data.dau); }).catch(() => {}),
      getHeatmap(date).then(r => setHeatmap(r.data || [])).catch(() => {}),
      getHotItems(date, 10).then(r => setHotItems(r.data || [])).catch(() => {}),
      getSegments(20).then(r => setSegments(r.data || [])).catch(() => {}),
      getPaths(date, 10).then(r => setPaths(r.data || [])).catch(() => {}),
      getBounceRate(date).then(r => setBounceRate(r.data || null)).catch(() => {}),
      getDwellTime(date).then(r => setDwellTime(r.data || {})).catch(() => {}),
    ]).finally(() => setLoading(false));
  }, [date]);

  const totalBehaviors = heatmap.reduce((s, h) => s + h.count, 0);
  const segmentCounts = segments.reduce((acc, s) => {
    acc[s.segment] = (acc[s.segment] || 0) + 1;
    return acc;
  }, {} as Record<string, number>);
  const segmentPieData = Object.entries(segmentCounts).map(([name, value]) => ({ name, value }));

  return (
    <div className="space-y-6">
      {/* 顶栏 */}
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-xl font-bold text-[#1A1A2E]">行为分析</h2>
          <p className="text-sm text-gray-400 mt-0.5">用户行为数据洞察与漏斗分析</p>
        </div>
        <input
          type="date"
          value={date}
          onChange={e => setDate(e.target.value)}
          className="px-3 py-2 text-sm border border-gray-200 rounded-lg focus:outline-none focus:border-[#FF6B35]"
        />
      </div>

      {/* 核心指标卡片 */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          { icon: Users, label: '日活用户', value: dau.toLocaleString(), color: 'text-blue-500', bg: 'bg-blue-50' },
          { icon: MousePointer, label: '行为总量', value: totalBehaviors.toLocaleString(), color: 'text-[#FF6B35]', bg: 'bg-[#FFF5F0]' },
          { icon: Funnel, label: '跳出率', value: bounceRate?.bounceRate || '-', color: 'text-purple-500', bg: 'bg-purple-50' },
          { icon: Clock, label: '平均停留(s)', value: Object.values(dwellTime).length > 0
            ? Math.round(Object.values(dwellTime).reduce((a, b) => a + b, 0) / Object.values(dwellTime).length).toString()
            : '-', color: 'text-green-500', bg: 'bg-green-50' },
        ].map((card, i) => (
          <div key={i} className="bg-white rounded-xl p-4 border border-gray-100 shadow-sm">
            <div className="flex items-center gap-3">
              <div className={`w-10 h-10 rounded-lg ${card.bg} flex items-center justify-center`}>
                <card.icon className={`w-5 h-5 ${card.color}`} />
              </div>
              <div>
                <p className="text-xs text-gray-400">{card.label}</p>
                <p className="text-xl font-bold text-[#1A1A2E]">{loading ? '-' : card.value}</p>
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* 标签页 */}
      <div className="flex gap-1 bg-white rounded-xl p-1 border border-gray-100 shadow-sm">
        {[
          { key: 'overview' as const, label: '概览', icon: Activity },
          { key: 'funnel' as const, label: '转化漏斗', icon: Funnel },
          { key: 'heatmap' as const, label: '活跃热力', icon: TrendingUp },
          { key: 'segments' as const, label: '用户分层', icon: Hash },
          { key: 'paths' as const, label: '页面路径', icon: MousePointer },
        ].map(t => (
          <button
            key={t.key}
            onClick={() => setTab(t.key)}
            className={`flex items-center gap-1.5 px-4 py-2 rounded-lg text-sm font-medium transition-all ${
              tab === t.key
                ? 'bg-[#FF6B35] text-white shadow-sm'
                : 'text-gray-500 hover:bg-gray-50'
            }`}
          >
            <t.icon className="w-4 h-4" />
            {t.label}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="text-center py-20 text-gray-400">加载中...</div>
      ) : (
        <>
          {/* 概览 */}
          {tab === 'overview' && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* 转化漏斗 */}
              <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
                <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4 flex items-center gap-2">
                  <Funnel className="w-4 h-4 text-[#FF6B35]" /> 转化漏斗
                </h3>
                <ResponsiveContainer width="100%" height={300}>
                  <BarChart data={funnel} layout="vertical">
                    <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                    <XAxis type="number" tick={{ fontSize: 12 }} />
                    <YAxis type="category" dataKey="stage" width={50} tick={{ fontSize: 12 }} />
                    <Tooltip formatter={(value) => [value, '数量']} />
                    <Bar dataKey="count" fill="#FF6B35" radius={[0, 4, 4, 0]} />
                  </BarChart>
                </ResponsiveContainer>
                <div className="mt-3 space-y-1">
                  {funnel.map((f, i) => (
                    <div key={i} className="flex justify-between text-xs text-gray-500">
                      <span>{f.stage}</span>
                      <span className="font-medium">{f.count.toLocaleString()} ({f.conversionRate})</span>
                    </div>
                  ))}
                </div>
              </div>

              {/* 热门商品 */}
              <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
                <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4 flex items-center gap-2">
                  <TrendingUp className="w-4 h-4 text-[#F59E0B]" /> 热门商品 TOP10
                </h3>
                <div className="space-y-2">
                  {hotItems.map((item, i) => (
                    <div key={i} className="flex items-center gap-3">
                      <span className={`w-5 h-5 rounded-md flex items-center justify-center text-xs font-bold ${
                        i < 3 ? 'bg-[#FF6B35] text-white' : 'bg-gray-100 text-gray-400'
                      }`}>{i + 1}</span>
                      <div className="flex-1 bg-gray-100 rounded-full h-6 overflow-hidden">
                        <div
                          className="h-full bg-gradient-to-r from-[#FF6B35] to-[#F59E0B] rounded-full transition-all flex items-center px-3"
                          style={{ width: `${Math.min(100, (item.score / (hotItems[0]?.score || 1)) * 100)}%` }}
                        >
                          <span className="text-xs text-white font-medium">商品 #{item.itemId}</span>
                        </div>
                      </div>
                      <span className="text-xs text-gray-400 w-12 text-right">{item.score.toFixed(1)}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}

          {/* 转化漏斗 - 详细 */}
          {tab === 'funnel' && (
            <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-6">转化漏斗详情</h3>
              <div className="max-w-lg mx-auto">
                {funnel.map((f, i) => {
                  const maxCount = funnel[0]?.count || 1;
                  const pct = (f.count / maxCount) * 100;
                  return (
                    <div key={i} className="mb-2">
                      <div className="flex justify-between text-sm mb-1">
                        <span className="font-medium">{f.stage}</span>
                        <span className="text-gray-500">
                          {f.count.toLocaleString()}
                          {i > 0 && <span className="ml-2 text-xs text-[#FF6B35]">转化率 {f.conversionRate}</span>}
                        </span>
                      </div>
                      <div className="relative h-10">
                        <div
                          className="absolute bottom-0 left-1/2 -translate-x-1/2 rounded-t-lg bg-gradient-to-t from-[#FF6B35] to-[#F59E0B] transition-all"
                          style={{ width: `${Math.max(5, (pct / 100) * 60)}%`, height: `${Math.max(20, pct)}%` }}
                        />
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* 活跃热力图 */}
          {tab === 'heatmap' && (
            <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">用户活跃度热力图（按小时）</h3>
              <ResponsiveContainer width="100%" height={350}>
                <AreaChart data={heatmap}>
                  <defs>
                    <linearGradient id="heatColor" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#FF6B35" stopOpacity={0.3} />
                      <stop offset="95%" stopColor="#FF6B35" stopOpacity={0} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                  <XAxis dataKey="hour" tick={{ fontSize: 11 }} interval={1} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(value) => [value, '行为数']} />
                  <Area type="monotone" dataKey="count" stroke="#FF6B35" fill="url(#heatColor)" strokeWidth={2} />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}

          {/* 用户分层 */}
          {tab === 'segments' && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
                <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">用户分层分布</h3>
                <ResponsiveContainer width="100%" height={300}>
                  <PieChart>
                    <Pie
                      data={segmentPieData}
                      cx="50%"
                      cy="50%"
                      innerRadius={60}
                      outerRadius={100}
                      dataKey="value"
                      label={({ name, percent }) => `${name} ${((percent ?? 0) * 100).toFixed(0)}%`}
                    >
                      {segmentPieData.map((_, i) => (
                        <Cell key={i} fill={COLORS[i % COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </div>

              <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
                <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">用户分层明细</h3>
                <div className="overflow-auto max-h-[350px]">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="text-left text-gray-400 text-xs">
                        <th className="pb-2">用户ID</th>
                        <th className="pb-2">分层</th>
                        <th className="pb-2 text-right">活跃度</th>
                        <th className="pb-2 text-right">频次</th>
                        <th className="pb-2 text-right">价值分</th>
                      </tr>
                    </thead>
                    <tbody>
                      {segments.map((s, i) => (
                        <tr key={i} className="border-t border-gray-50">
                          <td className="py-2 font-mono text-xs">#{s.userId}</td>
                          <td className="py-2">
                            <span className={`px-2 py-0.5 rounded-full text-[10px] font-medium ${
                              s.segment === '高价值' ? 'bg-red-50 text-red-500' :
                              s.segment === '活跃用户' ? 'bg-blue-50 text-blue-500' :
                              s.segment === '近期活跃' ? 'bg-green-50 text-green-500' :
                              s.segment === '沉默用户' ? 'bg-gray-100 text-gray-500' :
                              'bg-gray-50 text-gray-400'
                            }`}>{s.segment}</span>
                          </td>
                          <td className="py-2 text-right text-gray-500">{s.recency}天</td>
                          <td className="py-2 text-right">{s.frequency}</td>
                          <td className="py-2 text-right font-medium">{s.monetary}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* 页面路径 */}
          {tab === 'paths' && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
                <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">页面跳转路径 TOP10</h3>
                <div className="space-y-2">
                  {paths.map((p, i) => (
                    <div key={i} className="flex items-center gap-3 py-2 border-b border-gray-50 last:border-0">
                      <span className="w-5 h-5 rounded-md bg-gray-100 flex items-center justify-center text-[10px] font-bold text-gray-400">
                        {i + 1}
                      </span>
                      <span className="flex-1 text-sm text-gray-700 font-mono">{p.path}</span>
                      <span className="text-xs font-medium text-[#FF6B35]">{p.count.toLocaleString()}次</span>
                    </div>
                  ))}
                </div>
              </div>

              <div className="bg-white rounded-xl p-6 border border-gray-100 shadow-sm">
                <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">页面平均停留时长</h3>
                <ResponsiveContainer width="100%" height={300}>
                  <BarChart data={Object.entries(dwellTime).map(([page, time]) => ({ page, time }))}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="page" tick={{ fontSize: 11 }} />
                    <YAxis tick={{ fontSize: 12 }} unit="s" />
                    <Tooltip formatter={(value) => [value, '秒']} />
                    <Bar dataKey="time" fill="#3B82F6" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
