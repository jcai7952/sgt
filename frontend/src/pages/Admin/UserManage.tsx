import { useEffect, useState } from 'react';
import { Users, UserCheck, UserX, Shield, Mail, Phone, Calendar } from 'lucide-react';
import * as userService from '../../services/user';

export default function UserManage() {
  const [users, setUsers] = useState<userService.UserProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedUser, setSelectedUser] = useState<userService.UserProfile | null>(null);
  const [profile, setProfile] = useState<userService.UserProfileData | null>(null);
  const [profileLoading, setProfileLoading] = useState(false);

  const fetchUsers = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await userService.getUserList();
      setUsers(res.data);
    } catch {
      setError('加载用户列表失败，请确保后端服务已启动');
    } finally {
      setLoading(false);
    }
  };

  const viewProfile = async (user: userService.UserProfile) => {
    setSelectedUser(user);
    setProfileLoading(true);
    setProfile(null);
    try {
      const res = await userService.getUserProfile(user.id);
      setProfile(res.data);
    } catch {
      setProfile(null);
    } finally {
      setProfileLoading(false);
    }
  };

  const toggleStatus = async (user: userService.UserProfile) => {
    const newStatus = user.status === 1 ? 0 : 1;
    try {
      await userService.updateUserStatus(user.id, newStatus);
      setUsers(prev =>
        prev.map(u => (u.id === user.id ? { ...u, status: newStatus } : u))
      );
    } catch {
      // ignore
    }
  };

  useEffect(() => { fetchUsers(); }, []);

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
        <div className="text-5xl mb-4">👥</div>
        <p className="text-gray-500 text-lg mb-4">{error}</p>
        <button onClick={fetchUsers} className="px-6 py-2.5 bg-[#FF6B35] text-white rounded-lg hover:bg-[#E55A2B] transition-colors">
          重试
        </button>
      </div>
    );
  }

  const total = users.length;
  const active = users.filter(u => u.status === 1).length;
  const admins = users.filter(u => u.role === 'ADMIN').length;

  return (
    <div className="p-6 space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-[#1A1A2E]">用户管理</h1>
        <button onClick={fetchUsers} className="px-4 py-2 text-sm text-gray-500 hover:text-[#FF6B35] transition-colors">
          刷新
        </button>
      </div>

      {/* 统计卡片 */}
      <div className="grid grid-cols-3 gap-4">
        {[
          { icon: Users, label: '用户总数', value: total, color: 'blue' },
          { icon: UserCheck, label: '活跃用户', value: active, color: 'green' },
          { icon: Shield, label: '管理员', value: admins, color: 'purple' },
        ].map(({ icon: Icon, label, value, color }) => (
          <div key={label} className="bg-white rounded-xl p-5 border border-gray-100 shadow-sm">
            <div className="flex items-center gap-3 mb-3">
              <div className={`w-10 h-10 rounded-lg bg-${color}-50 flex items-center justify-center`}>
                <Icon className={`w-5 h-5 text-${color}-500`} />
              </div>
              <span className="text-sm text-gray-500">{label}</span>
            </div>
            <p className="text-3xl font-bold text-[#1A1A2E]">{value}</p>
          </div>
        ))}
      </div>

      {/* 用户表格 + 详情面板 */}
      <div className="grid grid-cols-5 gap-6">
        {/* 用户列表 */}
        <div className="col-span-3 bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
          <div className="px-6 py-4 border-b border-gray-100">
            <h3 className="font-semibold text-[#1A1A2E]">用户列表</h3>
          </div>
          <div className="overflow-auto max-h-[500px]">
            <table className="w-full">
              <thead className="bg-gray-50 sticky top-0">
                <tr>
                  <th className="text-left px-6 py-3 text-xs font-medium text-gray-500 uppercase">用户</th>
                  <th className="text-left px-6 py-3 text-xs font-medium text-gray-500 uppercase">角色</th>
                  <th className="text-left px-6 py-3 text-xs font-medium text-gray-500 uppercase">状态</th>
                  <th className="text-left px-6 py-3 text-xs font-medium text-gray-500 uppercase">注册时间</th>
                  <th className="px-6 py-3 text-xs font-medium text-gray-500 uppercase">操作</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {users.map(user => (
                  <tr
                    key={user.id}
                    className={`hover:bg-gray-50 cursor-pointer transition-colors ${
                      selectedUser?.id === user.id ? 'bg-orange-50' : ''
                    }`}
                    onClick={() => viewProfile(user)}
                  >
                    <td className="px-6 py-3">
                      <div className="flex items-center gap-3">
                        <div className="w-8 h-8 rounded-full bg-gradient-to-br from-[#FF6B35] to-[#F59E0B] flex items-center justify-center text-white text-xs font-semibold">
                          {user.nickname?.charAt(0) || user.username.charAt(0)}
                        </div>
                        <div>
                          <p className="text-sm font-medium text-gray-900">{user.nickname || user.username}</p>
                          <p className="text-xs text-gray-400">@{user.username}</p>
                        </div>
                      </div>
                    </td>
                    <td className="px-6 py-3">
                      <span className={`px-2 py-0.5 rounded-full text-xs font-medium ${
                        user.role === 'ADMIN'
                          ? 'bg-purple-100 text-purple-700'
                          : 'bg-gray-100 text-gray-600'
                      }`}>
                        {user.role === 'ADMIN' ? '管理员' : '普通用户'}
                      </span>
                    </td>
                    <td className="px-6 py-3">
                      <span className={`px-2 py-0.5 rounded-full text-xs font-medium ${
                        user.status === 1 ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'
                      }`}>
                        {user.status === 1 ? '正常' : '禁用'}
                      </span>
                    </td>
                    <td className="px-6 py-3 text-sm text-gray-500">
                      {user.createTime?.substring(0, 10)}
                    </td>
                    <td className="px-6 py-3" onClick={e => e.stopPropagation()}>
                      <button
                        onClick={() => toggleStatus(user)}
                        className={`text-xs px-3 py-1 rounded-lg transition-colors ${
                          user.status === 1
                            ? 'text-red-600 bg-red-50 hover:bg-red-100'
                            : 'text-green-600 bg-green-50 hover:bg-green-100'
                        }`}
                      >
                        {user.status === 1 ? '禁用' : '启用'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* 用户详情面板 */}
        <div className="col-span-2 bg-white rounded-xl border border-gray-100 shadow-sm p-6">
          {!selectedUser ? (
            <div className="flex flex-col items-center justify-center h-full text-gray-400 py-16">
              <Users className="w-12 h-12 mb-3 opacity-40" />
              <p>点击左侧用户查看详情</p>
            </div>
          ) : (
            <div className="space-y-5">
              <div className="flex items-center gap-3">
                <div className="w-12 h-12 rounded-full bg-gradient-to-br from-[#FF6B35] to-[#F59E0B] flex items-center justify-center text-white text-lg font-semibold">
                  {selectedUser.nickname?.charAt(0) || selectedUser.username.charAt(0)}
                </div>
                <div>
                  <h3 className="font-semibold text-[#1A1A2E]">{selectedUser.nickname || selectedUser.username}</h3>
                  <p className="text-sm text-gray-400">@{selectedUser.username}</p>
                </div>
              </div>

              <div className="space-y-3 pt-2">
                {[
                  { icon: Mail, label: '邮箱', value: selectedUser.email || '-' },
                  { icon: Phone, label: '手机', value: selectedUser.phone || '-' },
                  { icon: Shield, label: '角色', value: selectedUser.role === 'ADMIN' ? '管理员' : '普通用户' },
                  { icon: Calendar, label: '注册时间', value: selectedUser.createTime?.substring(0, 10) || '-' },
                ].map(({ icon: Icon, label, value }) => (
                  <div key={label} className="flex items-center gap-3 text-sm">
                    <Icon className="w-4 h-4 text-gray-400 flex-shrink-0" />
                    <span className="text-gray-500 w-14">{label}</span>
                    <span className="text-gray-800">{value}</span>
                  </div>
                ))}
              </div>

              {/* 用户画像 */}
              <div className="pt-3 border-t border-gray-100">
                <h4 className="text-sm font-semibold text-[#1A1A2E] mb-3">用户画像</h4>
                {profileLoading ? (
                  <div className="flex items-center justify-center py-8">
                    <div className="animate-spin rounded-full h-6 w-6 border-2 border-[#FF6B35] border-t-transparent" />
                  </div>
                ) : profile ? (
                  <div className="space-y-3 text-sm">
                    <div className="flex justify-between">
                      <span className="text-gray-500">行为次数</span>
                      <span className="font-medium text-gray-800">{profile.behaviorCount}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">平均消费</span>
                      <span className="font-medium text-gray-800">¥{profile.avgPrice?.toFixed(2)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">最近活跃</span>
                      <span className="font-medium text-gray-800">{profile.lastActiveTime?.substring(0, 10)}</span>
                    </div>
                    {profile.preferCategories?.length > 0 && (
                      <div>
                        <span className="text-gray-500 block mb-1.5">偏好类目</span>
                        <div className="flex flex-wrap gap-1">
                          {profile.preferCategories.map((cat, i) => (
                            <span key={i} className="px-2 py-0.5 bg-orange-50 text-orange-600 rounded-full text-xs">
                              {cat}
                            </span>
                          ))}
                        </div>
                      </div>
                    )}
                    {profile.brandPreference && Object.keys(profile.brandPreference).length > 0 && (
                      <div>
                        <span className="text-gray-500 block mb-1.5">偏好品牌</span>
                        <div className="flex flex-wrap gap-1">
                          {Object.entries(profile.brandPreference)
                            .sort(([, a], [, b]) => b - a)
                            .slice(0, 5)
                            .map(([brand, score]) => (
                              <span key={brand} className="px-2 py-0.5 bg-blue-50 text-blue-600 rounded-full text-xs">
                                {brand} ({score.toFixed(1)})
                              </span>
                            ))}
                        </div>
                      </div>
                    )}
                  </div>
                ) : (
                  <p className="text-sm text-gray-400">暂无画像数据</p>
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
