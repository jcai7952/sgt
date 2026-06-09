import axios from 'axios';
import type { ApiResponse } from '../types';

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// 响应拦截
api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    console.error('API Error:', error);
    return Promise.reject(error);
  }
);

export default api;

// 通用请求方法
export async function get<T>(url: string, params?: Record<string, unknown>): Promise<ApiResponse<T>> {
  return api.get(url, { params }) as Promise<ApiResponse<T>>;
}

export async function post<T>(url: string, data?: unknown): Promise<ApiResponse<T>> {
  return api.post(url, data) as Promise<ApiResponse<T>>;
}

export async function put<T>(url: string, data?: unknown): Promise<ApiResponse<T>> {
  return api.put(url, data) as Promise<ApiResponse<T>>;
}

export async function del<T>(url: string): Promise<ApiResponse<T>> {
  return api.delete(url) as Promise<ApiResponse<T>>;
}
