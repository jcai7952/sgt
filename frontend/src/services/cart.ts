import { get, post, put, del } from './api';
import type { ApiResponse, CartItem } from '../types';

/** 获取购物车列表 */
export function getCartList(): Promise<ApiResponse<CartItem[]>> {
  return get('/cart/list');
}

/** 添加到购物车 */
export function addToCart(productId: number, quantity?: number): Promise<ApiResponse<string>> {
  return post('/cart/add', { productId, quantity: quantity || 1 });
}

/** 更新购物车数量 */
export function updateCartItem(id: number, quantity: number): Promise<ApiResponse<string>> {
  return put('/cart/update', { id, quantity });
}

/** 删除购物车项 */
export function removeCartItem(id: number): Promise<ApiResponse<string>> {
  return del(`/cart/${id}`);
}
