// src/components/AppShell.js
import React, { useState } from 'react';
import { AppBar, Box, Button, Chip, Tab, Tabs, Toolbar, Typography } from '@mui/material';
import { Link, useLocation } from 'react-router-dom';

import { useAuth } from '../auth/AuthContext';
import { isAdmin } from '../auth/roles';
import ChangePasswordDialog from './ChangePasswordDialog';

const TABS = [
  { path: '/participants', label: 'משתתפים' },
  { path: '/events', label: 'מפגשים' },
  { path: '/pairings', label: 'שידוכים' },
  { path: '/settings', label: 'הגדרות' },
];

export default function AppShell({ children }) {
  const { user, logout } = useAuth();
  const { pathname } = useLocation();
  const [passwordOpen, setPasswordOpen] = useState(false);

  const current = TABS.find((tab) => pathname.startsWith(tab.path))?.path || TABS[0].path;

  return (
    <>
      <AppBar position="static" color="default" elevation={1}>
        <Toolbar sx={{ gap: 2 }}>
          <Typography variant="h6" component="div">
            Flexora CRM
          </Typography>

          <Tabs value={current} sx={{ ml: 2 }}>
            {TABS.map((tab) => (
              <Tab key={tab.path} value={tab.path} label={tab.label} component={Link} to={tab.path} />
            ))}
          </Tabs>

          <Box sx={{ flexGrow: 1 }} />

          <Chip
            size="small"
            label={isAdmin(user) ? 'מנהלת' : 'עובדת'}
            color={isAdmin(user) ? 'primary' : 'default'}
          />
          <Typography variant="body2" color="text.secondary">
            {user?.username}
          </Typography>

          <Button size="small" onClick={() => setPasswordOpen(true)}>שינוי סיסמה</Button>
          <Button size="small" onClick={logout}>יציאה</Button>
        </Toolbar>
      </AppBar>

      <ChangePasswordDialog open={passwordOpen} onClose={() => setPasswordOpen(false)} />

      {children}
    </>
  );
}
