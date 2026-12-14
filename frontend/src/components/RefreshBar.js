// src/components/RefreshBar.js
import React from 'react';
import { Box, LinearProgress } from '@mui/material';

/**
 * The hairline that shows a reload is happening, without moving anything.
 *
 * It always occupies its three pixels, visible or not. A bar that appears and
 * disappears pushes the page down and back on every save, which is its own
 * small version of the flicker this exists to remove.
 */
export default function RefreshBar({ active }) {
  return (
    <Box sx={{ height: 3, mb: 1 }}>
      {active && <LinearProgress sx={{ height: 3, borderRadius: 2 }} />}
    </Box>
  );
}
