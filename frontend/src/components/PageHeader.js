// src/components/PageHeader.js
import React from 'react';
import { Box, Stack, Typography } from '@mui/material';

/**
 * The same opening on every screen, so moving between them feels like one
 * product: title on the right where Hebrew reading starts, a line of context
 * under it when there is something worth saying, and the actions opposite.
 */
export default function PageHeader({ title, subtitle, children }) {
  return (
    <Stack
      direction={{ xs: 'column', sm: 'row' }}
      spacing={2}
      alignItems={{ xs: 'stretch', sm: 'flex-end' }}
      sx={{ mb: 3 }}
    >
      <Box sx={{ minWidth: 0 }}>
        <Typography variant="h2" component="h1">{title}</Typography>
        {subtitle && (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
            {subtitle}
          </Typography>
        )}
      </Box>

      <Box sx={{ flexGrow: 1 }} />

      {children && (
        <Stack direction="row" spacing={1.5} alignItems="center" sx={{ flexShrink: 0 }}>
          {children}
        </Stack>
      )}
    </Stack>
  );
}
