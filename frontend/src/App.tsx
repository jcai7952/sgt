import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Home from './pages/Home/Home';
import Search from './pages/Search/Search';
import ProductDetail from './pages/ProductDetail/ProductDetail';
import Login from './pages/Login/Login';
import Register from './pages/Login/Register';
import Cart from './pages/Cart/Cart';
import OrderList from './pages/Order/Order';
import Checkout from './pages/Order/Checkout';
import AdminLayout from './pages/Admin/AdminLayout';
import Dashboard from './pages/Admin/Dashboard';
import AdManage from './pages/Admin/AdManage';
import CampaignManage from './pages/Admin/CampaignManage';
import Report from './pages/Admin/Report';
import ABTestConfig from './pages/Admin/ABTestConfig';
import BehaviorAnalytics from './pages/Admin/BehaviorAnalytics';
import SearchAnalytics from './pages/Admin/SearchAnalytics';
import UserManage from './pages/Admin/UserManage';
import NotFound from './pages/NotFound';
import { isLoggedIn, getRole } from './services/auth';

/** 需要登录才能访问的路由 */
function PrivateRoute({ children }: { children: JSX.Element }) {
  return isLoggedIn() ? children : <Navigate to="/login" replace />;
}

/** 仅管理员可访问 */
function AdminRoute({ children }: { children: JSX.Element }) {
  if (!isLoggedIn()) return <Navigate to="/login" replace />;
  return getRole() === 'ADMIN' ? children : <Navigate to="/" replace />;
}

function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* C 端页面 */}
        <Route path="/" element={<Home />} />
        <Route path="/search" element={<Search />} />
        <Route path="/product/:id" element={<ProductDetail />} />
        <Route path="/login" element={isLoggedIn() ? <Navigate to="/" /> : <Login />} />
        <Route path="/register" element={isLoggedIn() ? <Navigate to="/" /> : <Register />} />
        <Route path="/cart" element={<PrivateRoute><Cart /></PrivateRoute>} />
        <Route path="/order" element={<PrivateRoute><OrderList /></PrivateRoute>} />
        <Route path="/order/confirm" element={<PrivateRoute><Checkout /></PrivateRoute>} />

        {/* 管理后台（需管理员权限）*/}
        <Route path="/admin" element={<AdminRoute><AdminLayout /></AdminRoute>}>
          <Route index element={<Dashboard />} />
          <Route path="dashboard" element={<Dashboard />} />
          <Route path="ads" element={<AdManage />} />
          <Route path="campaigns" element={<CampaignManage />} />
          <Route path="report" element={<Report />} />
          <Route path="abtests" element={<ABTestConfig />} />
          <Route path="behavior" element={<BehaviorAnalytics />} />
          <Route path="search-analytics" element={<SearchAnalytics />} />
          <Route path="users" element={<UserManage />} />
        </Route>

        {/* 404 */}
        <Route path="*" element={<NotFound />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
