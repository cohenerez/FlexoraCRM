// src/App.js
import React from 'react';
import { Box, CircularProgress } from '@mui/material';

import { AuthProvider, useAuth } from './auth/AuthContext';
import CustomerView from './components/CustomerView';
import Login from './components/Login';
import TopBar from './components/TopBar';

function Gate() {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <CircularProgress />
      </Box>
    );
  }

  if (!user) {
    return <Login />;
  }

  return (
    <>
      <TopBar />
      <CustomerView />
    </>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <Gate />
    </AuthProvider>
  );
}
