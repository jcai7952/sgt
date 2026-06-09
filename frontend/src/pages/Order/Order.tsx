import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { getToken } from '../../services/auth';
import type { ApiResponse } from '../../types';

interface OrderDTO {
  id: number;
  orderNo: string;
  totalAmount: number;
  status: number;
  createTime: string;
}

const STATUS_MAP: Record<number, string> = {
  0: '待支付',
  1: '已支付',
  2: '已发货',
  3: '已完成',
  4: '已取消',
};

const STATUS_COLOR: Record<number, string> = {
  0: 'text-orange-600',
  1: 'text-blue-600',
  2: 'text-purple-600',
  3: 'text-green-600',
  4: 'text-gray-400',
};

export default function OrderList() {
  const [orders, setOrders] = useState<OrderDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  const fetchOrders = async () => {
    try {
      const res = await fetch('/api/order/list', {
        headers: { Authorization: `Bearer ${getToken()}` },
      }).then(r => r.json()) as ApiResponse<OrderDTO[]>;
      if (res.code === 200) setOrders(res.data || []);
    } finally { setLoading(false); }
  };

  useEffect(() => { fetchOrders(); }, []);

  const handlePay = async (orderNo: string) => {
    await fetch(`/api/order/pay/${orderNo}`, { method: 'POST', headers: { Authorization: `Bearer ${getToken()}` } });
    fetchOrders();
  };

  const handleCancel = async (orderNo: string) => {
    await fetch(`/api/order/cancel/${orderNo}`, { method: 'POST', headers: { Authorization: `Bearer ${getToken()}` } });
    fetchOrders();
  };

  if (loading) return <div className="p-8 text-center">加载中...</div>;

  return (
    <div className="max-w-4xl mx-auto p-4">
      <h1 className="text-2xl font-bold mb-6">我的订单</h1>
      {orders.length === 0 ? (
        <div className="text-center py-20 text-gray-400">暂无订单</div>
      ) : (
        <div className="space-y-4">
          {orders.map(o => (
            <div key={o.orderNo} className="bg-white p-4 rounded-xl shadow-sm">
              <div className="flex justify-between items-center mb-2">
                <span className="text-sm text-gray-500">订单号：{o.orderNo}</span>
                <span className={`font-medium ${STATUS_COLOR[o.status]}`}>{STATUS_MAP[o.status]}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-lg font-bold text-red-600">¥{o.totalAmount.toFixed(2)}</span>
                <div className="flex gap-2">
                  {o.status === 0 && (
                    <>
                      <button onClick={() => handlePay(o.orderNo)} className="px-4 py-1 bg-red-500 text-white rounded-lg text-sm">去支付</button>
                      <button onClick={() => handleCancel(o.orderNo)} className="px-4 py-1 border rounded-lg text-sm">取消</button>
                    </>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
