// src/components/ReportCharts.js
import React from 'react';
import { Box, Stack, Tooltip, Typography } from '@mui/material';

import { tokens } from '../theme';
import { ltr } from '../labels';

/**
 * Two series, and only two, anywhere in the reports.
 *
 * The brand green against an ochre. The obvious pairing - the brand green
 * against the app's blue - was measured and thrown out: the two sit 10 points
 * apart in perceptual distance, which is below the floor at which people with
 * ordinary colour vision can tell them apart, never mind colour blindness.
 * This pair measures 24 normal and 17 under protanopia, and every bar is
 * labelled with its number as well, so nothing here is carried by colour alone.
 */
export const SERIES = {
  a: '#1A5C52',
  b: '#B07A2E',
  track: '#EDEAE3',
};

const num = (value) => ltr(new Intl.NumberFormat('he-IL').format(value));

/**
 * One measure across a handful of named things.
 *
 * The bar sits in a track showing the whole, so a short bar reads as "12 out
 * of 55" rather than just "short".
 */
export function BarList({ rows, emptyText = 'אין נתונים' }) {
  if (!rows.length) {
    return (
      <Typography variant="body2" color="text.secondary" sx={{ py: 2 }}>
        {emptyText}
      </Typography>
    );
  }

  return (
    <Stack spacing={1.5}>
      {rows.map((row) => {
        const share = row.total > 0 ? Math.min(1, row.value / row.total) : 0;
        return (
          <Box key={row.key}>
            <Stack direction="row" alignItems="baseline" spacing={1} sx={{ mb: 0.5 }}>
              <Typography variant="body2" noWrap sx={{ color: tokens.ink, flexGrow: 1, minWidth: 0 }}>
                {row.label}
              </Typography>
              <Typography variant="caption" sx={{ color: tokens.inkMuted, flexShrink: 0 }}>
                {row.valueText || `${num(row.value)} / ${num(row.total)}`}
              </Typography>
            </Stack>

            <Tooltip title={row.hint || ''} placement="top" arrow disableHoverListener={!row.hint}>
              <Box sx={{ height: 10, bgcolor: SERIES.track, borderRadius: 999, overflow: 'hidden' }}>
                <Box
                  sx={{
                    height: '100%',
                    width: `${share * 100}%`,
                    bgcolor: row.color || SERIES.a,
                    borderRadius: 999,
                  }}
                />
              </Box>
            </Tooltip>
          </Box>
        );
      })}
    </Stack>
  );
}

/**
 * Men and women by age, growing out from a shared spine.
 *
 * A matchmaker's hardest problem is a band of ages with thirty women and eight
 * men in it. Side-by-side bars make that a sum you have to do; grown out from
 * the middle it is a shape you can see from across the room.
 */
export function AgePyramid({ buckets, leftLabel, rightLabel, unknown = 0 }) {
  const peak = Math.max(1, ...buckets.map((b) => Math.max(b.left, b.right)));

  return (
    <Box>
      <Stack direction="row" spacing={2} justifyContent="center" sx={{ mb: 1.5 }}>
        {[[rightLabel, SERIES.a], [leftLabel, SERIES.b]].map(([text, color]) => (
          <Stack key={text} direction="row" spacing={0.75} alignItems="center">
            <Box sx={{ width: 10, height: 10, borderRadius: 0.5, bgcolor: color }} />
            <Typography variant="caption" sx={{ color: tokens.inkMuted }}>{text}</Typography>
          </Stack>
        ))}
      </Stack>

      <Stack spacing={0.75}>
        {buckets.map((bucket) => (
          <Stack key={bucket.label} direction="row" alignItems="center" spacing={1}>
            {/* First child is the right-hand side: this row is RTL. Each half is
                forced to ltr internally so the bar can be anchored to the spine
                and grow outwards, which is the whole point of the shape. */}
            <Half
              value={bucket.right}
              peak={peak}
              color={SERIES.a}
              side="right"
              hint={`${bucket.label}: ${num(bucket.right)} ${rightLabel}`}
            />

            <Typography
              variant="caption"
              sx={{ width: 52, textAlign: 'center', color: tokens.inkMuted, flexShrink: 0 }}
            >
              {ltr(bucket.label)}
            </Typography>

            <Half
              value={bucket.left}
              peak={peak}
              color={SERIES.b}
              side="left"
              hint={`${bucket.label}: ${num(bucket.left)} ${leftLabel}`}
            />
          </Stack>
        ))}
      </Stack>

      {unknown > 0 && (
        <Typography variant="caption" sx={{ display: 'block', mt: 1.5, color: tokens.inkMuted }}>
          {`${num(unknown)} משתתפים ללא תאריך לידה אינם בתרשים`}
        </Typography>
      )}
    </Box>
  );
}

/**
 * One side of a pyramid row.
 *
 * Logical radii rather than left/right: the RTL plugin rewrites physical ones
 * on its way out, and these halves deliberately run against the page.
 */
function Half({ value, peak, color, hint, side }) {
  const width = value > 0 ? Math.max(2, (value / peak) * 100) : 0;
  const right = side === 'right';

  // Everything here is expressed in the page's own RTL, never by setting
  // direction: ltr - the RTL plugin rewrites that property on its way out and
  // the whole chart comes back mirrored. In RTL the first flex child sits on
  // the right, so the child order is what puts the count on the outer edge
  // and the bar against the spine.
  const bar = (
    <Box
      key="bar"
      sx={{
        height: 16,
        width: `${width}%`,
        bgcolor: color,
        ...(right
          ? { borderStartStartRadius: 4, borderEndStartRadius: 4 }
          : { borderStartEndRadius: 4, borderEndEndRadius: 4 }),
      }}
    />
  );

  const track = (
    <Box
      key="track"
      sx={{
        flex: 1,
        minWidth: 0,
        display: 'flex',
        justifyContent: right ? 'flex-end' : 'flex-start',
      }}
    >
      {bar}
    </Box>
  );

  // Its own column, so a bar at full width still has room for its number.
  const count = (
    <Typography
      key="n"
      variant="caption"
      sx={{ width: 22, flexShrink: 0, color: tokens.inkMuted, textAlign: right ? 'start' : 'end' }}
    >
      {value > 0 ? num(value) : ''}
    </Typography>
  );

  return (
    <Tooltip title={hint} placement="top" arrow>
      <Box sx={{ flex: 1, minWidth: 0, display: 'flex', alignItems: 'center', gap: 0.75 }}>
        {right ? [count, track] : [track, count]}
      </Box>
    </Tooltip>
  );
}

/**
 * How far pairings get.
 *
 * Each step counts the couples that ever reached it, not the ones sitting
 * there now - a couple who met and then closed still counts as having met.
 */
export function Funnel({ steps }) {
  const top = Math.max(1, steps[0]?.value || 1);

  return (
    <Stack spacing={1.75}>
      {steps.map((step, index) => {
        const share = step.value / top;
        const fromPrevious = index === 0 ? null : steps[index - 1].value;
        return (
          <Box key={step.label}>
            <Stack direction="row" alignItems="baseline" spacing={1} sx={{ mb: 0.5 }}>
              <Typography variant="body2" sx={{ color: tokens.ink, flexGrow: 1 }}>
                {step.label}
              </Typography>
              <Typography variant="body2" sx={{ fontWeight: 600, color: tokens.ink }}>
                {num(step.value)}
              </Typography>
              {fromPrevious !== null && (
                <Typography variant="caption" sx={{ color: tokens.inkMuted, width: 56, textAlign: 'start' }}>
                  {fromPrevious > 0 ? ltr(`${Math.round((step.value / fromPrevious) * 100)}%`) : '—'}
                </Typography>
              )}
            </Stack>
            <Box sx={{ height: 14, bgcolor: SERIES.track, borderRadius: 1 }}>
              <Box sx={{ height: '100%', width: `${share * 100}%`, bgcolor: SERIES.a, borderRadius: 1 }} />
            </Box>
          </Box>
        );
      })}
    </Stack>
  );
}
