import { useState, useEffect } from 'react';
import { Plus, Pencil, Trash2, Play, Pause, Lightbulb } from 'lucide-react';
import { getCampaigns, createCampaign, updateCampaign, deleteAd as deleteCampaign } from '../../services/admin';
import type { Campaign, CampaignPerformance } from '../../types';

const STATUS_COLOR: Record<number, string> = {
  0: 'bg-yellow-100 text-yellow-800',
  1: 'bg-green-100 text-green-800',
  2: 'bg-gray-100 text-gray-500',
  3: 'bg-blue-100 text-blue-800',
  4: 'bg-red-100 text-red-800',
};

const STATUS_TEXT: Record<number, string> = {
  0: '待审核', 1: '投放中', 2: '已暂停', 3: '已结束', 4: '审核拒绝',
};

export default function CampaignManage() {
  const [campaigns, setCampaigns] = useState<Campaign[]>([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState<Partial<Campaign> | null>(null);
  const [detail, setDetail] = useState<Campaign | null>(null);
  const [suggestions, setSuggestions] = useState<{ type: string; severity: string; message: string }[]>([]);

  const fetchCampaigns = () => {
    setLoading(true);
    getCampaigns().then(res => {
      if (res.data && Array.isArray(res.data)) setCampaigns(res.data);
    }).finally(() => setLoading(false));
  };

  useEffect(() => { fetchCampaigns(); }, []);

  const handleSave = () => {
    if (!editing) return;
    const api = editing.id
      ? updateCampaign(editing.id, { bid: editing.bid, status: editing.status })
      : createCampaign({ productId: editing.productId!, bid: editing.bid || 0 });
    api.then(() => { setShowModal(false); setEditing(null); fetchCampaigns(); });
  };

  const handleToggle = (camp: Campaign) => {
    const newStatus = camp.status === 1 ? 2 : 1;
    updateCampaign(camp.id!, { status: newStatus })
      .then(() => fetchCampaigns());
  };

  const handleDelete = (id: number) => {
    if (!confirm('确定删除该推广计划？')) return;
    deleteCampaign(id).then(() => fetchCampaigns());
  };

  const openDetail = (camp: Campaign) => {
    setDetail(camp);
    // 获取优化建议
    fetch(`/api/admin/campaigns/${camp.id}/suggestions`, {
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` }
    }).then(r => r.json()).then(res => {
      if (res.code === 200 && res.data) setSuggestions(res.data);
    });
  };

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold text-[#1A1A2E]">推广计划</h1>
          <p className="text-sm text-gray-500 mt-0.5">创建和管理广告投放计划，获取优化建议</p>
        </div>
        <button
          onClick={() => { setEditing({}); setShowModal(true); }}
          className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#FF6B35] to-[#E55A2B] text-white text-sm font-medium rounded-lg hover:shadow-lg hover:scale-105 transition-all"
        >
          <Plus className="w-4 h-4" /> 新建计划
        </button>
      </div>

      <div className="bg-white rounded-xl shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-8 text-center text-gray-400">加载中...</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead>
                <tr className="border-b border-gray-100">
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase">计划</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase">出价(¥)</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase">状态</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase">时段</th>
                  <th className="text-right px-4 py-3 text-xs font-semibold text-gray-500 uppercase">操作</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {campaigns.map(c => (
                  <tr key={c.id} className="hover:bg-gray-50/50 transition-colors cursor-pointer" onClick={() => openDetail(c)}>
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-lg bg-gradient-to-br from-[#FF6B35]/20 to-[#F59E0B]/20 flex items-center justify-center text-lg">
                          📢
                        </div>
                        <div>
                          <div className="text-sm font-medium text-[#1A1A2E]">计划 #{c.id}</div>
                          <div className="text-xs text-gray-400">商品ID: {c.productId}</div>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <span className="text-sm font-semibold text-[#1A1A2E]">¥{c.bid?.toFixed(2)}</span>
                    </td>
                    <td className="px-4 py-3">
                      <span className={`inline-flex px-2 py-0.5 rounded-full text-xs font-medium ${STATUS_COLOR[c.status] || ''}`}>
                        {STATUS_TEXT[c.status] || '未知'}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <span className="text-xs text-gray-500">{c.startTime?.slice(0, 10)} ~ {c.endTime?.slice(0, 10)}</span>
                    </td>
                    <td className="px-4 py-3" onClick={e => e.stopPropagation()}>
                      <div className="flex items-center justify-end gap-1.5">
                        <button onClick={() => handleToggle(c)} className="p-1.5 rounded-lg text-gray-400 hover:bg-gray-100 hover:text-[#FF6B35] transition-all" title={c.status === 1 ? '暂停' : '启动'}>
                          {c.status === 1 ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                        </button>
                        <button onClick={() => { setEditing(c); setShowModal(true); }} className="p-1.5 rounded-lg text-gray-400 hover:bg-gray-100 hover:text-[#3B82F6] transition-all">
                          <Pencil className="w-4 h-4" />
                        </button>
                        <button onClick={() => handleDelete(c.id!)} className="p-1.5 rounded-lg text-gray-400 hover:bg-red-50 hover:text-red-500 transition-all">
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {campaigns.length === 0 && !loading && (
                  <tr><td colSpan={5} className="px-4 py-8 text-center text-gray-400">暂无推广计划，点击「新建计划」开始</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* 新建/编辑弹窗 */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm">
          <div className="bg-white rounded-2xl w-[480px] max-h-[80vh] overflow-auto shadow-2xl">
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h3 className="text-lg font-bold text-[#1A1A2E]">{editing?.id ? '编辑计划' : '新建推广计划'}</h3>
              <button onClick={() => { setShowModal(false); setEditing(null); }} className="text-gray-400 hover:text-gray-600 text-xl leading-none">&times;</button>
            </div>
            <div className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1">商品ID</label>
                <input
                  type="number"
                  value={editing?.productId || ''}
                  onChange={e => setEditing(prev => prev ? { ...prev, productId: Number(e.target.value) } : null)}
                  className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1">出价 (¥)</label>
                <input
                  type="number" step="0.01"
                  value={editing?.bid || ''}
                  onChange={e => setEditing(prev => prev ? { ...prev, bid: parseFloat(e.target.value) } : null)}
                  className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                />
              </div>
              <div className="flex gap-3">
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">开始日期</label>
                  <input
                    type="date"
                    value={editing?.startTime?.slice(0, 10) || ''}
                    onChange={e => setEditing(prev => prev ? { ...prev, startTime: e.target.value } : null)}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">结束日期</label>
                  <input
                    type="date"
                    value={editing?.endTime?.slice(0, 10) || ''}
                    onChange={e => setEditing(prev => prev ? { ...prev, endTime: e.target.value } : null)}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
              </div>
            </div>
            <div className="px-6 py-4 border-t border-gray-100 flex justify-end gap-2">
              <button onClick={() => { setShowModal(false); setEditing(null); }} className="px-4 py-2 text-sm font-medium text-gray-600 hover:bg-gray-50 rounded-lg transition-colors">取消</button>
              <button onClick={handleSave} className="px-4 py-2 text-sm font-medium bg-gradient-to-r from-[#FF6B35] to-[#E55A2B] text-white rounded-lg hover:shadow-lg transition-all">保存</button>
            </div>
          </div>
        </div>
      )}

      {/* 详情侧滑面板 */}
      {detail && (
        <div className="fixed inset-0 z-50 flex" onClick={() => { setDetail(null); setSuggestions([]); }}>
          <div className="ml-auto w-[420px] bg-white h-full shadow-2xl overflow-auto animate-in slide-in-from-right duration-200" onClick={e => e.stopPropagation()}>
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h3 className="text-lg font-bold text-[#1A1A2E]">计划详情 #{detail.id}</h3>
              <button onClick={() => { setDetail(null); setSuggestions([]); }} className="text-gray-400 hover:text-gray-600">&times;</button>
            </div>
            <div className="p-6 space-y-6">
              {detail.performance && (
                <div>
                  <h4 className="text-sm font-semibold text-gray-700 mb-3">效果指标（近7天）</h4>
                  <div className="grid grid-cols-2 gap-3">
                    {[
                      { label: '曝光', value: (detail.performance as CampaignPerformance).impressions?.toLocaleString() || '0' },
                      { label: '点击', value: (detail.performance as CampaignPerformance).clicks?.toLocaleString() || '0' },
                      { label: 'CTR', value: `${((detail.performance as CampaignPerformance).ctr! * 100).toFixed(2)}%` },
                      { label: '花费', value: `¥${(detail.performance as CampaignPerformance).cost?.toFixed(2) || '0.00'}` },
                    ].map(m => (
                      <div key={m.label} className="bg-gray-50 rounded-lg p-3 text-center">
                        <div className="text-xs text-gray-400">{m.label}</div>
                        <div className="text-lg font-bold text-[#1A1A2E]">{m.value}</div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div>
                <h4 className="text-sm font-semibold text-gray-700 mb-3 flex items-center gap-1.5">
                  <Lightbulb className="w-4 h-4 text-[#F59E0B]" /> 优化建议
                </h4>
                {suggestions.length > 0 ? (
                  <div className="space-y-2">
                    {suggestions.map((s, i) => (
                      <div key={i} className={`p-3 rounded-lg text-xs ${
                        s.severity === 'high' ? 'bg-red-50 text-red-700' : s.severity === 'medium' ? 'bg-yellow-50 text-yellow-700' : 'bg-green-50 text-green-700'
                      }`}>
                        {s.message}
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="text-xs text-gray-400">暂无优化建议</div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
