import { Link } from 'react-router-dom';
import { Home, ArrowLeft } from 'lucide-react';

export default function NotFound() {
  return (
    <div className="min-h-screen bg-[#F8F9FA] flex items-center justify-center">
      <div className="text-center">
        <div className="text-8xl font-bold bg-gradient-to-r from-[#FF6B35] to-[#F59E0B] bg-clip-text text-transparent mb-4">
          404
        </div>
        <h1 className="text-2xl font-semibold text-[#1A1A2E] mb-2">页面不存在</h1>
        <p className="text-gray-500 mb-8">您访问的页面可能已被移除或地址输入有误</p>
        <div className="flex items-center justify-center gap-4">
          <Link
            to="/"
            className="flex items-center gap-2 px-5 py-2.5 bg-[#FF6B35] text-white rounded-lg hover:bg-[#E55A2B] transition-colors text-sm font-medium"
          >
            <Home className="w-4 h-4" /> 返回首页
          </Link>
          <button
            onClick={() => window.history.back()}
            className="flex items-center gap-2 px-5 py-2.5 border border-gray-200 text-gray-600 rounded-lg hover:bg-gray-50 transition-colors text-sm font-medium"
          >
            <ArrowLeft className="w-4 h-4" /> 返回上页
          </button>
        </div>
      </div>
    </div>
  );
}
