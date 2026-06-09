import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { getToken } from '../../services/auth';

export default function Checkout() {
  const location = useLocation();
  const navigate = useNavigate();
  const cartIds: number[] = (location.state as any)?.cartIds || [];
  const [address, setAddress] = useState('');
  const [loading, setLoading] = useState(false);

  if (cartIds.length === 0) return <div className="p-8 text-center">无效订单</div>;

  const handleSubmit = async () => {
    if (!address.trim()) return alert('请输入收货地址');
    setLoading(true);
    try {
      const res = await fetch('/api/order/create', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${getToken()}` },
        body: JSON.stringify({ cartIds, address }),
      }).then(r => r.json());
      if (res.code === 200) {
        alert('下单成功！');
        navigate('/order');
      } else {
        alert(res.message || '下单失败');
      }
    } finally { setLoading(false); }
  };

  return (
    <div className="max-w-2xl mx-auto p-4">
      <h1 className="text-2xl font-bold mb-6">确认订单</h1>
      <div className="bg-white rounded-xl p-6 shadow-sm space-y-4">
        <div>
          <label className="block text-sm font-medium mb-1">收货地址</label>
          <textarea value={address} onChange={e => setAddress(e.target.value)}
                    className="w-full border rounded-lg px-4 py-2 h-24" placeholder="请输入收货地址" />
        </div>
        <button onClick={handleSubmit} disabled={loading}
                className="w-full bg-red-500 text-white py-2 rounded-lg hover:bg-red-600 disabled:opacity-50">
          {loading ? '提交中...' : '提交订单'}
        </button>
      </div>
    </div>
  );
}
