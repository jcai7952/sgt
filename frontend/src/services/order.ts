import { get, post } from './api';
import type { ApiResponse, OrderInfo, OrderDetail } from '../types';

/** 获取订单列表 */
export function getOrderList(params?: {
  page?: number;
  pageSize?: number;
  status?: number;
}): Promise<ApiResponse<{ total: number; records: OrderInfo[] }>> {
  return get('/order/list', params);
}

/** 获取订单详情 */
export function getOrderDetail(orderId: number): Promise<ApiResponse<OrderDetail>> {
  return get(`/order/${orderId}`);
}

/** 创建订单（从购物车结算） */
export function createOrder(data: {
  cartIds: number[];
  address: string;
  payType?: string;
}): Promise<ApiResponse<{ orderNo: string; totalAmount: number }>> {
  return post('/order/create', data);
}

/** 支付订单（模拟）→ POST /api/order/pay/{orderNo} */
export function payOrder(orderNo: string): Promise<ApiResponse<string>> {
  return post(`/order/pay/${orderNo}`);
}

/** 取消订单 → POST /api/order/cancel/{orderNo} */
export function cancelOrder(orderNo: string): Promise<ApiResponse<string>> {
  return post(`/order/cancel/${orderNo}`);
}
