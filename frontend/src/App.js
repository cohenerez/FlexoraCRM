// src/App.js
import React from 'react';
import { Box, CircularProgress } from '@mui/material';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';

import { AuthProvider, useAuth } from './auth/AuthContext';
import AppShell from './components/AppShell';
import Login from './components/Login';
import EventDetailPage from './pages/EventDetailPage';
import EventsPage from './pages/EventsPage';
import IntakePage from './pages/IntakePage';
import ParticipantDetailPage from './pages/ParticipantDetailPage';
import HomePage from './pages/HomePage';
import PairingsPage from './pages/PairingsPage';
import ReportsPage from './pages/ReportsPage';
import TasksPage from './pages/TasksPage';
import ParticipantsPage from './pages/ParticipantsPage';
import SettingsPage from './pages/SettingsPage';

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
    <AppShell>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/participants" element={<ParticipantsPage />} />
        <Route path="/participants/:id" element={<ParticipantDetailPage />} />
        <Route path="/events" element={<EventsPage />} />
        <Route path="/events/:id" element={<EventDetailPage />} />
        <Route path="/pairings" element={<PairingsPage />} />
        <Route path="/tasks" element={<TasksPage />} />
        <Route path="/reports" element={<ReportsPage />} />
        <Route path="/intake" element={<IntakePage />} />
        <Route path="/settings" element={<SettingsPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AppShell>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Gate />
      </AuthProvider>
    </BrowserRouter>
  );
}
