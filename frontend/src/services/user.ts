import { get, put } from './api';
import type { ApiResponse } from '../types';

export interface UserProfile {
  id: number;
  username: string;
  email: string;
  phone: string;
  nickname: string;
  avatar: string;
  role: string;
  status: number;
  createTime: string;
}

export interface UserProfileData {
  tagVector: Record<string, number>;
  preferCategories: string[];
  categoryPreference: Record<string, number>;
  brandPreference: Record<string, number>;
  avgPrice: number;
  behaviorCount: number;
  lastActiveTime: string;
}

/** 获取当前用户信息 */
export function getUserInfo(): Promise<ApiResponse<UserProfile>> {
  return get('/user/info');
}

/** 获取用户画像 → GET /api/recommend/profile?userId= */
export function getUserProfile(userId?: number): Promise<ApiResponse<UserProfileData>> {
  return get('/recommend/profile', { userId: userId || getUserId() });
}

/** 从 JWT token 解析 userId */
function getUserId(): number {
  try {
    const token = localStorage.getItem('token');
    if (!token) return 1;
    const payload = JSON.parse(atob(token.split('.')[1]));
    return payload.userId ?? 1;
  } catch {
    return 1;
  }
}

/** 更新用户信息 */
export function updateUserInfo(data: {
  email?: string;
  phone?: string;
  nickname?: string;
  avatar?: string;
}): Promise<ApiResponse<UserProfile>> {
  return put('/user/info', data);
}

// ========== 管理员用户管理 ==========

/** 获取用户列表（管理员） */
export function getUserList(): Promise<ApiResponse<UserProfile[]>> {
  return get('/user/list');
}

/** 更新用户状态（启用/禁用） */
export function updateUserStatus(id: number, status: number): Promise<ApiResponse<string>> {
  return put(`/user/${id}/status`, { status });
}

/** 更新用户角色 */
export function updateUserRole(id: number, role: string): Promise<ApiResponse<string>> {
  return put(`/user/${id}/role`, { role });
}
