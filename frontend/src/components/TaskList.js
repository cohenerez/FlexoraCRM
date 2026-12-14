// src/components/TaskList.js
import React from 'react';
import {
  Box,
  Checkbox,
  Chip,
  IconButton,
  Stack,
  Tooltip,
  Typography,
} from '@mui/material';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import { Link } from 'react-router-dom';

import { tokens } from '../theme';
import { formatDate, label, TASK_PRIORITY, TASK_PRIORITY_COLOR } from '../labels';

/**
 * A checklist rather than a table. A task is one line you tick off, and a grid
 * with sortable columns would make an everyday act feel like data entry.
 */
export default function TaskList({ tasks, onToggle, onDelete, emptyText = 'אין משימות.' }) {
  if (!tasks || tasks.length === 0) {
    return (
      <Typography variant="body2" color="text.secondary" sx={{ p: 2 }}>
        {emptyText}
      </Typography>
    );
  }

  return (
    <Stack divider={<Box sx={{ borderBottom: `1px solid ${tokens.line}` }} />}>
      {tasks.map((task) => {
        const done = task.status === 'DONE';
        return (
          <Stack
            key={task.id}
            direction="row"
            spacing={1.5}
            alignItems="flex-start"
            sx={{ px: 1, py: 1.25 }}
          >
            <Checkbox
              checked={done}
              onChange={() => onToggle?.(task)}
              size="small"
              sx={{ mt: -0.25 }}
              inputProps={{ 'aria-label': task.title }}
            />

            <Box sx={{ flexGrow: 1, minWidth: 0 }}>
              <Typography
                variant="body2"
                sx={{
                  fontWeight: done ? 400 : 500,
                  color: done ? 'text.secondary' : 'text.primary',
                  textDecoration: done ? 'line-through' : 'none',
                }}
              >
                {task.title}
              </Typography>

              {task.notes && (
                <Typography variant="caption" sx={{ display: 'block' }}>
                  {task.notes}
                </Typography>
              )}

              <Stack direction="row" spacing={1} alignItems="center" sx={{ mt: 0.75 }} flexWrap="wrap" useFlexGap>
                {task.dueOn && (
                  <Chip
                    size="small"
                    variant={task.overdue ? 'filled' : 'outlined'}
                    color={task.overdue ? 'error' : 'default'}
                    label={task.overdue ? `באיחור · ${formatDate(task.dueOn)}` : formatDate(task.dueOn)}
                  />
                )}

                {task.priority === 'HIGH' && (
                  <Chip
                    size="small"
                    variant="outlined"
                    color={TASK_PRIORITY_COLOR.HIGH}
                    label={label(TASK_PRIORITY, task.priority)}
                  />
                )}

                {task.participantId && (
                  <Chip
                    size="small"
                    variant="outlined"
                    clickable
                    component={Link}
                    to={`/participants/${task.participantId}`}
                    label={task.participantName}
                  />
                )}

                {task.eventId && (
                  <Chip
                    size="small"
                    variant="outlined"
                    clickable
                    component={Link}
                    to={`/events/${task.eventId}`}
                    label={task.eventTitle}
                  />
                )}

                {task.pairingLabel && (
                  <Chip size="small" variant="outlined" label={task.pairingLabel} />
                )}
              </Stack>
            </Box>

            {onDelete && (
              <Tooltip title="מחיקה">
                <IconButton size="small" onClick={() => onDelete(task)}>
                  <DeleteOutlineIcon fontSize="small" />
                </IconButton>
              </Tooltip>
            )}
          </Stack>
        );
      })}
    </Stack>
  );
}
