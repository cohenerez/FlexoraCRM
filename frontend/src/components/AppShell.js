// src/components/AppShell.js
import React, { useState } from 'react';
import {
  AppBar,
  Avatar,
  Box,
  Divider,
  Drawer,
  IconButton,
  List,
  ListItemButton,
  ListItemText,
  Menu,
  MenuItem,
  Stack,
  Tab,
  Tabs,
  Toolbar,
  Typography,
} from '@mui/material';
import MenuIcon from '@mui/icons-material/Menu';
import { Link, useLocation } from 'react-router-dom';

import { useAuth } from '../auth/AuthContext';
import { isAdmin } from '../auth/roles';
import useIsPhone from '../hooks/useIsPhone';
import { tokens } from '../theme';
import ChangePasswordDialog from './ChangePasswordDialog';

const TABS = [
  { path: '/', label: 'בית' },
  { path: '/participants', label: 'משתתפים' },
  { path: '/events', label: 'מפגשים' },
  { path: '/pairings', label: 'שידוכים' },
  { path: '/intake', label: 'קליטה' },
  { path: '/tasks', label: 'משימות' },
  { path: '/reports', label: 'דוחות' },
  { path: '/settings', label: 'הגדרות' },
];

export default function AppShell({ children }) {
  const { user, logout } = useAuth();
  const { pathname } = useLocation();
  const isPhone = useIsPhone();
  const [passwordOpen, setPasswordOpen] = useState(false);
  const [menuAnchor, setMenuAnchor] = useState(null);
  const [drawerOpen, setDrawerOpen] = useState(false);

  const current = pathname === '/'
    ? '/'
    : (TABS.find((tab) => tab.path !== '/' && pathname.startsWith(tab.path))?.path || '/');
  const initial = (user?.username || '?').slice(0, 1).toUpperCase();

  const closeMenu = () => setMenuAnchor(null);

  return (
    <>
      <AppBar position="sticky">
        <Toolbar sx={{ gap: { xs: 1.5, md: 3 }, minHeight: 64, px: { xs: 1.5, md: 3 } }}>
          {/* Five destinations do not fit across a phone. Tabs that merely
              overflow would hide three of them with nothing to say so, which is
              how someone concludes a feature is missing. */}
          {isPhone && (
            <IconButton edge="start" onClick={() => setDrawerOpen(true)} aria-label="תפריט">
              <MenuIcon />
            </IconButton>
          )}

          <Stack direction="row" spacing={1.25} alignItems="center" sx={{ flexShrink: 0 }}>
            <Box
              sx={{
                width: 30,
                height: 30,
                borderRadius: '9px',
                bgcolor: tokens.brand,
                color: '#fff',
                display: 'grid',
                placeItems: 'center',
                fontWeight: 600,
                fontSize: 15,
              }}
            >
              F
            </Box>
            <Typography sx={{ fontWeight: 600, fontSize: '1.0625rem', letterSpacing: '-0.01em' }}>
              Flexora
            </Typography>
          </Stack>

          {!isPhone && (
            <Tabs value={current} sx={{ minHeight: 64 }}>
              {TABS.map((tab) => (
                <Tab
                  key={tab.path}
                  value={tab.path}
                  label={tab.label}
                  component={Link}
                  to={tab.path}
                  sx={{ minHeight: 64 }}
                />
              ))}
            </Tabs>
          )}

          <Box sx={{ flexGrow: 1 }} />

          <Stack
            direction="row"
            spacing={1.25}
            alignItems="center"
            onClick={(event) => setMenuAnchor(event.currentTarget)}
            sx={{
              cursor: 'pointer',
              borderRadius: 2,
              px: 1,
              py: 0.5,
              '&:hover': { bgcolor: tokens.brandTint },
            }}
          >
            <Avatar
              sx={{
                width: 32,
                height: 32,
                bgcolor: tokens.brandTint,
                color: tokens.brand,
                fontSize: 14,
                fontWeight: 600,
              }}
            >
              {initial}
            </Avatar>
            <Box sx={{ textAlign: 'start', display: { xs: 'none', sm: 'block' } }}>
              <Typography variant="body2" sx={{ fontWeight: 500, lineHeight: 1.2 }}>
                {user?.username}
              </Typography>
              <Typography variant="caption" sx={{ lineHeight: 1.2 }}>
                {isAdmin(user) ? 'מנהלת' : 'עובדת'}
              </Typography>
            </Box>
          </Stack>

          <Menu
            anchorEl={menuAnchor}
            open={Boolean(menuAnchor)}
            onClose={closeMenu}
            anchorOrigin={{ vertical: 'bottom', horizontal: 'left' }}
            transformOrigin={{ vertical: 'top', horizontal: 'left' }}
          >
            <MenuItem onClick={() => { closeMenu(); setPasswordOpen(true); }}>
              <ListItemText>שינוי סיסמה</ListItemText>
            </MenuItem>
            <Divider />
            <MenuItem onClick={() => { closeMenu(); logout(); }}>
              <ListItemText>יציאה</ListItemText>
            </MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>

      <Drawer
        anchor="right"
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        slotProps={{ paper: { sx: { width: 260 } } }}
      >
        <Box sx={{ px: 2.5, py: 2.5 }}>
          <Typography sx={{ fontWeight: 600, fontSize: '1.0625rem' }}>Flexora</Typography>
          <Typography variant="caption">{user?.username}</Typography>
        </Box>
        <Divider />
        <List sx={{ py: 1 }}>
          {TABS.map((tab) => (
            <ListItemButton
              key={tab.path}
              component={Link}
              to={tab.path}
              selected={current === tab.path}
              onClick={() => setDrawerOpen(false)}
              sx={{
                mx: 1,
                borderRadius: 2,
                '&.Mui-selected': {
                  bgcolor: tokens.brandTint,
                  '& .MuiListItemText-primary': { fontWeight: 600, color: tokens.brand },
                },
              }}
            >
              <ListItemText primary={tab.label} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>

      <ChangePasswordDialog open={passwordOpen} onClose={() => setPasswordOpen(false)} />

      <Box
        component="main"
        sx={{ maxWidth: 1240, mx: 'auto', px: { xs: 2, md: 3 }, py: { xs: 2.5, md: 4 } }}
      >
        {children}
      </Box>
    </>
  );
}
