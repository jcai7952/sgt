import { useState, useEffect } from 'react';
import { Plus, Pencil, Trash2, Search, Play, Pause } from 'lucide-react';
import { getAds, createAd, updateAd, deleteAd } from '../../services/admin';
import type { Ad } from '../../types';

const STATUS_MAP: Record<number, { label: string; color: string }> = {
  0: { label: '待审核', color: 'bg-yellow-100 text-yellow-800' },
  1: { label: '投放中', color: 'bg-green-100 text-green-800' },
  2: { label: '已暂停', color: 'bg-gray-100 text-gray-600' },
  3: { label: '已结束', color: 'bg-red-100 text-red-800' },
};

export default function AdManage() {
  const [ads, setAds] = useState<Ad[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [editingAd, setEditingAd] = useState<Partial<Ad> | null>(null);

  // 获取广告列表
  const fetchAds = () => {
    setLoading(true);
    getAds()
      .then(res => {
        const data = res.data;
        if (data && Array.isArray(data)) {
          setAds(data);
        } else {
          setAds([]);
        }
      })
      .catch(() => {
        setAds([]);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    fetchAds();
  }, []);

  const filteredAds = ads.filter((ad) =>
    ad.title.toLowerCase().includes(search.toLowerCase())
  );

  const handleDelete = (id: number) => {
    if (!confirm('确定要删除这条广告吗？')) return;
    deleteAd(id)
      .then(() => {
        fetchAds(); // 重新获取列表
      })
      .catch(() => {
        alert('删除失败');
      });
  };

  const handleToggleStatus = (id: number) => {
    const ad = ads.find(a => a.id === id);
    if (!ad) return;
    const newStatus = ad.status === 1 ? 2 : 1;
    updateAd(id, { status: newStatus })
      .then(() => {
        fetchAds(); // 重新获取列表
      })
      .catch(() => {
        alert('操作失败');
      });
  };

  const handleSave = () => {
    if (!editingAd) return;

    const apiCall = editingAd.id
      ? updateAd(editingAd.id, editingAd)
      : createAd(editingAd);

    apiCall
      .then(() => {
        setShowModal(false);
        setEditingAd(null);
        fetchAds(); // 重新获取列表
      })
      .catch(() => {
        alert('保存失败');
      });
  };

  return (
    <div className="p-6">
      {/* 页面标题 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold text-[#1A1A2E]">广告管理</h1>
          <p className="text-sm text-gray-500 mt-0.5">管理所有广告投放计划和状态</p>
        </div>
        <button
          onClick={() => { setEditingAd({}); setShowModal(true); }}
          className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#FF6B35] to-[#E55A2B] text-white text-sm font-medium rounded-lg hover:shadow-lg hover:scale-105 transition-all"
        >
          <Plus className="w-4 h-4" />
          新建广告
        </button>
      </div>

      {/* 搜索 */}
      <div className="mb-4 relative max-w-xs">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
        <input
          type="text"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="搜索广告标题..."
          className="w-full h-9 pl-9 pr-4 rounded-lg border border-gray-200 bg-white text-sm focus:border-[#FF6B35] focus:outline-none transition-colors"
        />
      </div>

      {/* 广告列表表格 */}
      <div className="bg-white rounded-xl shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          {loading ? (
            <div className="p-8 text-center text-gray-400">加载中...</div>
          ) : (
            <table className="w-full">
              <thead>
                <tr className="border-b border-gray-100">
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">广告</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">出价(¥)</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">预估CTR</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">eCPM(¥)</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">状态</th>
                  <th className="text-left px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">投放时段</th>
                  <th className="text-right px-4 py-3 text-xs font-semibold text-gray-500 uppercase tracking-wider">操作</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {filteredAds.map((ad) => {
                  const status = STATUS_MAP[ad.status] || STATUS_MAP[0];
                  return (
                    <tr key={ad.id} className="hover:bg-gray-50/50 transition-colors">
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 rounded-lg bg-gradient-to-br from-[#FF6B35]/20 to-[#F59E0B]/20 flex items-center justify-center text-lg">
                            📢
                          </div>
                          <div>
                            <div className="text-sm font-medium text-[#1A1A2E]">{ad.title}</div>
                            <div className="text-xs text-gray-400">{ad.position}</div>
                          </div>
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-sm font-semibold text-[#1A1A2E]">¥{ad.bid}</span>
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-sm">{(ad.pCtr * 100).toFixed(2)}%</span>
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-sm font-semibold text-[#FF6B35]">¥{ad.eCpm}</span>
                      </td>
                      <td className="px-4 py-3">
                        <span className={`inline-flex px-2 py-0.5 rounded-full text-xs font-medium ${status.color}`}>
                          {status.label}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-xs text-gray-500">{ad.startTime} ~ {ad.endTime}</span>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center justify-end gap-1.5">
                          <button
                            onClick={() => handleToggleStatus(ad.id)}
                            className="p-1.5 rounded-lg text-gray-400 hover:bg-gray-100 hover:text-[#FF6B35] transition-all"
                            title={ad.status === 1 ? '暂停' : '启动'}
                          >
                            {ad.status === 1 ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                          </button>
                          <button
                            onClick={() => { setEditingAd(ad); setShowModal(true); }}
                            className="p-1.5 rounded-lg text-gray-400 hover:bg-gray-100 hover:text-[#3B82F6] transition-all"
                          >
                            <Pencil className="w-4 h-4" />
                          </button>
                          <button
                            onClick={() => handleDelete(ad.id)}
                            className="p-1.5 rounded-lg text-gray-400 hover:bg-red-50 hover:text-red-500 transition-all"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {filteredAds.length === 0 && !loading && (
                  <tr>
                    <td colSpan={7} className="px-4 py-8 text-center text-gray-400">
                      暂无广告数据
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          )}
        </div>
      </div>

      {/* 新建/编辑弹窗 */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm">
          <div className="bg-white rounded-2xl w-[480px] max-h-[80vh] overflow-auto shadow-2xl">
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h3 className="text-lg font-bold text-[#1A1A2E]">{editingAd?.id ? '编辑广告' : '新建广告'}</h3>
              <button onClick={() => { setShowModal(false); setEditingAd(null); }} className="text-gray-400 hover:text-gray-600 text-xl leading-none">&times;</button>
            </div>
            <div className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1">广告标题</label>
                <input
                  value={editingAd?.title || ''}
                  onChange={(e) => setEditingAd((prev) => ({ ...prev, title: e.target.value }))}
                  className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                />
              </div>
              <div className="flex gap-3">
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">出价 (¥)</label>
                  <input
                    type="number"
                    step="0.1"
                    value={editingAd?.bid || ''}
                    onChange={(e) => setEditingAd((prev) => ({ ...prev, bid: parseFloat(e.target.value) }))}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">广告位</label>
                  <select
                    value={editingAd?.position || 'home_banner'}
                    onChange={(e) => setEditingAd((prev) => ({ ...prev, position: e.target.value }))}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  >
                    <option value="home_banner">首页轮播</option>
                    <option value="search_list">搜索列表</option>
                    <option value="detail_bottom">详情页底部</option>
                  </select>
                </div>
              </div>
              <div className="flex gap-3">
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">开始日期</label>
                  <input
                    type="date"
                    value={editingAd?.startTime || ''}
                    onChange={(e) => setEditingAd((prev) => ({ ...prev, startTime: e.target.value }))}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">结束日期</label>
                  <input
                    type="date"
                    value={editingAd?.endTime || ''}
                    onChange={(e) => setEditingAd((prev) => ({ ...prev, endTime: e.target.value }))}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
              </div>
            </div>
            <div className="px-6 py-4 border-t border-gray-100 flex justify-end gap-2">
              <button
                onClick={() => { setShowModal(false); setEditingAd(null); }}
                className="px-4 py-2 text-sm font-medium text-gray-600 hover:bg-gray-50 rounded-lg transition-colors"
              >
                取消
              </button>
              <button
                onClick={handleSave}
                className="px-4 py-2 text-sm font-medium bg-gradient-to-r from-[#FF6B35] to-[#E55A2B] text-white rounded-lg hover:shadow-lg transition-all"
              >
                保存
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
