import { useState, useEffect } from 'react';
import { TrendingUp, Eye, MousePointerClick, DollarSign, Download } from 'lucide-react';
import {
  LineChart, Line, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip,
  ResponsiveContainer, Legend,
} from 'recharts';
import { getReportMetrics, getReportTrend } from '../../services/admin';

// 后端返回的指标键名映射
interface BackendMetrics {
  exposures: number;
  clicks: number;
  purchases: number;
  ctr: number;
  cvr: number;
}

export default function Report() {
  const [dateRange, setDateRange] = useState('7d');
  const [loading, setLoading] = useState(true);
  const [metrics, setMetrics] = useState<BackendMetrics | null>(null);
  const [chartData, setChartData] = useState<{ date: string; 曝光量: number; 点击量: number; CTR: number }[]>([]);

  const fetchReport = () => {
    setLoading(true);
    const days = dateRange === 'today' ? 1 : dateRange === '7d' ? 7 : 30;
    const end = new Date();
    const start = new Date();
    start.setDate(start.getDate() - days + 1);
    const startDate = start.toISOString().split('T')[0]!;
    const endDate = end.toISOString().split('T')[0]!;

    Promise.all([
      getReportMetrics(startDate, endDate),
      getReportTrend(startDate, endDate),
    ]).then(([metricsRes, trendRes]) => {
      const m = metricsRes.data as any;
      if (m) {
        setMetrics({
          exposures: Number(m.exposures) || 0,
          clicks: Number(m.clicks) || 0,
          purchases: Number(m.purchases) || 0,
          ctr: Number(m.ctr) || 0,
          cvr: Number(m.cvr) || 0,
        });
      }

      const trend = trendRes.data as any[] | null;
      if (trend && Array.isArray(trend)) {
        setChartData(trend.map((t: any) => ({
          date: String(t.date || ''),
          曝光量: Number(t.exposures) || 0,
          点击量: Number(t.clicks) || 0,
          CTR: parseFloat(String(t.ctr || '0')) * 100,  // 后端返回字符串如 "0.0420"
        })));
      } else {
        setChartData([]);
      }
    })
      .catch(() => { setMetrics(null); setChartData([]); })
      .finally(() => setLoading(false));
  };

  useEffect(() => { fetchReport(); }, [dateRange]);

  const displayCards = metrics ? [
    { label: '曝光量', value: metrics.exposures.toLocaleString(), change: '', Icon: Eye, color: 'text-[#3B82F6]', bg: 'bg-blue-50' },
    { label: '点击量', value: metrics.clicks.toLocaleString(), change: '', Icon: MousePointerClick, color: 'text-[#10B981]', bg: 'bg-emerald-50' },
    { label: '购买量', value: metrics.purchases.toLocaleString(), change: '', Icon: DollarSign, color: 'text-[#F59E0B]', bg: 'bg-amber-50' },
    { label: 'CTR', value: `${(metrics.ctr * 100).toFixed(2)}%`, change: '', Icon: TrendingUp, color: 'text-[#FF6B35]', bg: 'bg-orange-50' },
  ] : [];

  const handleExport = () => {
    alert('导出功能开发中...');
  };

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold text-[#1A1A2E]">数据报表</h1>
          <p className="text-sm text-gray-500 mt-0.5">广告投放效果实时监控</p>
        </div>
        <div className="flex items-center gap-2">
          {['today', '7d', '30d'].map((r) => (
            <button
              key={r}
              onClick={() => setDateRange(r)}
              className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-all ${
                dateRange === r
                  ? 'bg-[#FF6B35] text-white'
                  : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
              }`}
            >
              {r === 'today' ? '今日' : r === '7d' ? '近7天' : '近30天'}
            </button>
          ))}
          <button
            onClick={handleExport}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium border border-gray-200 rounded-lg hover:bg-gray-50 transition-colors"
          >
            <Download className="w-3.5 h-3.5" />
            导出
          </button>
        </div>
      </div>

      {loading ? (
        <div className="text-center py-20 text-gray-400">加载中...</div>
      ) : (
        <>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
            {displayCards.map(m => (
              <div key={m.label} className="bg-white rounded-xl p-4 shadow-sm hover:shadow-md transition-shadow">
                <div className="flex items-center justify-between mb-3">
                  <span className="text-xs font-medium text-gray-500">{m.label}</span>
                  <div className={`w-8 h-8 rounded-lg ${m.bg} flex items-center justify-center`}>
                    <m.Icon className={`w-4 h-4 ${m.color}`} />
                  </div>
                </div>
                <span className="text-2xl font-bold text-[#1A1A2E]">{m.value}</span>
              </div>
            ))}
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 mb-6">
            <div className="bg-white rounded-xl p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">曝光 & 点击趋势</h3>
              <ResponsiveContainer width="100%" height={250}>
                <LineChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F3F4F6" />
                  <XAxis dataKey="date" tick={{ fontSize: 12 }} stroke="#9CA3AF" />
                  <YAxis yAxisId="left" tick={{ fontSize: 12 }} stroke="#9CA3AF" />
                  <YAxis yAxisId="right" orientation="right" tick={{ fontSize: 12 }} stroke="#9CA3AF" />
                  <Tooltip />
                  <Legend />
                  <Line yAxisId="left" type="monotone" dataKey="曝光量" stroke="#3B82F6" strokeWidth={2} dot={{ r: 3 }} />
                  <Line yAxisId="right" type="monotone" dataKey="点击量" stroke="#10B981" strokeWidth={2} dot={{ r: 3 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>

            <div className="bg-white rounded-xl p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">CTR 趋势(%)</h3>
              <ResponsiveContainer width="100%" height={250}>
                <LineChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F3F4F6" />
                  <XAxis dataKey="date" tick={{ fontSize: 12 }} stroke="#9CA3AF" />
                  <YAxis tick={{ fontSize: 12 }} stroke="#9CA3AF" tickFormatter={(v: number) => `${v.toFixed(1)}%`} />
                  <Tooltip formatter={(value) => [`${Number(value).toFixed(2)}%`, 'CTR']} />
                  <Line type="monotone" dataKey="CTR" stroke="#F59E0B" strokeWidth={3} dot={{ r: 4, fill: '#F59E0B' }} activeDot={{ r: 6 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="bg-white rounded-xl p-5 shadow-sm">
            <h3 className="text-sm font-semibold text-[#1A1A2E] mb-4">曝光 & 点击对比</h3>
            {chartData.length > 0 ? (
              <ResponsiveContainer width="100%" height={250}>
                <BarChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F3F4F6" />
                  <XAxis dataKey="date" tick={{ fontSize: 11 }} stroke="#9CA3AF" />
                  <YAxis tick={{ fontSize: 12 }} stroke="#9CA3AF" />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="曝光量" fill="#3B82F6" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="点击量" fill="#FF6B35" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex items-center justify-center h-[250px] text-gray-400">
                暂无数据
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
