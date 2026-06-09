import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { getToken } from '../../services/auth';
import type { ApiResponse } from '../../types';

interface CartItem {
  id: number;
  productId: number;
  productName: string;
  price: number;
  imageUrl: string;
  quantity: number;
  checked: boolean;
  stock: number;
}

export default function Cart() {
  const [items, setItems] = useState<CartItem[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  const fetchCart = async () => {
    setLoading(true);
    try {
      const res = await fetch('/api/cart/list', {
        headers: { Authorization: `Bearer ${getToken()}` },
      }).then(r => r.json()) as ApiResponse<CartItem[]>;
      if (res.code === 200) setItems(res.data || []);
    } finally { setLoading(false); }
  };

  useEffect(() => { fetchCart(); }, []);

  const toggleCheck = (id: number) => {
    setItems(items.map(i => i.id === id ? { ...i, checked: !i.checked } : i));
  };

  const updateQty = async (id: number, qty: number) => {
    if (qty < 1) return;
    await fetch(`/api/cart/update`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${getToken()}` },
      body: JSON.stringify({ id, quantity: qty }),
    });
    setItems(items.map(i => i.id === id ? { ...i, quantity: qty } : i));
  };

  const removeItem = async (id: number) => {
    await fetch(`/api/cart/${id}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${getToken()}` },
    });
    setItems(items.filter(i => i.id !== id));
  };

  const total = items.filter(i => i.checked).reduce((s, i) => s + i.price * i.quantity, 0);
  const checkedIds = items.filter(i => i.checked).map(i => i.id);

  const handleCheckout = () => {
    if (checkedIds.length === 0) return;
    navigate('/order/confirm', { state: { cartIds: checkedIds } });
  };

  if (loading) return <div className="p-8 text-center">加载中...</div>;

  return (
    <div className="max-w-4xl mx-auto p-4">
      <h1 className="text-2xl font-bold mb-6">购物车</h1>
      {items.length === 0 ? (
        <div className="text-center py-20 text-gray-400">购物车是空的</div>
      ) : (
        <>
          <div className="space-y-4">
            {items.map(item => (
              <div key={item.id} className="flex items-center bg-white p-4 rounded-xl shadow-sm">
                <input type="checkbox" checked={item.checked} onChange={() => toggleCheck(item.id)}
                       className="w-5 h-5 mr-4" />
                <img src={item.imageUrl} alt="" className="w-20 h-20 object-cover rounded-lg" />
                <div className="flex-1 ml-4">
                  <div className="font-medium">{item.productName}</div>
                  <div className="text-red-600 font-bold mt-1">¥{item.price}</div>
                </div>
                <div className="flex items-center gap-2">
                  <button onClick={() => updateQty(item.id, item.quantity - 1)}
                          className="w-8 h-8 border rounded">-</button>
                  <span className="w-8 text-center">{item.quantity}</span>
                  <button onClick={() => updateQty(item.id, item.quantity + 1)}
                          className="w-8 h-8 border rounded">+</button>
                </div>
                <button onClick={() => removeItem(item.id)}
                        className="ml-4 text-red-500 text-sm">删除</button>
              </div>
            ))}
          </div>
          <div className="fixed bottom-0 left-0 right-0 bg-white border-t p-4 flex items-center justify-between max-w-4xl mx-auto">
            <span>已选 {checkedIds.length} 件</span>
            <div>
              <span className="text-xl font-bold text-red-600">¥{total.toFixed(2)}</span>
              <button onClick={handleCheckout}
                      className="ml-4 bg-red-500 text-white px-6 py-2 rounded-lg hover:bg-red-600">
                去结算
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
