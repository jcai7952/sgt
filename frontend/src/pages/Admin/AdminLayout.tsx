import { Outlet, NavLink, Link } from 'react-router-dom';
import { LayoutDashboard, BarChart3, FlaskConical, ArrowLeft, Sparkles, TrendingUp, Target, Activity, Users, UserCog, Search } from 'lucide-react';

const navItems = [
  { path: '/admin/dashboard', label: '仪表盘', icon: Activity },
  { path: '/admin/ads', label: '广告管理', icon: LayoutDashboard },
  { path: '/admin/campaigns', label: '推广计划', icon: Target },
  { path: '/admin/report', label: '数据报表', icon: BarChart3 },
  { path: '/admin/abtests', label: 'A/B 测试', icon: FlaskConical },
  { path: '/admin/behavior', label: '行为分析', icon: Users },
  { path: '/admin/search-analytics', label: '搜索分析', icon: Search },
  { path: '/admin/users', label: '用户管理', icon: UserCog },
];

export default function AdminLayout() {
  return (
    <div className="min-h-screen bg-[#F8F9FA] flex">
      {/* 侧边栏 */}
      <aside className="w-56 bg-white border-r border-gray-200 flex flex-col flex-shrink-0">
        <Link to="/admin" className="flex items-center gap-2 px-5 h-14 border-b border-gray-100">
          <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-[#16213E] to-[#1A1A2E] flex items-center justify-center">
            <Sparkles className="w-4 h-4 text-white" />
          </div>
          <span className="font-bold text-[#1A1A2E]">SGT 管理后台</span>
        </Link>

        <nav className="flex-1 py-3 px-3 space-y-0.5">
          {navItems.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-gradient-to-r from-[#FF6B35]/10 to-[#F59E0B]/5 text-[#FF6B35]'
                    : 'text-gray-600 hover:bg-gray-50 hover:text-[#1A1A2E]'
                }`
              }
            >
              <item.icon className="w-4 h-4" />
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="p-4 border-t border-gray-100">
          <Link
            to="/"
            className="flex items-center gap-2 text-xs text-gray-400 hover:text-[#FF6B35] transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            返回商城首页
          </Link>
        </div>
      </aside>

      {/* 主内容区 */}
      <main className="flex-1 overflow-auto">
        <Outlet />
      </main>
    </div>
  );
}
