// src/components/PairingBoard.js
import React, { useCallback, useMemo, useState } from 'react';
import { Box, IconButton, Menu, MenuItem, Stack, Typography } from '@mui/material';
import MoreVertIcon from '@mui/icons-material/MoreVert';

import { PersonAvatar } from './Person';
import useIsPhone from '../hooks/useIsPhone';
import { PAIRING_STATUS, formatDate } from '../labels';
import { tokens } from '../theme';

// The pipeline, right to left: a couple starts as an idea and ends either
// still going or finished. The order here is the order on the screen.
const COLUMNS = ['SUGGESTED', 'DETAILS_SHARED', 'MET', 'CONTINUING', 'CLOSED'];

// A suggestion that has sat this long without details being passed is the
// thing a board is for: it is visible instead of buried on page two of a list.
const STALE_DAYS = 14;

function daysSince(value) {
  if (!value) return null;
  const then = new Date(value);
  if (Number.isNaN(then.getTime())) return null;
  const startOfDay = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate());
  const diff = startOfDay(new Date()) - startOfDay(then);
  return Math.max(0, Math.round(diff / 86400000));
}

// Hebrew counts one, two and many differently, and "1 ימים" is the kind of
// detail that makes software feel translated. Two shapes are needed: how long
// something has been going on, and how long ago it happened.
function spanOfDays(n) {
  if (n === 1) return 'יום';
  if (n === 2) return 'יומיים';
  return `${n} ימים`;
}

function daysAgo(n) {
  if (n === 0) return 'היום';
  if (n === 1) return 'אתמול';
  return `לפני ${spanOfDays(n)}`;
}

/**
 * The one line under a couple's names.
 *
 * Each stage has a different question hanging over it, so each shows the date
 * that answers it: how long a suggestion has been waiting, when details went
 * out, when they actually met.
 */
function timeline(pairing) {
  switch (pairing.status) {
    case 'SUGGESTED': {
      const n = daysSince(pairing.createdAt);
      if (n === null) return null;
      return { text: n === 0 ? 'הוצע היום' : `ממתין ${spanOfDays(n)}`, stale: n >= STALE_DAYS };
    }
    case 'DETAILS_SHARED': {
      const n = daysSince(pairing.detailsSharedAt);
      if (n === null) return { text: 'פרטים הועברו', stale: false };
      return { text: `פרטים הועברו ${daysAgo(n)}`, stale: false };
    }
    case 'MET':
    case 'CONTINUING':
      return pairing.metOn ? { text: `נפגשו ב־${formatDate(pairing.metOn)}`, stale: false } : null;
    default:
      return null;
  }
}

function PairingCard({ pairing, onPick, draggable, dragging, onDragStart, onDragEnd }) {
  const [menuAt, setMenuAt] = useState(null);
  const when = timeline(pairing);
  const closed = pairing.status === 'CLOSED';

  const pick = (status) => {
    setMenuAt(null);
    onPick(pairing, status);
  };

  return (
    <Box
      draggable={draggable}
      onDragStart={(event) => {
        event.dataTransfer.effectAllowed = 'move';
        event.dataTransfer.setData('text/plain', String(pairing.id));
        onDragStart(pairing);
      }}
      onDragEnd={onDragEnd}
      sx={{
        bgcolor: tokens.surface,
        border: `1px solid ${tokens.line}`,
        borderRadius: 1.5,
        p: 1.5,
        cursor: draggable ? 'grab' : 'default',
        opacity: dragging ? 0.4 : (closed ? 0.72 : 1),
        transition: 'opacity .12s, border-color .12s',
        '&:hover': { borderColor: draggable ? tokens.brand : tokens.line },
        '&:active': { cursor: draggable ? 'grabbing' : 'default' },
      }}
    >
      <Stack direction="row" spacing={1.25} alignItems="flex-start">
        {/* Two circles, overlapping. The pair is the unit here, not the person. */}
        <Box sx={{ display: 'flex', flexShrink: 0, pt: 0.25 }}>
          <PersonAvatar
            name={pairing.participantAName}
            size={32}
            sx={{ border: `2px solid ${tokens.surface}`, zIndex: 1 }}
          />
          <PersonAvatar
            name={pairing.participantBName}
            size={32}
            sx={{ border: `2px solid ${tokens.surface}`, marginInlineStart: '-11px' }}
          />
        </Box>

        <Box sx={{ minWidth: 0, flexGrow: 1 }}>
          <Typography variant="body2" noWrap sx={{ fontWeight: 600, color: tokens.ink, lineHeight: 1.4 }}>
            {pairing.participantAName}
          </Typography>
          <Typography variant="body2" noWrap sx={{ fontWeight: 600, color: tokens.ink, lineHeight: 1.4 }}>
            {pairing.participantBName}
          </Typography>
        </Box>

        <IconButton
          size="small"
          aria-label="העברה לשלב אחר"
          onClick={(event) => setMenuAt(event.currentTarget)}
          sx={{ mt: -0.5, marginInlineEnd: '-4px' }}
        >
          <MoreVertIcon fontSize="small" />
        </IconButton>
      </Stack>

      {(when || pairing.sourceEventTitle) && (
        <Box sx={{ mt: 1, pt: 1, borderTop: `1px solid ${tokens.line}` }}>
          {when && (
            <Typography
              variant="caption"
              noWrap
              sx={{
                display: 'block',
                color: when.stale ? tokens.warning : tokens.inkMuted,
                fontWeight: when.stale ? 500 : 400,
              }}
            >
              {when.text}
            </Typography>
          )}
          {pairing.sourceEventTitle && (
            <Typography variant="caption" noWrap sx={{ display: 'block', color: tokens.inkMuted }}>
              {pairing.sourceEventTitle}
            </Typography>
          )}
        </Box>
      )}

      <Menu anchorEl={menuAt} open={Boolean(menuAt)} onClose={() => setMenuAt(null)}>
        {COLUMNS.filter((status) => status !== pairing.status).map((status) => (
          <MenuItem key={status} onClick={() => pick(status)}>
            {PAIRING_STATUS[status]}
          </MenuItem>
        ))}
      </Menu>
    </Box>
  );
}

function Column({ status, pairings, isPhone, over, dragging, onPick, onDragStart, onDragEnd, onDrop, onOver, onLeave }) {
  return (
    <Box
      onDragOver={(event) => {
        if (!dragging) return;
        event.preventDefault();
        event.dataTransfer.dropEffect = 'move';
      }}
      onDragEnter={() => dragging && onOver(status)}
      onDragLeave={(event) => {
        // Moving onto a card inside the column is not leaving the column.
        if (event.currentTarget.contains(event.relatedTarget)) return;
        onLeave(status);
      }}
      onDrop={(event) => {
        event.preventDefault();
        onDrop(status);
      }}
      sx={{
        display: 'flex',
        flexDirection: 'column',
        minWidth: isPhone ? '80vw' : 0,
        flex: isPhone ? '0 0 auto' : '1 1 0',
        bgcolor: over ? tokens.brandTint : 'transparent',
        borderRadius: 2,
        p: 1,
        transition: 'background-color .12s',
      }}
    >
      <Stack direction="row" alignItems="baseline" spacing={1} sx={{ px: 0.5, pb: 1, flexShrink: 0 }}>
        <Typography variant="subtitle2" sx={{ fontWeight: 600, color: tokens.ink }}>
          {PAIRING_STATUS[status]}
        </Typography>
        <Typography variant="caption" sx={{ color: tokens.inkMuted }}>
          {pairings.length}
        </Typography>
      </Stack>

      <Stack
        spacing={1}
        sx={{
          flexGrow: 1,
          minHeight: 72,
          overflowY: 'auto',
          overflowX: 'hidden',
          pb: 1,
        }}
      >
        {pairings.length === 0 ? (
          <Box
            sx={{
              border: `1px dashed ${tokens.line}`,
              borderRadius: 1.5,
              py: 2.5,
              textAlign: 'center',
            }}
          >
            <Typography variant="caption" sx={{ color: tokens.inkMuted }}>
              ריק
            </Typography>
          </Box>
        ) : (
          pairings.map((pairing) => (
            <PairingCard
              key={pairing.id}
              pairing={pairing}
              draggable={!isPhone}
              dragging={dragging?.id === pairing.id}
              onPick={onPick}
              onDragStart={onDragStart}
              onDragEnd={onDragEnd}
            />
          ))
        )}
      </Stack>
    </Box>
  );
}

/**
 * The pairings pipeline as five columns.
 *
 * The list view answers "what exists"; this answers "what is stuck". A couple
 * is dragged from one stage to the next on a laptop, and moved through the
 * card's menu on a phone - dragging a card around a touch screen is a worse
 * version of tapping twice, and it is the same code path either way.
 */
export default function PairingBoard({ pairings, onMove }) {
  const isPhone = useIsPhone();
  const [dragging, setDragging] = useState(null);
  const [over, setOver] = useState(null);

  const grouped = useMemo(() => {
    const byStatus = Object.fromEntries(COLUMNS.map((status) => [status, []]));
    pairings.forEach((pairing) => {
      if (byStatus[pairing.status]) byStatus[pairing.status].push(pairing);
    });
    // Newest first, so a suggestion made this morning is at the top of the
    // column rather than wherever the server happened to return it.
    Object.values(byStatus).forEach((list) => {
      list.sort((a, b) => String(b.createdAt || '').localeCompare(String(a.createdAt || '')));
    });
    return byStatus;
  }, [pairings]);

  const drop = useCallback((status) => {
    const moved = dragging;
    setDragging(null);
    setOver(null);
    if (moved) onMove(moved, status);
  }, [dragging, onMove]);

  return (
    <Box
      sx={{
        display: 'flex',
        gap: 1,
        alignItems: 'stretch',
        overflowX: 'auto',
        minHeight: 280,
        maxHeight: { xs: '72vh', sm: 'calc(100vh - 230px)' },
        bgcolor: tokens.paper,
        border: `1px solid ${tokens.line}`,
        borderRadius: 2,
        p: 1,
      }}
    >
      {COLUMNS.map((status) => (
        <Column
          key={status}
          status={status}
          pairings={grouped[status]}
          isPhone={isPhone}
          over={over === status && dragging?.status !== status}
          dragging={dragging}
          onPick={onMove}
          onDragStart={setDragging}
          onDragEnd={() => { setDragging(null); setOver(null); }}
          onDrop={drop}
          onOver={setOver}
          onLeave={(status_) => setOver((current) => (current === status_ ? null : current))}
        />
      ))}
    </Box>
  );
}
