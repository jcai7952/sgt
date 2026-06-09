import { useState, useEffect } from 'react';
import { Play, Square, Plus, Trash2, FlaskConical } from 'lucide-react';
import { getABTests, createABTest, updateABTest, deleteABTest } from '../../services/admin';
import type { ABTest } from '../../types';

export default function ABTestConfig() {
  const [tests, setTests] = useState<ABTest[]>([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [editingTest, setEditingTest] = useState<Partial<ABTest> | null>(null);

  // 获取实验列表
  const fetchTests = () => {
    setLoading(true);
    getABTests()
      .then(res => {
        const data = res.data;
        if (data && Array.isArray(data)) {
          setTests(data);
        } else {
          setTests([]);
        }
      })
      .catch(() => {
        setTests([]);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    fetchTests();
  }, []);

  const toggleStatus = (id: number) => {
    const test = tests.find(t => t.id === id);
    if (!test) return;
    const newStatus = test.status === 1 ? 2 : 1;
    updateABTest(id, { status: newStatus })
      .then(() => {
        fetchTests(); // 重新获取列表
      })
      .catch(() => {
        alert('操作失败');
      });
  };

  const handleDelete = (id: number) => {
    if (!confirm('确定要删除这个实验吗？')) return;
    deleteABTest(id)
      .then(() => {
        fetchTests(); // 重新获取列表
      })
      .catch(() => {
        alert('删除失败');
      });
  };

  const handleSave = () => {
    if (!editingTest) return;

    const data = {
      name: editingTest.name || '',
      status: 0,
      groupA: editingTest.groupA || { name: '对照组A', adStrategy: 'eCPM排序', bidRatio: 1.0, exposure: 0, click: 0, ctr: 0, ecpm: 0 },
      groupB: editingTest.groupB || { name: '实验组B', adStrategy: 'CTR加权排序', bidRatio: 1.0, exposure: 0, click: 0, ctr: 0, ecpm: 0 },
      trafficRatio: editingTest.trafficRatio || 50,
      startTime: editingTest.startTime || new Date().toISOString().split('T')[0],
      endTime: editingTest.endTime || new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
    };

    const apiCall = editingTest.id
      ? updateABTest(editingTest.id, data)
      : createABTest(data);

    apiCall
      .then(() => {
        setShowModal(false);
        setEditingTest(null);
        fetchTests(); // 重新获取列表
      })
      .catch(() => {
        alert('保存失败');
      });
  };

  const getImprovement = (a: number, b: number) => {
    if (a === 0) return '0.0';
    const diff = ((b - a) / a) * 100;
    return diff.toFixed(1);
  };

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold text-[#1A1A2E]">A/B 测试</h1>
          <p className="text-sm text-gray-500 mt-0.5">流量分桶实验配置与效果对比</p>
        </div>
        <button
          onClick={() => { setEditingTest({}); setShowModal(true); }}
          className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#FF6B35] to-[#E55A2B] text-white text-sm font-medium rounded-lg hover:shadow-lg hover:scale-105 transition-all"
        >
          <Plus className="w-4 h-4" />
          新建实验
        </button>
      </div>

      {loading ? (
        <div className="text-center py-20 text-gray-400">加载中...</div>
      ) : (
        <div className="space-y-4">
          {tests.map((test) => {
            const ctrImprove = test.groupA.ctr && test.groupB.ctr
              ? parseFloat(getImprovement(test.groupA.ctr, test.groupB.ctr))
              : 0;
            const ecpmImprove = test.groupA.ecpm && test.groupB.ecpm
              ? parseFloat(getImprovement(test.groupA.ecpm, test.groupB.ecpm))
              : 0;

            return (
              <div key={test.id} className="bg-white rounded-xl shadow-sm overflow-hidden">
                {/* 头部 */}
                <div className="px-5 py-4 border-b border-gray-100 flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#16213E]/10 to-[#3B82F6]/10 flex items-center justify-center">
                      <FlaskConical className="w-5 h-5 text-[#3B82F6]" />
                    </div>
                    <div>
                      <h3 className="text-sm font-bold text-[#1A1A2E]">{test.name}</h3>
                      <div className="flex items-center gap-2 mt-0.5">
                        <span className={`inline-flex px-2 py-0.5 rounded-full text-xs font-medium ${
                          test.status === 1
                            ? 'bg-green-100 text-green-800'
                            : test.status === 2
                            ? 'bg-gray-100 text-gray-600'
                            : 'bg-yellow-100 text-yellow-800'
                        }`}>
                          {test.status === 1 ? '运行中' : test.status === 2 ? '已结束' : '草稿'}
                        </span>
                        <span className="text-xs text-gray-400">
                          流量分配 {test.trafficRatio}% / {100 - test.trafficRatio}% · {test.startTime} ~ {test.endTime}
                        </span>
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => toggleStatus(test.id)}
                      className={`p-2 rounded-lg transition-all ${
                        test.status === 1
                          ? 'text-orange-500 hover:bg-orange-50'
                          : 'text-green-500 hover:bg-green-50'
                      }`}
                      title={test.status === 1 ? '停止实验' : '启动实验'}
                    >
                      {test.status === 1 ? <Square className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                    </button>
                    <button
                      onClick={() => handleDelete(test.id)}
                      className="p-2 rounded-lg text-gray-400 hover:bg-red-50 hover:text-red-500 transition-all"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                {/* 对比表格 */}
                <div className="p-5">
                  <div className="grid grid-cols-2 gap-4">
                    {/* Group A */}
                    <div>
                      <h4 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-3">
                        {test.groupA.name} · {test.groupA.adStrategy}
                      </h4>
                      <div className="grid grid-cols-4 gap-3">
                        <div className="bg-gray-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">曝光</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">{test.groupA.exposure?.toLocaleString() || 0}</div>
                        </div>
                        <div className="bg-gray-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">点击</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">{test.groupA.click || 0}</div>
                        </div>
                        <div className="bg-gray-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">CTR</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">{((test.groupA.ctr || 0) * 100).toFixed(2)}%</div>
                        </div>
                        <div className="bg-gray-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">eCPM</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">¥{test.groupA.ecpm?.toFixed(2) || 0}</div>
                        </div>
                      </div>
                    </div>

                    {/* Group B */}
                    <div>
                      <h4 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-3">
                        {test.groupB.name} · {test.groupB.adStrategy}
                      </h4>
                      <div className="grid grid-cols-4 gap-3">
                        <div className="bg-orange-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">曝光</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">{test.groupB.exposure?.toLocaleString() || 0}</div>
                        </div>
                        <div className="bg-orange-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">点击</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">{test.groupB.click || 0}</div>
                        </div>
                        <div className="bg-orange-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">CTR</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">{((test.groupB.ctr || 0) * 100).toFixed(2)}%</div>
                        </div>
                        <div className="bg-orange-50 rounded-lg p-2.5">
                          <div className="text-[10px] text-gray-400 mb-0.5">eCPM</div>
                          <div className="text-sm font-bold text-[#1A1A2E]">¥{test.groupB.ecpm?.toFixed(2) || 0}</div>
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* 提升指标 */}
                  {(test.groupA.ctr && test.groupB.ctr) && (
                    <div className="mt-4 pt-4 border-t border-gray-100 flex gap-4">
                      <div className="flex items-center gap-2">
                        <span className="text-xs text-gray-500">CTR 提升:</span>
                        <span className={`text-xs font-bold ${ctrImprove > 0 ? 'text-[#10B981]' : 'text-[#EF4444]'}`}>
                          {ctrImprove > 0 ? '+' : ''}{ctrImprove}%
                        </span>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs text-gray-500">eCPM 提升:</span>
                        <span className={`text-xs font-bold ${ecpmImprove > 0 ? 'text-[#10B981]' : 'text-[#EF4444]'}`}>
                          {ecpmImprove > 0 ? '+' : ''}{ecpmImprove}%
                        </span>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            );
          })}

          {tests.length === 0 && !loading && (
            <div className="text-center py-16 bg-white rounded-xl">
              <FlaskConical className="w-12 h-12 text-gray-300 mx-auto mb-3" />
              <p className="text-gray-400">暂无实验，点击上方按钮创建</p>
            </div>
          )}
        </div>
      )}

      {/* 新建/编辑弹窗 - 简化版 */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm">
          <div className="bg-white rounded-2xl w-[480px] max-h-[80vh] overflow-auto shadow-2xl">
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
              <h3 className="text-lg font-bold text-[#1A1A2E]">{editingTest?.id ? '编辑实验' : '新建实验'}</h3>
              <button onClick={() => { setShowModal(false); setEditingTest(null); }} className="text-gray-400 hover:text-gray-600 text-xl leading-none">&times;</button>
            </div>
            <div className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1">实验名称</label>
                <input
                  value={editingTest?.name || ''}
                  onChange={(e) => setEditingTest((prev) => ({ ...prev, name: e.target.value }))}
                  className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                />
              </div>
              <div className="flex gap-3">
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">开始日期</label>
                  <input
                    type="date"
                    value={editingTest?.startTime || ''}
                    onChange={(e) => setEditingTest((prev) => ({ ...prev, startTime: e.target.value }))}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
                <div className="flex-1">
                  <label className="block text-xs font-medium text-gray-500 mb-1">结束日期</label>
                  <input
                    type="date"
                    value={editingTest?.endTime || ''}
                    onChange={(e) => setEditingTest((prev) => ({ ...prev, endTime: e.target.value }))}
                    className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1">流量分配 (A组%)</label>
                <input
                  type="number"
                  min="0"
                  max="100"
                  value={editingTest?.trafficRatio || 50}
                  onChange={(e) => setEditingTest((prev) => ({ ...prev, trafficRatio: parseInt(e.target.value) }))}
                  className="w-full h-9 px-3 rounded-lg border border-gray-200 text-sm focus:border-[#FF6B35] focus:outline-none"
                />
              </div>
            </div>
            <div className="px-6 py-4 border-t border-gray-100 flex justify-end gap-2">
              <button
                onClick={() => { setShowModal(false); setEditingTest(null); }}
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
