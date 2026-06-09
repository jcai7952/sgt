import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { register } from '../../services/auth';
import { saveToken, isLoggedIn } from '../../services/auth';
import { useEffect } from 'react';

export default function Register() {
  const [form, setForm] = useState({ username: '', password: '', confirm: '', email: '', nickname: '' });
  const [loading, setLoading] = useState(false);
  const [err, setErr] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    if (isLoggedIn()) navigate('/');
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!form.username || !form.password) return setErr('请输入用户名和密码');
    if (form.password !== form.confirm) return setErr('两次密码不一致');
    if (form.password.length < 6) return setErr('密码至少6位');
    setLoading(true);
    try {
      const res = await register({ username: form.username, password: form.password, email: form.email, nickname: form.nickname });
      if (res.code === 200 && res.data) {
        saveToken(res.data.token, res.data.role || 'USER');
        navigate('/');
      } else {
        setErr(res.message || '注册失败');
      }
    } catch (e: any) {
      setErr(e.response?.data?.message || '网络错误');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50">
      <div className="w-full max-w-md bg-white rounded-2xl shadow-lg p-8">
        <h1 className="text-2xl font-bold text-center mb-6">注册</h1>
        {err && <div className="mb-4 p-3 bg-red-50 text-red-600 rounded-lg text-sm">{err}</div>}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium mb-1">用户名</label>
            <input value={form.username} onChange={e => setForm({ ...form, username: e.target.value })}
                   className="w-full border rounded-lg px-4 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
                   placeholder="请输入用户名" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">密码</label>
            <input type="password" value={form.password} onChange={e => setForm({ ...form, password: e.target.value })}
                   className="w-full border rounded-lg px-4 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
                   placeholder="至少6位密码" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">确认密码</label>
            <input type="password" value={form.confirm} onChange={e => setForm({ ...form, confirm: e.target.value })}
                   className="w-full border rounded-lg px-4 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
                   placeholder="再次输入密码" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">邮箱（选填）</label>
            <input type="email" value={form.email} onChange={e => setForm({ ...form, email: e.target.value })}
                   className="w-full border rounded-lg px-4 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
                   placeholder="请输入邮箱" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">昵称（选填）</label>
            <input value={form.nickname} onChange={e => setForm({ ...form, nickname: e.target.value })}
                   className="w-full border rounded-lg px-4 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
                   placeholder="请输入昵称" />
          </div>
          <button type="submit" disabled={loading}
                  className="w-full bg-blue-600 text-white py-2 rounded-lg hover:bg-blue-700 disabled:opacity-50">
            {loading ? '注册中...' : '注册'}
          </button>
        </form>
        <p className="text-center text-sm text-gray-500 mt-4">
          已有账号？<Link to="/login" className="text-blue-600 hover:underline">立即登录</Link>
        </p>
      </div>
    </div>
  );
}
