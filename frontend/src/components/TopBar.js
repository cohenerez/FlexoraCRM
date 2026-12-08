// src/components/TopBar.js
import React, { useState } from 'react';
import { AppBar, Box, Button, Chip, Toolbar, Typography } from '@mui/material';

import { useAuth } from '../auth/AuthContext';
import { isAdmin } from '../auth/roles';
import ChangePasswordDialog from './ChangePasswordDialog';

export default function TopBar() {
  const { user, logout } = useAuth();
  const [passwordOpen, setPasswordOpen] = useState(false);

  return (
    <>
      <AppBar position="static" color="default" elevation={1}>
        <Toolbar sx={{ gap: 2 }}>
          <Typography variant="h6" component="div">
            Flexora CRM
          </Typography>

          <Box sx={{ flexGrow: 1 }} />

          <Chip
            size="small"
            label={isAdmin(user) ? 'מנהלת' : 'עובדת'}
            color={isAdmin(user) ? 'primary' : 'default'}
          />
          <Typography variant="body2" color="text.secondary">
            {user?.username}
          </Typography>

          <Button size="small" onClick={() => setPasswordOpen(true)}>
            שינוי סיסמה
          </Button>
          <Button size="small" onClick={logout}>
            יציאה
          </Button>
        </Toolbar>
      </AppBar>

      <ChangePasswordDialog open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </>
  );
}
