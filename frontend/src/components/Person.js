// src/components/Person.js
import React from 'react';
import { Avatar, Box, Stack, Typography } from '@mui/material';

import { tokens } from '../theme';

// Muted tones that sit beside the brand green rather than competing with it.
// The colour is decided by the name, so the same person looks the same on
// every screen and the list becomes scannable by shape as well as by reading.
const TONES = [
  { bg: '#E6F0EC', fg: '#1A5C52' },
  { bg: '#E8EEF4', fg: '#3A6B8A' },
  { bg: '#F4ECE0', fg: '#8A6420' },
  { bg: '#F1E9EA', fg: '#8E4A4F' },
  { bg: '#EAEFE7', fg: '#4A7C4E' },
  { bg: '#EDEAF1', fg: '#5D5080' },
];

export function toneFor(name) {
  let sum = 0;
  for (let i = 0; i < name.length; i += 1) sum += name.charCodeAt(i);
  return TONES[sum % TONES.length];
}

export function monogram(name) {
  const words = String(name).trim().split(/\s+/).filter(Boolean);
  if (words.length === 0) return '?';
  if (words.length === 1) return words[0].slice(0, 1);
  return words[0].slice(0, 1) + words[words.length - 1].slice(0, 1);
}

/**
 * Just the circle. The board puts two of them side by side, so the avatar
 * needs to exist on its own and not only as part of a name row.
 */
export function PersonAvatar({ name, size = 36, sx }) {
  const tone = toneFor(String(name || '?'));
  return (
    <Avatar
      sx={{
        width: size,
        height: size,
        bgcolor: tone.bg,
        color: tone.fg,
        fontSize: size * 0.38,
        fontWeight: 600,
        flexShrink: 0,
        ...sx,
      }}
    >
      {monogram(String(name || '?'))}
    </Avatar>
  );
}

/**
 * How a participant appears everywhere in the app.
 *
 * This is the one element given real presence - the product is a list of
 * people, so the people should be the thing the eye lands on. Everything
 * around it is kept plain on purpose.
 */
export default function Person({ name, detail, size = 36, bold = true }) {
  if (!name) {
    return <Typography variant="body2" color="text.secondary">—</Typography>;
  }

  return (
    <Stack direction="row" spacing={1.25} alignItems="center" sx={{ minWidth: 0 }}>
      <PersonAvatar name={name} size={size} />

      <Box sx={{ minWidth: 0 }}>
        <Typography
          variant="body2"
          noWrap
          sx={{ fontWeight: bold ? 600 : 400, color: tokens.ink, lineHeight: 1.35 }}
        >
          {name}
        </Typography>
        {detail && (
          <Typography variant="caption" noWrap sx={{ display: 'block', lineHeight: 1.35 }}>
            {detail}
          </Typography>
        )}
      </Box>
    </Stack>
  );
}
