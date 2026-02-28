import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { ConfigProvider } from 'antd';
import { AuthProvider } from './context/AuthContext';
import AppLayout from './components/AppLayout';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/LoginPage';
import LocationsPage from './pages/LocationsPage';
import TransportationsPage from './pages/TransportationsPage';
import OffersPage from './pages/OffersPage';
import RoutesPage from './pages/RoutesPage';

const App: React.FC = () => (
  <ConfigProvider theme={{ token: { colorPrimary: '#c41e3a' } }}>
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            element={
              <ProtectedRoute>
                <AppLayout />
              </ProtectedRoute>
            }
          >
            <Route path="/locations" element={<ProtectedRoute adminOnly><LocationsPage /></ProtectedRoute>} />
            <Route path="/transportations" element={<ProtectedRoute adminOnly><TransportationsPage /></ProtectedRoute>} />
            <Route path="/offers" element={<ProtectedRoute adminOnly><OffersPage /></ProtectedRoute>} />
            <Route path="/routes" element={<RoutesPage />} />
          </Route>
          <Route path="*" element={<Navigate to="/routes" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  </ConfigProvider>
);

export default App;
