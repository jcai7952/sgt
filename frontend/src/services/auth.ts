import { post } from './api';
import type { ApiResponse } from '../types';

interface AuthResult {
  token: string;
  username: string;
  role?: string;
  avatar?: string;
}

export function login(username: string, password: string): Promise<ApiResponse<AuthResult>> {
  return post('/user/login', { username, password });
}

export function register(data: {
  username: string;
  password: string;
  email?: string;
  phone?: string;
  nickname?: string;
}): Promise<ApiResponse<AuthResult>> {
  return post('/user/register', data);
}

/** 保存 token 到 localStorage */
export function saveToken(token: string, role: string) {
  localStorage.setItem('token', token);
  localStorage.setItem('role', role);
}

export function getToken(): string | null {
  return localStorage.getItem('token');
}

export function getRole(): string | null {
  return localStorage.getItem('role');
}

export function isLoggedIn(): boolean {
  return !!getToken();
}

export function logout() {
  localStorage.removeItem('token');
  localStorage.removeItem('role');
  window.location.href = '/login';
}
